package com.soundbox.india.ui.screens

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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.theme.ElectricBlue
import com.soundbox.india.ui.theme.ErrorPink
import com.soundbox.india.ui.theme.NeonCyan
import com.soundbox.india.ui.theme.SuccessMint
import com.soundbox.india.ui.theme.TextPrimary
import com.soundbox.india.ui.theme.TextSecondary
import com.soundbox.india.ui.theme.WarningAmber
import com.soundbox.india.update.UpdateLogic
import com.soundbox.india.update.UpdateState

@Composable
fun UpdateScreen(
    state: UpdateState,
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onInstallUpdate: () -> Unit = {},
    onOpenReleasesPage: () -> Unit,
    onDismiss: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Check for Updates",
                subtitle = "ऐप अपडेट चेक करें",
                onBack = onBack
            )
        }

        item {
            GlassCard {
                Text(
                    text = "Current Version / वर्तमान वर्ज़न",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Sound Box India v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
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
                        title = "App Updates",
                        detail = "Check if a newer version of Sound Box India is available on the official GitHub Releases page.",
                        accent = NeonCyan
                    ) {
                        NeonButton(
                            text = "Check for Update",
                            onClick = onCheck,
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_screen_check_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = "Open Official Releases Page",
                            onClick = onOpenReleasesPage,
                            icon = Icons.Filled.Download,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_screen_open_releases_button")
                        )
                    }

                    UpdateState.NotConfigured -> StatusCard(
                        title = "Updates",
                        detail = "Open the official GitHub Releases page in your browser to download the latest version.",
                        accent = WarningAmber
                    ) {
                        NeonButton(
                            text = "Open Official Releases Page",
                            onClick = onOpenReleasesPage,
                            icon = Icons.Filled.Download,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    UpdateState.Checking -> StatusCard(
                        title = "Checking for updates…",
                        detail = "Please wait a moment while we check for the latest release.",
                        accent = NeonCyan,
                        busy = true
                    ) {}

                    is UpdateState.UpToDate -> StatusCard(
                        title = "You are using the latest version of Sound Box India ✓",
                        detail = "Installed version: v${current.currentVersionName}",
                        accent = SuccessMint,
                        icon = true
                    ) {
                        NeonOutlineButton(
                            text = "Check Again",
                            onClick = onCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateState.Available -> StatusCard(
                        title = "New Update Available! (v${current.release.versionName})",
                        detail = if (current.release.apkSize > 0L) {
                            "Download size: ${UpdateLogic.formatBytes(current.release.apkSize)} • Opens official GitHub Releases in browser"
                        } else {
                            "A new version of Sound Box India is ready to download from the official GitHub Releases page."
                        },
                        accent = ElectricBlue
                    ) {
                        if (current.release.notes.isNotBlank()) {
                            ReleaseNotes(current.release.notes)
                            Spacer(Modifier.height(12.dp))
                        }
                        NeonButton(
                            text = "Install update now",
                            onClick = onInstallUpdate,
                            icon = Icons.Filled.Download,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_screen_download_button")
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = "Later",
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is UpdateState.Failed -> StatusCard(
                        title = "Update Check Failed",
                        detail = current.message,
                        accent = ErrorPink,
                        icon = true
                    ) {
                        NeonButton(
                            text = "Check Again",
                            onClick = onCheck,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonOutlineButton(
                            text = "Open Official Releases Page",
                            onClick = onOpenReleasesPage,
                            icon = Icons.Filled.Download,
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
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = SuccessMint)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Play Protect-safe updates: this app never requests install permissions or sideloads APKs in the background. Updates open directly in your browser from the official GitHub Releases page.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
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
            text = "WHAT'S NEW",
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
