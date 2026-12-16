package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.R
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.PaymentVerificationDisclaimer
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * About Sound Box India screen matching the branded fintech layout:
 * Brand logo hero, version/package/developer table, Changelog, Contact Support, Privacy Policy,
 * Check for Updates, Share App, and thank-you footer pill.
 */
@Composable
fun AboutScreen(
    uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    onBack: () -> Unit,
    onOpenUpdates: () -> Unit = {},
    onShareApp: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = uiLanguage == UiLanguage.HINDI

    var showChangelog by remember { mutableStateOf(false) }
    var showSupport by remember { mutableStateOf(false) }
    var showPolicy by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "Sound Box India के बारे में" else "About Sound Box India",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Brand Identity + Version Metadata Card
                item(key = "about_brand_card") {
                    GlassCard(contentPadding = 18.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = NavyDeep,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier.size(88.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_brand_logo),
                                    contentDescription = "Sound Box India icon",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Sound Box India",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "भारत का अपना पेमेंट साउंड बॉक्स",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.saffron
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = palette.cardBorder)
                        Spacer(Modifier.height(12.dp))

                        AboutMetaRow("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                        AboutMetaRow("Package Name", BuildConfig.APPLICATION_ID)
                        AboutMetaRow("Developer", "Made by Shiv Dev")
                        AboutMetaRow("Storage", "100% Local (Room + Keystore AES-256)")
                    }
                }

                // Links Card
                item(key = "about_links_card") {
                    GlassCard(contentPadding = 6.dp) {
                        AboutLinkRow(
                            icon = Icons.Filled.History,
                            tint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                            title = if (isHindiUi) "चेंजलॉग / नए बदलाव" else "Changelog",
                            onClick = { showChangelog = true },
                            testTag = "about_changelog_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        AboutLinkRow(
                            icon = Icons.Filled.Email,
                            tint = palette.saffron,
                            title = if (isHindiUi) "संपर्क और सहायता" else "Contact Support",
                            onClick = { showSupport = true },
                            testTag = "about_support_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        AboutLinkRow(
                            icon = Icons.Filled.Policy,
                            tint = palette.emeraldBright,
                            title = if (isHindiUi) "प्राइवेसी पॉलिसी" else "Privacy Policy",
                            onClick = { showPolicy = true },
                            testTag = "about_policy_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        AboutLinkRow(
                            icon = Icons.Filled.SystemUpdate,
                            tint = if (palette.isDark) Color(0xFF60A5FA) else NavyDeep,
                            title = if (isHindiUi) "अपडेट जांचें" else "Check for Updates",
                            onClick = onOpenUpdates,
                            testTag = "about_updates_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        AboutLinkRow(
                            icon = Icons.Filled.Share,
                            tint = palette.emerald,
                            title = if (isHindiUi) "ऐप शेयर करें" else "Share App",
                            onClick = onShareApp,
                            testTag = "about_share_row"
                        )
                    }
                }

                item(key = "about_disclaimer") {
                    PaymentVerificationDisclaimer()
                }

                // Bottom Thank-You Navy Pill
                item(key = "about_thank_you") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NavyDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Thank you for using Sound Box India ❤️",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showChangelog) {
        AlertDialog(
            onDismissRequest = { showChangelog = false },
            containerColor = palette.card,
            title = { Text("What's New in v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Text(
                    text = "• Redesigned Indian Fintech Dashboard with Light & Dark themes\n" +
                        "• Dedicated My QR Code standee screen with one-tap copy & print export\n" +
                        "• Bilingual UI (English / हिंदी) + 13 Indian voice languages\n" +
                        "• Multi-period PDF & CSV Reports with Custom Date Range picker\n" +
                        "• Categorized Settings + Safe Loud Mode & Duplicate-Safe Encrypted Restore",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showChangelog = false }) {
                    Text("Close", color = palette.primaryAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSupport) {
        AlertDialog(
            onDismissRequest = { showSupport = false },
            containerColor = palette.card,
            title = { Text("Support & Releases", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Text(
                    text = "Sound Box India is developed by Shiv Dev as a 100% local, offline-first utility. Report issues or verify releases on github.com/shiv-dev786/sound-box-india.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupport = false }) {
                    Text("OK", color = palette.primaryAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPolicy) {
        AlertDialog(
            onDismissRequest = { showPolicy = false },
            containerColor = palette.card,
            title = { Text("Privacy & Security", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Text(
                    text = "Zero login, zero cloud servers, zero ad SDKs, and zero risky SMS permissions. Notifications are parsed on device and stored using Android Keystore AES-256-GCM encryption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicy = false }) {
                    Text("Got it", color = palette.primaryAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun AboutMetaRow(label: String, value: String) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary
        )
    }
}
