package __PACKAGE__.emulator

/**
 * Command line arguments for the emulator. `./run` fills them in, but you can call it
 * directly too:
 *
 *   ./gradlew :emulator:run -PappEnv=dev -PappArgs="--device pixel9 --theme dark"
 */
data class EmulatorArgs(
    val deviceId: String? = null,
    val darkTheme: Boolean? = null,
    val landscape: Boolean = false,
    val zoom: Float? = null,
    val offline: Boolean = false,
    /** Seconds before closing itself. 0 = never. Used by automated checks. */
    val autoCloseSeconds: Int = 0,
    /** Takes a screenshot before closing in autoCloseSeconds mode. */
    val screenshotOnClose: Boolean = false,
) {
    companion object {
        fun parse(argv: Array<String>): EmulatorArgs {
            var args = EmulatorArgs()
            var i = 0
            fun next(): String? = argv.getOrNull(++i)

            while (i < argv.size) {
                when (val current = argv[i]) {
                    "--device", "-d" -> args = args.copy(deviceId = next())
                    "--theme", "-t" -> args = args.copy(darkTheme = next()?.startsWith("d") == true)
                    "--zoom", "-z" -> args = args.copy(zoom = next()?.toFloatOrNull())
                    "--landscape" -> args = args.copy(landscape = true)
                    "--offline" -> args = args.copy(offline = true)
                    "--smoke" -> args = args.copy(
                        autoCloseSeconds = next()?.toIntOrNull() ?: 8,
                        screenshotOnClose = true,
                    )
                    "--help", "-h" -> {
                        println(HELP)
                        kotlin.system.exitProcess(0)
                    }
                    else -> if (current.isNotBlank()) println("[emulator] ignored argument: $current")
                }
                i++
            }
            return args
        }

        private val HELP = """
            __PROJECT_NAME__ emulator

              --device <id>    initial device (see the list in the side panel)
              --theme dark     start in dark theme (light for the light one)
              --zoom 0.9       scale of the device screen
              --landscape      start rotated
              --offline        start with the network off
              --smoke <sec>    open, take a screenshot and close by itself
        """.trimIndent()
    }
}
