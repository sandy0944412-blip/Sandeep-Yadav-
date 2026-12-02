package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightPharmacyColorScheme = lightColorScheme(
    primary = PharmacyEmerald,
    onPrimary = Color.White,
    primaryContainer = PharmacySageContainer,
    onPrimaryContainer = PharmacyOnSage,
    secondary = PharmacyMintBright,
    onSecondary = Color.White,
    secondaryContainer = PharmacyTealContainer,
    onSecondaryContainer = PharmacyTeal,
    tertiary = PharmacyAmber,
    onTertiary = Color.White,
    tertiaryContainer = PharmacyAmberContainer,
    onTertiaryContainer = Color(0xFF5A2F00),
    background = SurfaceClinical,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantMint,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    error = PharmacyRed,
    onError = Color.White,
    errorContainer = PharmacyRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkPharmacyColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF003821),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = PharmacySageContainer,
    secondary = Color(0xFF6CD9AC),
    onSecondary = Color(0xFF003822),
    secondaryContainer = Color(0xFF0B4657),
    onSecondaryContainer = PharmacyTealContainer,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = PharmacyAmberContainer,
    background = DarkSurface,
    onBackground = DarkInk,
    surface = DarkSurfaceContainer,
    onSurface = DarkInk,
    surfaceVariant = Color(0xFF1B3328),
    onSurfaceVariant = DarkInkMuted,
    outline = Color(0xFF2D4B3D),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = PharmacyRedContainer
)

val PharmacyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ManasViharPharmacyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkPharmacyColorScheme else LightPharmacyColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PharmacyTypography,
        shapes = PharmacyShapes,
        content = content
    )
}
