package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BexDarkColorScheme = darkColorScheme(
    primary = BexCoral,
    onPrimary = Color(0xFF140700),
    primaryContainer = BexCoralSoft,
    onPrimaryContainer = Color(0xFFFFB59D),
    secondary = BexCyan,
    onSecondary = Color(0xFF00141C),
    secondaryContainer = BexCyanSoft,
    onSecondaryContainer = Color(0xFF9CE8FF),
    tertiary = BexLime,
    onTertiary = Color(0xFF101D00),
    tertiaryContainer = Color(0x2EA3E635),
    onTertiaryContainer = Color(0xFFD9F99D),
    background = BexObsidian,
    onBackground = BexTextPrimary,
    surface = BexGraphite,
    onSurface = BexTextPrimary,
    surfaceVariant = BexDeck,
    onSurfaceVariant = BexTextSecondary,
    surfaceContainerLowest = BexObsidian,
    surfaceContainerLow = BexGraphite,
    surfaceContainer = BexDeck,
    surfaceContainerHigh = BexDeckElevated,
    surfaceContainerHighest = Color(0xFF2B3445),
    outline = BexOutlineDark,
    outlineVariant = BexOutlineSubtle,
    error = BexRose,
    onError = Color(0xFF29000A),
)

private val BexLightColorScheme = lightColorScheme(
    primary = BexLightCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5DB),
    onPrimaryContainer = Color(0xFF5A1A03),
    secondary = BexLightCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF3FF),
    onSecondaryContainer = Color(0xFF003652),
    tertiary = BexLightLime,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEAF7CF),
    onTertiaryContainer = Color(0xFF1F3800),
    background = BexLightBg,
    onBackground = BexLightText,
    surface = BexLightSurface,
    onSurface = BexLightText,
    surfaceVariant = BexLightDeck,
    onSurfaceVariant = BexLightTextSecondary,
    surfaceContainerLowest = BexLightSurface,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = BexLightDeck,
    surfaceContainerHigh = BexLightDeckHigh,
    surfaceContainerHighest = Color(0xFFD6DDE9),
    outline = BexLightOutline,
    outlineVariant = Color(0xFFE4E9F1),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val BexShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BexTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BexDarkColorScheme else BexLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BexTypography,
        shapes = BexShapes,
        content = content,
    )
}
