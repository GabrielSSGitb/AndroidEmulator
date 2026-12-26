package __PACKAGE__.emulator.device

import java.awt.GraphicsEnvironment

enum class Notch { NONE, HOLE, PILL }

/**
 * A virtual device. Every measurement is in dp - the same unit the app works in - so
 * switching profiles really does test the layout at another screen size.
 */
data class DeviceProfile(
    val id: String,
    val name: String,
    val widthDp: Int,
    val heightDp: Int,
    val cornerDp: Int,
    val bezelDp: Int,
    val statusBarDp: Int,
    val navBarDp: Int,
    val notch: Notch,
    val density: String,
)

object DeviceCatalog {

    val all: List<DeviceProfile> = listOf(
        DeviceProfile("pixel9", "Pixel 9", 412, 923, 34, 10, 28, 44, Notch.HOLE, "420 dpi"),
        DeviceProfile("pixel9pro", "Pixel 9 Pro XL", 448, 998, 38, 10, 30, 44, Notch.HOLE, "480 dpi"),
        DeviceProfile("pixel7a", "Pixel 7a", 412, 892, 30, 10, 26, 44, Notch.HOLE, "400 dpi"),
        DeviceProfile("galaxys24", "Galaxy S24", 384, 832, 28, 9, 26, 44, Notch.HOLE, "450 dpi"),
        DeviceProfile("compact", "Compact 5in", 360, 640, 22, 9, 24, 40, Notch.NONE, "320 dpi"),
        DeviceProfile("foldopen", "Foldable, open", 674, 841, 26, 10, 28, 46, Notch.PILL, "390 dpi"),
        DeviceProfile("tablet10", "Tablet 10in", 800, 1180, 24, 12, 26, 48, Notch.NONE, "320 dpi"),
    )

    val defaultProfile: DeviceProfile get() = byId("__DEVICE__")

    fun byId(id: String?): DeviceProfile =
        all.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: all.first()

    /**
     * Starting zoom that makes the device fit on the computer screen. Without it a
     * 1180dp tablet opens taller than the monitor and the bottom falls off screen.
     *
     * Three units meet here: dp (the device), physical pixels (dp x zoom) and Windows
     * logical pixels (physical / scale - 1.5 when the system runs at 150%). The math is
     * done in logical pixels, which is what the window is measured in.
     */
    fun suggestedZoom(profile: DeviceProfile): Float {
        val available = usableScreenHeight() * 0.80f - FIXED_CHROME
        val neededDp = (profile.heightDp + profile.bezelDp * 2).toFloat()
        return (available * screenScale() / neededDp).coerceIn(0.40f, 1.0f)
    }

    /** Usable height (taskbar excluded), in logical pixels. */
    fun usableScreenHeight(): Float = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.height.toFloat()
    }.getOrDefault(800f)

    fun usableScreenWidth(): Float = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds.width.toFloat()
    }.getOrDefault(1280f)

    /** Windows display scale: 1.0 at 100%, 1.5 at 150%. */
    fun screenScale(): Float = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment()
            .defaultScreenDevice.defaultConfiguration.defaultTransform.scaleX.toFloat()
    }.getOrDefault(1f).coerceAtLeast(0.5f)

    /** Side panel + console + title bar + margins, in logical pixels. */
    const val FIXED_CHROME = 250f
}
