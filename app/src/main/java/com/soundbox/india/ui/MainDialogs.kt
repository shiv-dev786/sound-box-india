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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
                    text = "Verified locally (${summary.formatLabel}, Backup Schema v${summary.schemaVersion}).",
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
                if (summary.staffCount > 0 || summary.customAppCount > 0) {
                    Text(
                        text = "Team: ${summary.staffCount} • Custom Apps: ${summary.customAppCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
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
                    text = "This backup (${summary.formatLabel}, v${summary.schemaVersion}) was verified on your device. Existing records are preserved and duplicates will be skipped inside an atomic database transaction.",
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
                if (summary.staffCount > 0 || summary.customAppCount > 0) {
                    Text(
                        text = "Includes ${summary.staffCount} staff & ${summary.customAppCount} custom app entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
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
internal fun BackupPassphraseCreateDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val errorText = when {
        passphrase.isNotEmpty() && passphrase.length < 6 -> "Passphrase must be at least 6 characters"
        confirm.isNotEmpty() && passphrase != confirm -> "Passphrases do not match"
        else -> null
    }
    val valid = passphrase.length >= 6 && passphrase == confirm

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = "Set Portable Backup Passphrase",
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your backup is encrypted with PBKDF2-HMAC-SHA256 + AES-256-GCM so you can safely restore it on another device. This passphrase is never saved on disk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase (min 6 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_input")
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Confirm Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_passphrase_confirm_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.danger
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val chars = passphrase.toCharArray()
                    passphrase = ""
                    confirm = ""
                    onConfirm(chars)
                },
                modifier = Modifier.testTag("backup_passphrase_save_button")
            ) {
                Text("Encrypt & Save", color = palette.emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                passphrase = ""
                confirm = ""
                onDismiss()
            }) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
internal fun BackupPassphraseUnlockDialog(
    fileName: String,
    errorMessage: String? = null,
    onUnlock: (CharArray) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Text(
                text = "Unlock Portable Backup",
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter the passphrase used when '$fileName' was created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_backup_passphrase_input")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.danger
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = passphrase.isNotEmpty(),
                onClick = {
                    val chars = passphrase.toCharArray()
                    passphrase = ""
                    onUnlock(chars)
                },
                modifier = Modifier.testTag("unlock_backup_confirm_button")
            ) {
                Text("Decrypt", color = palette.emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                passphrase = ""
                onDismiss()
            }) {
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
                        "A newer verified version of Sound Box India is available on the official GitHub Releases page."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                SaffronButton(
                    text = "GitHub Releases खोलें",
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
