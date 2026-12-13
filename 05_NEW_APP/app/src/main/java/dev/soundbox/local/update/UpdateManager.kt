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
 * Orchestrates one update at a time: metadata check, capped download, checksum and signature
 * verification, then an explicit user-driven hand-off to the system installer.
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
            _state.value = UpdateState.NotConfigured
            return
        }
        if (job?.isActive == true) return
        installable?.delete()
        installable = null
        _state.value = UpdateState.Checking
        job = scope.launch {
            client.fetchLatest()
                .onSuccess { release ->
                    lastRelease = release
                    _state.value = if (UpdateLogic.isNewer(release.versionCode, BuildConfig.VERSION_CODE)) {
                        UpdateState.Available(release, BuildConfig.VERSION_CODE)
                    } else {
                        UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                }
                .onFailure { _state.value = UpdateState.Failed(it.safeMessage()) }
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
                verify(release, file)
            }.onFailure {
                _state.value = UpdateState.Failed(it.safeMessage(), release)
            }
        }
    }

    private suspend fun verify(release: ReleaseInfo, file: File) {
        _state.value = UpdateState.Verifying(release)
        val expected = release.sha256
        if (expected == null) {
            file.delete()
            _state.value = UpdateState.Failed(
                "This release has no SHA-256 checksum, so the download was rejected.",
                release
            )
            return
        }
        val actual = withContext(Dispatchers.IO) { ApkVerifier.sha256(file) }
        if (!actual.equals(expected, ignoreCase = true)) {
            file.delete()
            _state.value = UpdateState.Failed(
                "SHA-256 verification failed. The tampered download was deleted.",
                release
            )
            return
        }
        withContext(Dispatchers.IO) { ApkVerifier.verify(context, file, release) }
            .onSuccess { info ->
                installable = file
                _state.value = UpdateState.ReadyToInstall(
                    release = release,
                    apkPath = file.absolutePath,
                    signerSha256 = info.signerSha256
                )
            }
            .onFailure {
                file.delete()
                _state.value = UpdateState.Failed(it.safeMessage(), release)
            }
    }

    fun install() {
        val file = installable ?: return
        ApkInstaller.install(context, file).onFailure {
            _state.value = UpdateState.Failed(it.safeMessage(), lastRelease)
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

    private fun Throwable.safeMessage(): String =
        (this as? UpdateException)?.message ?: "Update failed. Please try again."
}
