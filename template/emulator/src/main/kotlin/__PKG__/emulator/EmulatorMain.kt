package __PACKAGE__.emulator

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import __PACKAGE__.config.AppConfig
import __PACKAGE__.core.AppLog
import __PACKAGE__.emulator.device.DeviceCatalog
import __PACKAGE__.emulator.device.DeviceProfile
import __PACKAGE__.emulator.ui.EmulatorShell
import java.io.File

/**
 * Entry point of the __PROJECT_NAME__ emulator.
 *
 *   ./run dev     -> test environment, sample data
 *   ./run --real  -> production environment, data on disk
 *
 * The environment arrives through the -Dapp.env property (see emulator/build.gradle.kts);
 * device, theme and zoom arrive as arguments to this function.
 */
fun main(argv: Array<String>) {
    val args = EmulatorArgs.parse(argv)
    val config = AppConfig.load()
    val profile = DeviceCatalog.byId(args.deviceId ?: DeviceCatalog.defaultProfile.id)
    val initialZoom = args.zoom ?: DeviceCatalog.suggestedZoom(profile)
    val screenshotFolder = File("screenshots")

    AppLog.i("Emulator", "${config.appName} | environment=${config.environment.id} | ${profile.name}")
    if (config.environment.isProduction) {
        AppLog.w("Emulator", "REAL MODE: data is written to ${config.dataDir.path}")
    }

    application {
        val state = remember {
            EmulatorState(
                initialProfile = profile,
                initialDarkTheme = args.darkTheme ?: false,
                initialZoom = initialZoom,
                initialLandscape = args.landscape,
                initialOnline = !args.offline,
            )
        }

        // The emulator console is just a mirror of the app's AppLog.
        LaunchedEffect(Unit) {
            AppLog.stream.collect { state.record(it) }
        }

        val captureRef = remember { mutableStateOf<ScreenCapture?>(null) }
        val size = remember(profile, initialZoom) { windowSize(profile, initialZoom) }
        val windowState = rememberWindowState(size = size, position = WindowPosition(Alignment.Center))

        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = windowTitle(config.appName, config.environment.id),
            onPreviewKeyEvent = { event ->
                handleKey(event, state) { captureRef.value?.capture() }
            },
        ) {
            // The area Compose reports is relative to the window content, so the Robot
            // origin has to be the contentPane - not the window with its title bar.
            val capture = remember { ScreenCapture(state, window, window.contentPane, screenshotFolder) }
            LaunchedEffect(capture) { captureRef.value = capture }

            EmulatorShell(state = state, config = config, capture = capture)

            // Automated check: open, take a screenshot and close by itself.
            if (args.autoCloseSeconds > 0) {
                LaunchedEffect(Unit) {
                    delay(args.autoCloseSeconds * 1000L)
                    if (args.screenshotOnClose) capture.capture()
                    delay(400)
                    AppLog.i("Emulator", "closing (--smoke)")
                    exitApplication()
                }
            }
        }
    }
}

private fun windowTitle(appName: String, environment: String): String =
    "$appName - emulator [${environment.uppercase()}]"

/**
 * The window has to fit the side panel (268dp), the device and the console.
 *
 * The device screen is measured in physical pixels (dp x zoom); the window, in logical
 * pixels. Dividing by the Windows scale (125%, 150%...) converts one into the other.
 */
private fun windowSize(profile: DeviceProfile, zoom: Float): DpSize {
    val scale = DeviceCatalog.screenScale()
    val deviceWidth = (profile.widthDp + profile.bezelDp * 2) * zoom / scale
    val deviceHeight = (profile.heightDp + profile.bezelDp * 2) * zoom / scale

    val width = (PANEL_WIDTH + deviceWidth + 70f).coerceAtMost(DeviceCatalog.usableScreenWidth())
    val height = (deviceHeight + DeviceCatalog.FIXED_CHROME).coerceAtMost(DeviceCatalog.usableScreenHeight())

    return DpSize(width.dp, height.dp)
}

/** Width of the control panel, same as in ControlPanel. */
private const val PANEL_WIDTH = 268f

/** Keyboard shortcuts. They sit at window level so they work even with focus in the app. */
private fun handleKey(event: KeyEvent, state: EmulatorState, capture: () -> Unit): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    if (event.key == Key.Escape) {
        state.back()
        return true
    }
    if (!event.isCtrlPressed) return false

    return when (event.key) {
        Key.R -> { state.restartApp(); true }
        Key.G -> { state.rotate(); true }
        Key.D -> { state.toggleTheme(); true }
        Key.N -> { state.toggleNetwork(); true }
        Key.L -> { state.clearLogs(); true }
        Key.H -> { state.goHome(); true }
        Key.S -> { capture(); true }
        else -> false
    }
}
