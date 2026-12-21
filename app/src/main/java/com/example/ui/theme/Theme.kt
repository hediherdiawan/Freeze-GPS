package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class ExtendedColors(
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val subtleBorder: Color,
    val active: Color,
    val activeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val cyan: Color,
    val cyanContainer: Color,
    val electricBlue: Color,
    val electricBlueContainer: Color,
    val textTertiary: Color,
    val isDark: Boolean
)

val DarkExtendedColors = ExtendedColors(
    glassFill = NavyGlassFill,
    glassFillStrong = NavyGlassFillStrong,
    glassBorder = NavyOutline,
    subtleBorder = NavyOutlineSubtle,
    active = EmeraldActive,
    activeContainer = EmeraldContainer,
    warning = AmberWarning,
    warningContainer = AmberContainer,
    danger = CoralError,
    dangerContainer = CoralContainer,
    cyan = CyanElectric,
    cyanContainer = CyanContainer,
    electricBlue = BlueElectric,
    electricBlueContainer = BlueContainer,
    textTertiary = TextTertiary,
    isDark = true
)

val LightExtendedColors = ExtendedColors(
    glassFill = Color(0xE8FFFFFF),
    glassFillStrong = Color(0xF5F4F8FD),
    glassBorder = Color(0x33006782),
    subtleBorder = Color(0x220B1628),
    active = Color(0xFF008A4B),
    activeContainer = Color(0x1F008A4B),
    warning = Color(0xFFB36B00),
    warningContainer = Color(0x22B36B00),
    danger = Color(0xFFC62828),
    dangerContainer = Color(0x1FC62828),
    cyan = Color(0xFF007C91),
    cyanContainer = Color(0x1A007C91),
    electricBlue = Color(0xFF1D5CD6),
    electricBlueContainer = Color(0x1A1D5CD6),
    textTertiary = Color(0xFF60738A),
    isDark = false
)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

private val GpsDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = TextOnAccent,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanElectric,
    secondary = BlueElectric,
    onSecondary = Color.White,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = BlueBright,
    tertiary = EmeraldActive,
    onTertiary = TextOnAccent,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldActive,
    background = NavyObsidian,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NavyOutline,
    outlineVariant = NavyDivider,
    error = CoralError,
    onError = TextOnAccent,
    errorContainer = CoralContainer,
    onErrorContainer = CoralError
)

private val GpsLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1F2FA),
    onPrimaryContainer = Color(0xFF002029),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDAE6FF),
    onSecondaryContainer = Color(0xFF001849),
    tertiary = Color(0xFF007A43),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = Color(0x33006782),
    outlineVariant = Color(0x1F0B1628),
    error = Color(0xFFC62828),
    onError = Color.White
)

val GpsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GpsFreezeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GpsDarkColorScheme else GpsLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = GpsShapes,
            content = content
        )
    }
}

object GpsTheme {
    val extended: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
