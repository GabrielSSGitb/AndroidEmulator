package __PACKAGE__.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Priority(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High"),
}

/**
 * Sample model. Swap it for your own - the rest of the structure (repository,
 * view model, screens) is already wired to it and works as a mold.
 */
@Serializable
data class Task(
    val id: String,
    val title: String,
    val description: String = "",
    val done: Boolean = false,
    val priority: Priority = Priority.NORMAL,
    val createdAt: Long = 0L,
)

data class TaskStats(val total: Int, val done: Int) {
    val pending: Int get() = total - done
    val progress: Float get() = if (total == 0) 0f else done.toFloat() / total
}
