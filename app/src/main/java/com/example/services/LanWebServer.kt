package com.example.services

import android.content.Context
import com.example.data.model.NoteEnvelopeCodec
import com.example.data.model.NoteImageAttachment
import com.example.data.model.NoteLockMode
import com.example.data.model.NoteReminderConfig
import com.example.data.model.ReminderRecurrence
import android.util.Base64
import java.util.UUID
import com.example.ui.components.formatReminderBadge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class LanClientSession(
    val id: String,
    val clientIp: String,
    val deviceLabel: String,
    val createdAt: Long,
    val lastSeenAt: Long,
    val expiresAt: Long,
)

data class PendingLanLogin(
    val requestId: String,
    val clientIp: String,
    val deviceLabel: String,
    val requestedAt: Long,
    val status: String = "PENDING", // PENDING, APPROVED, DENIED
    val issuedToken: String? = null,
)

data class LanServerState(
    val isRunning: Boolean = false,
    val url: String = "",
    val localIp: String = "",
    val port: Int = 8473,
    val pairingPin: String = "",
    val connectedCount: Int = 0,
    val activeSessions: List<LanClientSession> = emptyList(),
    val pendingLogins: List<PendingLanLogin> = emptyList(),
    val autoLogoutDays: Int = 7,
    val errorMessage: String? = null,
)

/**
 * Embedded local-Wi-Fi-only HTTP server allowing PC / WebView access strictly from
 * devices on the same private LAN subnet.
 *
 * Security & session controls:
 * - Only runs while the user's vault is unlocked & explicitly enabled.
 * - Verifies client IP is loopback or same private IPv4 /24 subnet (rejects others with 403).
 * - Requires a fresh 6-digit pairing PIN PLUS explicit Approve/Deny on the Android phone.
 * - Supports per-device remote logout and "Logout All PCs" directly from Android.
 * - Automatically expires any PC session left unopened/inactive for 7 days.
 */
class LanWebServer(
    private val context: Context,
    private val storage: StorageService,
    private val crypto: CryptoService,
    private val scope: CoroutineScope,
    private val onNoteMutated: (noteId: String?) -> Unit,
) {
    companion object {
        const val SESSION_TTL_DAYS = 7
        const val SESSION_TTL_MS = SESSION_TTL_DAYS * 24L * 60L * 60L * 1000L
        private const val PENDING_TTL_MS = 90_000L
        private const val PREFS_NAME = "ciphervault_lan_sessions"
        private const val KEY_ENABLED = "lan_enabled"
        private const val KEY_PIN = "lan_pairing_pin"
        private const val KEY_SESSIONS = "lan_sessions_json"
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()
    private val sessionsByToken = ConcurrentHashMap<String, LanClientSession>()
    private val pendingById = ConcurrentHashMap<String, PendingLanLogin>()
    private var failedPinAttempts = 0

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var activeLocalIp: String? = null
    private var activePairingPin: String = ""

    private val _state = MutableStateFlow(LanServerState())
    val state: StateFlow<LanServerState> = _state.asStateFlow()

    init {
        loadPersistedState()
    }

    fun autoResumeIfEnabled() {
        if (prefs.getBoolean(KEY_ENABLED, false) && crypto.isUnlocked()) {
            start(preserveExistingSessions = true)
        }
    }

    fun start(preserveExistingSessions: Boolean = false): Result<LanServerState> {
        if (!crypto.isUnlocked()) {
            return Result.failure(IllegalStateException("Unlock your vault before enabling PC access"))
        }
        if (serverSocket != null && serverSocket?.isClosed == false) {
            purgeExpiredAndPublish()
            return Result.success(_state.value)
        }
        return runCatching {
            val ip = detectLocalWifiIp()
                ?: error("Connect to a Wi-Fi or local hotspot network to enable PC access")
            val socket = try {
                ServerSocket(8473, 16)
            } catch (_: Exception) {
                ServerSocket(0, 16)
            }
            val port = socket.localPort
            if (!preserveExistingSessions) {
                loadPersistedState()
            }
            val pin = activePairingPin.takeIf { it.length == 6 && preserveExistingSessions }
                ?: generatePairingPin()
            failedPinAttempts = 0
            pendingById.clear()
            activeLocalIp = ip
            activePairingPin = pin
            serverSocket = socket
            prefs.edit().putBoolean(KEY_ENABLED, true).apply()
            savePersistedSessions()

            val now = System.currentTimeMillis()
            sessionsByToken.entries.removeIf { (_, s) -> now - s.lastSeenAt >= SESSION_TTL_MS }
            val activeList = sessionsByToken.values.sortedByDescending { it.lastSeenAt }

            val url = "http://$ip:$port"
            val newState = LanServerState(
                isRunning = true,
                url = url,
                localIp = ip,
                port = port,
                pairingPin = pin,
                connectedCount = activeList.size,
                activeSessions = activeList,
                pendingLogins = emptyList(),
                autoLogoutDays = SESSION_TTL_DAYS,
                errorMessage = null,
            )
            _state.value = newState

            acceptJob = scope.launch(Dispatchers.IO) {
                while (!socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    launch(Dispatchers.IO) {
                        client.use { handleClient(it) }
                    }
                }
            }
            newState
        }.onFailure { err ->
            _state.value = _state.value.copy(
                isRunning = false,
                errorMessage = err.message ?: "Unable to start local server",
            )
        }
    }

    /**
     * Pauses the listening socket while the phone vault is locked or process exits,
     * preserving approved PC sessions (still bound by the 7-day inactivity timeout)
     * so reopening & unlocking Android resumes them seamlessly without re-pairing.
     */
    fun pauseForLock() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        pendingById.clear()
        savePersistedSessions()
        _state.value = _state.value.copy(
            isRunning = false,
            pendingLogins = emptyList(),
        )
    }

    /**
     * Explicitly stops PC Web Access and clears all paired sessions & PIN.
     */
    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        sessionsByToken.clear()
        pendingById.clear()
        activeLocalIp = null
        activePairingPin = ""
        failedPinAttempts = 0
        prefs.edit().clear().apply()
        _state.value = LanServerState()
    }

    fun approveLogin(requestId: String) {
        val pending = pendingById[requestId] ?: return
        if (pending.status != "PENDING") return
        val now = System.currentTimeMillis()
        val token = generateRandomHex(24)
        val sessionId = generateRandomHex(6)
        val session = LanClientSession(
            id = sessionId,
            clientIp = pending.clientIp,
            deviceLabel = pending.deviceLabel,
            createdAt = now,
            lastSeenAt = now,
            expiresAt = now + SESSION_TTL_MS,
        )
        sessionsByToken[token] = session
        pendingById[requestId] = pending.copy(status = "APPROVED", issuedToken = token)
        savePersistedSessions()
        purgeExpiredAndPublish()
    }

    fun denyLogin(requestId: String) {
        val pending = pendingById[requestId] ?: return
        pendingById[requestId] = pending.copy(status = "DENIED", issuedToken = null)
        purgeExpiredAndPublish()
    }

    fun revokeSession(sessionId: String) {
        val key = sessionsByToken.entries.firstOrNull { it.value.id == sessionId }?.key ?: return
        sessionsByToken.remove(key)
        savePersistedSessions()
        purgeExpiredAndPublish()
    }

    fun revokeAllSessions() {
        sessionsByToken.clear()
        pendingById.clear()
        savePersistedSessions()
        purgeExpiredAndPublish()
    }

    fun rotatePairingPin() {
        if (!_state.value.isRunning) return
        activePairingPin = generatePairingPin()
        failedPinAttempts = 0
        savePersistedSessions()
        purgeExpiredAndPublish()
    }

    fun purgeExpiredAndPublish() {
        val now = System.currentTimeMillis()
        val removed = sessionsByToken.entries.removeIf { (_, session) ->
            now - session.lastSeenAt >= SESSION_TTL_MS
        }
        if (removed) {
            savePersistedSessions()
        }
        pendingById.entries.removeIf { (_, pending) ->
            pending.status == "PENDING" && now - pending.requestedAt >= PENDING_TTL_MS
        }
        val activeList = sessionsByToken.values.sortedByDescending { it.lastSeenAt }
        val pendingList = pendingById.values
            .filter { it.status == "PENDING" }
            .sortedByDescending { it.requestedAt }
        _state.value = _state.value.copy(
            pairingPin = activePairingPin,
            connectedCount = activeList.size,
            activeSessions = activeList,
            pendingLogins = pendingList,
        )
    }

    private fun loadPersistedState() {
        activePairingPin = prefs.getString(KEY_PIN, "").orEmpty()
        val raw = prefs.getString(KEY_SESSIONS, null).orEmpty()
        if (raw.isBlank()) return
        val now = System.currentTimeMillis()
        runCatching {
            val arr = JSONArray(raw)
            sessionsByToken.clear()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val token = obj.optString("token")
                val lastSeen = obj.optLong("lastSeenAt", 0L)
                if (token.isBlank() || now - lastSeen >= SESSION_TTL_MS) continue
                sessionsByToken[token] = LanClientSession(
                    id = obj.optString("id"),
                    clientIp = obj.optString("clientIp"),
                    deviceLabel = obj.optString("deviceLabel", "PC Browser"),
                    createdAt = obj.optLong("createdAt", lastSeen),
                    lastSeenAt = lastSeen,
                    expiresAt = lastSeen + SESSION_TTL_MS,
                )
            }
        }
    }

    private fun savePersistedSessions() {
        val arr = JSONArray()
        sessionsByToken.forEach { (token, session) ->
            arr.put(
                JSONObject()
                    .put("token", token)
                    .put("id", session.id)
                    .put("clientIp", session.clientIp)
                    .put("deviceLabel", session.deviceLabel)
                    .put("createdAt", session.createdAt)
                    .put("lastSeenAt", session.lastSeenAt)
                    .put("expiresAt", session.expiresAt),
            )
        }
        prefs.edit()
            .putString(KEY_PIN, activePairingPin)
            .putString(KEY_SESSIONS, arr.toString())
            .apply()
    }

    private suspend fun handleClient(socket: Socket) {
        socket.soTimeout = 10_000
        val out = socket.getOutputStream()
        val remoteIp = socket.inetAddress?.hostAddress.orEmpty()
        val localIp = activeLocalIp.orEmpty()

        // Strictly enforce same local private network
        if (!isSameLocalSubnet(socket.inetAddress, localIp)) {
            writeJson(out, 403, "Forbidden", JSONObject().put("error", "Access restricted to same local Wi-Fi network"))
            return
        }

        if (!crypto.isUnlocked()) {
            writeJson(out, 423, "Locked", JSONObject().put("error", "Phone vault is locked"))
            return
        }

        purgeExpiredAndPublish()

        val input = BufferedInputStream(socket.getInputStream())
        val request = readHttpRequest(input) ?: return
        val path = request.path.substringBefore('?')
        val query = parseQuery(request.path.substringAfter('?', ""))
        val userAgent = request.headers["user-agent"].orEmpty()

        when {
            request.method == "GET" && (path == "/" || path == "/index.html") -> {
                writeHtml(out, LanWebHtml.PAGE_HTML)
            }

            request.method == "POST" && path == "/api/pair" -> {
                if (failedPinAttempts >= 8) {
                    writeJson(out, 429, "Too Many Requests", JSONObject().put("error", "Too many failed attempts. Rotate PIN on phone."))
                    return
                }
                val body = runCatching { JSONObject(request.body) }.getOrNull()
                val submitted = body?.optString("pin").orEmpty().trim()
                if (crypto.constantTimeEquals(submitted, activePairingPin) && activePairingPin.length == 6) {
                    failedPinAttempts = 0
                    val requestId = generateRandomHex(10)
                    val deviceLabel = parseDeviceLabel(userAgent)
                    val pending = PendingLanLogin(
                        requestId = requestId,
                        clientIp = remoteIp,
                        deviceLabel = deviceLabel,
                        requestedAt = System.currentTimeMillis(),
                        status = "PENDING",
                    )
                    pendingById[requestId] = pending
                    purgeExpiredAndPublish()
                    writeJson(
                        out = out,
                        status = 202,
                        reason = "Accepted",
                        json = JSONObject()
                            .put("status", "PENDING")
                            .put("requestId", requestId)
                            .put("deviceLabel", deviceLabel),
                    )
                } else {
                    failedPinAttempts++
                    writeJson(out, 401, "Unauthorized", JSONObject().put("error", "Incorrect pairing PIN"))
                }
            }

            request.method == "GET" && path == "/api/pair/status" -> {
                val requestId = query["id"].orEmpty()
                val pending = pendingById[requestId]
                if (pending == null) {
                    writeJson(out, 404, "Not Found", JSONObject().put("status", "EXPIRED").put("error", "Login request expired"))
                    return
                }
                when (pending.status) {
                    "PENDING" -> {
                        writeJson(out, 200, "OK", JSONObject().put("status", "PENDING"))
                    }
                    "APPROVED" -> {
                        val token = pending.issuedToken
                        pendingById.remove(requestId)
                        if (token != null && sessionsByToken.containsKey(token)) {
                            writeJson(
                                out = out,
                                status = 200,
                                reason = "OK",
                                json = JSONObject()
                                    .put("status", "APPROVED")
                                    .put("token", token)
                                    .put("autoLogoutDays", SESSION_TTL_DAYS),
                                extraHeaders = listOf("Set-Cookie: cv_session=$token; HttpOnly; SameSite=Strict; Path=/; Max-Age=${SESSION_TTL_DAYS * 86400}"),
                            )
                        } else {
                            writeJson(out, 401, "Unauthorized", JSONObject().put("status", "DENIED").put("error", "Session revoked"))
                        }
                    }
                    else -> {
                        pendingById.remove(requestId)
                        writeJson(out, 403, "Forbidden", JSONObject().put("status", "DENIED").put("error", "Login denied on phone"))
                    }
                }
            }

            request.method == "POST" && path == "/api/logout" -> {
                extractToken(request.headers)?.let { sessionsByToken.remove(it) }
                purgeExpiredAndPublish()
                writeJson(
                    out = out,
                    status = 200,
                    reason = "OK",
                    json = JSONObject().put("ok", true),
                    extraHeaders = listOf("Set-Cookie: cv_session=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0"),
                )
            }

            else -> {
                val isSilentCheck = request.method == "GET" && path == "/api/status" && query["touch"] != "1"
                val session = resolveValidSession(request.headers, touchActivity = !isSilentCheck)
                if (session == null) {
                    writeJson(out, 401, "Unauthorized", JSONObject().put("error", "Session expired or logged out from phone"))
                    return
                }
                handleAuthorizedRoute(request.method, path, query, request.body, session, out)
            }
        }
    }

    private suspend fun handleAuthorizedRoute(
        method: String,
        path: String,
        query: Map<String, String>,
        rawBody: String,
        session: LanClientSession,
        out: OutputStream,
    ) {
        when {
            method == "GET" && path == "/api/status" -> {
                writeJson(
                    out,
                    200,
                    "OK",
                    JSONObject()
                        .put("ok", true)
                        .put("localIp", activeLocalIp.orEmpty())
                        .put("deviceLabel", session.deviceLabel)
                        .put("expiresAt", session.expiresAt)
                        .put("autoLogoutDays", SESSION_TTL_DAYS),
                )
            }

            method == "GET" && path == "/api/notes" -> {
                storage.purgeExpiredTrash()
                val cats = storage.getAllCategoriesSnapshot()
                val notes = storage.getAllNotesSnapshot().map { storage.buildSummary(it) }
                val catArr = JSONArray()
                cats.forEach { c ->
                    catArr.put(
                        JSONObject()
                            .put("id", c.id)
                            .put("name", c.name)
                            .put("colorHex", "#%06X".format(c.colorHex and 0xFFFFFFL)),
                    )
                }
                val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                val noteArr = JSONArray()
                notes.forEach { n ->
                    noteArr.put(
                        JSONObject()
                            .put("id", n.id)
                            .put("title", n.title)
                            .put("preview", n.preview)
                            .put("categoryId", n.categoryId)
                            .put("pinned", n.isPinned)
                            .put("locked", n.lockMode != NoteLockMode.NONE)
                            .put("lockMode", n.lockMode.name)
                            .put("isArchived", n.isArchived)
                            .put("trashedAt", n.trashedAt)
                            .put("checklistTotal", n.checklistTotal)
                            .put("checklistDone", n.checklistDone)
                            .put("imageCount", n.imageCount)
                            .put("hasReminder", n.reminder != null && n.reminder.enabled)
                            .put("reminderLabel", n.reminder?.takeIf { it.enabled }?.let { formatReminderBadge(it) } ?: "")
                            .put("updatedLabel", fmt.format(Date(n.updatedAt))),
                    )
                }
                writeJson(out, 200, "OK", JSONObject().put("categories", catArr).put("notes", noteArr))
            }

            method == "GET" && path == "/api/note" -> {
                val id = query["id"].orEmpty()
                val entity = storage.getAllNotesSnapshot().firstOrNull { it.id == id }
                if (entity == null) {
                    writeJson(out, 404, "Not Found", JSONObject().put("error", "Note not found"))
                    return
                }
                if (entity.lockMode != NoteLockMode.NONE.name) {
                    writeJson(
                        out,
                        403,
                        "Forbidden",
                        JSONObject()
                            .put("error", "Locked note requires unlock")
                            .put("locked", true)
                            .put("lockMode", entity.lockMode),
                    )
                    return
                }
                val note = storage.decryptNote(id, null).getOrNull()
                if (note == null) {
                    writeJson(out, 404, "Not Found", JSONObject().put("error", "Note unavailable"))
                    return
                }
                writeJson(out, 200, "OK", serializeDecryptedNoteJson(note))
            }

            method == "POST" && path == "/api/note/unlock" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                val secret = body?.optString("secret").orEmpty()
                val entity = storage.getAllNotesSnapshot().firstOrNull { it.id == id }
                if (entity == null) {
                    writeJson(out, 404, "Not Found", JSONObject().put("error", "Note not found"))
                    return
                }
                val mode = NoteLockMode.entries.firstOrNull { it.name == entity.lockMode } ?: NoteLockMode.NONE
                val decrypted = when (mode) {
                    NoteLockMode.MASTER_KEY -> {
                        if (!storage.verifyMasterPassword(secret)) {
                            writeJson(out, 401, "Unauthorized", JSONObject().put("error", "Incorrect Master Password"))
                            return
                        }
                        storage.decryptNote(id, null).getOrNull()
                    }
                    NoteLockMode.CUSTOM_PIN -> {
                        storage.decryptNote(id, secret).getOrElse {
                            writeJson(out, 401, "Unauthorized", JSONObject().put("error", "Incorrect Note PIN"))
                            return
                        }
                    }
                    NoteLockMode.NONE -> storage.decryptNote(id, null).getOrNull()
                }
                if (decrypted == null) {
                    writeJson(out, 500, "Error", JSONObject().put("error", "Unable to decrypt note"))
                    return
                }
                writeJson(out, 200, "OK", serializeDecryptedNoteJson(decrypted))
            }

            method == "POST" && path == "/api/note/star" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                val updated = storage.toggleNoteFavorite(id)
                if (updated != null) {
                    onNoteMutated(updated.id)
                    writeJson(out, 200, "OK", JSONObject().put("ok", true))
                } else {
                    writeJson(out, 404, "Not Found", JSONObject().put("error", "Note not found"))
                }
            }

            method == "POST" && path == "/api/note/archive" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                val archived = body?.optBoolean("archived", true) ?: true
                if (id.isBlank()) {
                    writeJson(out, 400, "Bad Request", JSONObject().put("error", "Missing note id"))
                    return
                }
                storage.setNotesArchived(listOf(id), archived)
                onNoteMutated(id)
                writeJson(out, 200, "OK", JSONObject().put("ok", true))
            }

            method == "POST" && path == "/api/note/trash" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                if (id.isBlank()) {
                    writeJson(out, 400, "Bad Request", JSONObject().put("error", "Missing note id"))
                    return
                }
                ReminderScheduler.cancelForNote(context, id)
                storage.trashNotes(listOf(id))
                onNoteMutated(id)
                writeJson(out, 200, "OK", JSONObject().put("ok", true))
            }

            method == "POST" && path == "/api/note/restore" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                if (id.isBlank()) {
                    writeJson(out, 400, "Bad Request", JSONObject().put("error", "Missing note id"))
                    return
                }
                storage.restoreNotes(listOf(id))
                onNoteMutated(id)
                writeJson(out, 200, "OK", JSONObject().put("ok", true))
            }

            method == "POST" && path == "/api/note/purge" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                val id = body?.optString("id").orEmpty()
                if (id.isBlank()) {
                    writeJson(out, 400, "Bad Request", JSONObject().put("error", "Missing note id"))
                    return
                }
                ReminderScheduler.cancelForNote(context, id)
                storage.permanentlyDeleteNotes(listOf(id))
                onNoteMutated(id)
                writeJson(out, 200, "OK", JSONObject().put("ok", true))
            }

            method == "POST" && path == "/api/trash/empty" -> {
                val ids = storage.emptyTrash()
                ids.forEach { ReminderScheduler.cancelForNote(context, it) }
                onNoteMutated(null)
                writeJson(out, 200, "OK", JSONObject().put("ok", true).put("count", ids.size))
            }

            method == "POST" && path == "/api/note" -> {
                val body = runCatching { JSONObject(rawBody) }.getOrNull()
                if (body == null) {
                    writeJson(out, 400, "Bad Request", JSONObject().put("error", "Invalid JSON"))
                    return
                }
                val noteId = body.optString("id").takeIf { it.isNotBlank() && it != "null" }
                val title = body.optString("title")
                val textBody = body.optString("body")
                val categoryId = body.optString("categoryId").ifBlank { "cat_personal" }
                val pinned = body.optBoolean("pinned", false)
                val secret = body.optString("secret")
                val recName = body.optString("reminderRecurrence", ReminderRecurrence.NONE.name)
                val rec = ReminderRecurrence.entries.firstOrNull { it.name == recName } ?: ReminderRecurrence.NONE

                val existingEntity = noteId?.let { id -> storage.getAllNotesSnapshot().firstOrNull { it.id == id } }
                if (noteId != null && existingEntity == null) {
                    writeJson(out, 404, "Not Found", JSONObject().put("error", "Note not found"))
                    return
                }
                val existingMode = existingEntity?.let { e ->
                    NoteLockMode.entries.firstOrNull { it.name == e.lockMode } ?: NoteLockMode.NONE
                } ?: NoteLockMode.NONE

                val existingDecrypted = if (existingEntity != null) {
                    when (existingMode) {
                        NoteLockMode.MASTER_KEY -> {
                            if (!storage.verifyMasterPassword(secret)) {
                                writeJson(out, 403, "Forbidden", JSONObject().put("error", "Verify Master Password to save locked note"))
                                return
                            }
                            storage.decryptNote(existingEntity.id, null).getOrNull()
                        }
                        NoteLockMode.CUSTOM_PIN -> {
                            storage.decryptNote(existingEntity.id, secret).getOrElse {
                                writeJson(out, 403, "Forbidden", JSONObject().put("error", "Verify Note PIN to save locked note"))
                                return
                            }
                        }
                        NoteLockMode.NONE -> storage.decryptNote(existingEntity.id, null).getOrNull()
                    }
                } else {
                    null
                }

                val targetModeName = body.optString("lockMode", existingMode.name)
                val targetLockMode = NoteLockMode.entries.firstOrNull { it.name == targetModeName } ?: existingMode
                val targetCustomPin = if (targetLockMode == NoteLockMode.CUSTOM_PIN) {
                    body.optString("customPin").takeIf { it.length >= 4 }
                        ?: secret.takeIf { it.length >= 4 }
                        ?: run {
                            writeJson(out, 400, "Bad Request", JSONObject().put("error", "Dedicated PIN must be at least 4 characters"))
                            return
                        }
                } else {
                    null
                }

                val reminderAt = body.optLong("reminderAt", 0L)
                val reminder = when {
                    rec == ReminderRecurrence.NONE && reminderAt <= 0L -> null
                    reminderAt > 0L -> NoteReminderConfig(reminderAt, rec, enabled = true)
                    else -> NoteReminderConfig(System.currentTimeMillis() + 3_600_000L, rec, enabled = true)
                }
                val imagesToSave = if (body.has("images")) {
                    val arr = body.optJSONArray("images")
                    val parsed = mutableListOf<NoteImageAttachment>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            if (parsed.size >= NoteEnvelopeCodec.MAX_ATTACHMENTS_PER_NOTE) break
                            val obj = arr.optJSONObject(i) ?: continue
                            val mime = obj.optString("mimeType").trim().lowercase()
                            val b64 = obj.optString("base64Data").trim()
                            if (!mime.startsWith("image/") || b64.isBlank()) continue
                            val decodedSize = runCatching { Base64.decode(b64, Base64.NO_WRAP).size }.getOrNull() ?: continue
                            if (decodedSize <= 0 || decodedSize > 260_000) continue
                            parsed += NoteImageAttachment(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                name = obj.optString("name", "Image").take(60),
                                mimeType = mime,
                                base64Data = b64,
                                sizeBytes = decodedSize,
                                addedAt = System.currentTimeMillis(),
                            )
                        }
                    }
                    parsed
                } else {
                    existingDecrypted?.images.orEmpty()
                }
                val saved = storage.saveNote(
                    id = noteId,
                    title = title,
                    body = textBody,
                    categoryId = categoryId,
                    isPinned = pinned,
                    lockMode = targetLockMode,
                    customPin = targetCustomPin,
                    existingCreatedAt = existingDecrypted?.createdAt,
                    images = imagesToSave,
                    reminder = reminder,
                )
                val reminderLabel = if (targetLockMode == NoteLockMode.NONE) {
                    title.ifBlank { "Untitled Note" }
                } else {
                    "Protected note"
                }
                ReminderScheduler.scheduleForNote(context, saved.id, reminderLabel, reminder)
                onNoteMutated(saved.id)
                writeJson(out, 200, "OK", JSONObject().put("ok", true).put("id", saved.id))
            }

            else -> {
                writeJson(out, 404, "Not Found", JSONObject().put("error", "Endpoint not found"))
            }
        }
    }

    private fun serializeDecryptedNoteJson(note: com.example.data.model.DecryptedNote): JSONObject {
        val imgArr = JSONArray()
        note.images.forEach { img ->
            imgArr.put(
                JSONObject()
                    .put("id", img.id)
                    .put("name", img.name)
                    .put("mimeType", img.mimeType)
                    .put("base64Data", img.base64Data),
            )
        }
        return JSONObject()
            .put("id", note.id)
            .put("title", note.title)
            .put("body", note.body)
            .put("categoryId", note.categoryId)
            .put("pinned", note.isPinned)
            .put("lockMode", note.lockMode.name)
            .put("isArchived", note.isArchived)
            .put("trashedAt", note.trashedAt)
            .put("images", imgArr)
            .put("reminderRecurrence", note.reminder?.recurrence?.name ?: ReminderRecurrence.NONE.name)
            .put("reminderAt", note.reminder?.triggerAtMillis ?: 0L)
    }

    private fun resolveValidSession(headers: Map<String, String>, touchActivity: Boolean): LanClientSession? {
        val tok = extractToken(headers) ?: return null
        val session = sessionsByToken[tok] ?: return null
        val now = System.currentTimeMillis()
        if (now - session.lastSeenAt >= SESSION_TTL_MS) {
            sessionsByToken.remove(tok)
            purgeExpiredAndPublish()
            return null
        }
        return if (touchActivity) {
            val refreshed = session.copy(
                lastSeenAt = now,
                expiresAt = now + SESSION_TTL_MS,
            )
            sessionsByToken[tok] = refreshed
            savePersistedSessions()
            purgeExpiredAndPublish()
            refreshed
        } else {
            session
        }
    }

    private fun extractToken(headers: Map<String, String>): String? {
        headers["x-cv-token"]?.takeIf { it.isNotBlank() }?.let { return it }
        val cookieHeader = headers["cookie"] ?: return null
        return cookieHeader.split(';')
            .map { it.trim() }
            .firstOrNull { it.startsWith("cv_session=") }
            ?.removePrefix("cv_session=")
            ?.takeIf { it.isNotBlank() }
    }

    private fun isSameLocalSubnet(remote: InetAddress?, localIp: String): Boolean {
        if (remote == null) return false
        if (remote.isLoopbackAddress) return true
        val remoteIp = remote.hostAddress ?: return false
        if (!remote.isSiteLocalAddress) return false
        if (localIp.isBlank()) return false
        val remoteParts = remoteIp.split('.')
        val localParts = localIp.split('.')
        if (remoteParts.size != 4 || localParts.size != 4) return false
        return remoteParts[0] == localParts[0] &&
            remoteParts[1] == localParts[1] &&
            remoteParts[2] == localParts[2]
    }

    private fun detectLocalWifiIp(): String? {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
        var fallback: String? = null
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
            val name = iface.name.lowercase()
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    val ip = addr.hostAddress ?: continue
                    if (name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("eth")) {
                        return ip
                    }
                    if (fallback == null) fallback = ip
                }
            }
        }
        return fallback
    }

    private fun parseDeviceLabel(ua: String): String {
        val lower = ua.lowercase()
        val os = when {
            lower.contains("windows") -> "Windows"
            lower.contains("mac os") || lower.contains("macintosh") -> "macOS"
            lower.contains("cros") -> "ChromeOS"
            lower.contains("android") -> "Android"
            lower.contains("iphone") || lower.contains("ipad") -> "iOS"
            lower.contains("linux") -> "Linux"
            else -> "PC"
        }
        val browser = when {
            lower.contains("; wv)") || lower.contains("webview") -> "WebView"
            lower.contains("edg/") -> "Edge"
            lower.contains("opr/") || lower.contains("opera") -> "Opera"
            lower.contains("firefox/") -> "Firefox"
            lower.contains("chrome/") -> "Chrome"
            lower.contains("safari/") -> "Safari"
            else -> "Browser"
        }
        return "$os · $browser"
    }

    private fun generatePairingPin(): String = "%06d".format(secureRandom.nextInt(1_000_000))

    private fun generateRandomHex(byteCount: Int): String {
        val raw = ByteArray(byteCount)
        secureRandom.nextBytes(raw)
        return raw.joinToString("") { "%02x".format(it) }
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>,
        val body: String,
    )

    private fun readHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBytes = ByteArrayOutputStream()
        var matched = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBytes.write(b)
            when {
                b == '\r'.code && (matched == 0 || matched == 2) -> matched++
                b == '\n'.code && (matched == 1 || matched == 3) -> matched++
                else -> matched = 0
            }
            if (matched == 4) break
            if (headerBytes.size() > 16_384) return null
        }
        val headerText = headerBytes.toString(Charsets.UTF_8.name())
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        val startParts = lines.first().split(' ')
        if (startParts.size < 2) return null
        val method = startParts[0].uppercase()
        val path = startParts[1]
        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(':')
            if (idx > 0) {
                headers[lines[i].substring(0, idx).trim().lowercase()] = lines[i].substring(idx + 1).trim()
            }
        }
        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 2_097_152) ?: 0
        val body = if (contentLength > 0) {
            val buf = ByteArray(contentLength)
            var read = 0
            while (read < contentLength) {
                val n = input.read(buf, read, contentLength - read)
                if (n <= 0) break
                read += n
            }
            String(buf, 0, read, Charsets.UTF_8)
        } else {
            ""
        }
        return HttpRequest(method, path, headers, body)
    }

    private fun parseQuery(queryString: String): Map<String, String> {
        if (queryString.isBlank()) return emptyMap()
        return queryString.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
            val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            k to v
        }.toMap()
    }

    private fun writeHtml(out: OutputStream, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/html; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("X-Frame-Options: DENY\r\n")
            append("Referrer-Policy: no-referrer\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        out.write(headers)
        out.write(bytes)
        out.flush()
    }

    private fun writeJson(
        out: OutputStream,
        status: Int,
        reason: String,
        json: JSONObject,
        extraHeaders: List<String> = emptyList(),
    ) {
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        val headers = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            extraHeaders.forEach { append("$it\r\n") }
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        out.write(headers)
        out.write(bytes)
        out.flush()
    }
}
