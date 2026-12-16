package com.soundbox.india.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.data.EncryptedBackupSummary
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.UpdateState

@Composable
internal fun VerifiedBackupDialog(
    summary: EncryptedBackupSummary,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = "Encrypted Backup Verified ✓",
                fontWeight = FontWeight.Bold,
                color = palette.emerald
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Decrypted locally using your device's Android Keystore AES-256-GCM key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "File: ${summary.fileName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                if (summary.shopName.isNotBlank()) {
                    Text(
                        text = "Shop: ${summary.shopName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = "Payments: ${summary.transactionCount} • Total: ${summary.totalAmountText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryAction
                )
                Text(
                    text = "Saved: ${summary.exportedAtReadable}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = palette.primaryAction, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun RestoreBackupConfirmDialog(
    file: SavedLocalFile,
    summary: EncryptedBackupSummary,
    onConfirm: (SavedLocalFile) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = "Restore Encrypted Backup?",
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "This backup was verified with your device's Keystore AES-256 key. Existing records will be preserved and duplicates will be skipped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "File: ${summary.fileName}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Payments in backup: ${summary.transactionCount} • Total: ${summary.totalAmountText}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.emerald
                )
                Text(
                    text = "Created: ${summary.exportedAtReadable}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(file)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_restore_backup_button")
            ) {
                Text("Restore", color = palette.emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
internal fun UpdateAvailableDialog(
    availableUpdate: UpdateState.Available,
    onInstallNow: () -> Unit,
    onLater: () -> Unit
) {
    val palette = SoundboxTheme.colors
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = palette.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Sound Box India icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "New Update Available!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.emeraldSoft,
                        border = BorderStroke(1.dp, palette.emeraldBorder)
                    ) {
                        Text(
                            text = "v${availableUpdate.release.versionName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.emerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = availableUpdate.release.notes.ifBlank {
                        "A newer version of Sound Box India is ready with the latest improvements."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                SaffronButton(
                    text = "नया अपडेट डाउनलोड करें",
                    onClick = onInstallNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_download_install_button")
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onLater) {
                Text("बाद में", color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
