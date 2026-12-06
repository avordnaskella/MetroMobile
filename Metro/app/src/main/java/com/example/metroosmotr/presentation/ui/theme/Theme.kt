package com.example.metroosmotr.presentation.ui.theme


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MetroBlue,
    onPrimary = Color.White,

    primaryContainer = Color(0xFFE8F0FE),
    onPrimaryContainer = Color(0xFF163D78),

    secondary = MetroSecondaryText,
    onSecondary = Color.White,

    tertiary = MetroBlue,
    onTertiary = Color.White,

    background = MetroBackground,
    onBackground = MetroText,

    surface = MetroSurface,
    onSurface = MetroText,

    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = MetroSecondaryText,

    outline = MetroOutline,

    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFBE3E3),
    onErrorContainer = Color(0xFF8E1B1B)
)

private val DarkColorScheme = darkColorScheme(
    primary = MetroDarkBlue,
    onPrimary = Color(0xFF10233D),

    primaryContainer = Color(0xFF24446D),
    onPrimaryContainer = Color(0xFFDCEAFF),

    secondary = MetroDarkSecondaryText,
    onSecondary = Color(0xFF202A36),

    tertiary = MetroDarkBlue,
    onTertiary = Color(0xFF10233D),

    background = MetroDarkBackground,
    onBackground = MetroDarkText,

    surface = MetroDarkSurface,
    onSurface = MetroDarkText,

    surfaceVariant = Color(0xFF293440),
    onSurfaceVariant = MetroDarkSecondaryText,

    outline = MetroDarkOutline,

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun MetroOsmotrTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
){
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}