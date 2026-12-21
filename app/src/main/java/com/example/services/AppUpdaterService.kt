package com.example.services

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val message: String, val latestTag: String? = null) : AppUpdateState
    data class UpdateAvailable(
        val versionName: String,
        val versionCode: Long?,
        val apkUrl: String,
        val releaseNotes: String,
        val assetName: String = "",
        val assetSizeBytes: Long = -1L,
        val publishedAt: String = "",
        val isPreRelease: Boolean = false,
        val releaseUrl: String = "",
        val sourceLabel: String = "GitHub Release",
    ) : AppUpdateState
    data class Downloading(
        val progressPercent: Int,
        val bytesDownloaded: Long = 0L,
        val totalBytes: Long = -1L,
    ) : AppUpdateState
    data class ReadyToInstall(
        val apkPath: String,
        val versionName: String,
        val versionCode: Long,
    ) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

/**
 * Handles in-app updates by querying GitHub Releases API directly,
 * downloading APK assets in-app with live progress & cancellation,
 * verifying package identity and version before launching Android's installer.
 * Also supports manual local APK installation (SAF) and custom HTTPS URLs.
 */
class AppUpdaterService(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .build()

    private val activeDownloadCall = AtomicReference<Call?>(null)

    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_FOLDER).apply {
            if (!exists()) mkdirs()
        }

    fun currentVersionName(): String = BuildConfig.VERSION_NAME
    fun currentVersionCode(): Long = BuildConfig.VERSION_CODE.toLong()

    fun cancelActiveDownload() {
        activeDownloadCall.getAndSet(null)?.cancel()
    }

    fun cachedApksSizeBytes(): Long {
        return runCatching {
            updatesDir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
        }.getOrDefault(0L)
    }

    suspend fun checkGitHubReleases(
        rawRepoInput: String,
        includePreReleases: Boolean,
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val (owner, repo) = parseGitHubRepo(rawRepoInput)
            ?: return@withContext AppUpdateState.Error(
                "Enter a valid GitHub repository (owner/repo, e.g. ganesh00030/CipherVault).",
            )

        val apiUrl = if (includePreReleases) {
            "https://api.github.com/repos/$owner/$repo/releases?per_page=10"
        } else {
            "https://api.github.com/repos/$owner/$repo/releases/latest"
        }

        runCatching {
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
                .header("User-Agent", "CipherVault/${BuildConfig.VERSION_NAME} (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (validateHttpsUrl(finalUrl) == null) {
                    return@withContext AppUpdateState.Error("Blocked unsafe redirect URL.")
                }

                when (response.code) {
                    404 -> return@withContext AppUpdateState.Error(
                        "No published release found for $owner/$repo yet.",
                    )
                    403, 429 -> return@withContext AppUpdateState.Error(
                        "GitHub API rate limit reached. Please wait a few minutes and try again.",
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext AppUpdateState.Error(
                        "GitHub check failed (HTTP ${response.code}).",
                    )
                }

                val bodyText = response.body?.string().orEmpty().trim()
                if (bodyText.length > MAX_GITHUB_RESPONSE_BYTES) {
                    return@withContext AppUpdateState.Error("GitHub release response is unexpectedly large.")
                }

                val releaseJson = if (includePreReleases) {
                    pickLatestNonDraftRelease(JSONArray(bodyText))
                        ?: return@withContext AppUpdateState.Error("No published releases found for $owner/$repo.")
                } else {
                    val single = JSONObject(bodyText)
                    if (single.optBoolean("draft", false)) {
                        return@withContext AppUpdateState.Error("Latest release is still a draft.")
                    }
                    single
                }

                parseGitHubRelease(releaseJson, owner, repo)
            }
        }.getOrElse { err ->
            AppUpdateState.Error("Unable to reach GitHub: ${err.message ?: "Network error"}")
        }
    }

    private fun pickLatestNonDraftRelease(array: JSONArray): JSONObject? {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (!item.optBoolean("draft", false)) return item
        }
        return null
    }

    private fun parseGitHubRelease(
        releaseJson: JSONObject,
        owner: String,
        repo: String,
    ): AppUpdateState {
        val tagName = releaseJson.optString("tag_name", "").trim()
        val displayTitle = releaseJson.optString("name", "").trim()
        val notes = releaseJson.optString("body", "").trim()
        val publishedAt = releaseJson.optString("published_at", "").trim().take(10)
        val isPreRelease = releaseJson.optBoolean("prerelease", false)
        val releaseHtmlUrl = releaseJson.optString("html_url", "").trim()

        if (tagName.isEmpty()) {
            return AppUpdateState.Error("GitHub release is missing a version tag.")
        }

        val cmp = compareSemanticVersions(tagName, currentVersionName())
        if (cmp <= 0) {
            return AppUpdateState.UpToDate(
                message = "You're up to date — installed v${currentVersionName()} (latest on GitHub: $tagName).",
                latestTag = tagName,
            )
        }

        val apkAsset = selectBestApkAsset(releaseJson.optJSONArray("assets"))
            ?: return AppUpdateState.Error(
                "Release $tagName found on $owner/$repo, but no .apk file is attached.",
            )

        val downloadUrl = apkAsset.downloadUrl
        if (validateHttpsUrl(downloadUrl) == null) {
            return AppUpdateState.Error("Release asset download URL is not a valid public https:// URL.")
        }

        val cleanVersion = tagName.trimStart('v', 'V').ifBlank { tagName }
        val formattedNotes = buildString {
            if (displayTitle.isNotBlank() && !displayTitle.equals(tagName, ignoreCase = true)) {
                append(displayTitle)
                if (notes.isNotBlank()) append("\n\n")
            }
            if (notes.isNotBlank()) append(notes)
        }.trim()

        return AppUpdateState.UpdateAvailable(
            versionName = cleanVersion,
            versionCode = null,
            apkUrl = downloadUrl,
            releaseNotes = formattedNotes,
            assetName = apkAsset.name,
            assetSizeBytes = apkAsset.sizeBytes,
            publishedAt = publishedAt,
            isPreRelease = isPreRelease,
            releaseUrl = if (validateHttpsUrl(releaseHtmlUrl) != null) releaseHtmlUrl else "",
            sourceLabel = if (isPreRelease) "GitHub Pre-release" else "GitHub Release",
        )
    }

    private fun selectBestApkAsset(assets: JSONArray?): ApkAssetInfo? {
        if (assets == null || assets.length() == 0) return null
        val candidates = mutableListOf<ApkAssetInfo>()
        for (i in 0 until assets.length()) {
            val obj = assets.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            val url = obj.optString("browser_download_url", "").trim()
            val size = obj.optLong("size", -1L)
            if (name.lowercase().endsWith(".apk") && url.isNotBlank()) {
                candidates += ApkAssetInfo(name = name, downloadUrl = url, sizeBytes = size)
            }
        }
        if (candidates.isEmpty()) return null
        // Prefer signed release APKs over debug/unsigned builds when multiple assets exist
        return candidates.firstOrNull { it.name.contains("release", ignoreCase = true) && !it.name.contains("unsigned", ignoreCase = true) }
            ?: candidates.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
            ?: candidates.first()
    }

    suspend fun checkOrDownloadFromUrl(
        rawUrl: String,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val validatedUrl = validateHttpsUrl(rawUrl)
            ?: return@withContext AppUpdateState.Error(
                "Enter a valid public https:// URL (update.json manifest or direct .apk link).",
            )

        if (validatedUrl.lowercase().substringBefore('?').endsWith(".apk")) {
            return@withContext downloadAndVerifyApk(validatedUrl, onProgress)
        }

        runCatching {
            val request = Request.Builder()
                .url(validatedUrl)
                .header("Accept", "application/json, application/vnd.android.package-archive, */*")
                .header("User-Agent", "CipherVault/${BuildConfig.VERSION_NAME} (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (validateHttpsUrl(finalUrl) == null) {
                    return@withContext AppUpdateState.Error("Blocked unsafe redirect URL.")
                }
                if (!response.isSuccessful) {
                    return@withContext AppUpdateState.Error("Update check failed (HTTP ${response.code}).")
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val looksLikeApk = contentType.contains("android.package-archive") ||
                    finalUrl.lowercase().substringBefore('?').endsWith(".apk")

                if (looksLikeApk) {
                    val body = response.body ?: return@withContext AppUpdateState.Error("Empty APK response.")
                    return@withContext saveAndVerifyStream(body.byteStream(), body.contentLength(), onProgress)
                }

                val text = response.body?.string().orEmpty().trim()
                if (text.length > MAX_MANIFEST_BYTES) {
                    return@withContext AppUpdateState.Error("Update manifest is too large.")
                }
                val json = JSONObject(text)
                val remoteCode = json.optLong("versionCode", -1L)
                val remoteName = json.optString("versionName", "").trim().ifEmpty { "Unknown" }
                val apkUrl = json.optString("apkUrl", "").trim()
                val notes = json.optString("notes", "").trim()

                if (remoteCode <= 0L) {
                    return@withContext AppUpdateState.Error("Manifest missing valid versionCode.")
                }
                if (remoteCode <= currentVersionCode()) {
                    return@withContext AppUpdateState.UpToDate(
                        message = "You're on the latest version (v${currentVersionName()}, build ${currentVersionCode()}).",
                        latestTag = "v$remoteName",
                    )
                }
                if (validateHttpsUrl(apkUrl) == null) {
                    return@withContext AppUpdateState.Error("Manifest apkUrl must be a valid public https:// URL.")
                }
                AppUpdateState.UpdateAvailable(
                    versionName = remoteName,
                    versionCode = remoteCode,
                    apkUrl = apkUrl,
                    releaseNotes = notes,
                    sourceLabel = "Custom Manifest",
                )
            }
        }.getOrElse { err ->
            AppUpdateState.Error("Unable to check update URL: ${err.message ?: "Network error"}")
        }
    }

    suspend fun downloadAndVerifyApk(
        rawApkUrl: String,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val validatedUrl = validateHttpsUrl(rawApkUrl)
            ?: return@withContext AppUpdateState.Error("APK URL must use a valid public https:// address.")

        val request = Request.Builder()
            .url(validatedUrl)
            .header("User-Agent", "CipherVault/${BuildConfig.VERSION_NAME} (Android)")
            .build()

        val call = client.newCall(request)
        activeDownloadCall.set(call)
        try {
            call.execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (validateHttpsUrl(finalUrl) == null) {
                    return@withContext AppUpdateState.Error("Blocked unsafe redirect URL.")
                }
                if (!response.isSuccessful) {
                    return@withContext AppUpdateState.Error("Download failed (HTTP ${response.code}).")
                }
                val body = response.body ?: return@withContext AppUpdateState.Error("Empty APK download.")
                saveAndVerifyStream(body.byteStream(), body.contentLength(), onProgress)
            }
        } catch (err: IOException) {
            if (call.isCanceled()) {
                clearCachedApks()
                AppUpdateState.Idle
            } else {
                AppUpdateState.Error("APK download failed: ${err.message ?: "Network error"}")
            }
        } catch (err: Exception) {
            AppUpdateState.Error("APK download failed: ${err.message ?: "Unexpected error"}")
        } finally {
            activeDownloadCall.compareAndSet(call, null)
        }
    }

    suspend fun stageAndVerifyLocalApk(uri: Uri): AppUpdateState = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                saveAndVerifyStream(input, totalBytes = -1L) { _, _, _ -> }
            } ?: AppUpdateState.Error("Unable to open selected APK file.")
        }.getOrElse { err ->
            AppUpdateState.Error("Unable to read APK file: ${err.message ?: "Read error"}")
        }
    }

    fun launchInstaller(apkPath: String): InstallLaunchResult {
        val targetFile = resolveSafeUpdateFile(apkPath)
            ?: return InstallLaunchResult.Error("Cached update APK was not found.")

        if (!canInstallPackages()) {
            return if (openInstallUnknownAppsSettings()) {
                InstallLaunchResult.PermissionRequired
            } else {
                InstallLaunchResult.Error("Allow 'Install unknown apps' for CipherVault in Android Settings.")
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        }.getOrElse { err ->
            InstallLaunchResult.Error("Could not launch installer: ${err.message ?: "Installer unavailable"}")
        }
    }

    fun openInstallUnknownAppsSettings(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun clearCachedApks() {
        runCatching {
            updatesDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun saveAndVerifyStream(
        input: java.io.InputStream,
        totalBytes: Long,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): AppUpdateState {
        clearCachedApks()
        val destFile = File(updatesDir, STAGED_APK_NAME)
        val buffer = ByteArray(16 * 1024)
        var bytesCopied = 0L
        var lastPercent = -1
        var lastEmitAt = 0L

        FileOutputStream(destFile).use { output ->
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                bytesCopied += read
                if (bytesCopied > MAX_APK_BYTES) {
                    output.close()
                    destFile.delete()
                    return AppUpdateState.Error("APK file exceeds the 150 MB safety limit.")
                }
                output.write(buffer, 0, read)
                val now = System.currentTimeMillis()
                if (totalBytes > 0L) {
                    val percent = ((bytesCopied * 100L) / totalBytes).toInt().coerceIn(0, 100)
                    if (percent != lastPercent || now - lastEmitAt >= 200L) {
                        lastPercent = percent
                        lastEmitAt = now
                        onProgress(percent, bytesCopied, totalBytes)
                    }
                } else if (now - lastEmitAt >= 250L) {
                    lastEmitAt = now
                    onProgress(-1, bytesCopied, -1L)
                }
            }
            output.flush()
        }

        val info = readArchiveInfo(destFile)
        if (info == null) {
            destFile.delete()
            return AppUpdateState.Error("Downloaded file is not a valid Android APK package.")
        }
        if (info.packageName != context.packageName) {
            destFile.delete()
            return AppUpdateState.Error(
                "APK package mismatch (${info.packageName}). Expected ${context.packageName}.",
            )
        }

        val archiveVersionCode = extractVersionCode(info)
        val archiveVersionName = info.versionName.orEmpty().ifBlank { archiveVersionCode.toString() }
        if (archiveVersionCode < currentVersionCode()) {
            destFile.delete()
            return AppUpdateState.Error(
                "Cannot downgrade from build ${currentVersionCode()} to older build $archiveVersionCode.",
            )
        }

        return AppUpdateState.ReadyToInstall(
            apkPath = destFile.absolutePath,
            versionName = archiveVersionName,
            versionCode = archiveVersionCode,
        )
    }

    private fun readArchiveInfo(file: File): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    file.absolutePath,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            }
        }.getOrNull()
    }

    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }

    private fun resolveSafeUpdateFile(apkPath: String): File? {
        val baseCanonical = updatesDir.canonicalFile
        val candidate = File(apkPath).canonicalFile
        val prefix = baseCanonical.path + File.separator
        if (!candidate.path.startsWith(prefix) || !candidate.exists() || !candidate.isFile) {
            return null
        }
        return candidate
    }

    private fun validateHttpsUrl(raw: String): String? {
        val trimmed = raw.trim()
        val parsed = trimmed.toHttpUrlOrNull() ?: return null
        if (!parsed.isHttps) return null
        val host = parsed.host.lowercase()
        if (host == "localhost" || host.endsWith(".local")) return null
        val isLiteralIp = host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")) || host.contains(':')
        if (isLiteralIp) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return null
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress) {
                return null
            }
        }
        return parsed.toString()
    }

    private data class ApkAssetInfo(
        val name: String,
        val downloadUrl: String,
        val sizeBytes: Long,
    )

    sealed interface InstallLaunchResult {
        data object Launched : InstallLaunchResult
        data object PermissionRequired : InstallLaunchResult
        data class Error(val message: String) : InstallLaunchResult
    }

    companion object {
        private const val UPDATES_FOLDER = "updates"
        private const val STAGED_APK_NAME = "ciphervault-update.apk"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private const val GITHUB_API_VERSION = "2022-11-28"
        private const val MAX_APK_BYTES = 150L * 1024L * 1024L
        private const val MAX_MANIFEST_BYTES = 64 * 1024
        private const val MAX_GITHUB_RESPONSE_BYTES = 512 * 1024
        private val REPO_SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]{1,100}$")

        fun parseGitHubRepo(raw: String): Pair<String, String>? {
            val cleaned = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')
            val parts = cleaned.split('/').filter { it.isNotBlank() }
            if (parts.size != 2) return null
            val owner = parts[0]
            val repo = parts[1]
            if (owner == "." || owner == ".." || repo == "." || repo == "..") return null
            if (!REPO_SEGMENT_REGEX.matches(owner) || !REPO_SEGMENT_REGEX.matches(repo)) return null
            return owner to repo
        }

        fun compareSemanticVersions(remoteTag: String, currentVersion: String): Int {
            fun parse(v: String): Pair<List<Int>, Boolean> {
                val stripped = v.trim().trimStart('v', 'V').substringBefore('+')
                val hasPreRelease = stripped.contains('-')
                val core = stripped.substringBefore('-')
                val parts = core.split('.').mapNotNull { seg ->
                    seg.takeWhile { it.isDigit() }.toIntOrNull()
                }
                return parts to hasPreRelease
            }

            val (remoteParts, remotePre) = parse(remoteTag)
            val (localParts, localPre) = parse(currentVersion)
            if (remoteParts.isEmpty()) return 0

            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return when {
                remotePre && !localPre -> -1
                !remotePre && localPre -> 1
                else -> 0
            }
        }
    }
}
