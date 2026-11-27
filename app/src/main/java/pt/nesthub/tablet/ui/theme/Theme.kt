package pt.nesthub.tablet.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NestBlue = Color(0xFF1A73E8)
private val NestSurface = Color(0xFF121212)
private val NestAmbientOverlay = Color(0x66000000)

private val DarkColors =
    darkColorScheme(
        primary = NestBlue,
        secondary = Color(0xFF8AB4F8),
        background = NestSurface,
        surface = Color(0xFF1E1E1E),
        onBackground = Color.White,
        onSurface = Color.White,
    )

private val LightColors =
    lightColorScheme(
        primary = NestBlue,
        secondary = Color(0xFF1967D2),
        background = Color(0xFFF8F9FA),
        surface = Color.White,
    )

@Composable
fun NestHubTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}

val AmbientScrim = NestAmbientOverlay