package com.lyricstage.tv.service

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val hasUpdate: Boolean
)

/**
 * Checks GitHub Releases (`zhengchangr/LyricStage-TV`) for newer APK versions,
 * streams the APK into app cache with progress reporting, and launches the TV package installer.
 */
class AppUpdater(private val context: Context) {
    companion object {
        const val GITHUB_OWNER = "zhengchangr"
        const val GITHUB_REPO = "LyricStage-TV"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun currentVersionName(): String {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    suspend fun checkLatestRelease(): ReleaseInfo = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(LATEST_RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "LyricStage-TV/${currentVersionName()}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("GitHub 接口返回 ${response.code}")
            }
            val bodyStr = response.body?.string().orEmpty()
            val json = JSONObject(bodyStr)
            val tagName = json.optString("tag_name", "").ifBlank { "v${currentVersionName()}" }
            val title = json.optString("name", "").ifBlank { tagName }
            val notes = json.optString("body", "").ifBlank { "本次更新包含体验优化与问题修复。" }
            val htmlUrl = json.optString("html_url", "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases")

            var apkUrl: String? = null
            var apkSize = 0L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            val isNewer = isNewerVersion(remoteTag = tagName, localVersion = currentVersionName())
            ReleaseInfo(
                tagName = tagName,
                title = title,
                notes = notes,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkSizeBytes = apkSize,
                hasUpdate = isNewer
            )
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "LyricStageTV-update.apk")
        if (apkFile.exists()) apkFile.delete()

        val request = Request.Builder()
            .url(downloadUrl)
            .header("User-Agent", "LyricStage-TV/${currentVersionName()}")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("下载失败 (HTTP ${response.code})")
            }
            val body = response.body ?: error("响应体为空")
            val totalBytes = body.contentLength()
            body.byteStream().use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
        }
        onProgress(1f)
        apkFile
    }

    fun installApk(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    internal fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = parseSemver(remoteTag)
        val localParts = parseSemver(localVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    private fun parseSemver(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return cleaned.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }
}
