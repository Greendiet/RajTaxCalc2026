package com.rajtax.calculator.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val tagName: String,
    val releaseTitle: String,
    val remoteVersionName: String,
    val remoteVersionCode: Long?,
    val currentVersionName: String,
    val currentVersionCode: Long,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val releasePageUrl: String
) {
    val displayVersionLabel: String
        get() = buildString {
            append("v")
            append(remoteVersionName.removePrefix("v").removePrefix("V"))
            if (remoteVersionCode != null) {
                append(" (Build ")
                append(remoteVersionCode)
                append(")")
            }
        }
}

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Long) : UpdateCheckResult()
    data object OfflineOrUnavailable : UpdateCheckResult()
}

sealed class ApkInstallLaunchResult {
    data object LaunchedInstaller : ApkInstallLaunchResult()
    data class NeedsUnknownSourcePermission(val apkFile: File) : ApkInstallLaunchResult()
    data class Failed(val message: String) : ApkInstallLaunchResult()
}

object GitHubUpdateChecker {

    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/Greendiet/RajTaxCalc2026/releases/latest"
    private const val FALLBACK_APK_URL =
        "https://github.com/Greendiet/RajTaxCalc2026/releases/latest/download/RajTaxCalc-FY2026-27.apk"
    private const val FALLBACK_RELEASES_PAGE =
        "https://github.com/Greendiet/RajTaxCalc2026/releases"

    fun getInstalledVersion(context: Context): Pair<Long, String> {
        return try {
            val pm = context.packageManager
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            val code = PackageInfoCompat.getLongVersionCode(pInfo)
            val name = pInfo.versionName ?: "1.0.0"
            code to name
        } catch (_: Exception) {
            1L to "1.0.0"
        }
    }

    /**
     * Checks GitHub's public releases/latest endpoint ONLY when requested or on launch.
     * Never sends any user, tax, PAN, or device identifier data. Fails silently offline.
     */
    fun checkLatestRelease(context: Context): UpdateCheckResult {
        val (currentCode, currentName) = getInstalledVersion(context)
        return try {
            val conn = (URL(GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "RajTaxCalc2026-Android/$currentName")
            }
            val status = conn.responseCode
            if (status !in 200..299) {
                conn.disconnect()
                return UpdateCheckResult.OfflineOrUnavailable
            }
            val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val update = parseLatestReleaseJson(
                jsonText = jsonText,
                currentVersionCode = currentCode,
                currentVersionName = currentName
            )
            if (update != null) {
                UpdateCheckResult.UpdateAvailable(update)
            } else {
                UpdateCheckResult.UpToDate(currentName, currentCode)
            }
        } catch (_: Exception) {
            UpdateCheckResult.OfflineOrUnavailable
        }
    }

    fun parseLatestReleaseJson(
        jsonText: String,
        currentVersionCode: Long,
        currentVersionName: String
    ): AppUpdateInfo? {
        if (jsonText.isBlank()) return null
        val root = JSONObject(jsonText)
        if (root.optBoolean("draft", false)) return null

        val tagName = root.optString("tag_name", "").trim()
        val releaseTitle = root.optString("name", tagName).trim()
        val rawBody = root.optString("body", "")
        val htmlUrl = root.optString("html_url", FALLBACK_RELEASES_PAGE).ifBlank { FALLBACK_RELEASES_PAGE }

        var apkUrl = ""
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val item = assets.optJSONObject(i) ?: continue
                val assetName = item.optString("name", "")
                val dl = item.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                    apkUrl = dl
                    break
                }
            }
        }
        if (apkUrl.isBlank()) {
            apkUrl = FALLBACK_APK_URL
        }

        val combinedMeta = "$releaseTitle\n$rawBody"
        val remoteVersionCode = extractVersionCode(combinedMeta)
        val remoteVersionName = extractVersionName(combinedMeta)
            ?: tagName.removePrefix("v").removePrefix("V").ifBlank { "0.0.0" }

        val newer = isRemoteNewer(
            remoteVersionCode = remoteVersionCode,
            remoteVersionName = remoteVersionName,
            tagName = tagName,
            currentVersionCode = currentVersionCode,
            currentVersionName = currentVersionName
        )
        if (!newer) return null

        return AppUpdateInfo(
            tagName = tagName,
            releaseTitle = releaseTitle.ifBlank { "Raj Tax Calc $remoteVersionName" },
            remoteVersionName = remoteVersionName,
            remoteVersionCode = remoteVersionCode,
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode,
            releaseNotes = cleanReleaseNotes(rawBody),
            apkDownloadUrl = apkUrl,
            releasePageUrl = htmlUrl
        )
    }

    internal fun extractVersionCode(text: String): Long? {
        val patterns = listOf(
            Regex("""versionCode\s*:\s*(\d+)""", RegexOption.IGNORE_CASE),
            Regex("""\bBuild\s+(\d+)\b""", RegexOption.IGNORE_CASE)
        )
        for (pat in patterns) {
            val m = pat.find(text)
            if (m != null) {
                return m.groupValues[1].toLongOrNull()
            }
        }
        return null
    }

    internal fun extractVersionName(text: String): String? {
        val m = Regex("""versionName\s*:\s*v?(\d+(?:\.\d+)*)""", RegexOption.IGNORE_CASE).find(text)
        return m?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    internal fun isRemoteNewer(
        remoteVersionCode: Long?,
        remoteVersionName: String,
        tagName: String,
        currentVersionCode: Long,
        currentVersionName: String
    ): Boolean {
        if (remoteVersionCode != null) {
            return remoteVersionCode > currentVersionCode
        }
        val candidateName = remoteVersionName.ifBlank { tagName }
        return compareSemver(candidateName, currentVersionName) > 0
    }

    internal fun compareSemver(remote: String, current: String): Int {
        val rParts = parseSemverParts(remote)
        val cParts = parseSemverParts(current)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return 0
    }

    private fun parseSemverParts(version: String): List<Int> {
        val clean = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return clean.split('.')
            .mapNotNull { it.trim().toIntOrNull() }
            .ifEmpty { listOf(0) }
    }

    internal fun cleanReleaseNotes(rawBody: String): String {
        return rawBody
            .replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterNot { it.startsWith("सीधा APK डाउनलोड") }
            .joinToString("\n") { line ->
                line.removePrefix("### ")
                    .removePrefix("## ")
                    .removePrefix("# ")
                    .replace("**", "")
                    .replace("`", "")
                    .trim()
            }
            .trim()
    }

    fun downloadApkToCache(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(dir, "RajTaxCalc-update.apk")
        if (targetFile.exists()) targetFile.delete()

        var currentUrl = apkUrl
        var redirects = 0
        var conn: HttpURLConnection? = null
        try {
            while (true) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "RajTaxCalc2026-Android")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank() || redirects >= 6) {
                        throw IllegalStateException("Redirect failed while downloading update.")
                    }
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("Download failed (HTTP $code)")
                }
                break
            }

            val activeConn = conn ?: throw IllegalStateException("Connection unavailable")
            val totalBytes = activeConn.contentLengthLong
            var downloaded = 0L
            onProgress(0)

            activeConn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            onProgress(pct)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(100)
            if (targetFile.length() < 500_000L) {
                throw IllegalStateException("Downloaded APK file appears incomplete.")
            }
            return targetFile
        } finally {
            conn?.disconnect()
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): ApkInstallLaunchResult {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                return ApkInstallLaunchResult.NeedsUnknownSourcePermission(apkFile)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            ApkInstallLaunchResult.LaunchedInstaller
        } catch (e: Exception) {
            ApkInstallLaunchResult.Failed(e.message ?: "इंस्टॉलर खोलने में त्रुटि")
        }
    }
}
