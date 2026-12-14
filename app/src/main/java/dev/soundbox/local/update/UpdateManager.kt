package dev.soundbox.local.update

import android.content.Context
import dev.soundbox.local.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Orchestrates clean in-app update checks and downloads with strictly user-friendly status messages
 * (never exposing raw GitHub URLs, repository slugs, JSON, or technical error codes).
 */
class UpdateManager(
    private val context: Context,
    private val client: GitHubReleaseClient,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow<UpdateState>(
        if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    )
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var lastRelease: ReleaseInfo? = null
    private var installable: File? = null
    private var job: Job? = null

    val isConfigured: Boolean get() = client.isConfigured()

    fun check() {
        if (!client.isConfigured()) {
            _state.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            return
        }
        if (job?.isActive == true) return
        installable?.delete()
        installable = null
        _state.value = UpdateState.Checking
        job = scope.launch {
            client.fetchLatestOrNull()
                .onSuccess { release ->
                    if (release == null) {
                        _state.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        return@onSuccess
                    }
                    lastRelease = release
                    val newerByCode = release.versionCode > 0 &&
                        UpdateLogic.isNewer(release.versionCode, BuildConfig.VERSION_CODE)
                    val newerBySemver = UpdateLogic.isSemverNewer(release.versionName, BuildConfig.VERSION_NAME)
                    _state.value = if (newerByCode || newerBySemver) {
                        UpdateState.Available(release, BuildConfig.VERSION_CODE)
                    } else {
                        UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                }
                .onFailure {
                    _state.value = UpdateState.Failed(GitHubReleaseClient.OFFLINE_FRIENDLY_ERROR)
                }
        }
    }

    fun download() {
        val release = lastRelease ?: return
        if (job?.isActive == true) return
        _state.value = UpdateState.Downloading(release, 0, release.apkSize)
        job = scope.launch {
            client.download(release, updateDirectory()) { bytes, total ->
                _state.value = UpdateState.Downloading(release, bytes, total)
            }.onSuccess { file ->
                verifyAndPrepare(release, file)
            }.onFailure {
                _state.value = UpdateState.Failed(GitHubReleaseClient.DOWNLOAD_FRIENDLY_ERROR, release)
            }
        }
    }

    private suspend fun verifyAndPrepare(release: ReleaseInfo, file: File) {
        _state.value = UpdateState.Verifying(release)
        val expected = release.sha256
        if (expected != null) {
            val actual = withContext(Dispatchers.IO) { ApkVerifier.sha256(file) }
            if (!actual.equals(expected, ignoreCase = true)) {
                file.delete()
                _state.value = UpdateState.Failed(
                    "Download could not be verified. Please try again.",
                    release
                )
                return
            }
        }
        installable = file
        val signer = withContext(Dispatchers.IO) {
            ApkVerifier.installedSignerSha256(context).orEmpty()
        }
        _state.value = UpdateState.ReadyToInstall(
            release = release,
            apkPath = file.absolutePath,
            signerSha256 = signer
        )
        // Automatically hand off to Android installer / download opener after download completes.
        withContext(Dispatchers.Main) {
            install()
        }
    }

    fun install() {
        val file = installable
        val release = lastRelease
        if (file != null && file.isFile) {
            ApkInstaller.install(context, file, release?.apkUrl).onFailure {
                _state.value = UpdateState.Failed(
                    "Please allow app installation in your device settings and try again.",
                    release
                )
            }
        } else if (release != null) {
            ApkInstaller.openDownloadInBrowser(context, release.apkUrl).onFailure {
                _state.value = UpdateState.Failed(GitHubReleaseClient.DOWNLOAD_FRIENDLY_ERROR, release)
            }
        }
    }

    fun openInstallPermissionSettings() {
        runCatching { context.startActivity(ApkInstaller.unknownSourcesIntent(context)) }
    }

    fun dismiss() {
        if (job?.isActive == true) return
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }

    fun updateDirectory(): File = File(context.cacheDir, "updates")
}
