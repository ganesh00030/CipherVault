package com.example

import com.example.data.local.EncryptedNoteEntity
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteImageAttachment
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteSummary
import com.example.services.CryptoService
import com.example.services.VaultSearchEngine
import com.example.ui.components.buildHighlightedText
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultSearchEngineTest {

    private fun createUnlockedCrypto(): CryptoService {
        val crypto = CryptoService()
        val salt = crypto.generateSaltBase64()
        crypto.initializeSession("TestMasterPass#1", salt, 1000)
        return crypto
    }

    private fun buildEncryptedNote(
        crypto: CryptoService,
        id: String,
        title: String,
        body: String,
        categoryId: String = "cat_personal",
        isPinned: Boolean = false,
        lockMode: NoteLockMode = NoteLockMode.NONE,
        images: List<NoteImageAttachment> = emptyList(),
        isArchived: Boolean = false,
        trashedAt: Long = 0L,
        versionHash: String = "v1-$id",
    ): Pair<EncryptedNoteEntity, NoteSummary> {
        val titlePayload = crypto.encryptWithMasterKey(title)
        val packedBody = NoteEnvelopeCodec.pack(body, images, null)
        val bodyPayload = if (lockMode == NoteLockMode.CUSTOM_PIN) {
            crypto.encryptWithCustomPin(packedBody, "1234", crypto.generateSaltBase64())
        } else {
            crypto.encryptWithMasterKey(packedBody)
        }
        val entity = EncryptedNoteEntity(
            id = id,
            categoryId = categoryId,
            isPinned = isPinned,
            lockMode = lockMode.name,
            titleCiphertext = titlePayload.ciphertextBase64,
            titleIv = titlePayload.ivBase64,
            bodyCiphertext = bodyPayload.ciphertextBase64,
            bodyIv = bodyPayload.ivBase64,
            noteSalt = crypto.generateSaltBase64(),
            wordCount = body.split(Regex("\\s+")).count { it.isNotBlank() },
            charCount = body.length,
            checklistTotal = 0,
            checklistDone = 0,
            createdAt = 1000L,
            updatedAt = 2000L,
            versionHash = versionHash,
            isArchived = isArchived,
            trashedAt = trashedAt,
        )
        val summary = NoteSummary(
            id = id,
            title = if (lockMode == NoteLockMode.NONE) title else "Locked Note",
            preview = if (lockMode == NoteLockMode.NONE) body.take(180) else "",
            categoryId = categoryId,
            isPinned = isPinned,
            lockMode = lockMode,
            updatedAt = 2000L,
            createdAt = 1000L,
            ivPreview = bodyPayload.ivBase64,
            versionHash = versionHash,
            wordCount = entity.wordCount,
            charCount = entity.charCount,
            checklistTotal = 0,
            checklistDone = 0,
            isTitleMasked = lockMode != NoteLockMode.NONE,
            imageCount = images.size,
            isArchived = isArchived,
            trashedAt = trashedAt,
        )
        return entity to summary
    }

    @Test
    fun `finds encrypted body match beyond 180 chars and extracts snippet`() = runBlocking {
        val crypto = createUnlockedCrypto()
        val engine = VaultSearchEngine(crypto)
        val padding = "alpha beta gamma delta ".repeat(14)
        val (entity, summary) = buildEncryptedNote(
            crypto = crypto,
            id = "n1",
            title = "Travel Log",
            body = "$padding hidden_boarding_code_7492 end of note.",
        )

        val result = engine.searchEncryptedNotes(
            query = "hidden_boarding_code_7492",
            entities = listOf(entity),
            summariesById = mapOf(summary.id to summary),
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )

        assertEquals(1, result.matches.size)
        val match = result.matches["n1"]
        assertNotNull(match)
        assertTrue(match!!.matchedInBody)
        assertFalse(match.matchedInTitle)
        assertTrue(match.snippet?.contains("hidden_boarding_code_7492") == true)
    }

    @Test
    fun `supports quoted phrases and structured operators`() = runBlocking {
        val crypto = createUnlockedCrypto()
        val engine = VaultSearchEngine(crypto)
        val image = NoteImageAttachment(
            id = "img1",
            name = "passport_scan.jpg",
            mimeType = "image/jpeg",
            base64Data = "AAAA",
            sizeBytes = 100,
            addedAt = 1000L,
        )
        val n1 = buildEncryptedNote(
            crypto = crypto,
            id = "n1",
            title = "Passport Docs",
            body = "Bring the \"final flight ticket\" early morning",
            categoryId = "cat_travel",
            isPinned = true,
            images = listOf(image),
        )
        val n2 = buildEncryptedNote(
            crypto = crypto,
            id = "n2",
            title = "Groceries",
            body = "final then flight then ticket separately",
            categoryId = "cat_personal",
        )
        val entities = listOf(n1.first, n2.first)
        val summaries = mapOf(n1.second.id to n1.second, n2.second.id to n2.second)
        val cats = mapOf("cat_travel" to "Travel", "cat_personal" to "Personal")

        val phraseResult = engine.searchEncryptedNotes(
            query = "\"final flight ticket\" in:travel has:image is:starred title:passport",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = cats,
            selectedCategoryId = null,
            searchAllFolders = false,
        )

        assertEquals(setOf("n1"), phraseResult.matches.keys)

        val attachmentResult = engine.searchEncryptedNotes(
            query = "passport_scan.jpg",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = cats,
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertEquals(setOf("n1"), attachmentResult.matches.keys)
        assertTrue(attachmentResult.matches["n1"]!!.matchedInAttachment)
        assertEquals("Attachment: passport_scan.jpg", attachmentResult.matches["n1"]!!.snippet)
    }

    @Test
    fun `never decrypts or matches bodies of locked notes`() = runBlocking {
        val crypto = createUnlockedCrypto()
        val engine = VaultSearchEngine(crypto)
        val masterLocked = buildEncryptedNote(
            crypto = crypto,
            id = "locked_master",
            title = "Safe Title",
            body = "topsecret_master_token",
            lockMode = NoteLockMode.MASTER_KEY,
        )
        val pinLocked = buildEncryptedNote(
            crypto = crypto,
            id = "locked_pin",
            title = "PIN Title",
            body = "topsecret_pin_token",
            lockMode = NoteLockMode.CUSTOM_PIN,
        )
        val entities = listOf(masterLocked.first, pinLocked.first)
        val summaries = mapOf(
            masterLocked.second.id to masterLocked.second,
            pinLocked.second.id to pinLocked.second,
        )

        val result = engine.searchEncryptedNotes(
            query = "topsecret_master_token",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )

        assertTrue(result.matches.isEmpty())
        assertEquals(2, result.skippedLockedBodies)

        val pinResult = engine.searchEncryptedNotes(
            query = "topsecret_pin_token",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertTrue(pinResult.matches.isEmpty())
        assertEquals(2, pinResult.skippedLockedBodies)

        val titleOnlyMatch = engine.searchEncryptedNotes(
            query = "title:safe",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertEquals(setOf("locked_master"), titleOnlyMatch.matches.keys)
        assertNull(titleOnlyMatch.matches["locked_master"]!!.snippet)
    }

    @Test
    fun `respects folder scope unless searchAllFolders is enabled`() = runBlocking {
        val crypto = createUnlockedCrypto()
        val engine = VaultSearchEngine(crypto)
        val active = buildEncryptedNote(crypto, "active", "Active Plan", "cobalt_signal")
        val archived = buildEncryptedNote(crypto, "archived", "Archived Plan", "cobalt_signal", isArchived = true)
        val trashed = buildEncryptedNote(crypto, "trashed", "Trashed Plan", "cobalt_signal", trashedAt = 9999L)
        val entities = listOf(active.first, archived.first, trashed.first)
        val summaries = mapOf(
            active.second.id to active.second,
            archived.second.id to archived.second,
            trashed.second.id to trashed.second,
        )
        val cats = mapOf("cat_personal" to "Personal")

        val scoped = engine.searchEncryptedNotes(
            query = "cobalt_signal",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = cats,
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertEquals(setOf("active"), scoped.matches.keys)

        val allFolders = engine.searchEncryptedNotes(
            query = "cobalt_signal",
            entities = entities,
            summariesById = summaries,
            categoryNamesById = cats,
            selectedCategoryId = null,
            searchAllFolders = true,
        )
        assertEquals(setOf("active", "archived", "trashed"), allFolders.matches.keys)
    }

    @Test
    fun `purge clears ram cache and search stops returning matches after lock`() = runBlocking {
        val crypto = createUnlockedCrypto()
        val engine = VaultSearchEngine(crypto)
        val note = buildEncryptedNote(crypto, "n1", "Keys", "obsidian_phrase")

        val beforeLock = engine.searchEncryptedNotes(
            query = "obsidian_phrase",
            entities = listOf(note.first),
            summariesById = mapOf(note.second.id to note.second),
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertEquals(1, beforeLock.matches.size)

        engine.purge()
        crypto.lockAndPurge()

        val afterLock = engine.searchEncryptedNotes(
            query = "obsidian_phrase",
            entities = listOf(note.first),
            summariesById = mapOf(note.second.id to note.second),
            categoryNamesById = mapOf("cat_personal" to "Personal"),
            selectedCategoryId = null,
            searchAllFolders = false,
        )
        assertTrue(afterLock.matches.isEmpty())
    }

    @Test
    fun `buildHighlightedText merges overlapping match spans cleanly`() {
        val highlighted = buildHighlightedText(
            text = "CipherVault VaultSearch",
            terms = listOf("cipher", "vault", "vaultsearch"),
        )
        assertEquals("CipherVault VaultSearch", highlighted.text)
        assertEquals(2, highlighted.spanStyles.size)
        assertEquals(0, highlighted.spanStyles[0].start)
        assertEquals(11, highlighted.spanStyles[0].end)
        assertEquals(12, highlighted.spanStyles[1].start)
        assertEquals("CipherVault VaultSearch".length, highlighted.spanStyles[1].end)
    }
}
