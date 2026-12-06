package org.reelvault.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Gold = Color(0xFFE5B84B)
private val Ink = Color(0xFF0E0F13)
private val Paper = Color(0xFFECE8DD)

private val ReelColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A1400),
    background = Ink,
    onBackground = Paper,
    surface = Color(0xFF171923),
    onSurface = Paper,
    surfaceVariant = Color(0xFF222534),
    onSurfaceVariant = Color(0xFFB4B1A6),
    secondaryContainer = Color(0xFF3A3220),
    onSecondaryContainer = Gold,
    outline = Color(0xFF4A4D5E)
)

@Composable
fun ReelvaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ReelColors, content = content)
}
