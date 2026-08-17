package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TacticalLatticeColorScheme = darkColorScheme(
    primary = LatticeCyan,
    onPrimary = LatticeBlack,
    primaryContainer = LatticeCard,
    onPrimaryContainer = LatticeCyan,
    secondary = LatticeAmber,
    onSecondary = LatticeBlack,
    secondaryContainer = LatticeCard,
    onSecondaryContainer = LatticeAmber,
    tertiary = LatticeEmerald,
    onTertiary = LatticeBlack,
    background = LatticeBlack,
    onBackground = LatticeTextPrimary,
    surface = LatticeSurface,
    onSurface = LatticeTextPrimary,
    surfaceVariant = LatticeCard,
    onSurfaceVariant = LatticeTextSecondary,
    outline = LatticeBorder,
    outlineVariant = LatticeBorderBright,
    error = LatticeRed,
    onError = LatticeBlack
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalLatticeColorScheme,
        typography = Typography,
        content = content
    )
}
