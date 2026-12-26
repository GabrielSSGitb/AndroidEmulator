package __PACKAGE__.core

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

data class LogEntry(
    val level: LogLevel,
    val tag: String,
    val message: String,
    val time: LocalTime = LocalTime.now(),
) {
    fun format(): String = "%s %-5s %-14s %s".format(CLOCK.format(time), level.name, tag, message)

    private companion object {
        val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}

/**
 * The app log. The emulator console subscribes to [stream] and shows the lines live;
 * outside the emulator they fall through to stdout. That is why the log lives in :app
 * and not in :emulator.
 */
object AppLog {
    private val _stream = MutableSharedFlow<LogEntry>(
        replay = 200,
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val stream: SharedFlow<LogEntry> = _stream.asSharedFlow()

    /** Set to false to stop echoing to the terminal when a console is already showing. */
    @Volatile
    var echoToStdout: Boolean = true

    var minLevel: LogLevel = LogLevel.DEBUG

    fun d(tag: String, message: String) = log(LogLevel.DEBUG, tag, message)
    fun i(tag: String, message: String) = log(LogLevel.INFO, tag, message)
    fun w(tag: String, message: String) = log(LogLevel.WARN, tag, message)
    fun e(tag: String, message: String, error: Throwable? = null) =
        log(LogLevel.ERROR, tag, if (error == null) message else "$message -> $error")

    fun log(level: LogLevel, tag: String, message: String) {
        if (level.ordinal < minLevel.ordinal) return
        val entry = LogEntry(level, tag, message)
        _stream.tryEmit(entry)
        if (echoToStdout) println(entry.format())
    }
}
