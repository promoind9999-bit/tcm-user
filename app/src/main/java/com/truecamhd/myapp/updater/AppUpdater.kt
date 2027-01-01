package com.truecamhd.myapp.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.truecamhd.myapp.BuildConfig
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.GitHubRelease
import com.truecamhd.myapp.data.UpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

data class DownloadProgress(
    val bytesRead: Long,
    val totalBytes: Long,
    val percent: Int
)

/**
 * Uninterrupted auto-update bridge:
 * 1. Primary check via cPanel bridge: GET {API_BASE_URL}update.php?_=<timestamp>
 * 2. Fallback check via GitHub Releases API if the cPanel bridge is unreachable or invalid.
 */
object AppUpdater {

    private const val UPDATE_DIR_NAME = "updates"
    private const val UPDATE_APK_NAME = "my-truecamhd-update.apk"

    private val noCacheControl: CacheControl = CacheControl.Builder()
        .noCache()
        .noStore()
        .build()

    /**
     * Checks cPanel bridge first, falling back to GitHub Releases if unreachable.
     * Returns UpdateInfo only when a strictly newer version is available.
     */
    suspend fun checkForUpdate(): UpdateInfo? = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME

        // 1. Primary: cPanel update bridge
        val serverUpdate = ApiClient.checkServerUpdate()
        if (serverUpdate != null &&
            serverUpdate.status.equals("success", ignoreCase = true) &&
            !serverUpdate.apkUrl.isNullOrBlank() &&
            !serverUpdate.version.isNullOrBlank()
        ) {
            if (isNewerVersion(serverUpdate.version, currentVersion)) {
                val parsedBytes = parseByteCount(serverUpdate.apkSize)
                return@withContext UpdateInfo(
                    version = cleanVersionString(serverUpdate.version),
                    apkUrl = serverUpdate.apkUrl.trim(),
                    apkSize = formatApkSize(serverUpdate.apkSize),
                    releaseNotes = serverUpdate.releaseNotes?.takeIf { it.isNotBlank() }
                        ?: "Bug fixes and performance improvements.",
                    source = "cPanel",
                    apkSizeBytes = parsedBytes
                )
            }
            // Server bridge responded successfully and app is already up to date.
            return@withContext null
        }

        // 2. Fallback: GitHub Releases latest APK asset
        return@withContext checkGitHubFallback(currentVersion)
    }

    private fun checkGitHubFallback(currentVersion: String): UpdateInfo? {
        return try {
            val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MyTrueCamHD-Android/${BuildConfig.VERSION_NAME}")
                .cacheControl(noCacheControl)
                .build()

            ApiClient.quickCheckHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null

                val release = ApiClient.gson.fromJson(body, GitHubRelease::class.java) ?: return null
                val apkAsset = release.assets?.firstOrNull { asset ->
                    val name = asset.name.orEmpty().lowercase(Locale.ROOT)
                    name.endsWith(".apk") && !asset.browserDownloadUrl.isNullOrBlank()
                } ?: return null

                val remoteTag = release.tagName ?: release.name ?: return null
                if (!isNewerVersion(remoteTag, currentVersion)) return null

                val assetBytes = apkAsset.size?.takeIf { it > 0L }
                UpdateInfo(
                    version = cleanVersionString(remoteTag),
                    apkUrl = apkAsset.browserDownloadUrl!!.trim(),
                    apkSize = assetBytes?.let { formatBytes(it) },
                    releaseNotes = release.body?.takeIf { it.isNotBlank() }
                        ?: "Bug fixes and performance improvements.",
                    source = "GitHub",
                    apkSizeBytes = assetBytes
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Numeric semver comparison (supports prefixes like "v1.2.3" and suffixes like "1.2.3-beta").
     * Returns true strictly when remote > current.
     */
    fun isNewerVersion(remote: String, current: String): Boolean {
        val remoteParts = parseNumericVersion(remote)
        val currentParts = parseNumericVersion(current)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseNumericVersion(raw: String): List<Int> {
        val cleaned = cleanVersionString(raw)
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.')
            .mapNotNull { segment ->
                segment.filter { it.isDigit() }.toIntOrNull()
            }
    }

    fun cleanVersionString(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    /**
     * Deletes any stale cached APK or partial temp files from cacheDir and filesDir.
     */
    fun clearCachedUpdates(context: Context) {
        val dirs = listOf(
            File(context.cacheDir, UPDATE_DIR_NAME),
            File(context.filesDir, UPDATE_DIR_NAME)
        )
        for (dir in dirs) {
            if (!dir.exists()) continue
            dir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".apk") || file.name.endsWith(".part"))) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    /**
     * Verifies a downloaded file is a valid Android APK for this exact package name
     * with a versionCode strictly greater than the currently installed BuildConfig.VERSION_CODE.
     * Deletes the invalid file immediately before throwing a descriptive IOException.
     */
    fun validateDownloadedApk(context: Context, apkFile: File): Long {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            runCatching { apkFile.delete() }
            throw IOException("Downloaded APK file is missing or empty. Please retry download.")
        }

        val pm = context.packageManager
        val archiveInfo: PackageInfo? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
        } catch (_: Exception) {
            null
        }

        if (archiveInfo == null) {
            runCatching { apkFile.delete() }
            throw IOException("Downloaded update package appears corrupted or invalid. Please retry download.")
        }

        if (archiveInfo.packageName != context.packageName) {
            val foundPkg = archiveInfo.packageName ?: "unknown"
            runCatching { apkFile.delete() }
            throw IOException("Invalid update package ($foundPkg does not match ${context.packageName}). Please retry or contact support.")
        }

        val downloadedVersionCode: Long = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archiveInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archiveInfo.versionCode.toLong()
        }

        val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
        if (downloadedVersionCode <= installedVersionCode) {
            runCatching { apkFile.delete() }
            throw IOException(
                "Invalid or older update package (code $downloadedVersionCode vs installed $installedVersionCode). Please retry or contact support."
            )
        }

        return downloadedVersionCode
    }

    /**
     * Downloads the APK into context.cacheDir/updates/my-truecamhd-update.apk
     * via an atomic .part temp file, flushes & fsyncs to disk, validates the APK
     * with PackageManager before reporting 100%, and cleans up on any failure.
     */
    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        expectedTotalBytes: Long? = null,
        onProgress: (DownloadProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        // Always wipe previous cached APK / partial files from cacheDir & filesDir first
        clearCachedUpdates(context)

        val updatesDir = File(context.cacheDir, UPDATE_DIR_NAME)
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }

        val targetFile = File(updatesDir, UPDATE_APK_NAME)
        val tempFile = File(updatesDir, "$UPDATE_APK_NAME.part")

        val request = Request.Builder()
            .url(apkUrl)
            .get()
            .header("User-Agent", "MyTrueCamHD-Android/${BuildConfig.VERSION_NAME}")
            .cacheControl(noCacheControl)
            .build()

        try {
            ApiClient.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Failed to download update (HTTP ${response.code}).")
                }

                val body = response.body ?: throw IOException("Update server returned an empty file.")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    contentLength > 0L -> contentLength
                    expectedTotalBytes != null && expectedTotalBytes > 0L -> expectedTotalBytes
                    else -> -1L
                }

                var bytesReadTotal = 0L
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var lastReportedPercent = -1
                        var lastReportTime = 0L

                        while (true) {
                            kotlinx.coroutines.currentCoroutineContext().let { ctx ->
                                if (!ctx[kotlinx.coroutines.Job]?.isActive.let { it != false }) {
                                    throw kotlinx.coroutines.CancellationException("Update download cancelled.")
                                }
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            bytesReadTotal += read

                            val now = System.currentTimeMillis()
                            val percent = if (totalBytes > 0L) {
                                ((bytesReadTotal * 100L) / totalBytes).toInt().coerceIn(0, 99)
                            } else {
                                -1
                            }

                            if (percent != lastReportedPercent || now - lastReportTime >= 120L) {
                                lastReportedPercent = percent
                                lastReportTime = now
                                withContext(Dispatchers.Main) {
                                    onProgress(
                                        DownloadProgress(
                                            bytesRead = bytesReadTotal,
                                            totalBytes = totalBytes,
                                            percent = if (percent < 0) 0 else percent
                                        )
                                    )
                                }
                            }
                        }
                        output.flush()
                        runCatching { output.fd.sync() }
                    }
                }

                // Catch truncated streams before renaming
                if (contentLength > 0L && bytesReadTotal != contentLength) {
                    runCatching { tempFile.delete() }
                    throw IOException(
                        "Incomplete update download (${formatBytes(bytesReadTotal)} / ${formatBytes(contentLength)}). Please retry."
                    )
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                // Validate archive integrity, packageName, and strictly newer versionCode BEFORE Ready to Install
                validateDownloadedApk(context, targetFile)

                val finalSize = targetFile.length()
                withContext(Dispatchers.Main) {
                    onProgress(DownloadProgress(bytesRead = finalSize, totalBytes = finalSize, percent = 100))
                }

                targetFile
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (tempFile.exists()) runCatching { tempFile.delete() }
            if (targetFile.exists()) runCatching { targetFile.delete() }
            throw e
        } catch (e: Exception) {
            if (tempFile.exists()) runCatching { tempFile.delete() }
            if (targetFile.exists()) runCatching { targetFile.delete() }
            throw e
        }
    }

    /**
     * Checks whether this app can request APK package installations on Android 8+.
     */
    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    /**
     * Re-validates the APK and checks unknown sources install permission on Android 8+.
     * Returns true if installation intent was launched, false if user was directed to Settings first.
     */
    fun installApk(context: Context, apkFile: File): Boolean {
        validateDownloadedApk(context, apkFile)

        if (!canInstallPackages(context)) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val apkUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }

    fun getCachedApkFile(context: Context): File {
        return File(File(context.cacheDir, UPDATE_DIR_NAME), UPDATE_APK_NAME)
    }

    /**
     * Parses raw byte count strings (e.g. "11468763", "11,468,763", "11468763.0") safely.
     * Returns null if the string already carries units like "10.9 MB" or is invalid.
     */
    fun parseByteCount(raw: String?): Long? {
        val cleaned = raw?.replace(",", "")?.trim().orEmpty()
        if (cleaned.isBlank()) return null
        if (!cleaned.matches(Regex("^\\d+(\\.\\d+)?$"))) return null
        return cleaned.toDoubleOrNull()?.toLong()?.takeIf { it > 0L }
    }

    /**
     * Formats an API-provided apk_size field into human-readable units.
     * Converts raw byte counts (e.g. "11468763") into "10.9 MB",
     * while preserving already-formatted strings like "10.9 MB".
     */
    fun formatApkSize(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        val byteCount = parseByteCount(trimmed)
        return if (byteCount != null) {
            formatBytes(byteCount)
        } else {
            trimmed
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
