package __PACKAGE__.ui

import __PACKAGE__.data.InMemoryTaskRepository
import __PACKAGE__.domain.usecase.GetTaskStats
import __PACKAGE__.ui.screens.HomeViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun `initial state carries the repository tasks`() = runTest {
        val repo = InMemoryTaskRepository(sampleData = true)
        val vm = HomeViewModel(repo, GetTaskStats(), backgroundScope)

        val state = vm.state.first { !it.loading }

        assertTrue(state.tasks.isNotEmpty())
        assertEquals(state.tasks.size, state.stats.total)
    }

    @Test
    fun `a blank title never becomes a task`() = runTest {
        val repo = InMemoryTaskRepository(sampleData = false)
        val vm = HomeViewModel(repo, GetTaskStats(), backgroundScope)

        vm.add("   ")

        assertTrue(repo.observe().first().isEmpty())
    }

    @Test
    fun `the filter hides completed tasks`() = runTest {
        val repo = InMemoryTaskRepository(sampleData = false)
        val vm = HomeViewModel(repo, GetTaskStats(), backgroundScope)
        val task = repo.add("Done one")
        repo.toggle(task.id)

        val withAll = vm.state.first { it.tasks.size == 1 }
        assertEquals(1, withAll.visible.size)

        vm.toggleFilter()
        val filtered = vm.state.first { !it.showCompleted }
        assertTrue(filtered.visible.isEmpty())
    }
}
