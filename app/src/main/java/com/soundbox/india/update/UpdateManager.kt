package com.soundbox.india.update

import android.content.Context
import com.soundbox.india.core.network.NetworkStatusMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates Play-Protect-compliant GitHub Release update checking:
 * checks public HTTPS GitHub Releases metadata (respecting Strict Offline Mode), compares
 * numeric versionCode / semver safely without allowing downgrades, and opens the official
 * HTTPS GitHub Releases page in the user's browser when an update is available.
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

    /** Opens the verified HTTPS GitHub Releases page in the user's browser. */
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
        checkJob = null
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }

    companion object {
        const val STRICT_OFFLINE_ERROR =
            "Strict Offline Mode is active. Turn off Strict Offline Mode in Settings to check for updates."
    }
}
