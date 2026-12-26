package __PACKAGE__.config

import java.io.File
import java.util.Properties

/**
 * Runtime environments. `./run` picks one of them:
 *
 *   ./run dev     -> [Environment.DEV]   (config/dev.properties)
 *   ./run --real  -> [Environment.PROD]  (config/prod.properties)
 *
 * [Environment.TEST] is what the unit tests run under.
 */
enum class Environment(val id: String) {
    DEV("dev"),
    PROD("prod"),
    TEST("test");

    val isProduction: Boolean get() = this == PROD

    companion object {
        fun from(id: String?): Environment =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: DEV
    }
}

/**
 * App configuration, read from `config/<environment>.properties`.
 *
 * Gradle injects `app.env` and `app.configDir` (see `app/build.gradle.kts`), so running
 * inside the emulator, from the console or from the tests always reads the same file.
 */
data class AppConfig(
    val environment: Environment,
    val appName: String,
    val apiBaseUrl: String,
    val requestTimeoutMs: Long,
    val useSampleData: Boolean,
    val showDebugTools: Boolean,
    val logLevel: String,
    val dataDir: File,
) {
    val isDebug: Boolean get() = !environment.isProduction

    companion object {
        fun load(environment: Environment = currentEnvironment()): AppConfig {
            val props = readProperties(environment)
            fun get(key: String, fallback: String): String =
                System.getProperty(key) ?: props.getProperty(key) ?: fallback

            return AppConfig(
                environment = environment,
                appName = get("app.name", "__APP_LABEL__"),
                apiBaseUrl = get("api.baseUrl", "http://localhost:8080"),
                requestTimeoutMs = get("api.timeoutMs", "15000").toLongOrNull() ?: 15_000L,
                useSampleData = get("data.useSample", "true").isTrue(),
                showDebugTools = get("debug.tools", "true").isTrue(),
                logLevel = get("log.level", "DEBUG").uppercase(),
                dataDir = File(get("data.dir", "data/${environment.id}")).absoluteFile,
            )
        }

        fun currentEnvironment(): Environment =
            Environment.from(System.getProperty("app.env") ?: System.getenv("APP_ENV"))

        private fun configDir(): File =
            File(System.getProperty("app.configDir") ?: "config").absoluteFile

        private fun readProperties(environment: Environment): Properties {
            val props = Properties()
            // TEST inherits DEV: one less file to keep in sync.
            val name = if (environment == Environment.TEST) "dev" else environment.id
            val file = File(configDir(), "$name.properties")
            if (file.isFile) {
                file.inputStream().use { props.load(it) }
            }
            return props
        }

        private fun String.isTrue(): Boolean = trim().equals("true", ignoreCase = true)
    }
}
