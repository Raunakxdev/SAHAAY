package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SahaayLightColorScheme = lightColorScheme(
    primary = OlivePrimary,
    onPrimary = PureIvory,
    primaryContainer = NeonLime,
    onPrimaryContainer = OnLimeInk,
    secondary = MidnightBlack,
    onSecondary = PureIvory,
    secondaryContainer = SurfaceContainerHigh,
    onSecondaryContainer = MidnightBlack,
    tertiary = EmergencyRed,
    onTertiary = PureIvory,
    tertiaryContainer = EmergencyRedContainer,
    onTertiaryContainer = OnEmergencyRedContainer,
    error = EmergencyRed,
    onError = PureIvory,
    errorContainer = EmergencyRedContainer,
    onErrorContainer = OnEmergencyRedContainer,
    background = SoftIvory,
    onBackground = MidnightBlack,
    surface = PureIvory,
    onSurface = MidnightBlack,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = PureIvory,
    surfaceContainerLow = SoftIvory,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = WarmGrey,
    outline = OutlineMuted,
    outlineVariant = WarmGrey
)

val SahaayShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SahaayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SahaayLightColorScheme,
        typography = SahaayTypography,
        shapes = SahaayShapes,
        content = content
    )
}
