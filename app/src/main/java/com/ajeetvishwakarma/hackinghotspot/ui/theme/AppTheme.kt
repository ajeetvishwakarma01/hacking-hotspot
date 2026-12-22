package com.ajeetvishwakarma.hackinghotspot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val preferenceValue: String, val label: String) {
    SYSTEM("system", "System default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
}

private val Midnight = Color(0xFF080B14)
private val MidnightSurface = Color(0xFF111827)
private val LightBackground = Color(0xFFF5F7FC)
private val LightSurface = Color(0xFFFFFFFF)
private val ElectricBlue = Color(0xFF4D8DFF)
private val SoftPurple = Color(0xFFB59AFF)
private val TextOnDark = Color(0xFFF4F6FC)
private val MutedOnDark = Color(0xFFA3ADC2)
private val TextOnLight = Color(0xFF111827)
private val MutedOnLight = Color(0xFF667085)

private val DarkColors = darkColorScheme(
    primary = ElectricBlue,
    secondary = SoftPurple,
    background = Midnight,
    surface = MidnightSurface,
    onPrimary = Color.White,
    onSecondary = Color(0xFF19112A),
    onBackground = TextOnDark,
    onSurface = TextOnDark,
    surfaceVariant = Color(0xFF1B2435),
    onSurfaceVariant = MutedOnDark,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF286DE0),
    secondary = Color(0xFF7653C6),
    background = LightBackground,
    surface = LightSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextOnLight,
    onSurface = TextOnLight,
    surfaceVariant = Color(0xFFE9EDF6),
    onSurfaceVariant = MutedOnLight,
)

@Composable
fun HackingHotspotTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
