package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.InstalledAppVersion
import com.soundbox.india.update.ReleaseInfo
import com.soundbox.india.update.UpdateFailureKind
import com.soundbox.india.update.UpdateLogic
import com.soundbox.india.update.UpdateState
import java.io.File

@Composable
fun UpdateScreen(
    state: UpdateState,
    installedVersion: InstalledAppVersion = InstalledAppVersion(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE.toLong()
    ),
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onStartDownload: (ReleaseInfo) -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onInstallApk: (File) -> Unit = {},
    onOpenReleasesPage: () -> Unit,
    onDismiss: () -> Unit,
    networkStatus: NetworkStatus = NetworkStatus(isOnline = true, transportLabel = "Online"),
    offlineModeOnly: Boolean = false
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors

    val latestVersionLabel = when (state) {
        is UpdateState.Available -> "v${state.release.versionName}"
        is UpdateState.Downloading -> "v${state.release.versionName}"
        is UpdateState.ReadyToInstall -> "v${state.release.versionName}"
        is UpdateState.UpToDate -> state.latestVersionName?.let { name -> "v$name" }
            ?: "v${installedVersion.versionName}"
        is UpdateState.Failed -> state.release?.let { "v${it.versionName}" }
        else -> null
    }

    val statusBadge = when (state) {
        UpdateState.Idle -> "Ready" to palette.primaryAction
        UpdateState.NotConfigured -> "Manual Releases" to palette.saffron
        UpdateState.Checking -> "Checking Updates" to palette.primaryAction
        is UpdateState.UpToDate -> "Already Updated" to palette.emeraldBright
        is UpdateState.Available -> "Update Available" to palette.emeraldBright
        is UpdateState.Downloading -> "Downloading..." to palette.primaryAction
        is UpdateState.ReadyToInstall -> "Update Ready" to palette.emeraldBright
        is UpdateState.Failed -> when (state.kind) {
            UpdateFailureKind.NETWORK_ERROR,
            UpdateFailureKind.API_UNAVAILABLE -> "Network Error" to palette.danger
            UpdateFailureKind.VERIFICATION_FAILED -> "Verification Failed" to palette.danger
            UpdateFailureKind.ASSET_MISSING -> "Release Pending" to palette.saffron
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("update_center_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                NeonHeader(
                    title = "Sound Box India Update Center",
                    subtitle = "सुरक्षित इन-ऐप अपडेट, डाउनलोड और SHA-256 सत्यापन",
                    onBack = onBack
                )
            }

            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Installed Version / वर्तमान वर्ज़न",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "v${installedVersion.versionName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                modifier = Modifier.testTag("update_installed_version_text")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusBadge.second.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusBadge.second.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = statusBadge.first,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusBadge.second,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("update_status_badge")
                            )
                        }
                    }

                    if (latestVersionLabel != null) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = palette.cardBorder)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Latest GitHub Release / नवीनतम वर्ज़न",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = latestVersionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.testTag("update_latest_version_text")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = palette.cardBorder)
                    Spacer(Modifier.height(8.dp))
                    val isOfflineEffective = offlineModeOnly || !networkStatus.isOnline
                    Text(
                        text = when {
                            offlineModeOnly -> "Strict Offline Mode enabled — all update network requests are blocked. Core voice alerts continue offline."
                            !networkStatus.isOnline -> "Device is currently Offline — all payment voice alerts and local storage work normally without internet."
                            else -> "Connection: ${networkStatus.transportLabel} (network used only when you tap Check Updates)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOfflineEffective) palette.saffron else palette.emerald,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("update_network_status_text")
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
                            title = "अपडेट जांचने के लिए तैयार",
                            detail = "आधिकारिक GitHub Releases (${BuildConfig.UPDATE_GITHUB_OWNER}/${BuildConfig.UPDATE_GITHUB_REPO}) से नया अपडेट और SHA-256 सत्यापन विवरण जांचें।",
                            accent = palette.primaryAction,
                            statusIcon = Icons.Filled.Refresh
                        ) {
                            NeonButton(
                                text = "अपडेट चेक करें",
                                onClick = onCheck,
                                icon = Icons.Filled.Refresh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_check_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "GitHub Releases पेज देखें",
                                onClick = onOpenReleasesPage,
                                icon = Icons.Filled.Download,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_open_releases_button")
                            )
                        }

                        UpdateState.NotConfigured -> StatusCard(
                            title = "GitHub Releases पेज",
                            detail = "ब्राउज़र में आधिकारिक GitHub Releases पेज खोलकर नवीनतम वर्ज़न देखें।",
                            accent = palette.saffron,
                            statusIcon = Icons.Filled.Download
                        ) {
                            NeonButton(
                                text = "GitHub Releases पेज खोलें",
                                onClick = onOpenReleasesPage,
                                icon = Icons.Filled.Download,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        UpdateState.Checking -> StatusCard(
                            title = "Checking Updates…",
                            detail = "GitHub Releases और update.json मैनिफेस्ट की जांच हो रही है। कृपया प्रतीक्षा करें।",
                            accent = palette.primaryAction,
                            busy = true
                        ) {}

                        is UpdateState.UpToDate -> StatusCard(
                            title = "Already Updated ✓",
                            detail = "आप पहले से Sound Box India का नवीनतम वर्ज़न (v${current.currentVersionName}) उपयोग कर रहे हैं। आपका सारा स्थानीय डेटा सुरक्षित है।",
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.CheckCircle
                        ) {
                            NeonButton(
                                text = "अपडेट चेक करें",
                                onClick = onCheck,
                                icon = Icons.Filled.Refresh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_check_button")
                            )
                        }

                        is UpdateState.Available -> StatusCard(
                            title = "Update Available: v${current.release.versionName}",
                            detail = buildString {
                                append("नया वर्ज़न v${current.release.versionName} उपलब्ध है")
                                if (current.release.apkSize > 0L) {
                                    append(" • आकार: ${UpdateLogic.formatBytes(current.release.apkSize)}")
                                }
                                append("। आप ऐप के अंदर ही सुरक्षित रूप से अपडेट डाउनलोड और इंस्टॉल कर सकते हैं।")
                            },
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.Download
                        ) {
                            if (current.release.notes.isNotBlank()) {
                                ReleaseNotes(current.release.notes)
                                Spacer(Modifier.height(10.dp))
                            }
                            current.release.sha256?.takeIf { it.isNotBlank() }?.let { digest ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.emeraldSoft,
                                    border = BorderStroke(1.dp, palette.emeraldBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Release SHA-256: ${digest.take(24)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.emerald,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                            NeonButton(
                                text = "नया अपडेट डाउनलोड करें",
                                onClick = { onStartDownload(current.release) },
                                icon = Icons.Filled.Download,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_download_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "बाद में",
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.Downloading -> StatusCard(
                            title = "Downloading v${current.release.versionName}…",
                            detail = "APK डाउनलोड हो रहा है: ${current.progressPercent}% (${UpdateLogic.formatBytes(current.downloadedBytes)} / ${UpdateLogic.formatBytes(current.totalBytes)})",
                            accent = palette.primaryAction,
                            busy = true
                        ) {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { current.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = palette.primaryAction,
                                trackColor = palette.cardBorder
                            )
                            Spacer(Modifier.height(14.dp))
                            NeonOutlineButton(
                                text = "डाउनलोड रद्द करें",
                                onClick = onCancelDownload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.ReadyToInstall -> StatusCard(
                            title = "Update Ready: v${current.release.versionName} ✓",
                            detail = "अपडेट सफलतापूर्वक डाउनलोड और SHA-256 सत्यापित हो गया है। नीचे दिए गए बटन से इंस्टॉल करें।",
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.CheckCircle
                        ) {
                            if (current.release.notes.isNotBlank()) {
                                ReleaseNotes(current.release.notes)
                                Spacer(Modifier.height(10.dp))
                            }
                            NeonButton(
                                text = "अभी इंस्टॉल करें (Install Now)",
                                onClick = { onInstallApk(current.apkFile) },
                                icon = Icons.Filled.Download,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_install_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "बाद में",
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.Failed -> {
                            val title = when (current.kind) {
                                UpdateFailureKind.NETWORK_ERROR,
                                UpdateFailureKind.API_UNAVAILABLE -> "Network Error"
                                UpdateFailureKind.VERIFICATION_FAILED -> "Verification Failed"
                                UpdateFailureKind.ASSET_MISSING -> "Release Pending"
                            }
                            val accentColor = if (current.kind == UpdateFailureKind.ASSET_MISSING) {
                                palette.saffron
                            } else {
                                palette.danger
                            }
                            val errIcon = if (current.kind == UpdateFailureKind.NETWORK_ERROR || current.kind == UpdateFailureKind.API_UNAVAILABLE) {
                                Icons.Filled.WifiOff
                            } else {
                                Icons.Filled.ErrorOutline
                            }

                            StatusCard(
                                title = title,
                                detail = current.message,
                                accent = accentColor,
                                statusIcon = errIcon
                            ) {
                                NeonButton(
                                    text = "अपडेट चेक करें",
                                    onClick = onCheck,
                                    icon = Icons.Filled.Refresh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("update_screen_check_button")
                                )
                                Spacer(Modifier.height(8.dp))
                                NeonOutlineButton(
                                    text = "GitHub Releases पेज देखें",
                                    onClick = onOpenReleasesPage,
                                    icon = Icons.Filled.Download,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                NeonOutlineButton(
                                    text = "बंद करें",
                                    onClick = onDismiss,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Update Security Shield",
                            tint = palette.emeraldBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "सुरक्षित इन-ऐप अपडेट: APK सीधे ऐप के अंदर डाउनलोड होता है, SHA-256 चेकसम से सत्यापित होता है, और आधिकारिक Android PackageInstaller द्वारा इंस्टॉल होता है। आपके सभी लेनदेन और डेटा पूरी तरह सुरक्षित रहते हैं।",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    detail: String,
    accent: Color,
    busy: Boolean = false,
    statusIcon: ImageVector? = null,
    content: @Composable () -> Unit
) {
    val palette = SoundboxTheme.colors
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = accent
                )
                Spacer(Modifier.width(10.dp))
            } else if (statusIcon != null) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun ReleaseNotes(notes: String) {
    val palette = SoundboxTheme.colors
    Column {
        Text(
            text = "WHAT'S NEW / नए बदलाव",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = notes,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState())
        )
    }
}
