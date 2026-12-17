package com.soundbox.india.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class InstalledApp(val label: String, val packageName: String)

@Composable
fun InstalledAppPicker(
    onDismiss: () -> Unit,
    onPick: (String, String) -> Unit
) {
    val palette = SoundboxTheme.colors
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var manualPackage by remember { mutableStateOf("") }
    var manualLabel by remember { mutableStateOf("") }
    val apps by produceState<List<InstalledApp>?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { loadUpiApps(context) }
    }
    val filtered = remember(apps, query) {
        val loaded = apps ?: return@remember emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) loaded else loaded.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text("Add a UPI app") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed UPI apps") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (apps == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.primaryAction
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                        items(filtered, key = { it.packageName }, contentType = { "upi_app" }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                TextButton(onClick = { onPick(app.label, app.packageName) }) {
                                    Text("Add", color = palette.primaryAction)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Or enter bank/merchant app details manually:",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = manualLabel,
                    onValueChange = { manualLabel = it },
                    placeholder = { Text("App display name (e.g. SBI YONO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = manualPackage,
                    onValueChange = { manualPackage = it },
                    placeholder = { Text("Package ID (e.g. com.sbi.lotusintouch)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (manualPackage.trim().contains(".")) {
                TextButton(
                    onClick = {
                        val pkg = manualPackage.trim()
                        val label = manualLabel.trim().ifBlank { pkg }
                        onPick(label, pkg)
                    }
                ) {
                    Text("Add Package", color = palette.emerald)
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close", color = palette.primaryAction) }
            }
        },
        dismissButton = {
            if (manualPackage.trim().contains(".")) {
                TextButton(onClick = onDismiss) { Text("Close", color = palette.textSecondary) }
            }
        }
    )
}

private fun loadUpiApps(context: Context): List<InstalledApp> {
    val manager = context.packageManager
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
    val resolved = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            manager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            manager.queryIntentActivities(intent, 0)
        }
    }.getOrDefault(emptyList())

    return resolved
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = runCatching { info.loadLabel(manager).toString() }.getOrDefault(pkg)
            InstalledApp(label, pkg)
        }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}
