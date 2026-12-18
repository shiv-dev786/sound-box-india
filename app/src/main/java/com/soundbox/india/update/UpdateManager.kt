package com.soundbox.india.update

import android.content.Context
import com.soundbox.india.BuildConfig
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.sha256
import com.soundbox.india.core.network.NetworkStatusMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File

/**
 * Coordinates in-app update checking, secure APK downloading, SHA-256 integrity verification,
 * and package installation for Sound Box India.
 */
class UpdateManager(
    private val context: Context,
    private val client: GitHubReleaseClient,
    private val scope: CoroutineScope,
    private val packageInspector: ApkVerifier.PackageInspector = ApkVerifier.AndroidPackageInspector,
    private val networkMonitor: NetworkStatusMonitor? = null,
    private val isOfflineModeOnly: () -> Boolean = { false }
) {
    private val _state = MutableStateFlow<UpdateState>(
        if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    )
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var lastRelease: ReleaseInfo? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    val isConfigured: Boolean get() = client.isConfigured()

    fun installedVersion(): InstalledAppVersion =
        ApkVerifier.installedAppVersion(context, packageInspector)

    fun check() {
        val installed = installedVersion()
        if (!client.isConfigured()) {
            _state.value = UpdateState.NotConfigured
            return
        }
        if (isOfflineModeOnly()) {
            _state.value = UpdateState.Failed(
                message = STRICT_OFFLINE_ERROR,
                kind = UpdateFailureKind.NETWORK_ERROR
            )
            return
        }
        if (networkMonitor != null && !networkMonitor.refresh().isOnline) {
            _state.value = UpdateState.Failed(
                message = GitHubReleaseClient.OFFLINE_FRIENDLY_ERROR,
                kind = UpdateFailureKind.NETWORK_ERROR
            )
            return
        }
        if (checkJob?.isActive == true) return
        _state.value = UpdateState.Checking
        checkJob = scope.launch {
            client.fetchLatestOrNull()
                .onSuccess { release ->
                    if (release == null) {
                        _state.value = UpdateState.UpToDate(
                            currentVersionName = installed.versionName,
                            currentVersionCode = installed.versionCode
                        )
                        return@onSuccess
                    }
                    lastRelease = release
                    val isNewer = UpdateLogic.isReleaseNewer(
                        latestCode = release.versionCode,
                        latestName = release.versionName,
                        installedCode = installed.versionCode,
                        installedName = installed.versionName
                    )
                    if (!isNewer) {
                        _state.value = UpdateState.UpToDate(
                            currentVersionName = installed.versionName,
                            currentVersionCode = installed.versionCode,
                            latestVersionName = release.versionName,
                            latestVersionCode = release.versionCode
                        )
                    } else if (release.apkUrl.isNullOrBlank()) {
                        _state.value = UpdateState.Failed(
                            message = GitHubReleaseClient.ASSET_MISSING_ERROR,
                            release = release,
                            kind = UpdateFailureKind.ASSET_MISSING
                        )
                    } else {
                        _state.value = UpdateState.Available(
                            release = release,
                            installedVersionCode = installed.versionCode,
                            installedVersionName = installed.versionName
                        )
                    }
                }
                .onFailure { error ->
                    val updateErr = error as? UpdateException
                    _state.value = UpdateState.Failed(
                        message = updateErr?.message ?: GitHubReleaseClient.OFFLINE_FRIENDLY_ERROR,
                        kind = updateErr?.kind ?: UpdateFailureKind.NETWORK_ERROR
                    )
                }
        }
    }

    /**
     * Securely downloads the APK update inside the app, tracks download progress percentage,
     * verifies SHA-256 integrity, and transitions to [UpdateState.ReadyToInstall] or [UpdateState.Failed].
     */
    fun startDownload(release: ReleaseInfo) {
        val url = release.apkUrl
        if (url.isNullOrBlank() || !UpdateLogic.isApkAssetUrl(url)) {
            _state.value = UpdateState.Failed(
                message = "Invalid or missing APK download URL.",
                release = release,
                kind = UpdateFailureKind.ASSET_MISSING
            )
            return
        }

        downloadJob?.cancel()
        downloadJob = scope.launch(Dispatchers.IO) {
            try {
                _state.value = UpdateState.Downloading(release, 0, 0L, release.apkSize)
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val apkFile = File(updatesDir, "soundbox-v${release.versionName}-${release.versionCode}.apk")
                if (apkFile.exists()) {
                    apkFile.delete()
                }

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SoundBoxIndia-Android/${BuildConfig.VERSION_CODE}")
                    .build()

                client.okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw UpdateException("Download failed with HTTP ${response.code}", UpdateFailureKind.NETWORK_ERROR)
                    }
                    val body = response.body ?: throw UpdateException("Empty response body", UpdateFailureKind.NETWORK_ERROR)
                    val contentLength = body.contentLength().let { if (it > 0L) it else release.apkSize }

                    body.byteStream().use { input ->
                        apkFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var bytesCopied = 0L
                            var lastReportedPercent = -1
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                bytesCopied += read
                                val percent = if (contentLength > 0L) {
                                    ((bytesCopied * 100) / contentLength).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (percent != lastReportedPercent) {
                                    lastReportedPercent = percent
                                    _state.value = UpdateState.Downloading(release, percent, bytesCopied, contentLength)
                                }
                            }
                            output.flush()
                        }
                    }
                }

                // Verify APK integrity via SHA-256 checksum if provided
                val expectedSha = release.sha256?.trim()?.lowercase()
                if (!expectedSha.isNullOrBlank()) {
                    // Compute file sha256 checksum
                    val actualSha = computeFileSha256(apkFile).lowercase()
                    if (actualSha != expectedSha) {
                        apkFile.delete()
                        _state.value = UpdateState.Failed(
                            message = "APK integrity verification failed (SHA-256 mismatch). File may be corrupted or modified.",
                            release = release,
                            kind = UpdateFailureKind.VERIFICATION_FAILED
                        )
                        return@launch
                    }
                }

                _state.value = UpdateState.ReadyToInstall(release, apkFile)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.warn("UpdateManager", "Download failed", e)
                _state.value = UpdateState.Failed(
                    message = "Download interrupted or failed: ${e.localizedMessage ?: "Network error"}",
                    release = release,
                    kind = UpdateFailureKind.NETWORK_ERROR
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        val installed = installedVersion()
        val prevRelease = lastRelease
        if (prevRelease != null) {
            _state.value = UpdateState.Available(prevRelease, installed.versionCode, installed.versionName)
        } else {
            _state.value = UpdateState.UpToDate(installed.versionName, installed.versionCode)
        }
    }

    fun installReadyApk(apkFile: File) {
        ApkInstaller.installApk(context, apkFile)
    }

    /** Opens the verified HTTPS GitHub Releases page in the user's browser as a fallback or info view. */
    fun openOfficialReleasesPage() {
        val targetUrl = lastRelease?.releasePageUrl ?: client.latestReleasesPageUrl()
        ApkInstaller.openReleasesPage(context, targetUrl).onFailure {
            _state.value = UpdateState.Failed(
                message = GitHubReleaseClient.BROWSER_OPEN_FRIENDLY_ERROR,
                release = lastRelease,
                kind = UpdateFailureKind.NETWORK_ERROR
            )
        }
    }

    fun dismiss() {
        checkJob?.cancel()
        downloadJob?.cancel()
        checkJob = null
        downloadJob = null
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }

    private fun computeFileSha256(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        val bytes = digest.digest()
        val chars = CharArray(bytes.size * 2)
        val hexDigits = "0123456789abcdef".toCharArray()
        for (i in bytes.indices) {
            val unsigned = bytes[i].toInt() and 0xFF
            chars[i * 2] = hexDigits[unsigned ushr 4]
            chars[i * 2 + 1] = hexDigits[unsigned and 0x0F]
        }
        return String(chars)
    }

    companion object {
        const val STRICT_OFFLINE_ERROR =
            "Strict Offline Mode is active. Turn off Strict Offline Mode in Settings to check for updates."
    }
}
