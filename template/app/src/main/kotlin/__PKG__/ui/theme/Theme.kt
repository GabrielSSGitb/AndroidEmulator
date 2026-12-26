package __PACKAGE__.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// __APP_LABEL__ palette. Change these colors and the whole app follows.
private val Brand = Color(0xFF3D5AFE)
private val BrandLight = Color(0xFF9FB0FF)
private val Accent = Color(0xFF00BFA5)
private val Danger = Color(0xFFD32F2F)

private val LightScheme = lightColorScheme(
    primary = Brand,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE2FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = Accent,
    onSecondary = Color.White,
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF14161C),
    surface = Color.White,
    onSurface = Color(0xFF14161C),
    surfaceVariant = Color(0xFFE6E8F0),
    onSurfaceVariant = Color(0xFF454956),
    outline = Color(0xFFBFC3D2),
    error = Danger,
)

private val DarkScheme = darkColorScheme(
    primary = BrandLight,
    onPrimary = Color(0xFF001A6E),
    primaryContainer = Color(0xFF2A3F9E),
    onPrimaryContainer = Color(0xFFDDE2FF),
    secondary = Accent,
    onSecondary = Color(0xFF00342C),
    background = Color(0xFF101217),
    onBackground = Color(0xFFE4E6EE),
    surface = Color(0xFF171A21),
    onSurface = Color(0xFFE4E6EE),
    surfaceVariant = Color(0xFF2A2E39),
    onSurfaceVariant = Color(0xFFC2C6D4),
    outline = Color(0xFF4A4F5D),
    error = Color(0xFFFF8A80),
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content,
    )
}
