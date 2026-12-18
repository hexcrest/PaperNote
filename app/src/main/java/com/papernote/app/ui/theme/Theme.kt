package com.papernote.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.papernote.app.domain.model.ThemeMode

val PaperBackgroundLight = Color(0xFFFAF9F6)
val PaperSurfaceLight = Color(0xFFFFFFFF)
val PaperSurfaceVariantLight = Color(0xFFF2EFE9)
val PaperOnBackgroundLight = Color(0xFF1E293B)
val PaperOnSurfaceVariantLight = Color(0xFF64748B)
val PaperOutlineLight = Color(0xFFE2DDD3)

val PaperAmber = Color(0xFFF59E0B)
val PaperAmberDark = Color(0xFFD97706)
val PaperAmberLight = Color(0xFFFEF3C7)
val PaperAmberBright = Color(0xFFFBBF24)

val PaperBackgroundDark = Color(0xFF121212)
val PaperBackgroundOled = Color(0xFF000000)
val PaperSurfaceDark = Color(0xFF1B1B1D)
val PaperSurfaceVariantDark = Color(0xFF262629)
val PaperOnBackgroundDark = Color(0xFFF8FAFC)
val PaperOnSurfaceVariantDark = Color(0xFF94A3B8)
val PaperOutlineDark = Color(0xFF333338)

private val LightColors = lightColorScheme(
    primary = PaperAmber,
    onPrimary = Color(0xFF1E293B),
    primaryContainer = PaperAmberLight,
    onPrimaryContainer = Color(0xFF78350F),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF1E293B),
    background = PaperBackgroundLight,
    onBackground = PaperOnBackgroundLight,
    surface = PaperSurfaceLight,
    onSurface = PaperOnBackgroundLight,
    surfaceVariant = PaperSurfaceVariantLight,
    onSurfaceVariant = PaperOnSurfaceVariantLight,
    outline = PaperOutlineLight,
    outlineVariant = Color(0xFFEBE6DC),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = PaperAmberBright,
    onPrimary = Color(0xFF1E293B),
    primaryContainer = Color(0xFF451A03),
    onPrimaryContainer = PaperAmberLight,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFF1F5F9),
    background = PaperBackgroundOled,
    onBackground = PaperOnBackgroundDark,
    surface = PaperSurfaceDark,
    onSurface = PaperOnBackgroundDark,
    surfaceVariant = PaperSurfaceVariantDark,
    onSurfaceVariant = PaperOnSurfaceVariantDark,
    outline = PaperOutlineDark,
    outlineVariant = Color(0xFF2C2C30),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

val PaperNoteTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun PaperNoteTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.OLED_DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        typography = PaperNoteTypography,
        content = content
    )
}
