package dev.soundbox.local.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.soundbox.local.BuildConfig
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.LabeledValue
import dev.soundbox.local.ui.components.NeonButton
import dev.soundbox.local.ui.components.NeonHeader
import dev.soundbox.local.ui.components.NeonOutlineButton
import dev.soundbox.local.ui.components.NeonProgress
import dev.soundbox.local.ui.theme.ElectricBlue
import dev.soundbox.local.ui.theme.ErrorPink
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.SuccessMint
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary
import dev.soundbox.local.ui.theme.WarningAmber
import dev.soundbox.local.update.UpdateLogic
import dev.soundbox.local.update.UpdateState

@Composable
fun UpdateScreen(
    state: UpdateState,
    installAllowed: Boolean,
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Check update",
                subtitle = "Signed APK from GitHub Releases",
                onBack = onBack
            )
        }

        item {
            GlassCard {
                Text(
                    text = "Installed version",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sound Box India ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "versionCode ${BuildConfig.VERSION_CODE}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "update-state"
            ) { current ->
                when (current) {
                    UpdateState.Idle -> StatusCard(
                        title = "Check for a new release",
                        detail = "The updater contacts only the configured GitHub Releases endpoint.",
                        accent = NeonCyan
                    ) {
                        NeonButton(
                            text = "Check for updates",
                            onClick = onCheck,
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UpdateState.NotConfigured -> StatusCard(
                        title = "Update channel not configured",
                        detail = "No GitHub owner/repository was set at build time. Set " +
                            "soundbox.update.githubOwner and soundbox.update.githubRepo in " +
                            "gradle.properties, then rebuild. No URL is guessed at runtime.",
                        accent = WarningAmber
                    ) {
                        NeonOutlineButton(
                            text = "Check again",
                            onClick = onCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UpdateState.Checking -> StatusCard(
                        title = "Checking GitHub Releases…",
                        detail = "Comparing the latest versionCode with the installed one.",
                        accent = NeonCyan,
                        busy = true
                    ) {}

                    is UpdateState.UpToDate -> StatusCard(
                        title = "You are up to date",
                        detail = "Installed version ${current.currentVersionName} " +
                            "(${BuildConfig.VERSION_CODE}) is the latest release.",
                        accent = SuccessMint,
                        icon = true
                    ) {
                        NeonOutlineButton(
                            text = "Check again",
                            onClick = onCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateState.Available -> StatusCard(
                        title = "Version ${current.release.versionName} available",
                        detail = "versionCode ${current.release.versionCode} · " +
                            UpdateLogic.formatBytes(current.release.apkSize) +
                            " · installed ${current.installedVersionCode}",
                        accent = ElectricBlue
                    ) {
                        if (current.release.notes.isNotBlank()) {
                            ReleaseNotes(current.release.notes)
                            Spacer(Modifier.height(12.dp))
                        }
                        if (current.release.sha256 == null) {
                            Text(
                                text = "This release publishes no SHA-256 checksum, so the " +
                                    "download will be rejected.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorPink
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        NeonButton(
                            text = "Download & verify",
                            onClick = onDownload,
                            enabled = current.release.sha256 != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateState.Downloading -> StatusCard(
                        title = "Downloading update…",
                        detail = "${UpdateLogic.formatBytes(current.bytes)} of " +
                            "${UpdateLogic.formatBytes(current.total)}",
                        accent = NeonCyan
                    ) {
                        NeonProgress(progress = current.progress)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${(current.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }

                    is UpdateState.Verifying -> StatusCard(
                        title = "Verifying download…",
                        detail = "Checking SHA-256, package name, versionCode and the APK " +
                            "signing certificate.",
                        accent = ElectricBlue,
                        busy = true
                    ) {}

                    is UpdateState.ReadyToInstall -> StatusCard(
                        title = "Verified · ready to install",
                        detail = "Version ${current.release.versionName} " +
                            "(${current.release.versionCode}) passed all checks.",
                        accent = SuccessMint,
                        icon = true
                    ) {
                        LabeledValue("Signer SHA-256", current.signerSha256.take(16) + "…")
                        Spacer(Modifier.height(12.dp))
                        if (!installAllowed) {
                            Text(
                                text = "Android needs permission to install updates from this app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "Allow installs",
                                onClick = onOpenInstallSettings,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        NeonButton(
                            text = "Open installer",
                            onClick = onInstall,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = "Dismiss",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateState.Failed -> StatusCard(
                        title = "Update failed",
                        detail = current.message,
                        accent = ErrorPink,
                        icon = true
                    ) {
                        NeonButton(
                            text = "Try again",
                            onClick = onCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = "Dismiss",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            GlassCard(glow = ElectricBlue, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = WarningAmber)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "The updater never installs silently. Android's official " +
                            "package installer always asks you to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            Text(
                text = "Update checks contact GitHub over HTTPS only. No account, payment data " +
                    "or notification content is sent. A release must publish an APK, a " +
                    "versionCode and a SHA-256 checksum.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    detail: String,
    accent: androidx.compose.ui.graphics.Color,
    busy: Boolean = false,
    icon: Boolean = false,
    content: @Composable () -> Unit
) {
    GlassCard(glow = accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.width(22.dp).height(22.dp),
                    strokeWidth = 2.dp,
                    color = accent
                )
            } else if (icon) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun ReleaseNotes(notes: String) {
    Column {
        Text(
            text = "RELEASE NOTES",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = notes,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
        )
    }
}
