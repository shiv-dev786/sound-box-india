package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.domain.Analytics
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.SavedFilesSection
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * Dedicated Backup & Restore screen for local AES-256-GCM backups, duplicate-safe Room restore,
 * and quick PDF/CSV exports stored in Documents/SoundBoxIndia/.
 */
@Composable
fun BackupRestoreScreen(
    transactions: List<Transaction>,
    savedFiles: List<SavedLocalFile>,
    storageSizeLabel: String,
    uiLanguage: UiLanguage,
    use24HourTime: Boolean,
    onBack: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreBackupFile: (SavedLocalFile) -> Unit,
    onExportPdfAll: (periodLabel: String, List<Transaction>) -> Unit,
    onExportCsvAll: (String) -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = uiLanguage == UiLanguage.HINDI
    val latestBackup = remember(savedFiles) {
        savedFiles.firstOrNull { LocalStorageManager.isRestoreBackupFile(it.name) }
    }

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
                    modifier = Modifier.testTag("backup_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "बैकअप और रीस्टोर" else "Backup & Restore",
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
                // Storage Folder Overview Card
                item(key = "backup_folder_card") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.saffronSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = palette.saffron)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Documents/SoundBoxIndia/",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${transactions.size} saved payments • $storageSizeLabel local Room DB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        NeonButton(
                            text = if (isHindiUi) "अभी एन्क्रिप्टेड बैकअप बनाएं" else "Create Encrypted Backup Now",
                            onClick = onBackupNow,
                            icon = Icons.Filled.Backup,
                            containerColor = palette.emeraldBright,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_create_now_button")
                        )

                        Spacer(Modifier.height(10.dp))

                        NeonOutlineButton(
                            text = if (latestBackup != null) {
                                "Restore Latest (${latestBackup.name})"
                            } else {
                                "No Backup Found to Restore"
                            },
                            onClick = { latestBackup?.let(onRestoreBackupFile) },
                            enabled = latestBackup != null,
                            icon = Icons.Filled.Restore,
                            tint = palette.primaryAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_restore_latest_button")
                        )
                    }
                }

                // Quick Export Card
                item(key = "backup_export_card") {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = if (isHindiUi) "पूर्ण डेटा एक्सपोर्ट" else "Quick Ledger Exports",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Export your entire payment history as a PDF statement or CSV spreadsheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonOutlineButton(
                                text = "Export PDF",
                                onClick = { onExportPdfAll("Full Ledger", transactions) },
                                enabled = transactions.isNotEmpty(),
                                icon = Icons.Filled.PictureAsPdf,
                                tint = palette.primaryAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("backup_export_pdf_button")
                            )
                            NeonOutlineButton(
                                text = "Export CSV",
                                onClick = { onExportCsvAll(Analytics.csv(transactions)) },
                                enabled = transactions.isNotEmpty(),
                                icon = Icons.Filled.TableChart,
                                tint = palette.emerald,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("backup_export_csv_button")
                            )
                        }
                    }
                }

                // Saved Local Files & Restore List
                item(key = "backup_saved_files") {
                    SavedFilesSection(
                        files = savedFiles,
                        use24HourTime = use24HourTime,
                        onBackupNow = onBackupNow,
                        onRefresh = onRefreshSavedFiles,
                        onOpenFile = onOpenSavedFile,
                        onRestoreFile = onRestoreBackupFile,
                        onDeleteFile = onDeleteSavedFile
                    )
                }

                item(key = "backup_note") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.infoBg,
                        border = BorderStroke(1.dp, palette.infoBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Duplicate-safe restore: importing an encrypted backup skips any transactions already present in your ledger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.infoText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
