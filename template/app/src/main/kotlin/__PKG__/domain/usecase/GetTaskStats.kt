package __PACKAGE__.domain.usecase

import __PACKAGE__.domain.model.Task
import __PACKAGE__.domain.model.TaskStats

/**
 * Minimal use case, here to show where business rules belong: outside the UI and
 * outside the repository, testable without Compose.
 */
class GetTaskStats {
    operator fun invoke(tasks: List<Task>): TaskStats =
        TaskStats(total = tasks.size, done = tasks.count { it.done })
}
