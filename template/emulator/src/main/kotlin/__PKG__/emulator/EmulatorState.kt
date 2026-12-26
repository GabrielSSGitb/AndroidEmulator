package __PACKAGE__.emulator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import __PACKAGE__.core.AppLog
import __PACKAGE__.core.LogEntry
import __PACKAGE__.emulator.device.DeviceCatalog
import __PACKAGE__.emulator.device.DeviceProfile
import __PACKAGE__.runtime.BackDispatcher
import __PACKAGE__.runtime.DeviceInfo
import __PACKAGE__.runtime.DeviceInsets
import __PACKAGE__.runtime.Orientation

data class ToastMessage(val id: Long, val text: String)

/**
 * Emulator state: device, orientation, theme, network, zoom, console and the back
 * button stack. All of it in Compose state, so any change here redraws the device
 * screen right away.
 */
class EmulatorState(
    initialProfile: DeviceProfile = DeviceCatalog.defaultProfile,
    initialDarkTheme: Boolean = false,
    initialZoom: Float = DeviceCatalog.suggestedZoom(initialProfile),
    initialLandscape: Boolean = false,
    initialOnline: Boolean = true,
) {
    var profile by mutableStateOf(initialProfile)
        private set
    var landscape by mutableStateOf(initialLandscape)
        private set
    var darkTheme by mutableStateOf(initialDarkTheme)
        private set
    var zoom by mutableStateOf(initialZoom)
    var online by mutableStateOf(initialOnline)
        private set

    var showConsole by mutableStateOf(true)
    var logFilter by mutableStateOf("")
    var atHomeScreen by mutableStateOf(false)
        private set
    var showingRecents by mutableStateOf(false)
        private set

    /** Bumping this key throws the app composition away - the "close and reopen". */
    var appKey by mutableStateOf(0)
        private set

    var toast by mutableStateOf<ToastMessage?>(null)
        private set

    var lastScreenshot by mutableStateOf<String?>(null)

    val backDispatcher = BackDispatcher()
    val logs = mutableStateListOf<LogEntry>()

    val visibleLogs: List<LogEntry>
        get() = if (logFilter.isBlank()) {
            logs
        } else {
            logs.filter {
                it.message.contains(logFilter, true) ||
                    it.tag.contains(logFilter, true) ||
                    it.level.name.contains(logFilter, true)
            }
        }

    val deviceInfo: DeviceInfo
        get() = DeviceInfo(
            name = profile.name,
            widthDp = if (landscape) profile.heightDp else profile.widthDp,
            heightDp = if (landscape) profile.widthDp else profile.heightDp,
            orientation = if (landscape) Orientation.LANDSCAPE else Orientation.PORTRAIT,
            darkTheme = darkTheme,
            online = online,
            insets = DeviceInsets(topDp = profile.statusBarDp, bottomDp = profile.navBarDp),
        )

    fun switchDevice(next: DeviceProfile) {
        if (next.id == profile.id) return
        profile = next
        zoom = DeviceCatalog.suggestedZoom(next)
        AppLog.i(TAG, "device -> ${next.name} (${next.widthDp}x${next.heightDp} dp)")
        showToast("Device: ${next.name}")
    }

    fun rotate() {
        landscape = !landscape
        AppLog.i(TAG, "orientation -> ${if (landscape) "landscape" else "portrait"}")
    }

    fun toggleTheme() {
        darkTheme = !darkTheme
        AppLog.i(TAG, "theme -> ${if (darkTheme) "dark" else "light"}")
    }

    fun toggleNetwork() {
        online = !online
        AppLog.w(TAG, "network -> ${if (online) "online" else "offline"}")
        showToast(if (online) "Network on" else "Network off")
    }

    fun restartApp() {
        appKey++
        atHomeScreen = false
        showingRecents = false
        AppLog.i(TAG, "app restarted (state cleared)")
        showToast("App restarted")
    }

    fun goHome() {
        atHomeScreen = true
        showingRecents = false
    }

    fun openApp() {
        atHomeScreen = false
        showingRecents = false
    }

    fun toggleRecents() {
        showingRecents = !showingRecents
    }

    /** Device back button: the app gets the first word. */
    fun back() {
        when {
            showingRecents -> showingRecents = false
            atHomeScreen -> Unit
            backDispatcher.dispatch() -> Unit
            else -> showToast("Nothing to go back to - the app is on its first screen")
        }
    }

    fun showToast(text: String) {
        toast = ToastMessage(System.nanoTime(), text)
    }

    fun clearToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    fun clearLogs() {
        logs.clear()
        AppLog.d(TAG, "console cleared")
    }

    fun record(entry: LogEntry) {
        logs += entry
        if (logs.size > LOG_LIMIT) repeat(logs.size - LOG_LIMIT) { logs.removeAt(0) }
    }

    private companion object {
        const val TAG = "Emulator"
        const val LOG_LIMIT = 500
    }
}
