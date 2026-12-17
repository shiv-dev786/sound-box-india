package com.soundbox.india.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.soundbox.india.R
import com.soundbox.india.core.model.ThemeMode

val DisplayFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val DevanagariFontFamily = FontFamily(
    Font(R.font.noto_sans_devanagari, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari, FontWeight.Medium),
    Font(R.font.noto_sans_devanagari, FontWeight.SemiBold),
    Font(R.font.noto_sans_devanagari, FontWeight.Bold),
    Font(R.font.noto_sans_devanagari, FontWeight.ExtraBold)
)

val SoundboxTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Immutable
data class SoundboxPalette(
    val isDark: Boolean,
    val background: Color,
    val secondaryBackground: Color,
    val card: Color,
    val cardBorder: Color,
    val surfaceMuted: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val navyHeader: Color,
    val navyHeaderAlt: Color,
    val emerald: Color,
    val emeraldBright: Color,
    val emeraldSoft: Color,
    val emeraldBorder: Color,
    val saffron: Color,
    val saffronSoft: Color,
    val saffronBorder: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerBorder: Color,
    val infoBg: Color,
    val infoBorder: Color,
    val infoText: Color,
    val primaryAction: Color,
    val headerIconTint: Color
)

private val LightPalette = SoundboxPalette(
    isDark = false,
    background = OffWhiteBg,
    secondaryBackground = SurfaceMuted,
    card = CardWhite,
    cardBorder = CardBorder,
    surfaceMuted = SurfaceMuted,
    textPrimary = SlatePrimary,
    textSecondary = SlateSecondary,
    navyHeader = NavyDeep,
    navyHeaderAlt = NavyMid,
    emerald = EmeraldGreen,
    emeraldBright = EmeraldBright,
    emeraldSoft = EmeraldSoft,
    emeraldBorder = EmeraldBorder,
    saffron = SaffronOrange,
    saffronSoft = SaffronSoft,
    saffronBorder = SaffronBorder,
    danger = DangerRed,
    dangerSoft = DangerSoft,
    dangerBorder = DangerBorder,
    infoBg = InfoBlueBg,
    infoBorder = InfoBlueBorder,
    infoText = InfoBlueText,
    primaryAction = NavyDeep,
    headerIconTint = NavyDeep
)

private val DarkPalette = SoundboxPalette(
    isDark = true,
    background = DarkBg,
    secondaryBackground = DarkSecondaryBg,
    card = DarkSurface,
    cardBorder = DarkBorder,
    surfaceMuted = DarkSecondaryBg,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    navyHeader = NavyDeep,
    navyHeaderAlt = NavyMid,
    emerald = Color(0xFF22C55E),
    emeraldBright = Color(0xFF22C55E),
    emeraldSoft = DarkEmeraldSoft,
    emeraldBorder = DarkEmeraldBorder,
    saffron = SaffronOrange,
    saffronSoft = DarkSaffronSoft,
    saffronBorder = DarkSaffronBorder,
    danger = Color(0xFFF87171),
    dangerSoft = DarkDangerSoft,
    dangerBorder = DarkDangerBorder,
    infoBg = DarkInfoBg,
    infoBorder = DarkInfoBorder,
    infoText = DarkInfoText,
    primaryAction = RoyalBlue,
    headerIconTint = DarkTextPrimary
)

val LocalSoundboxColors = staticCompositionLocalOf { LightPalette }

object SoundboxTheme {
    val colors: SoundboxPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSoundboxColors.current
}

private val FintechLightScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color.White,
    primaryContainer = InfoBlueBg,
    onPrimaryContainer = NavyDeep,
    secondary = RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = EmeraldGreen,
    tertiary = SaffronOrange,
    onTertiary = Color.White,
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = Color(0xFF9A3412),
    background = OffWhiteBg,
    onBackground = SlatePrimary,
    surface = CardWhite,
    onSurface = SlatePrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SlateSecondary,
    outline = CardBorder,
    outlineVariant = CardBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed,
    inverseSurface = NavyDeep,
    inverseOnSurface = Color.White
)

private val FintechDarkScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = DarkBg,
    primaryContainer = DarkInfoBg,
    onPrimaryContainer = DarkTextPrimary,
    secondary = Color(0xFF22C55E),
    onSecondary = DarkBg,
    secondaryContainer = DarkEmeraldSoft,
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = SaffronOrange,
    onTertiary = Color.White,
    tertiaryContainer = DarkSaffronSoft,
    onTertiaryContainer = Color(0xFFFDBA74),
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSecondaryBg,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFF87171),
    onError = DarkBg,
    errorContainer = DarkDangerSoft,
    onErrorContainer = Color(0xFFFCA5A5),
    inverseSurface = CardWhite,
    inverseOnSurface = SlatePrimary
)

@Composable
fun SoundboxTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (dark) FintechDarkScheme else FintechLightScheme
    val palette = if (dark) DarkPalette else LightPalette

    CompositionLocalProvider(LocalSoundboxColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoundboxTypography,
            content = content
        )
    }
}
