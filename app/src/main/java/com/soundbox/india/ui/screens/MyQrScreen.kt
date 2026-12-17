package com.soundbox.india.ui.screens

import android.content.ClipData
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.soundbox.india.R
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.domain.UpiQrGenerator
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.theme.DevanagariFontFamily
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.ui.theme.TricolorGreen
import com.soundbox.india.ui.theme.TricolorSaffron

/**
 * Dedicated My QR Code / UPI & QR Management screen:
 * Supports Empty State, Add UPI ID, Edit UPI ID, Generate QR, Download QR, Share QR,
 * and confirmed Delete UPI ID + QR Code & local QR image cleanup without touching payment history.
 */
@Composable
fun MyQrScreen(
    shopName: String,
    upiId: String,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onSaveUpiId: (String) -> Unit,
    onDeleteUpiProfile: () -> Unit,
    onDownloadHighResQr: (upiId: String, shopName: String) -> Unit,
    onShareQr: (upiId: String, shopName: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = uiLanguage == UiLanguage.HINDI
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()

    val cleanedSavedUpi = upiId.trim()
    val hasValidUpi = UpiQrGenerator.isValidUpiId(cleanedSavedUpi)
    var editing by remember(cleanedSavedUpi) { mutableStateOf(false) }
    var draftUpi by remember(cleanedSavedUpi) { mutableStateOf(cleanedSavedUpi) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val trimmedDraft = draftUpi.trim()
    val draftValid = UpiQrGenerator.isValidUpiId(trimmedDraft)
    val showValidationError = draftUpi.isNotBlank() && !draftValid

    val cachedQr = remember(cleanedSavedUpi, shopName, hasValidUpi) {
        if (hasValidUpi) UpiQrGenerator.cachedBitmap(cleanedSavedUpi, shopName, 640) else null
    }
    val qrBitmap by produceState(
        initialValue = cachedQr,
        key1 = cleanedSavedUpi,
        key2 = shopName,
        key3 = hasValidUpi
    ) {
        value = if (!hasValidUpi) {
            null
        } else {
            cachedQr ?: withContext(Dispatchers.Default) {
                UpiQrGenerator.generateBitmap(cleanedSavedUpi, shopName, 640)
            }
        }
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("qr_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isHindiUi) "मेरा QR कोड" else "My QR Code",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                if (hasValidUpi && !editing) {
                    IconButton(
                        onClick = { onShareQr(cleanedSavedUpi, shopName) },
                        modifier = Modifier.testTag("qr_top_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share QR Code",
                            tint = Color.White
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("my_qr_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "qr_main_card") {
                    when {
                        editing -> {
                            GlassCard(contentPadding = 18.dp) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.emeraldSoft),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.QrCode2,
                                                contentDescription = null,
                                                tint = palette.emerald,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (isHindiUi) "अपना UPI ID दर्ज करें" else "Set Your Shop UPI ID",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = if (isHindiUi) "सीधे आपके बैंक खाते में पेमेंट" else "Universal NPCI UPI QR • Direct to bank",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = draftUpi,
                                        onValueChange = { draftUpi = it.replace(" ", "").take(80) },
                                        label = { Text(if (isHindiUi) "आपका UPI ID" else "Your UPI ID (VPA)") },
                                        placeholder = { Text("yourname@okaxis / 9876543210@ybl") },
                                        isError = showValidationError,
                                        supportingText = {
                                            if (showValidationError) {
                                                Text(
                                                    text = "Enter a valid UPI ID (e.g., name@bankhandle, no spaces)",
                                                    color = palette.danger
                                                )
                                            } else {
                                                Text("Spaces are automatically removed before generating QR")
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("upi_id_input")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NeonOutlineButton(
                                            text = if (isHindiUi) "रद्द करें" else "Cancel",
                                            onClick = {
                                                draftUpi = cleanedSavedUpi
                                                editing = false
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("cancel_edit_upi_button")
                                        )
                                        NeonButton(
                                            text = if (isHindiUi) "QR कोड बनाएं" else "Generate QR Code",
                                            onClick = {
                                                onSaveUpiId(trimmedDraft)
                                                editing = false
                                            },
                                            enabled = draftValid,
                                            containerColor = palette.emerald,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("generate_qr_button")
                                        )
                                    }
                                }
                            }
                        }

                        !hasValidUpi -> {
                            // Empty State when no UPI ID is saved
                            GlassCard(
                                contentPadding = 24.dp,
                                modifier = Modifier.testTag("qr_empty_state_card")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(palette.infoBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCode2,
                                            contentDescription = null,
                                            tint = palette.primaryAction,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.qr_empty_message),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = DevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("qr_empty_state_text")
                                    )
                                    Text(
                                        text = if (isHindiUi) {
                                            "ग्राहकों से तुरंत UPI पेमेंट लेने के लिए अपना UPI ID जोड़ें।"
                                        } else {
                                            "Add your merchant UPI ID to generate a universal QR code."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    NeonButton(
                                        text = stringResource(R.string.qr_add_upi_cta),
                                        icon = Icons.Filled.Add,
                                        containerColor = palette.emerald,
                                        onClick = {
                                            draftUpi = ""
                                            editing = true
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("add_upi_empty_button")
                                    )
                                }
                            }
                        }

                        else -> {
                            // Crisp White Standee QR Card
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                shadowElevation = 4.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NavyDeep,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(R.drawable.ic_brand_logo),
                                            contentDescription = "Sound Box India",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = shopName.ifBlank { "Sound Box India" },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0B1F43),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isHindiUi) "किसी भी UPI ऐप से स्कैन व पेमेंट करें" else "Scan & Pay with any UPI App",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF64748B),
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(Modifier.height(14.dp))

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.5.dp, Color(0xFFE2E8F0))
                                    ) {
                                        val renderedQr = qrBitmap
                                        if (renderedQr != null) {
                                            Image(
                                                bitmap = renderedQr.asImageBitmap(),
                                                contentDescription = "Universal NPCI UPI QR Code",
                                                modifier = Modifier
                                                    .size(230.dp)
                                                    .padding(6.dp)
                                                    .testTag("qr_code_image")
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(230.dp)
                                                    .padding(6.dp),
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

                                    Spacer(Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFFF3F6FC))
                                            .clickable {
                                                coroutineScope.launch {
                                                    clipboard.setClipEntry(
                                                        ClipEntry(ClipData.newPlainText("UPI ID", cleanedSavedUpi))
                                                    )
                                                }
                                                Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("qr_copy_upi_button"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "UPI ID: $cleanedSavedUpi",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF15233B)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy UPI ID",
                                            tint = Color(0xFF1E3A8A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NeonOutlineButton(
                                            text = if (isHindiUi) "डाउनलोड" else "Download",
                                            onClick = { onDownloadHighResQr(cleanedSavedUpi, shopName) },
                                            icon = Icons.Filled.Download,
                                            tint = NavyDeep,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("download_high_res_qr_button")
                                        )
                                        NeonOutlineButton(
                                            text = if (isHindiUi) "शेयर करें" else "Share",
                                            onClick = { onShareQr(cleanedSavedUpi, shopName) },
                                            icon = Icons.Filled.Share,
                                            tint = NavyDeep,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("share_qr_button")
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    NeonOutlineButton(
                                        text = if (isHindiUi) "UPI ID बदलें" else "Edit UPI ID",
                                        onClick = {
                                            draftUpi = cleanedSavedUpi
                                            editing = true
                                        },
                                        icon = Icons.Filled.Edit,
                                        tint = Color(0xFF1E3A8A),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("edit_upi_id_button")
                                    )

                                    Spacer(Modifier.height(8.dp))
                                    // Prominent Red Delete Button for UPI ID + QR Code
                                    NeonOutlineButton(
                                        text = stringResource(R.string.qr_delete_upi_cta),
                                        onClick = { showDeleteConfirm = true },
                                        icon = Icons.Filled.DeleteOutline,
                                        tint = palette.danger,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("delete_upi_id_button")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "qr_accept_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.emeraldSoft,
                        border = BorderStroke(1.dp, palette.emeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.emeraldBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindiUi) "सभी UPI ऐप से पेमेंट स्वीकार करें" else "Accept payments from all UPI apps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "GPay • PhonePe • Paytm • BHIM • Direct to your bank",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Curved Indian Tricolor Footer Banner
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(44.dp)
            ) {
                val saffronPath = Path().apply {
                    moveTo(0f, size.height * 0.45f)
                    quadraticTo(size.width * 0.35f, 0f, size.width, size.height * 0.30f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(saffronPath, color = TricolorSaffron)

                val whitePath = Path().apply {
                    moveTo(0f, size.height * 0.65f)
                    quadraticTo(size.width * 0.45f, size.height * 0.25f, size.width, size.height * 0.55f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(whitePath, color = Color.White)

                val greenPath = Path().apply {
                    moveTo(0f, size.height * 0.85f)
                    quadraticTo(size.width * 0.55f, size.height * 0.48f, size.width, size.height * 0.72f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(greenPath, color = TricolorGreen)
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.card,
            title = {
                Text(
                    text = stringResource(R.string.qr_delete_dialog_title),
                    fontFamily = DevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.qr_delete_dialog_message),
                    fontFamily = DevanagariFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.testTag("qr_delete_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.qr_delete_dialog_cancel),
                        fontFamily = DevanagariFontFamily,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        draftUpi = ""
                        editing = false
                        onDeleteUpiProfile()
                        Toast.makeText(context, "UPI ID और QR Code हटा दिया गया", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.danger),
                    modifier = Modifier.testTag("qr_delete_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.qr_delete_dialog_confirm),
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}
