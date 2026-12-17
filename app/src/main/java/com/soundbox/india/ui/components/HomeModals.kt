package com.soundbox.india.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soundbox.india.domain.UpiQrGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SoundboxTheme

/** Modal for configuring Shop Name and Shop Location/Owner on the device (zero fake defaults). */
@Composable
fun EditShopProfileDialog(
    initialShopName: String,
    initialLocation: String,
    onDismiss: () -> Unit,
    onSave: (shopName: String, location: String) -> Unit
) {
    val palette = com.soundbox.india.ui.theme.SoundboxTheme.colors
    var shopName by remember { mutableStateOf(initialShopName) }
    var location by remember { mutableStateOf(initialLocation) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeonIconBadge(Icons.Filled.Storefront, tint = palette.headerIconTint, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Shop Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Stored only on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it.take(48) },
                    label = { Text("Shop or Owner Name") },
                    placeholder = { Text("Enter your shop name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_name_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it.take(60) },
                    label = { Text("Shop Location / City (Optional)") },
                    placeholder = { Text("e.g., New Delhi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_location_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(shopName.trim(), location.trim())
                    onDismiss()
                },
                enabled = shopName.isNotBlank(),
                modifier = Modifier.testTag("save_shop_profile_button")
            ) {
                Text("Save", color = palette.emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

/**
 * Displays a universal NPCI-compliant offline UPI QR code and printable shop counter standee
 * (`upi://pay?pa=<TRIMMED_UPI_ID>&pn=<URL_ENCODED_SHOP_NAME>&cu=INR`).
 * Never hardcodes fake UPI IDs: prompts the merchant to enter and validate their own VPA.
 */
@Composable
fun MyQrCodeDialog(
    shopName: String,
    upiId: String,
    onSaveUpiId: (String) -> Unit,
    onDownloadHighResQr: (upiId: String, shopName: String) -> Unit,
    onShareQr: (upiId: String, shopName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    val cleanedSavedUpi = upiId.trim()
    val hasValidSavedUpi = UpiQrGenerator.isValidUpiId(cleanedSavedUpi)
    var editing by remember(cleanedSavedUpi) { mutableStateOf(!hasValidSavedUpi) }
    var draftUpi by remember(cleanedSavedUpi) { mutableStateOf(cleanedSavedUpi) }

    val trimmedDraft = draftUpi.trim()
    val validUpi = UpiQrGenerator.isValidUpiId(trimmedDraft)
    val showValidationError = draftUpi.isNotBlank() && !validUpi

    val cachedQr = remember(cleanedSavedUpi, shopName, hasValidSavedUpi) {
        if (hasValidSavedUpi) UpiQrGenerator.cachedBitmap(cleanedSavedUpi, shopName, 640) else null
    }
    val qrBitmap by produceState(
        initialValue = cachedQr,
        key1 = cleanedSavedUpi,
        key2 = shopName,
        key3 = hasValidSavedUpi
    ) {
        value = if (!hasValidSavedUpi) {
            null
        } else {
            cachedQr ?: withContext(Dispatchers.Default) {
                UpiQrGenerator.generateBitmap(cleanedSavedUpi, shopName, 640)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonIconBadge(Icons.Filled.QrCode2, tint = palette.headerIconTint, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "My Payment QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Download & Print for Shop",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (editing || !hasValidSavedUpi) {
                    Text(
                        text = "Enter your own UPI ID (username@bankhandle) to generate a universal NPCI-compliant QR code. Payments go 100% directly to your bank account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = draftUpi,
                        onValueChange = { draftUpi = it.replace(" ", "").take(80) },
                        label = { Text("Your UPI ID") },
                        placeholder = { Text("yourname@okaxis / 9876543210@ybl") },
                        isError = showValidationError,
                        supportingText = {
                            if (showValidationError) {
                                Text(
                                    text = "Enter a valid UPI ID (example: name@bankhandle, no spaces)",
                                    color = palette.danger
                                )
                            } else {
                                Text("Spaces are automatically trimmed before encoding")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_id_input")
                    )
                    NeonButton(
                        text = "Generate NPCI QR Code",
                        onClick = {
                            onSaveUpiId(trimmedDraft)
                            editing = false
                        },
                        enabled = validUpi,
                        modifier = Modifier.testTag("generate_qr_button")
                    )
                } else {
                    // Printable High-Contrast Shop Standee Preview Card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, NavyDeep.copy(alpha = 0.22f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Deep Navy mini header
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NavyDeep)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Sound Box India",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(3.dp))
                                TricolorAccentBar()
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "SCAN & PAY WITH ANY UPI APP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = shopName.ifBlank { "Accepted Here" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, CardBorder)
                                ) {
                                    val renderedQr = qrBitmap
                                    if (renderedQr != null) {
                                        Image(
                                            bitmap = renderedQr.asImageBitmap(),
                                            contentDescription = "High-contrast NPCI UPI QR code",
                                            modifier = Modifier
                                                .size(216.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White)
                                                .padding(4.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(216.dp)
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = palette.emerald,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldSoft,
                                    border = BorderStroke(1.dp, EmeraldBorder)
                                ) {
                                    Text(
                                        text = cleanedSavedUpi,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGreen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                // Supported UPI App Badges
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    UpiLogoBadge("GPay", Color(0xFF1A73E8), Color(0xFFEFF6FF))
                                    UpiLogoBadge("PhonePe", Color(0xFF5F259F), Color(0xFFF5F3FF))
                                    UpiLogoBadge("Paytm", Color(0xFF0284C7), Color(0xFFE0F2FE))
                                    UpiLogoBadge("BHIM", SaffronOrange, Color(0xFFFFF7ED))
                                }
                            }
                        }
                    }

                    // Download High-Res QR & Share QR buttons
                    NeonButton(
                        text = "Download High-Res QR",
                        onClick = { onDownloadHighResQr(cleanedSavedUpi, shopName) },
                        icon = Icons.Filled.Download,
                        containerColor = palette.primaryAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_high_res_qr_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonOutlineButton(
                            text = "Share QR",
                            onClick = { onShareQr(cleanedSavedUpi, shopName) },
                            icon = Icons.Filled.Share,
                            tint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_qr_button")
                        )
                        NeonOutlineButton(
                            text = "Edit UPI",
                            onClick = {
                                draftUpi = cleanedSavedUpi
                                editing = true
                            },
                            icon = Icons.Filled.Edit,
                            tint = palette.headerIconTint,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_upi_id_button")
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primaryAction, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun UpiLogoBadge(label: String, textColor: Color, bgColor: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bgColor,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.25f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
