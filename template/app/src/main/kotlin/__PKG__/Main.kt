package __PACKAGE__

import __PACKAGE__.core.AppLog
import __PACKAGE__.di.AppContainer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * The "console" runnable: runs the app with no UI at all.
 *
 *   ./run dev    -r console
 *   ./run --real -r console
 *
 * Handy for exercising domain and data without booting the emulator - and a mold for
 * any command line routine the project ends up needing.
 */
fun main(args: Array<String>) = runBlocking {
    val container = AppContainer()
    val config = container.config

    println("")
    println("=== ${config.appName} (console mode) ===")
    println("environment : ${config.environment.id}")
    println("api         : ${config.apiBaseUrl}")
    println("data        : ${if (config.useSampleData) "in-memory sample" else config.dataDir.path}")
    if (args.isNotEmpty()) println("args        : ${args.joinToString(" ")}")
    println("")

    val tasks = container.taskRepository.observe().first()
    val stats = container.getTaskStats(tasks)

    if (tasks.isEmpty()) {
        println("No tasks stored yet.")
    } else {
        tasks.forEach { println(" [${if (it.done) "x" else " "}] ${it.title}") }
    }
    println("")
    println("${stats.done}/${stats.total} done (${(stats.progress * 100).toInt()}%)")
    AppLog.i("Console", "run finished")
}
