package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Pure white everywhere with sky/light blue typography and accents as requested
private val UrtinLightColorScheme = lightColorScheme(
    primary = UrtinSkyBlue,
    onPrimary = UrtinWhite,
    primaryContainer = UrtinSoftBlueContainer,
    onPrimaryContainer = UrtinLightBlueText,
    secondary = UrtinSoftBlueText,
    onSecondary = UrtinWhite,
    secondaryContainer = UrtinIceSurface,
    onSecondaryContainer = UrtinLightBlueText,
    tertiary = UrtinOnlineGreen,
    onTertiary = UrtinWhite,
    background = UrtinWhite,
    onBackground = UrtinLightBlueText,
    surface = UrtinWhite,
    onSurface = UrtinLightBlueText,
    surfaceVariant = UrtinIceSurface,
    onSurfaceVariant = UrtinSoftBlueText,
    surfaceContainerLowest = UrtinWhite,
    surfaceContainerLow = UrtinWhite,
    surfaceContainer = UrtinWhite,
    surfaceContainerHigh = UrtinIceSurface,
    surfaceContainerHighest = UrtinSoftBlueContainer,
    outline = UrtinBorderBlue,
    outlineVariant = UrtinSoftBlueContainer,
    error = UrtinErrorRed,
    onError = UrtinWhite,
)

private val UrtinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun UrtinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UrtinLightColorScheme,
        typography = Typography,
        shapes = UrtinShapes,
        content = content,
    )
}
