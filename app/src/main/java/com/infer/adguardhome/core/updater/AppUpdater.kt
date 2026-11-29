package com.infer.adguardhome.core.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.infer.adguardhome.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("prerelease") val prerelease: Boolean = false,
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
    @SerialName("content_type") val contentType: String = "",
)

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val changelog: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val publishedAt: String,
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

object VersionComparator {
    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parseParts(remoteVersion)
        val current = parseParts(currentVersion)
        val maxLen = maxOf(remote.size, current.size)
        for (i in 0 until maxLen) {
            val r = remote.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseParts(v: String): List<Int> =
        normalize(v).split(".").map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
}

@Singleton
class AppUpdater @Inject constructor(
    private val json: Json,
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Volatile
    private var cachedUpdate: AppUpdateInfo? = null

    @Volatile
    private var lastCheckTimeMs: Long = 0L

    fun repoWebUrl(): String = "https://github.com/${BuildConfig.GITHUB_REPO}"

    suspend fun checkForUpdate(force: Boolean = false): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && lastCheckTimeMs > 0L && (now - lastCheckTimeMs) < 10 * 60 * 1000L) {
            return@withContext Result.success(cachedUpdate)
        }

        runCatching {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "AdGuardHomeOneUI/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    lastCheckTimeMs = now
                    cachedUpdate = null
                    return@runCatching null
                }
                if (!response.isSuccessful) {
                    throw IllegalStateException("GitHub API HTTP ${response.code}")
                }
                val bodyStr = response.body?.string().orEmpty()
                val release = json.decodeFromString<GitHubReleaseDto>(bodyStr)
                lastCheckTimeMs = now

                if (release.draft || release.prerelease) {
                    cachedUpdate = null
                    return@runCatching null
                }

                val remoteVer = VersionComparator.normalize(release.tagName.ifBlank { release.name })
                if (!VersionComparator.isNewer(remoteVer, BuildConfig.VERSION_NAME)) {
                    cachedUpdate = null
                    return@runCatching null
                }

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                }

                val info = AppUpdateInfo(
                    versionName = remoteVer,
                    tagName = release.tagName,
                    title = release.name.ifBlank { "Версия $remoteVer" },
                    changelog = release.body.trim(),
                    releaseUrl = release.htmlUrl.ifBlank { "${repoWebUrl()}/releases" },
                    apkDownloadUrl = apkAsset?.downloadUrl,
                    apkSizeBytes = apkAsset?.size ?: 0L,
                    publishedAt = release.publishedAt,
                )
                cachedUpdate = info
                info
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (progress: Float, downloaded: Long, total: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val url = update.apkDownloadUrl
            ?: return@withContext Result.failure(IllegalStateException("В релизе не найден APK-файл"))

        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean previous cached APKs
            dir.listFiles()?.forEach { it.delete() }

            val targetFile = File(dir, "AdGuardHome-${update.versionName}.apk")
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "AdGuardHomeOneUI/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Ошибка загрузки APK (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("Пустой ответ при загрузке APK")
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: update.apkSizeBytes

                body.byteStream().use { input ->
                    targetFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReport = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 80L || downloaded == totalBytes) {
                                lastReport = now
                                val prog = if (totalBytes > 0) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                                onProgress(prog, downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(1f, targetFile.length(), targetFile.length())
            targetFile
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
