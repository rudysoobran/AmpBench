package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixHighest = androidx.compose.ui.graphics.Color(0xFF2B3746)

private val AmpBenchColorScheme = darkColorScheme(
    primary = PhosphorTeal,
    onPrimary = OnPhosphorTeal,
    primaryContainer = PhosphorTealDim,
    onPrimaryContainer = PhosphorTeal,
    secondary = CopperAmber,
    onSecondary = OnCopperAmber,
    secondaryContainer = CopperAmberDim,
    onSecondaryContainer = CopperAmber,
    tertiary = PhaseBlue,
    onTertiary = LabBackground,
    tertiaryContainer = PhaseBlueDim,
    onTertiaryContainer = PhaseBlue,
    background = LabBackground,
    onBackground = TextPrimary,
    surface = LabSurface,
    onSurface = TextPrimary,
    surfaceVariant = LabSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = LabBackground,
    surfaceContainerLow = LabSurface,
    surfaceContainer = LabSurfaceElevated,
    surfaceContainerHigh = LabSurfaceHighest,
    surfaceContainerHighest = ColorMixHighest,
    outline = LabOutline,
    outlineVariant = LabOutlineSubtle,
    error = AlertCoral,
    onError = LabBackground,
    errorContainer = AlertCoralDim,
    onErrorContainer = AlertCoral
)

val AmpBenchShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AmpBenchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmpBenchColorScheme,
        typography = AppTypography,
        shapes = AmpBenchShapes,
        content = content
    )
}
