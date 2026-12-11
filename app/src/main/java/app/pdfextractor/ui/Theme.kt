package app.pdfextractor.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF1A237E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF0A0F4F),
    secondary = Color(0xFF00838F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2EBF2),
    tertiary = Color(0xFFE65100),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6E8F2)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB8C3FF),
    onPrimary = Color(0xFF0A0F4F),
    primaryContainer = Color(0xFF2C3794),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFF4DD0E1),
    onSecondary = Color(0xFF00363C),
    secondaryContainer = Color(0xFF004F58),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF11131A),
    surface = Color(0xFF1A1C25),
    surfaceVariant = Color(0xFF2A2D3A)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
