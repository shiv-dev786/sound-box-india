package com.soundbox.india.update

import java.io.File

/** Runtime version read from Android PackageManager (`PackageInfoCompat.getLongVersionCode`). */
data class InstalledAppVersion(
    val versionName: String,
    val versionCode: Long
)

/** Optional `update.json` asset attached to a GitHub Release. */
data class UpdateManifest(
    val versionName: String,
    val versionCode: Long,
    val apkUrl: String,
    val sha256: String,
    val releaseNotes: String,
    val mandatory: Boolean = false
)

/** Metadata for one published stable release, parsed from `update.json` or GitHub Releases API. */
data class ReleaseInfo(
    val versionCode: Long,
    val versionName: String,
    val notes: String,
    val releasePageUrl: String,
    val apkName: String,
    val apkSize: Long,
    val sha256: String?,
    val apkUrl: String? = null,
    val mandatory: Boolean = false
)

enum class UpdateFailureKind {
    NETWORK_ERROR,
    API_UNAVAILABLE,
    ASSET_MISSING,
    INSUFFICIENT_STORAGE,
    VERIFICATION_FAILED,
    SIGNATURE_MISMATCH,
    USER_CANCELLED,
    INSTALL_FAILED
}

sealed interface UpdateState {

    data object Idle : UpdateState

    /** No GitHub owner/repo was configured at build time. */
    data object NotConfigured : UpdateState

    data object Checking : UpdateState

    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Long = 0L,
        val latestVersionName: String? = null,
        val latestVersionCode: Long? = null
    ) : UpdateState

    data class Available(
        val release: ReleaseInfo,
        val installedVersionCode: Long,
        val installedVersionName: String = ""
    ) : UpdateState

    data class Downloading(
        val release: ReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : UpdateState

    data class Verifying(
        val release: ReleaseInfo,
        val apkFile: File
    ) : UpdateState

    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFile: File,
        val verifiedInfo: ApkVerifier.ApkInfo
    ) : UpdateState

    data class PermissionRequired(
        val release: ReleaseInfo,
        val apkFile: File,
        val verifiedInfo: ApkVerifier.ApkInfo
    ) : UpdateState

    data class Installing(
        val release: ReleaseInfo
    ) : UpdateState

    data class Installed(
        val release: ReleaseInfo
    ) : UpdateState

    data class Failed(
        val message: String,
        val release: ReleaseInfo? = null,
        val kind: UpdateFailureKind = UpdateFailureKind.NETWORK_ERROR,
        val verifiedReadyApk: ReadyToInstall? = null
    ) : UpdateState
}

/** A failure whose message is safe to show to the user (no secrets, tokens, or personal data). */
class UpdateException(
    message: String,
    val kind: UpdateFailureKind = UpdateFailureKind.NETWORK_ERROR,
    cause: Throwable? = null
) : Exception(message, cause)
