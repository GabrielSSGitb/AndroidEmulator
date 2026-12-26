package __PACKAGE__.runtime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The contract between the app and the emulator.
 *
 * :app never imports anything from :emulator - the dependency only runs the other way.
 * Whatever the app needs to know about the "device" (size, orientation, theme, network,
 * back button, toast) arrives through these composition locals, which the emulator
 * fills in. Any other host (a real Android app, say) just provides the same values.
 */

enum class Orientation { PORTRAIT, LANDSCAPE }

@Immutable
data class DeviceInsets(val topDp: Int = 28, val bottomDp: Int = 44)

@Immutable
data class DeviceInfo(
    val name: String = "Desktop",
    val widthDp: Int = 412,
    val heightDp: Int = 892,
    val orientation: Orientation = Orientation.PORTRAIT,
    val darkTheme: Boolean = false,
    val online: Boolean = true,
    val insets: DeviceInsets = DeviceInsets(),
) {
    /** Simple breakpoint: under 600dp wide the layout is a phone layout. */
    val isCompact: Boolean get() = widthDp < 600
}

val LocalDeviceInfo = staticCompositionLocalOf { DeviceInfo() }

/** Shows a short message on the device screen (the emulator draws the bubble). */
fun interface Toaster {
    fun show(message: String)
}

val LocalToaster = staticCompositionLocalOf<Toaster> {
    Toaster { println("[toast] $it") }
}

class BackCallback(var enabled: Boolean, internal val action: () -> Unit)

/**
 * Stack of back-button callbacks, in the spirit of Android's OnBackPressedDispatcher:
 * whoever registered last and is still enabled handles it first.
 */
class BackDispatcher {
    private val callbacks = mutableListOf<BackCallback>()

    fun register(callback: BackCallback) {
        callbacks += callback
    }

    fun unregister(callback: BackCallback) {
        callbacks -= callback
    }

    /** @return true when someone handled it; false when there is nothing to go back to. */
    fun dispatch(): Boolean {
        val target = callbacks.lastOrNull { it.enabled } ?: return false
        target.action()
        return true
    }
}

val LocalBackDispatcher = compositionLocalOf { BackDispatcher() }

/** Same idea as Android's BackHandler: while [enabled], [onBack] intercepts the back. */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val dispatcher = LocalBackDispatcher.current
    val currentOnBack by rememberUpdatedState(onBack)
    val callback = remember { BackCallback(enabled) { currentOnBack() } }

    SideEffect { callback.enabled = enabled }

    DisposableEffect(dispatcher) {
        dispatcher.register(callback)
        onDispose { dispatcher.unregister(callback) }
    }
}
