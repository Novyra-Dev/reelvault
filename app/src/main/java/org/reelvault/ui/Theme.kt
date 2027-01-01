package org.reelvault.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppTheme(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AMOLED("AMOLED black"),
    GLASS("Blue glass")
}

class ThemeControl(val current: AppTheme, val select: (AppTheme) -> Unit)

val LocalThemeControl = compositionLocalOf { ThemeControl(AppTheme.DARK) {} }

private val Gold = Color(0xFFE5B84B)
private val Ink = Color(0xFF0E0F13)
private val Paper = Color(0xFFECE8DD)

private val DarkColors = darkColorScheme(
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

private val LightColors = lightColorScheme(
    primary = Color(0xFF7A5900),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDF9E),
    onPrimaryContainer = Color(0xFF261A00),
    background = Color(0xFFFAF8F2),
    onBackground = Color(0xFF1C1B17),
    surface = Color.White,
    onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFEDE8DA),
    onSurfaceVariant = Color(0xFF4D4A40),
    secondaryContainer = Color(0xFFF6E2B0),
    onSecondaryContainer = Color(0xFF3D2E00),
    surfaceContainer = Color(0xFFF1EDE2),
    surfaceContainerHigh = Color(0xFFF4F0E6),
    surfaceContainerHighest = Color(0xFFEAE5D7),
    outline = Color(0xFF7D786A)
)

private val AmoledColors = DarkColors.copy(
    background = Color.Black,
    surface = Color(0xFF0B0B0D),
    surfaceVariant = Color(0xFF17181D),
    surfaceContainer = Color(0xFF08080A),
    surfaceContainerHigh = Color(0xFF121216),
    surfaceContainerHighest = Color(0xFF151519)
)

// See-through panels over a blue gradient. Dialogs stay solid so they are easy to read.
private val GlassColors = darkColorScheme(
    primary = Color(0xFF8FD0FF),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF1D5A85),
    onPrimaryContainer = Color(0xFFD6EEFF),
    background = Color.Transparent,
    onBackground = Color(0xFFF0F7FF),
    surface = Color(0x24FFFFFF),
    onSurface = Color(0xFFF0F7FF),
    surfaceVariant = Color(0x2EFFFFFF),
    onSurfaceVariant = Color(0xFFC3D8EC),
    secondaryContainer = Color(0x4D8FD0FF),
    onSecondaryContainer = Color.White,
    surfaceContainer = Color(0xCC12365C),
    surfaceContainerHigh = Color(0xFF153A60),
    surfaceContainerHighest = Color(0x2EFFFFFF),
    outline = Color(0x80BFE3FF)
)

private val GlassBackground = listOf(Color(0xFF1767B5), Color(0xFF0E3A6B), Color(0xFF081C38))

@Composable
fun ReelvaultTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    var theme by remember {
        mutableStateOf(AppTheme.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: AppTheme.DARK)
    }
    val colors = when (theme) {
        AppTheme.DARK -> DarkColors
        AppTheme.LIGHT -> LightColors
        AppTheme.AMOLED -> AmoledColors
        AppTheme.GLASS -> GlassColors
    }
    val control = ThemeControl(theme) {
        theme = it
        prefs.edit().putString("theme", it.name).apply()
    }

    // Keeps the status and navigation bars readable for the chosen theme.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        val bar = if (theme == AppTheme.GLASS) GlassBackground.first() else colors.background
        window.statusBarColor = bar.toArgb()
        window.navigationBarColor = bar.toArgb()
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = theme == AppTheme.LIGHT
            isAppearanceLightNavigationBars = theme == AppTheme.LIGHT
        }
    }

    CompositionLocalProvider(LocalThemeControl provides control) {
        MaterialTheme(colorScheme = colors) {
            val backdrop = if (theme == AppTheme.GLASS) {
                Modifier.background(Brush.verticalGradient(GlassBackground))
            } else {
                Modifier
            }
            Box(Modifier.fillMaxSize().then(backdrop)) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = colors.background,
                    contentColor = colors.onBackground
                ) { content() }
            }
        }
    }
}
