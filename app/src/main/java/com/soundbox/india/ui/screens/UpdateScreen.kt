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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.InstalledAppVersion
import com.soundbox.india.update.UpdateFailureKind
import com.soundbox.india.update.UpdateLogic
import com.soundbox.india.update.UpdateState

@Composable
fun UpdateScreen(
    state: UpdateState,
    installedVersion: InstalledAppVersion = InstalledAppVersion(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE.toLong()
    ),
    onBack: () -> Unit,
    onCheck: () -> Unit,
    onDownloadUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onOpenUnknownSourcesSettings: () -> Unit = {},
    onRefreshInstallPermission: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onOpenReleasesPage: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors

    val latestVersionLabel = when (state) {
        is UpdateState.Available -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.Downloading -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.Verifying -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.ReadyToInstall -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.PermissionRequired -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.Installing -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.Installed -> "v${state.release.versionName} (Build ${state.release.versionCode})"
        is UpdateState.UpToDate -> state.latestVersionName?.let { name ->
            val code = state.latestVersionCode?.takeIf { it > 0L }
            if (code != null) "v$name (Build $code)" else "v$name"
        } ?: "v${installedVersion.versionName} (Build ${installedVersion.versionCode})"
        is UpdateState.Failed -> state.release?.let { "v${it.versionName} (Build ${it.versionCode})" }
        else -> null
    }

    val statusBadge = when (state) {
        UpdateState.Idle -> "Ready" to palette.primaryAction
        UpdateState.NotConfigured -> "Manual Releases" to palette.saffron
        UpdateState.Checking -> "Checking Updates" to palette.primaryAction
        is UpdateState.UpToDate -> "Already Updated" to palette.emeraldBright
        is UpdateState.Available -> "Update Available" to palette.emeraldBright
        is UpdateState.Downloading -> "Downloading" to palette.primaryAction
        is UpdateState.Verifying -> "Verifying Security" to palette.primaryAction
        is UpdateState.ReadyToInstall -> "Download Complete" to palette.emeraldBright
        is UpdateState.PermissionRequired -> "Permission Required" to palette.saffron
        is UpdateState.Installing -> "Installing" to palette.primaryAction
        is UpdateState.Installed -> "Already Updated" to palette.emeraldBright
        is UpdateState.Failed -> when (state.kind) {
            UpdateFailureKind.NETWORK_ERROR,
            UpdateFailureKind.API_UNAVAILABLE -> "Network Error" to palette.danger
            UpdateFailureKind.VERIFICATION_FAILED,
            UpdateFailureKind.SIGNATURE_MISMATCH -> "Verification Failed" to palette.danger
            UpdateFailureKind.INSUFFICIENT_STORAGE -> "Storage Low" to palette.danger
            UpdateFailureKind.ASSET_MISSING -> "APK Unavailable" to palette.saffron
            UpdateFailureKind.USER_CANCELLED -> "Cancelled" to palette.saffron
            UpdateFailureKind.INSTALL_FAILED -> "Install Failed" to palette.danger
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
                    subtitle = "आधिकारिक GitHub अपडेट और सुरक्षा सत्यापन",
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
                                text = "v${installedVersion.versionName} (Build ${installedVersion.versionCode})",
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
                            detail = "आधिकारिक GitHub Releases (${BuildConfig.UPDATE_GITHUB_OWNER}/${BuildConfig.UPDATE_GITHUB_REPO}) से नया अपडेट और SHA-256 सत्यापन जांचें।",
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
                                text = "GitHub Releases पेज खोलें",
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
                                append("नया वर्ज़न (Build ${current.release.versionCode}) डाउनलोड के लिए तैयार है")
                                if (current.release.apkSize > 0L) {
                                    append(" • आकार: ${UpdateLogic.formatBytes(current.release.apkSize)}")
                                }
                                append("। आपका मौजूदा डेटा और लेनदेन रिकॉर्ड सुरक्षित रहेंगे।")
                            },
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.Download
                        ) {
                            if (current.release.notes.isNotBlank()) {
                                ReleaseNotes(current.release.notes)
                                Spacer(Modifier.height(12.dp))
                            }
                            NeonButton(
                                text = "नया अपडेट डाउनलोड करें",
                                onClick = onDownloadUpdate,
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
                            title = "Downloading… (${current.progressPercent}%)",
                            detail = if (current.totalBytes > 0L) {
                                "${UpdateLogic.formatBytes(current.bytesDownloaded)} / ${UpdateLogic.formatBytes(current.totalBytes)} डाउनलोड हो चुका है"
                            } else {
                                "${UpdateLogic.formatBytes(current.bytesDownloaded)} डाउनलोड हो चुका है…"
                            },
                            accent = palette.primaryAction,
                            busy = true
                        ) {
                            val progress = (current.progressPercent / 100f).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .testTag("update_download_progress_bar"),
                                color = palette.emeraldBright,
                                trackColor = palette.cardBorder
                            )
                            Spacer(Modifier.height(12.dp))
                            NeonOutlineButton(
                                text = "डाउनलोड रद्द करें",
                                onClick = onCancelDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_cancel_download_button")
                            )
                        }

                        is UpdateState.Verifying -> StatusCard(
                            title = "Verifying APK Security…",
                            detail = "SHA-256 चेकसम, पैकेज नाम, वर्ज़न कोड और साइनिंग सर्टिफिकेट सत्यापित किया जा रहा है।",
                            accent = palette.primaryAction,
                            busy = true
                        ) {}

                        is UpdateState.ReadyToInstall -> StatusCard(
                            title = "Download Complete ✓",
                            detail = "डाउनलोड और सुरक्षा सत्यापन पूरा हो गया है। अपडेट करने पर आपका सारा डेटा, QR और सेटिंग्स सुरक्षित रहेंगी।",
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.VerifiedUser
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.emeraldSoft,
                                border = BorderStroke(1.dp, palette.emeraldBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Verified Package: ${current.verifiedInfo.packageName} (Build ${current.verifiedInfo.versionCode})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.emerald
                                    )
                                    Text(
                                        text = "SHA-256: ${current.verifiedInfo.fileSha256.take(16)}… • Signing key matched ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            NeonButton(
                                text = "इंस्टॉल करें",
                                onClick = onInstallUpdate,
                                icon = Icons.Filled.InstallMobile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_install_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "बाद में",
                                onClick = onCancelDownload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.PermissionRequired -> StatusCard(
                            title = "इंस्टॉल अनुमति आवश्यक है",
                            detail = "सत्यापित अपडेट इंस्टॉल करने के लिए Android की 'Install unknown apps' सेटिंग में Sound Box India को अनुमति दें, फिर 'इंस्टॉल करें' दबाएं।",
                            accent = palette.saffron,
                            statusIcon = Icons.Filled.Settings
                        ) {
                            NeonButton(
                                text = "सेटिंग्स खोलें",
                                onClick = onOpenUnknownSourcesSettings,
                                icon = Icons.Filled.Settings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_open_unknown_sources_button")
                            )
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = "इंस्टॉल करें",
                                onClick = {
                                    onRefreshInstallPermission()
                                    onInstallUpdate()
                                },
                                icon = Icons.Filled.InstallMobile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_screen_install_button")
                            )
                        }

                        is UpdateState.Installing -> StatusCard(
                            title = "Installing Update…",
                            detail = "कृपया Android सिस्टम इंस्टॉल संवाद (Confirm Update) में 'Update / Install' पर टैप करें।",
                            accent = palette.primaryAction,
                            busy = true
                        ) {}

                        is UpdateState.Installed -> StatusCard(
                            title = "अपडेट पूरा हुआ ✓",
                            detail = "Sound Box India v${current.release.versionName} इंस्टॉल हो गया है।",
                            accent = palette.emeraldBright,
                            statusIcon = Icons.Filled.CheckCircle
                        ) {
                            NeonOutlineButton(
                                text = "अपडेट चेक करें",
                                onClick = onCheck,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        is UpdateState.Failed -> {
                            val title = when (current.kind) {
                                UpdateFailureKind.NETWORK_ERROR,
                                UpdateFailureKind.API_UNAVAILABLE -> "Network Error"
                                UpdateFailureKind.VERIFICATION_FAILED,
                                UpdateFailureKind.SIGNATURE_MISMATCH -> "Verification Failed"
                                UpdateFailureKind.INSUFFICIENT_STORAGE -> "पर्याप्त स्टोरेज नहीं है"
                                UpdateFailureKind.ASSET_MISSING -> "APK फ़ाइल उपलब्ध नहीं है"
                                UpdateFailureKind.USER_CANCELLED -> "इंस्टॉलेशन रद्द किया गया"
                                UpdateFailureKind.INSTALL_FAILED -> "इंस्टॉल त्रुटि"
                            }
                            val accentColor = if (current.kind == UpdateFailureKind.USER_CANCELLED || current.kind == UpdateFailureKind.ASSET_MISSING) {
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
                                val ready = current.verifiedReadyApk
                                if (ready != null) {
                                    NeonButton(
                                        text = "इंस्टॉल करें",
                                        onClick = onInstallUpdate,
                                        icon = Icons.Filled.InstallMobile,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("update_screen_install_button")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                } else if (current.release != null && !current.release.apkUrl.isNullOrBlank() &&
                                    current.kind != UpdateFailureKind.VERIFICATION_FAILED &&
                                    current.kind != UpdateFailureKind.SIGNATURE_MISMATCH
                                ) {
                                    NeonButton(
                                        text = "नया अपडेट डाउनलोड करें",
                                        onClick = onDownloadUpdate,
                                        icon = Icons.Filled.Download,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("update_screen_download_button")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                } else {
                                    NeonButton(
                                        text = "अपडेट चेक करें",
                                        onClick = onCheck,
                                        icon = Icons.Filled.Refresh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("update_screen_check_button")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                NeonOutlineButton(
                                    text = "GitHub Releases पेज खोलें",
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
                            text = "सुरक्षित GitHub अपडेट: केवल HTTPS आधिकारिक GitHub Releases से डाउनलोड, SHA-256 चेकसम, पैकेज नाम, उच्च versionCode और ऐप साइनिंग सर्टिफिकेट सत्यापन के बाद ही सिस्टम प्रॉम्प्ट से इंस्टॉल किया जाता है।",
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
