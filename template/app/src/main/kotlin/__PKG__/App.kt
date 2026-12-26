package __PACKAGE__

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import __PACKAGE__.di.AppContainer
import __PACKAGE__.runtime.BackHandler
import __PACKAGE__.runtime.LocalDeviceInfo
import __PACKAGE__.ui.navigation.Screen
import __PACKAGE__.ui.navigation.rememberNavigator
import __PACKAGE__.ui.screens.HomeScreen
import __PACKAGE__.ui.screens.HomeViewModel
import __PACKAGE__.ui.screens.SettingsScreen
import __PACKAGE__.ui.screens.TaskDetailScreen
import __PACKAGE__.ui.theme.AppTheme

/**
 * Root of the app.
 *
 * This is the single entry point of the UI: the emulator calls it inside the phone
 * frame, and any other host (an Android APK, for instance) would call the same one.
 */
@Composable
fun AppRoot(container: AppContainer = remember { AppContainer() }) {
    val device = LocalDeviceInfo.current

    AppTheme(darkTheme = device.darkTheme) {
        val scope = rememberCoroutineScope()
        val navigator = rememberNavigator()
        val homeViewModel = remember(container) {
            HomeViewModel(container.taskRepository, container.getTaskStats, scope)
        }

        // Back at the root does nothing - the emulator says so with a toast.
        BackHandler(enabled = navigator.canGoBack) { navigator.back() }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (val screen = navigator.current) {
                is Screen.Home -> HomeScreen(
                    viewModel = homeViewModel,
                    config = container.config,
                    onOpenTask = { navigator.go(Screen.Detail(it)) },
                    onOpenSettings = { navigator.go(Screen.Settings) },
                )

                is Screen.Detail -> TaskDetailScreen(
                    taskId = screen.taskId,
                    repository = container.taskRepository,
                    onBack = { navigator.back() },
                    onToggle = { homeViewModel.toggle(it) },
                    onRemove = { homeViewModel.remove(it) },
                )

                is Screen.Settings -> SettingsScreen(
                    config = container.config,
                    onBack = { navigator.back() },
                )
            }
        }
    }
}
