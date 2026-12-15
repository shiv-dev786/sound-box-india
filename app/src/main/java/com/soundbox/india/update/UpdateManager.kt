package com.soundbox.india.update

import android.content.Context
import com.soundbox.india.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orchestrates clean, Play Protect-safe in-app update checks.
 *
 * When a newer release is available (or when the user chooses to open the official releases page),
 * opens `https://github.com/shiv-dev786/sound-box-india/releases/latest` in the user's browser
 * rather than downloading or sideloading APK files inside the app.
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
    private var job: Job? = null

    val isConfigured: Boolean get() = client.isConfigured()

    fun check() {
        if (!client.isConfigured()) {
            _state.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            return
        }
        if (job?.isActive == true) return
        _state.value = UpdateState.Checking
        job = scope.launch {
            client.fetchLatestOrNull()
                .onSuccess { release ->
                    if (release == null) {
                        _state.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        return@onSuccess
                    }
                    lastRelease = release
                    val isNewer = UpdateLogic.isReleaseNewer(
                        latestCode = release.versionCode,
                        latestName = release.versionName,
                        installedCode = BuildConfig.VERSION_CODE,
                        installedName = BuildConfig.VERSION_NAME
                    )
                    _state.value = if (isNewer) {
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

    /**
     * Opens the direct GitHub Release APK download URL in the system browser/downloader so Android
     * handles the download and install smoothly without needing `REQUEST_INSTALL_PACKAGES`.
     */
    fun installUpdateNow() {
        val fallbackPageUrl = lastRelease?.releasePageUrl ?: client.latestReleasesPageUrl()
        ApkInstaller.openApkDownload(
            context = context,
            apkDownloadUrl = lastRelease?.apkUrl,
            fallbackUrl = fallbackPageUrl
        ).onFailure {
            _state.value = UpdateState.Failed(
                GitHubReleaseClient.BROWSER_OPEN_FRIENDLY_ERROR,
                lastRelease
            )
        }
    }

    /** Opens the official GitHub Releases page in the user's browser / download manager. */
    fun openOfficialReleasesPage() {
        val targetUrl = lastRelease?.releasePageUrl ?: client.latestReleasesPageUrl()
        ApkInstaller.openReleasesPage(context, targetUrl).onFailure {
            _state.value = UpdateState.Failed(
                GitHubReleaseClient.BROWSER_OPEN_FRIENDLY_ERROR,
                lastRelease
            )
        }
    }

    fun dismiss() {
        if (job?.isActive == true) return
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }
}
