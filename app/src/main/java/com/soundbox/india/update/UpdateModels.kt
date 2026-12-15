package com.soundbox.india.update

/** Metadata for one published release, parsed from the public GitHub Releases endpoint. */
data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val releasePageUrl: String,
    val apkName: String,
    val apkSize: Long,
    val sha256: String?,
    val apkUrl: String? = null
)

sealed interface UpdateState {

    data object Idle : UpdateState

    /** No GitHub owner/repo was configured at build time. */
    data object NotConfigured : UpdateState

    data object Checking : UpdateState

    data class UpToDate(val currentVersionName: String) : UpdateState

    data class Available(
        val release: ReleaseInfo,
        val installedVersionCode: Int
    ) : UpdateState

    data class Failed(
        val message: String,
        val release: ReleaseInfo? = null
    ) : UpdateState
}

/** A failure whose message is safe to show to the user (no URLs, tokens or row data). */
class UpdateException(message: String) : Exception(message)
