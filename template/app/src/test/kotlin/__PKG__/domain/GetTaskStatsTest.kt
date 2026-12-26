package __PACKAGE__.domain

import __PACKAGE__.domain.model.Task
import __PACKAGE__.domain.usecase.GetTaskStats
import org.junit.Assert.assertEquals
import org.junit.Test

class GetTaskStatsTest {

    private val stats = GetTaskStats()

    @Test
    fun `empty list does not divide by zero`() {
        val result = stats(emptyList())
        assertEquals(0, result.total)
        assertEquals(0f, result.progress, 0.0001f)
    }

    @Test
    fun `counts done and pending`() {
        val result = stats(
            listOf(
                Task(id = "1", title = "a", done = true),
                Task(id = "2", title = "b", done = false),
                Task(id = "3", title = "c", done = true),
            ),
        )
        assertEquals(3, result.total)
        assertEquals(2, result.done)
        assertEquals(1, result.pending)
        assertEquals(0.666f, result.progress, 0.01f)
    }
}
