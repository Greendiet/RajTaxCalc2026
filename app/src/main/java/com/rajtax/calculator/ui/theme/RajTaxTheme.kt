package com.rajtax.calculator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RajTaxLightColors = lightColorScheme(
    primary = Color(0xFF0F2D6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBE4FF),
    onPrimaryContainer = Color(0xFF0A1D47),
    secondary = Color(0xFF1D4ED8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0EAFF),
    onSecondaryContainer = Color(0xFF0F2D6B),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF2F9),
    onSurfaceVariant = Color(0xFF374151),
    error = Color(0xFFC00000),
    onError = Color.White
)

@Composable
fun RajTaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RajTaxLightColors,
        content = content
    )
}
