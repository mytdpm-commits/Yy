package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisExtendedColors(
    val voidBlack: Color = VoidBlack,
    val panelGlass: Color = PanelGlass,
    val panelElevated: Color = PanelNavyElevated,
    val hudBorder: Color = HudBorder,
    val hudBorderBright: Color = HudBorderBright,
    val hudGridLine: Color = HudGridLine,
    val electricCyan: Color = ElectricCyan,
    val iceCyan: Color = IceCyan,
    val arcBlue: Color = ArcBlue,
    val speakingTeal: Color = SpeakingTeal,
    val listeningSky: Color = ListeningSky,
    val connectedGreen: Color = ConnectedGreen,
    val warningAmber: Color = WarningAmber,
    val errorCoral: Color = ErrorCoral,
    val textMuted: Color = TextMuted,
    val textSecondary: Color = TextSecondary
)

val LocalJarvisColors = staticCompositionLocalOf { JarvisExtendedColors() }

private val JarvisDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidBlack,
    primaryContainer = DeepCyan,
    onPrimaryContainer = IceCyan,
    secondary = ArcBlue,
    onSecondary = TextPrimary,
    secondaryContainer = ArcBlueDark,
    onSecondaryContainer = ArcBlueLight,
    tertiary = SpeakingTeal,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = AbyssalNavy,
    onSurface = TextPrimary,
    surfaceVariant = PanelNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = AbyssalNavy,
    surfaceContainer = PanelNavy,
    surfaceContainerHigh = PanelNavyElevated,
    surfaceContainerHighest = ArcBlueDark,
    outline = HudBorder,
    outlineVariant = HudGridLine,
    error = ErrorCoral,
    onError = VoidBlack,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorCoral
)

private val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = JarvisExtendedColors()
    CompositionLocalProvider(LocalJarvisColors provides extendedColors) {
        MaterialTheme(
            colorScheme = JarvisDarkColorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content
        )
    }
}

object JarvisThemeAccess {
    val colors: JarvisExtendedColors
        @Composable
        get() = LocalJarvisColors.current
}
