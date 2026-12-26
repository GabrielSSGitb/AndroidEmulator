package __PACKAGE__.domain.repository

import __PACKAGE__.domain.model.Task
import kotlinx.coroutines.flow.Flow

/**
 * The contract knows nothing about where the data comes from. In dev the AppContainer
 * hands out an in-memory implementation with sample data; in prod, the one that writes
 * to disk.
 */
interface TaskRepository {
    fun observe(): Flow<List<Task>>
    suspend fun add(title: String, description: String = ""): Task
    suspend fun toggle(id: String)
    suspend fun remove(id: String)
    suspend fun find(id: String): Task?
}
