package __PACKAGE__.emulator

import __PACKAGE__.core.AppLog
import java.awt.Component
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Window
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.imageio.ImageIO

/**
 * Captures the virtual device screen.
 *
 * It uses java.awt.Robot over the real coordinates of the window content: Compose
 * Desktop draws through Skia, so there is no "composition bitmap" to read without
 * rendering the whole scene off screen again. Grabbing the window rectangle is cheaper
 * and shows exactly what the developer is looking at.
 */
object Screenshot {

    private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    fun capture(
        component: Component,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        folder: File,
    ): File? = runCatching {
        if (width <= 0 || height <= 0) error("invalid area: ${width}x$height")
        val origin = component.locationOnScreen
        val area = Rectangle(origin.x + x, origin.y + y, width, height)
        val image = Robot().createScreenCapture(area)

        folder.mkdirs()
        val target = File(folder, "screen-${STAMP.format(LocalDateTime.now())}.png")
        ImageIO.write(image, "png", target)
        AppLog.i(TAG, "screenshot saved to ${target.path}")
        target
    }.onFailure {
        AppLog.e(TAG, "could not capture the screen", it)
    }.getOrNull()

    private const val TAG = "Screenshot"
}

/**
 * Ties the drawn device area to the Robot: Compose reports where the screen sits inside
 * the window, and this controller keeps it until someone asks for a screenshot.
 */
class ScreenCapture(
    private val state: EmulatorState,
    private val window: Window,
    private val component: Component,
    private val folder: File,
) {
    private var x = 0
    private var y = 0
    private var width = 0
    private var height = 0

    fun setArea(x: Int, y: Int, width: Int, height: Int) {
        this.x = x
        this.y = y
        this.width = width
        this.height = height
    }

    fun capture(): File? {
        // Robot photographs what is ON SCREEN: if another window sits on top, that is
        // what ends up in the picture. toFront() alone is not enough - Windows blocks
        // focus stealing. Turning alwaysOnTop on for a moment raises the window without
        // needing focus at all.
        val wasAlwaysOnTop = window.isAlwaysOnTop
        window.isAlwaysOnTop = true
        window.toFront()
        Thread.sleep(220)

        // With no known area (screenshot asked before the first draw), use the whole window.
        val useWholeWindow = width <= 0 || height <= 0
        val file = Screenshot.capture(
            component = component,
            x = if (useWholeWindow) 0 else x,
            y = if (useWholeWindow) 0 else y,
            width = if (useWholeWindow) component.width else width,
            height = if (useWholeWindow) component.height else height,
            folder = folder,
        )
        if (file == null) {
            state.showToast("Could not capture the screen")
        } else {
            state.lastScreenshot = file.name
            state.showToast("Screenshot saved to screenshots/")
        }
        window.isAlwaysOnTop = wasAlwaysOnTop
        return file
    }
}
