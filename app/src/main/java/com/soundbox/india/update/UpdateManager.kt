package com.soundbox.india.update

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates the complete GitHub Release auto-update lifecycle:
 * check -> download `.apk` -> verify SHA-256 / packageName / versionCode / signing cert ->
 * request unknown-app install permission if needed -> install via official [PackageInstaller].
 */
class UpdateManager(
    private val context: Context,
    private val client: GitHubReleaseClient,
    private val scope: CoroutineScope,
    private val downloader: ApkDownloader = ApkDownloader(context),
    private val packageInspector: ApkVerifier.PackageInspector = ApkVerifier.AndroidPackageInspector
) {
    private val _state = MutableStateFlow<UpdateState>(
        if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    )
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var lastRelease: ReleaseInfo? = null
    private var lastReadyApk: UpdateState.ReadyToInstall? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    private var installJob: Job? = null

    val isConfigured: Boolean get() = client.isConfigured()

    init {
        scope.launch {
            UpdateInstallEvents.events.collect { event ->
                val activeRelease = lastRelease ?: return@collect
                when (event) {
                    InstallResultEvent.PendingUserAction -> Unit
                    InstallResultEvent.Success -> {
                        downloader.cleanupDownloads()
                        lastReadyApk = null
                        _state.value = UpdateState.Installed(activeRelease)
                    }
                    InstallResultEvent.Cancelled -> {
                        _state.value = UpdateState.Failed(
                            message = "इंस्टॉलेशन रद्द किया गया। सत्यापित APK तैयार है — आप जब चाहें दोबारा इंस्टॉल कर सकते हैं।",
                            release = activeRelease,
                            kind = UpdateFailureKind.USER_CANCELLED,
                            verifiedReadyApk = lastReadyApk
                        )
                    }
                    is InstallResultEvent.Failed -> {
                        _state.value = UpdateState.Failed(
                            message = event.message,
                            release = activeRelease,
                            kind = event.kind,
                            verifiedReadyApk = if (event.kind == UpdateFailureKind.INSUFFICIENT_STORAGE) lastReadyApk else null
                        )
                    }
                }
            }
        }
    }

    fun installedVersion(): InstalledAppVersion =
        ApkVerifier.installedAppVersion(context, packageInspector)

    fun check() {
        val installed = installedVersion()
        if (!client.isConfigured()) {
            _state.value = UpdateState.NotConfigured
            return
        }
        if (checkJob?.isActive == true || downloadJob?.isActive == true) return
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

    fun downloadUpdate() {
        val release = when (val current = _state.value) {
            is UpdateState.Available -> current.release
            is UpdateState.Failed -> current.release ?: lastRelease
            else -> lastRelease
        } ?: return

        if (release.apkUrl.isNullOrBlank()) {
            _state.value = UpdateState.Failed(
                message = GitHubReleaseClient.ASSET_MISSING_ERROR,
                release = release,
                kind = UpdateFailureKind.ASSET_MISSING
            )
            return
        }

        if (downloadJob?.isActive == true) return
        checkJob?.cancel()
        lastReadyApk = null
        _state.value = UpdateState.Downloading(
            release = release,
            bytesDownloaded = 0L,
            totalBytes = release.apkSize,
            progressPercent = 0
        )
        downloadJob = scope.launch {
            val downloadResult = downloader.downloadApk(release) { bytes, total, percent ->
                _state.value = UpdateState.Downloading(
                    release = release,
                    bytesDownloaded = bytes,
                    totalBytes = total,
                    progressPercent = percent
                )
            }

            val apkFile = downloadResult.getOrElse { error ->
                val updateErr = error as? UpdateException
                _state.value = UpdateState.Failed(
                    message = updateErr?.message ?: ApkDownloader.DOWNLOAD_FAILED_ERROR,
                    release = release,
                    kind = updateErr?.kind ?: UpdateFailureKind.NETWORK_ERROR
                )
                return@launch
            }

            _state.value = UpdateState.Verifying(release, apkFile)
            val verifyResult = ApkVerifier.verify(context, apkFile, release, packageInspector)
            verifyResult
                .onSuccess { info ->
                    val ready = UpdateState.ReadyToInstall(release, apkFile, info)
                    lastReadyApk = ready
                    _state.value = ready
                }
                .onFailure { error ->
                    runCatching { apkFile.delete() }
                    val updateErr = error as? UpdateException
                    _state.value = UpdateState.Failed(
                        message = updateErr?.message ?: "APK सुरक्षा सत्यापन विफल रहा।",
                        release = release,
                        kind = updateErr?.kind ?: UpdateFailureKind.VERIFICATION_FAILED
                    )
                }
        }
    }

    fun installUpdateNow() {
        val ready = when (val current = _state.value) {
            is UpdateState.ReadyToInstall -> current
            is UpdateState.PermissionRequired -> UpdateState.ReadyToInstall(
                current.release,
                current.apkFile,
                current.verifiedInfo
            )
            is UpdateState.Failed -> current.verifiedReadyApk
            else -> lastReadyApk
        }

        if (ready == null) {
            downloadUpdate()
            return
        }

        if (installJob?.isActive == true) return
        installJob = scope.launch {
            if (!ApkInstaller.canRequestPackageInstalls(context)) {
                _state.value = UpdateState.PermissionRequired(
                    release = ready.release,
                    apkFile = ready.apkFile,
                    verifiedInfo = ready.verifiedInfo
                )
                return@launch
            }
            _state.value = UpdateState.Installing(ready.release)
            when (val outcome = ApkInstaller.installVerifiedApk(context, ready.apkFile, ready.release, packageInspector)) {
                InstallLaunchOutcome.SessionCommitted -> Unit
                InstallLaunchOutcome.PermissionRequired -> {
                    _state.value = UpdateState.PermissionRequired(
                        release = ready.release,
                        apkFile = ready.apkFile,
                        verifiedInfo = ready.verifiedInfo
                    )
                }
                is InstallLaunchOutcome.Failed -> {
                    _state.value = UpdateState.Failed(
                        message = outcome.message,
                        release = ready.release,
                        kind = outcome.kind,
                        verifiedReadyApk = if (outcome.kind == UpdateFailureKind.INSUFFICIENT_STORAGE) ready else null
                    )
                }
            }
        }
    }

    fun refreshInstallPermission() {
        val current = _state.value
        if (current is UpdateState.PermissionRequired && ApkInstaller.canRequestPackageInstalls(context)) {
            _state.value = UpdateState.ReadyToInstall(
                release = current.release,
                apkFile = current.apkFile,
                verifiedInfo = current.verifiedInfo
            )
        }
    }

    fun openUnknownSourcesSettings() {
        ApkInstaller.openUnknownSourcesSettings(context).onFailure {
            _state.value = UpdateState.Failed(
                message = "Unknown Apps इंस्टॉल अनुमति सेटिंग्स नहीं खुल सकी।",
                release = lastRelease,
                kind = UpdateFailureKind.INSTALL_FAILED,
                verifiedReadyApk = lastReadyApk
            )
        }
    }

    /** Opens the official GitHub Releases page in the user's browser / download manager. */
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

    fun cancelActiveDownloadOrDismiss() {
        checkJob?.cancel()
        downloadJob?.cancel()
        installJob?.cancel()
        checkJob = null
        downloadJob = null
        installJob = null
        downloader.cleanupDownloads()
        lastReadyApk = null
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }

    fun dismiss() {
        checkJob?.cancel()
        downloadJob?.cancel()
        installJob?.cancel()
        checkJob = null
        downloadJob = null
        installJob = null
        _state.value = if (client.isConfigured()) UpdateState.Idle else UpdateState.NotConfigured
    }
}
