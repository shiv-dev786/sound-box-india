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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.DangerBorder
import com.soundbox.india.ui.theme.DangerRed
import com.soundbox.india.ui.theme.DangerSoft
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.InfoBlueBorder
import com.soundbox.india.ui.theme.InfoBlueText
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary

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
    modifier: Modifier = Modifier
) {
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
                        .background(EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Saved Files / लोकल स्टोरेज फ़ाइलें",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                    Text(
                        text = "100% Offline • AES-256 Encrypted Backups",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGreen,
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
                    tint = RoyalBlue
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Exact visible phone storage folder path badge
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = InfoBlueBg,
            border = BorderStroke(1.dp, InfoBlueBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = InfoBlueText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = LocalStorageManager.DISPLAY_PATH,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InfoBlueText,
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
            containerColor = NavyDeep,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("saved_files_backup_now_button")
        )

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(Modifier.height(10.dp))

        if (files.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OffWhiteBg,
                border = BorderStroke(1.dp, CardBorder),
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
                        color = SlatePrimary
                    )
                    Text(
                        text = "Tap 'Backup Now' or export a PDF/CSV report to create files in Documents/SoundBoxIndia/ on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }
        } else {
            Text(
                text = "${files.size} file${if (files.size == 1) "" else "s"} in folder",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = SlateSecondary
            )
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                files.forEach { file ->
                    SavedFileRow(
                        file = file,
                        onOpen = { onOpenFile(file) },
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
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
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
        isEnc -> EmeraldGreen
        isPdf -> DangerRed
        isCsv -> RoyalBlue
        else -> EmeraldGreen
    }
    val badgeBg = when {
        isEnc -> EmeraldSoft
        isPdf -> DangerSoft
        isCsv -> InfoBlueBg
        else -> EmeraldSoft
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = OffWhiteBg,
        border = BorderStroke(1.dp, CardBorder),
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
                    color = SlatePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.dateTime(file.modifiedMs)} • ${LocalStorageManager.formatFileSize(file.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldSoft,
                border = BorderStroke(1.dp, EmeraldBorder),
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
                        tint = EmeraldGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isEnc) "Verify" else "View",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGreen
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DangerSoft,
                border = BorderStroke(1.dp, DangerBorder),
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
                        tint = DangerRed,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
