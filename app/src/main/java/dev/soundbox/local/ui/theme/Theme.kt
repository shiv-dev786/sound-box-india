package dev.soundbox.local.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import dev.soundbox.local.core.model.ThemeMode

/**
 * The visual identity is OLED black with neon cyan, electric blue and purple. The app always
 * renders that identity; [themeMode] is kept so existing stored preferences stay readable.
 */
private val NeonDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF001418),
    primaryContainer = Color(0xFF00363D),
    onPrimaryContainer = NeonCyanSoft,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E2A5C),
    onSecondaryContainer = Color(0xFFD6E3FF),
    tertiary = NeonPurple,
    onTertiary = Color(0xFF1B0030),
    tertiaryContainer = Color(0xFF33005C),
    onTertiaryContainer = Color(0xFFEAD6FF),
    background = OledBlack,
    onBackground = TextPrimary,
    surface = OledBlack,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorder,
    error = ErrorPink,
    onError = Color(0xFF2B0010),
    errorContainer = Color(0xFF3A0018),
    onErrorContainer = Color(0xFFFFD9E2),
    inverseSurface = TextPrimary,
    inverseOnSurface = OledBlack
)

@Composable
fun SoundboxTheme(
    @Suppress("UNUSED_PARAMETER") themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonDarkScheme,
        content = content
    )
}
