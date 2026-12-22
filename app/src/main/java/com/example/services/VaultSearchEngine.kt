package com.example.services

import com.example.data.local.EncryptedNoteEntity
import com.example.data.model.DecryptedNote
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

/**
 * Match metadata produced by the ephemeral in-memory encrypted search engine.
 */
data class SearchMatchInfo(
    val noteId: String,
    val score: Int,
    val matchCount: Int,
    val matchedInTitle: Boolean,
    val matchedInBody: Boolean,
    val matchedInAttachment: Boolean,
    val snippet: String?,
    val terms: List<String>,
)

/**
 * Aggregated search outcome including timing and locked-body skip count.
 */
data class SearchExecutionResult(
    val query: String,
    val matches: Map<String, SearchMatchInfo>,
    val totalOccurrences: Int,
    val skippedLockedBodies: Int,
    val elapsedMs: Long,
    val searchAllFolders: Boolean,
    val isSearching: Boolean = false,
) {
    val isActive: Boolean get() = query.isNotBlank()

    companion object {
        val EMPTY = SearchExecutionResult(
            query = "",
            matches = emptyMap(),
            totalOccurrences = 0,
            skippedLockedBodies = 0,
            elapsedMs = 0L,
            searchAllFolders = false,
            isSearching = false,
        )
    }
}

/**
 * Zero-disk, RAM-only local search engine for CipherVault.
 *
 * - Decrypts full note titles and bodies (beyond the 180-char dashboard preview) on demand
 *   in memory while the vault is unlocked.
 * - Never writes plaintext tokens, snippets, or FTS indexes to SQLite/DataStore/disk.
 * - Never decrypts or inspects bodies/attachments of locked notes (MASTER_KEY / CUSTOM_PIN).
 * - Caches decoded search entries keyed by (noteId, versionHash) only in RAM and purges
 *   immediately on vault lock, decoy transition, wipe, or ViewModel teardown.
 */
class VaultSearchEngine(
    private val crypto: CryptoService,
) {
    private data class CachedEntry(
        val versionHash: String,
        val lockMode: NoteLockMode,
        val titleLower: String,
        val bodyDisplay: String,
        val bodyLower: String,
        val attachmentNames: List<String>,
        val attachmentNamesLower: List<String>,
    )

    private val ramCache = ConcurrentHashMap<String, CachedEntry>()

    /**
     * Immediately drops all decrypted search entries from RAM.
     */
    fun purge() {
        ramCache.clear()
    }

    suspend fun searchEncryptedNotes(
        query: String,
        entities: List<EncryptedNoteEntity>,
        summariesById: Map<String, NoteSummary>,
        categoryNamesById: Map<String, String>,
        selectedCategoryId: String?,
        searchAllFolders: Boolean,
    ): SearchExecutionResult = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !crypto.isUnlocked()) {
            return@withContext SearchExecutionResult.EMPTY.copy(searchAllFolders = searchAllFolders)
        }

        val startNs = System.nanoTime()
        val parsed = parseQuery(trimmed)
        val activeIds = HashSet<String>(entities.size * 2)
        val matches = HashMap<String, SearchMatchInfo>()
        var totalOccurrences = 0
        var skippedLocked = 0

        for (entity in entities) {
            coroutineContext.ensureActive()
            activeIds.add(entity.id)

            val summary = summariesById[entity.id] ?: continue
            if (!matchesFolderScope(summary, selectedCategoryId, parsed, searchAllFolders)) {
                continue
            }

            val entry = getOrDecryptEntry(entity)
            val isLocked = entry.lockMode != NoteLockMode.NONE
            if (isLocked && parsed.contentTerms.isNotEmpty()) {
                skippedLocked++
            }

            val catName = categoryNamesById[summary.categoryId].orEmpty()
            val match = evaluateCandidate(
                summary = summary,
                categoryNameLower = catName.lowercase(),
                titleLower = entry.titleLower,
                bodyDisplay = if (isLocked) "" else entry.bodyDisplay,
                bodyLower = if (isLocked) "" else entry.bodyLower,
                attachmentNames = if (isLocked) emptyList() else entry.attachmentNames,
                attachmentNamesLower = if (isLocked) emptyList() else entry.attachmentNamesLower,
                parsed = parsed,
            )
            if (match != null) {
                matches[entity.id] = match
                totalOccurrences += match.matchCount
            }
        }

        // Evict stale entries for deleted notes
        ramCache.keys.retainAll(activeIds)

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        SearchExecutionResult(
            query = trimmed,
            matches = matches,
            totalOccurrences = totalOccurrences,
            skippedLockedBodies = skippedLocked,
            elapsedMs = elapsedMs,
            searchAllFolders = searchAllFolders,
            isSearching = false,
        )
    }

    suspend fun searchDecoyNotes(
        query: String,
        decoyNotes: List<DecryptedNote>,
        summariesById: Map<String, NoteSummary>,
        categoryNamesById: Map<String, String>,
        selectedCategoryId: String?,
        searchAllFolders: Boolean,
    ): SearchExecutionResult = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext SearchExecutionResult.EMPTY.copy(searchAllFolders = searchAllFolders)
        }

        val startNs = System.nanoTime()
        val parsed = parseQuery(trimmed)
        val matches = HashMap<String, SearchMatchInfo>()
        var totalOccurrences = 0

        for (note in decoyNotes) {
            coroutineContext.ensureActive()
            val summary = summariesById[note.id] ?: continue
            if (!matchesFolderScope(summary, selectedCategoryId, parsed, searchAllFolders)) {
                continue
            }
            val cleanedBody = normalizeForDisplay(note.body)
            val attNames = note.images.map { it.name }
            val match = evaluateCandidate(
                summary = summary,
                categoryNameLower = categoryNamesById[summary.categoryId].orEmpty().lowercase(),
                titleLower = note.title.lowercase(),
                bodyDisplay = cleanedBody,
                bodyLower = cleanedBody.lowercase(),
                attachmentNames = attNames,
                attachmentNamesLower = attNames.map { it.lowercase() },
                parsed = parsed,
            )
            if (match != null) {
                matches[note.id] = match
                totalOccurrences += match.matchCount
            }
        }

        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        SearchExecutionResult(
            query = trimmed,
            matches = matches,
            totalOccurrences = totalOccurrences,
            skippedLockedBodies = 0,
            elapsedMs = elapsedMs,
            searchAllFolders = searchAllFolders,
            isSearching = false,
        )
    }

    private fun getOrDecryptEntry(entity: EncryptedNoteEntity): CachedEntry {
        val existing = ramCache[entity.id]
        if (existing != null && existing.versionHash == entity.versionHash) {
            return existing
        }

        val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
        val title = runCatching {
            crypto.decryptWithMasterKey(entity.titleCiphertext, entity.titleIv)
        }.getOrDefault("")

        val isLocked = mode != NoteLockMode.NONE
        val unpacked = if (isLocked) {
            null
        } else {
            runCatching {
                val rawBody = crypto.decryptWithMasterKey(entity.bodyCiphertext, entity.bodyIv)
                NoteEnvelopeCodec.unpack(rawBody)
            }.getOrNull()
        }

        val bodyDisplay = unpacked?.textBody?.let(::normalizeForDisplay).orEmpty()
        val attachmentNames = unpacked?.images?.map { it.name }.orEmpty()

        val entry = CachedEntry(
            versionHash = entity.versionHash,
            lockMode = mode,
            titleLower = title.lowercase(),
            bodyDisplay = bodyDisplay,
            bodyLower = bodyDisplay.lowercase(),
            attachmentNames = attachmentNames,
            attachmentNamesLower = attachmentNames.map { it.lowercase() },
        )
        ramCache[entity.id] = entry
        return entry
    }

    private fun evaluateCandidate(
        summary: NoteSummary,
        categoryNameLower: String,
        titleLower: String,
        bodyDisplay: String,
        bodyLower: String,
        attachmentNames: List<String>,
        attachmentNamesLower: List<String>,
        parsed: ParsedQuery,
    ): SearchMatchInfo? {
        val isLocked = summary.lockMode != NoteLockMode.NONE

        // Evaluate structured operators first
        for (op in parsed.operators) {
            val ok = when (op) {
                "has:image", "has:images" -> summary.imageCount > 0 && !isLocked
                "has:reminder" -> summary.reminder != null && summary.reminder.enabled
                "is:locked" -> isLocked
                "is:checklist" -> summary.checklistTotal > 0 && !isLocked
                "is:starred" -> summary.isPinned
                "is:archived" -> summary.isArchived
                "is:trash" -> summary.trashedAt > 0L
                else -> true
            }
            if (!ok) return null
        }

        for (titleTerm in parsed.titleTerms) {
            if (!titleLower.contains(titleTerm)) return null
        }

        for (categoryTerm in parsed.categoryTerms) {
            if (!categoryNameLower.contains(categoryTerm)) return null
        }

        var score = 0
        var totalHits = 0
        var hitTitle = false
        var hitBody = false
        var hitAttachment = false
        var firstBodyIndex = -1
        var matchedAttachmentName: String? = null

        for (term in parsed.contentTerms) {
            val titleHits = countOccurrences(titleLower, term)
            val bodyHits = if (isLocked) 0 else countOccurrences(bodyLower, term)
            val attIdx = if (isLocked) -1 else attachmentNamesLower.indexOfFirst { it.contains(term) }
            val catHit = categoryNameLower.contains(term)

            if (titleHits == 0 && bodyHits == 0 && attIdx == -1 && !catHit) {
                return null
            }

            if (titleHits > 0) {
                hitTitle = true
                totalHits += titleHits
                score += titleHits * 40
                if (titleLower == term) score += 100
                else if (titleLower.startsWith(term)) score += 25
            }
            if (bodyHits > 0) {
                hitBody = true
                totalHits += bodyHits
                score += bodyHits.coerceAtMost(8) * 10
                if (firstBodyIndex == -1) {
                    firstBodyIndex = bodyLower.indexOf(term)
                }
            }
            if (attIdx != -1) {
                hitAttachment = true
                totalHits += 1
                score += 15
                if (matchedAttachmentName == null) {
                    matchedAttachmentName = attachmentNames.getOrNull(attIdx)
                }
            }
            if (catHit) {
                score += 8
            }
        }

        for (term in parsed.titleTerms) {
            val titleHits = countOccurrences(titleLower, term)
            hitTitle = true
            totalHits += titleHits
            score += titleHits * 40
        }

        val highlightTerms = (parsed.contentTerms + parsed.titleTerms).distinct()
        val snippet = when {
            !isLocked && hitBody && firstBodyIndex >= 0 -> {
                extractSnippet(bodyDisplay, firstBodyIndex, highlightTerms.firstOrNull { bodyLower.contains(it) }?.length ?: 0)
            }
            !isLocked && hitAttachment && !matchedAttachmentName.isNullOrBlank() -> {
                "Attachment: $matchedAttachmentName"
            }
            else -> null
        }

        return SearchMatchInfo(
            noteId = summary.id,
            score = score,
            matchCount = totalHits,
            matchedInTitle = hitTitle,
            matchedInBody = hitBody,
            matchedInAttachment = hitAttachment,
            snippet = snippet,
            terms = highlightTerms,
        )
    }

    private fun matchesFolderScope(
        note: NoteSummary,
        selectedCategoryId: String?,
        parsed: ParsedQuery,
        searchAllFolders: Boolean,
    ): Boolean {
        val hasExplicitArchive = parsed.operators.contains("is:archived")
        val hasExplicitTrash = parsed.operators.contains("is:trash")
        if (hasExplicitArchive || hasExplicitTrash || searchAllFolders) {
            return true
        }
        return when (selectedCategoryId) {
            null -> !note.isArchived && note.trashedAt == 0L
            com.example.data.model.FilterKeys.FAVORITES -> !note.isArchived && note.trashedAt == 0L && note.isPinned
            com.example.data.model.FilterKeys.REMINDERS -> note.trashedAt == 0L && note.reminder != null && note.reminder.enabled
            com.example.data.model.FilterKeys.ATTACHMENTS -> note.trashedAt == 0L && note.imageCount > 0
            com.example.data.model.FilterKeys.ARCHIVE -> note.trashedAt == 0L && note.isArchived
            com.example.data.model.FilterKeys.TRASH -> note.trashedAt > 0L
            else -> !note.isArchived && note.trashedAt == 0L && note.categoryId == selectedCategoryId
        }
    }

    internal data class ParsedQuery(
        val operators: Set<String>,
        val titleTerms: List<String>,
        val categoryTerms: List<String>,
        val contentTerms: List<String>,
    )

    companion object {
        private val KNOWN_OPERATORS = setOf(
            "has:image",
            "has:images",
            "has:reminder",
            "is:locked",
            "is:checklist",
            "is:starred",
            "is:archived",
            "is:trash",
        )
        private val TOKEN_REGEX = Regex("\"([^\"]+)\"|(\\S+)")
        private val MARKDOWN_CLEANUP = Regex("[#*`>]+")
        private val WHITESPACE_COLLAPSE = Regex("\\s+")
        private const val SNIPPET_BEFORE = 38
        private const val SNIPPET_AFTER = 86

        internal fun parseQuery(raw: String): ParsedQuery {
            val operators = mutableSetOf<String>()
            val titleTerms = mutableListOf<String>()
            val categoryTerms = mutableListOf<String>()
            val contentTerms = mutableListOf<String>()

            TOKEN_REGEX.findAll(raw).forEach { match ->
                val quoted = match.groupValues[1]
                val plain = match.groupValues[2]
                val token = (if (quoted.isNotEmpty()) quoted else plain).trim()
                if (token.isEmpty()) return@forEach
                val lower = token.lowercase()
                when {
                    quoted.isEmpty() && lower in KNOWN_OPERATORS -> operators += lower
                    quoted.isEmpty() && lower.startsWith("title:") -> {
                        val term = lower.removePrefix("title:").trim()
                        if (term.isNotEmpty()) titleTerms += term
                    }
                    quoted.isEmpty() && lower.startsWith("in:") -> {
                        val term = lower.removePrefix("in:").trim()
                        if (term.isNotEmpty()) categoryTerms += term
                    }
                    else -> contentTerms += lower
                }
            }
            return ParsedQuery(
                operators = operators,
                titleTerms = titleTerms,
                categoryTerms = categoryTerms,
                contentTerms = contentTerms,
            )
        }

        private fun normalizeForDisplay(rawBody: String): String {
            return rawBody
                .replace(Regex("-\\s*\\[(x|X| )\\]\\s*"), "• ")
                .replace(MARKDOWN_CLEANUP, " ")
                .replace(WHITESPACE_COLLAPSE, " ")
                .trim()
        }

        private fun countOccurrences(haystack: String, needle: String): Int {
            if (needle.isEmpty() || haystack.isEmpty()) return 0
            var count = 0
            var index = 0
            while (true) {
                val found = haystack.indexOf(needle, index)
                if (found == -1) break
                count++
                index = found + needle.length
            }
            return count
        }

        internal fun extractSnippet(bodyDisplay: String, matchIndex: Int, matchLen: Int): String {
            if (bodyDisplay.isEmpty()) return ""
            val safeStart = (matchIndex - SNIPPET_BEFORE).coerceAtLeast(0)
            val safeEnd = (matchIndex + matchLen + SNIPPET_AFTER).coerceAtMost(bodyDisplay.length)

            val wordStart = if (safeStart > 0) {
                bodyDisplay.indexOf(' ', safeStart).takeIf { it in safeStart until matchIndex }?.plus(1) ?: safeStart
            } else 0
            val wordEnd = if (safeEnd < bodyDisplay.length) {
                bodyDisplay.lastIndexOf(' ', safeEnd).takeIf { it > matchIndex + matchLen } ?: safeEnd
            } else bodyDisplay.length

            val prefix = if (wordStart > 0) "…" else ""
            val suffix = if (wordEnd < bodyDisplay.length) "…" else ""
            return prefix + bodyDisplay.substring(wordStart, wordEnd).trim() + suffix
        }
    }
}
