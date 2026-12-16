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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme

@Composable
fun PaymentDetailScreen(
    transaction: Transaction,
    use24HourTime: Boolean,
    onBack: () -> Unit,
    onReplay: (Transaction) -> Unit,
    onDelete: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }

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
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Payment Details",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "detail_hero") {
                    GlassCard(contentPadding = 20.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.emeraldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Payment received",
                                    tint = palette.emeraldBright,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Payment ${transaction.paymentType.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.emerald,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.money(transaction.amount),
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${Formatters.fullDate(transaction.timestamp)} at ${Formatters.time(transaction.timestamp, use24HourTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                item(key = "detail_metadata") {
                    GlassCard(contentPadding = 16.dp) {
                        DetailRow("Sender / Payer", transaction.payerName.ifBlank { "UPI Customer" })
                        DetailDivider()
                        DetailRow("Payment App", transaction.upiApp.ifBlank { "UPI" })
                        DetailDivider()
                        DetailRow("Alert Source", transaction.source.label)
                        if (!transaction.referenceId.isNullOrBlank()) {
                            DetailDivider()
                            DetailRow("UPI Ref / UTR ID", transaction.referenceId)
                        }
                        DetailDivider()
                        DetailRow("Alert Validation", transaction.validationStatus.label)
                        DetailDivider()
                        DetailRow("Voice Status", transaction.announcementStatus.label)
                        DetailDivider()
                        DetailRow("Local Record ID", transaction.transactionId.take(12).uppercase())
                    }
                }

                item(key = "detail_disclosure") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.infoBg,
                        border = BorderStroke(1.dp, palette.infoBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = palette.infoText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "This entry was read locally from a device payment notification. Always verify final bank settlement inside your official UPI or bank app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.infoText
                            )
                        }
                    }
                }

                item(key = "detail_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeonButton(
                            text = "Replay Voice Announcement",
                            onClick = { onReplay(transaction) },
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            containerColor = palette.emerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_replay_button")
                        )
                        NeonOutlineButton(
                            text = "Delete Payment Record",
                            onClick = { confirmDelete = true },
                            icon = Icons.Filled.DeleteOutline,
                            tint = palette.danger,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_delete_button")
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete Payment Record?",
            message = "Remove ${Formatters.money(transaction.amount)} from local history? This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                onDelete(transaction.id)
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailDivider() {
    HorizontalDivider(color = SoundboxTheme.colors.cardBorder)
}
