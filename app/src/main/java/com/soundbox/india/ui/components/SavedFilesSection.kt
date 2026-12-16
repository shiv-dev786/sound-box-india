package com.soundbox.india.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * In-App Local File Manager card displaying 100% offline backups & reports stored inside
 * `Internal Storage > Documents > SoundBoxIndia`.
 */
@Composable
fun SavedFilesSection(
    files: List<SavedLocalFile>,
    onBackupNow: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFile: (SavedLocalFile) -> Unit,
    onDeleteFile: (SavedLocalFile) -> Unit,
    modifier: Modifier = Modifier,
    use24HourTime: Boolean = false,
    onRestoreFile: ((SavedLocalFile) -> Unit)? = null
) {
    val palette = SoundboxTheme.colors
    var pendingDelete by remember { mutableStateOf<SavedLocalFile?>(null) }

    GlassCard(
        modifier = modifier,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.emeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = palette.emerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Saved Files / लोकल स्टोरेज फ़ाइलें",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "100% Offline • AES-256 Encrypted Backups",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.emerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("saved_files_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh saved files",
                    tint = palette.infoText
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.infoBg,
            border = BorderStroke(1.dp, palette.infoBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = palette.infoText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = LocalStorageManager.DISPLAY_PATH,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.infoText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        NeonButton(
            text = "Encrypted Backup Now / एन्क्रिप्टेड बैकअप",
            onClick = onBackupNow,
            icon = Icons.Filled.Lock,
            containerColor = palette.primaryAction,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("saved_files_backup_now_button")
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = palette.cardBorder)
        Spacer(Modifier.height(10.dp))

        if (files.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceMuted,
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No local files saved yet",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Tap 'Backup Now' or export a PDF/CSV report to create files in Documents/SoundBoxIndia/ on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            Text(
                text = "${files.size} file${if (files.size == 1) "" else "s"} in folder",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary
            )
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEach { file ->
                    SavedFileRow(
                        file = file,
                        use24HourTime = use24HourTime,
                        onOpen = { onOpenFile(file) },
                        onRestore = if (
                            onRestoreFile != null &&
                            file.name.endsWith(".enc", ignoreCase = true) &&
                            !LocalStorageManager.isEncryptedExport(file.name)
                        ) {
                            { onRestoreFile(file) }
                        } else null,
                        onDelete = { pendingDelete = file }
                    )
                }
            }
        }
    }

    pendingDelete?.let { file ->
        ConfirmDialog(
            title = "Delete local file?",
            message = "Remove '${file.name}' from Documents/SoundBoxIndia/? This deletes only the exported file from phone storage.",
            confirmLabel = "Delete",
            onConfirm = { onDeleteFile(file) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun SavedFileRow(
    file: SavedLocalFile,
    use24HourTime: Boolean,
    onOpen: () -> Unit,
    onRestore: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val palette = SoundboxTheme.colors
    val isEnc = file.name.endsWith(".enc", ignoreCase = true)
    val isPdf = file.name.endsWith(".pdf", ignoreCase = true)
    val isCsv = file.name.endsWith(".csv", ignoreCase = true)
    val icon = when {
        isEnc -> Icons.Filled.Lock
        isPdf -> Icons.Filled.PictureAsPdf
        isCsv -> Icons.Filled.TableChart
        else -> Icons.Filled.Description
    }
    val tint = when {
        isEnc -> palette.emerald
        isPdf -> palette.danger
        isCsv -> RoyalBlue
        else -> palette.emerald
    }
    val badgeBg = when {
        isEnc -> palette.emeraldSoft
        isPdf -> palette.dangerSoft
        isCsv -> palette.infoBg
        else -> palette.emeraldSoft
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceMuted,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.dateTime(file.modifiedMs, use24HourTime)} • ${LocalStorageManager.formatFileSize(file.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            if (onRestore != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.infoBg,
                    border = BorderStroke(1.dp, palette.infoBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRestore)
                        .testTag("restore_file_${file.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = "Restore backup",
                            tint = palette.infoText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Restore",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.infoText
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.emeraldSoft,
                border = BorderStroke(1.dp, palette.emeraldBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpen)
                    .testTag("open_file_${file.name}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open file",
                        tint = palette.emerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isEnc) "Verify" else "View",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.emerald
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.dangerSoft,
                border = BorderStroke(1.dp, palette.dangerBorder),
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDelete)
                    .testTag("delete_file_${file.name}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete file",
                        tint = palette.danger,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
