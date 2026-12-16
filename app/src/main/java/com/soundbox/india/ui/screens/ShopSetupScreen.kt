package com.soundbox.india.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.DevanagariFontFamily
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * Minimal Shop Information Setup screen used both during onboarding (Step 2)
 * and when editing My Shop Information from Settings.
 * Intentionally contains only two fields: Shop Name ("दुकान का नाम") and Location ("दुकान की लोकेशन").
 */
@Composable
fun ShopSetupScreen(
    initialShopName: String,
    initialShopLocation: String,
    isOnboarding: Boolean,
    onBack: () -> Unit,
    onContinue: (shopName: String, shopLocation: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val context = LocalContext.current

    var shopName by rememberSaveable(initialShopName) { mutableStateOf(initialShopName) }
    var shopLocation by rememberSaveable(initialShopLocation) { mutableStateOf(initialShopLocation) }
    var showNameHint by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .imePadding()
        ) {
            // Navy Top Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("shop_setup_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.shop_setup_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        TricolorAccentBar()
                    }
                    if (isOnboarding) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "1 / 2",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.emeraldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = palette.emerald,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.shop_setup_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = DevanagariFontFamily,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                GlassCard(contentPadding = 18.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = {
                                shopName = it.take(60)
                                if (showNameHint && it.isNotBlank()) showNameHint = false
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.shop_name_label),
                                    fontFamily = DevanagariFontFamily
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.shop_name_placeholder),
                                    fontFamily = DevanagariFontFamily
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = palette.emerald
                                )
                            },
                            isError = showNameHint && shopName.isBlank(),
                            supportingText = if (showNameHint && shopName.isBlank()) {
                                {
                                    Text(
                                        text = "कृपया अपनी दुकान का नाम दर्ज करें",
                                        fontFamily = DevanagariFontFamily,
                                        color = palette.danger
                                    )
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_setup_name_input")
                        )

                        OutlinedTextField(
                            value = shopLocation,
                            onValueChange = { shopLocation = it.take(80) },
                            label = {
                                Text(
                                    text = stringResource(R.string.shop_location_label),
                                    fontFamily = DevanagariFontFamily
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.shop_location_placeholder),
                                    fontFamily = DevanagariFontFamily
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = palette.primaryAction
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_setup_location_input")
                        )
                    }
                }

                NeonButton(
                    text = if (isOnboarding) {
                        stringResource(R.string.shop_setup_next)
                    } else {
                        stringResource(R.string.shop_setup_save)
                    },
                    icon = if (isOnboarding) Icons.AutoMirrored.Filled.ArrowForward else null,
                    containerColor = palette.emerald,
                    onClick = {
                        val trimmedName = shopName.trim()
                        val trimmedLocation = shopLocation.trim()
                        if (trimmedName.isBlank()) {
                            showNameHint = true
                        } else {
                            if (!isOnboarding) {
                                Toast.makeText(context, "दुकान की जानकारी सेव हो गई ✓", Toast.LENGTH_SHORT).show()
                            }
                            onContinue(trimmedName, trimmedLocation)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_setup_continue_button")
                )

                if (isOnboarding) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = { onContinue(shopName.trim(), shopLocation.trim()) },
                            modifier = Modifier.testTag("shop_setup_skip_button")
                        ) {
                            Text(
                                text = stringResource(R.string.shop_setup_skip),
                                fontFamily = DevanagariFontFamily,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
