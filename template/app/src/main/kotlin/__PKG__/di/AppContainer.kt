package __PACKAGE__.di

import __PACKAGE__.config.AppConfig
import __PACKAGE__.config.Environment
import __PACKAGE__.core.AppLog
import __PACKAGE__.core.LogLevel
import __PACKAGE__.data.FileTaskRepository
import __PACKAGE__.data.InMemoryTaskRepository
import __PACKAGE__.domain.repository.TaskRepository
import __PACKAGE__.domain.usecase.GetTaskStats

/**
 * Hand-rolled dependency injection: a single place that decides what each environment
 * uses. No library, no annotations, no code generation - it reads top to bottom.
 *
 * To move to Koin/Hilt later, replace this class: nothing outside it ever builds a
 * repository directly.
 */
class AppContainer(val config: AppConfig = AppConfig.load()) {

    init {
        AppLog.minLevel = runCatching { LogLevel.valueOf(config.logLevel) }.getOrDefault(LogLevel.DEBUG)
        AppLog.i(TAG, "environment=${config.environment.id} data=${if (config.useSampleData) "sample" else "disk"}")
    }

    val taskRepository: TaskRepository by lazy {
        if (config.useSampleData) {
            InMemoryTaskRepository(sampleData = true)
        } else {
            config.dataDir.mkdirs()
            FileTaskRepository(config.dataDir)
        }
    }

    val getTaskStats: GetTaskStats by lazy { GetTaskStats() }

    companion object {
        private const val TAG = "AppContainer"

        /** Shortcut for tests: always in memory, always in the TEST environment. */
        fun forTests(): AppContainer = AppContainer(AppConfig.load(Environment.TEST).copy(useSampleData = true))
    }
}
