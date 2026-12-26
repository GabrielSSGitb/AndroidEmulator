package __PACKAGE__.emulator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import __PACKAGE__.config.AppConfig
import __PACKAGE__.emulator.EmulatorState
import __PACKAGE__.emulator.ScreenCapture

/** The whole window: control panel, device and console. */
@Composable
fun EmulatorShell(
    state: EmulatorState,
    config: AppConfig,
    capture: ScreenCapture,
) {
    EmulatorTheme {
        Row(modifier = Modifier.fillMaxSize().background(Chrome.background)) {
            ControlPanel(
                state = state,
                config = config,
                onCapture = { capture.capture() },
            )

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    DeviceScreen(
                        state = state,
                        config = config,
                        modifier = Modifier.padding(22.dp),
                        onArea = { x, y, width, height -> capture.setArea(x, y, width, height) },
                    )
                }

                if (state.showConsole) {
                    LogConsole(state)
                }
            }
        }
    }
}
