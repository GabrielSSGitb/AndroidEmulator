package __PACKAGE__.ui.screens

import __PACKAGE__.core.AppLog
import __PACKAGE__.domain.model.Task
import __PACKAGE__.domain.model.TaskStats
import __PACKAGE__.domain.repository.TaskRepository
import __PACKAGE__.domain.usecase.GetTaskStats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val tasks: List<Task> = emptyList(),
    val stats: TaskStats = TaskStats(0, 0),
    val showCompleted: Boolean = true,
    val loading: Boolean = true,
) {
    val visible: List<Task> get() = if (showCompleted) tasks else tasks.filterNot { it.done }
}

/**
 * A plain Kotlin view model: no AndroidX, no Activity lifecycle. It takes the scope of
 * whoever created it (the composition) and exposes a StateFlow.
 */
class HomeViewModel(
    private val repository: TaskRepository,
    private val getTaskStats: GetTaskStats,
    private val scope: CoroutineScope,
) {
    private val showCompleted = MutableStateFlow(true)

    val state: StateFlow<HomeUiState> =
        combine(repository.observe(), showCompleted) { tasks, showDone ->
            HomeUiState(
                tasks = tasks,
                stats = getTaskStats(tasks),
                showCompleted = showDone,
                loading = false,
            )
        }.stateIn(scope, SharingStarted.Eagerly, HomeUiState())

    fun add(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        scope.launch { repository.add(clean) }
    }

    fun toggle(id: String) {
        scope.launch { repository.toggle(id) }
    }

    fun remove(id: String) {
        scope.launch { repository.remove(id) }
    }

    fun toggleFilter() {
        showCompleted.value = !showCompleted.value
        AppLog.d(TAG, "filter showCompleted=${showCompleted.value}")
    }

    private companion object {
        const val TAG = "HomeViewModel"
    }
}
