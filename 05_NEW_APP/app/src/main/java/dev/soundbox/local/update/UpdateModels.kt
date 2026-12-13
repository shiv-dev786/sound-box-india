package dev.soundbox.local.update

/** Metadata for one published APK release, parsed from the GitHub Releases endpoint. */
data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256: String?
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

    data class Downloading(
        val release: ReleaseInfo,
        val bytes: Long,
        val total: Long
    ) : UpdateState {
        val progress: Float
            get() = if (total <= 0) 0f else (bytes.toFloat() / total).coerceIn(0f, 1f)
    }

    data class Verifying(val release: ReleaseInfo) : UpdateState

    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkPath: String,
        val signerSha256: String
    ) : UpdateState

    data class Failed(
        val message: String,
        val release: ReleaseInfo? = null
    ) : UpdateState
}

/** A failure whose message is safe to show to the user (no URLs, tokens or row data). */
class UpdateException(message: String) : Exception(message)
