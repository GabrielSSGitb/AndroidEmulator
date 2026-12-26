package __PACKAGE__.emulator.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colors of the emulator "shell" - unrelated to the app theme, which lives inside the screen.
object Chrome {
    val background = Color(0xFF0E1015)
    val panel = Color(0xFF161A22)
    val border = Color(0xFF262C38)
    val text = Color(0xFFE6E9F2)
    val textMuted = Color(0xFF9AA3B8)
    val accent = Color(0xFF5B7CFF)
    val dev = Color(0xFF3DD68C)
    val prod = Color(0xFFFF6B6B)
    val bezel = Color(0xFF1B1E26)
}

private val Scheme = darkColorScheme(
    primary = Chrome.accent,
    onPrimary = Color.White,
    background = Chrome.background,
    onBackground = Chrome.text,
    surface = Chrome.panel,
    onSurface = Chrome.text,
    surfaceVariant = Color(0xFF1E2430),
    onSurfaceVariant = Chrome.textMuted,
    outline = Chrome.border,
    error = Chrome.prod,
)

@Composable
fun EmulatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
