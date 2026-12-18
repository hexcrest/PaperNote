package com.papernote.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.papernote.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

data class AppReleaseInfo(
    val versionTag: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class ReadyToInstall(val release: AppReleaseInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    suspend fun checkForUpdates(silent: Boolean = false) {
        if (!silent) {
            _state.value = UpdateUiState.Checking
        }
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = openConnectionWithRedirects(GITHUB_LATEST_RELEASE_URL, acceptJson = true)
                val code = conn.responseCode
                if (code !in 200..299) {
                    val errText = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                    conn.disconnect()
                    error("GitHub API returned HTTP $code ${errText.take(120)}")
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                conn.disconnect()

                val dto = json.decodeFromString<GitHubReleaseDto>(raw)
                if (dto.draft) {
                    return@runCatching null
                }
                val apkAsset = dto.assets.firstOrNull {
                    it.name.equals("PaperNote.apk", ignoreCase = true)
                } ?: dto.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true)
                } ?: error("No APK asset attached to release ${dto.tagName}")

                val cleanVersion = dto.tagName.trim().removePrefix("v").removePrefix("V")
                AppReleaseInfo(
                    versionTag = dto.tagName,
                    versionName = cleanVersion,
                    title = dto.name.ifBlank { "PaperNote ${dto.tagName}" },
                    releaseNotes = dto.body,
                    apkUrl = apkAsset.downloadUrl,
                    apkName = apkAsset.name,
                    apkSizeBytes = apkAsset.size,
                    htmlUrl = dto.htmlUrl
                )
            }.onSuccess { release ->
                if (release != null && isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)) {
                    _state.value = UpdateUiState.UpdateAvailable(release)
                } else if (!silent) {
                    _state.value = UpdateUiState.UpToDate(BuildConfig.VERSION_NAME)
                }
            }.onFailure { err ->
                if (!silent) {
                    _state.value = UpdateUiState.Error(err.message ?: "Failed to check for updates")
                }
            }
        }
    }

    suspend fun downloadAndInstall(release: AppReleaseInfo) {
        _state.value = UpdateUiState.Downloading(release, 0L, release.apkSizeBytes)
        withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                // Clean old cached APKs
                updatesDir.listFiles()?.forEach { it.delete() }
                val destFile = File(updatesDir, "PaperNote-${release.versionName}.apk")

                val conn = openConnectionWithRedirects(release.apkUrl, acceptJson = false)
                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    error("Download failed with HTTP $code")
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(destFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            _state.value = UpdateUiState.Downloading(release, downloaded, total)
                        }
                    }
                }
                conn.disconnect()

                if (!destFile.exists() || destFile.length() == 0L) {
                    error("Downloaded APK file is empty")
                }
                destFile
            }.onSuccess { apkFile ->
                _state.value = UpdateUiState.ReadyToInstall(release, apkFile)
                withContext(Dispatchers.Main) {
                    launchInstaller(apkFile)
                }
            }.onFailure { err ->
                _state.value = UpdateUiState.Error(err.message ?: "Download failed")
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun launchInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchInstaller(apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        if (!canRequestPackageInstalls()) {
            launchInstallPermissionSettings()
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    fun dismissPrompt() {
        _state.value = UpdateUiState.Idle
    }

    private fun openConnectionWithRedirects(rawUrl: String, acceptJson: Boolean): HttpURLConnection {
        var currentUrl = rawUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "PaperNote-Android/${BuildConfig.VERSION_NAME}")
                if (acceptJson) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) return conn
                currentUrl = URL(URL(currentUrl), next).toString()
            } else {
                return conn
            }
        }
        error("Too many redirects while contacting GitHub")
    }

    companion object {
        const val GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/hexcrest/PaperNote/releases/latest"

        fun isNewerVersion(remote: String, local: String): Boolean {
            val rParts = parseSemver(remote)
            val lParts = parseSemver(local)
            val count = maxOf(rParts.size, lParts.size)
            for (i in 0 until count) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r > l
            }
            return false
        }

        private fun parseSemver(raw: String): List<Int> {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .split(".")
                .map { it.toIntOrNull() ?: 0 }
        }
    }
}
