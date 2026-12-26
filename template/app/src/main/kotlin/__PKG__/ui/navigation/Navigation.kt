package __PACKAGE__.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Navigation without a library: a stack of screens held in Compose state.
 * For a small app this is enough, and it keeps the whole flow visible in one file.
 */
sealed interface Screen {
    data object Home : Screen
    data class Detail(val taskId: String) : Screen
    data object Settings : Screen
}

class Navigator(initial: Screen = Screen.Home) {
    var stack by mutableStateOf(listOf(initial))
        private set

    val current: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun go(destination: Screen) {
        stack = stack + destination
    }

    fun back(): Boolean {
        if (!canGoBack) return false
        stack = stack.dropLast(1)
        return true
    }

    fun resetTo(destination: Screen) {
        stack = listOf(destination)
    }
}

@Composable
fun rememberNavigator(initial: Screen = Screen.Home): Navigator = remember { Navigator(initial) }
