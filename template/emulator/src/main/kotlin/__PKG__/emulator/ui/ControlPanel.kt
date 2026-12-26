package __PACKAGE__.emulator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import __PACKAGE__.config.AppConfig
import __PACKAGE__.emulator.EmulatorState
import __PACKAGE__.emulator.device.DeviceCatalog

/** Side panel: everything you can change about the virtual device lives here. */
@Composable
fun ControlPanel(
    state: EmulatorState,
    config: AppConfig,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(268.dp)
            .fillMaxHeight()
            .background(Chrome.panel)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(config.appName, color = Chrome.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("__PROJECT_NAME__ emulator", color = Chrome.textMuted, fontSize = 10.sp)
        }

        Badge(
            text = if (config.environment.isProduction) "PRODUCTION (--real)" else "DEVELOPMENT (dev)",
            color = if (config.environment.isProduction) Chrome.prod else Chrome.dev,
        )

        Line()

        SectionLabel("Device")
        DeviceSelector(state)
        Text(
            "${state.deviceInfo.widthDp} x ${state.deviceInfo.heightDp} dp  -  ${state.profile.density}",
            color = Chrome.textMuted,
            fontSize = 10.sp,
        )

        SectionLabel("Zoom  ${(state.zoom * 100).toInt()}%")
        ZoomControl(state)

        Line()

        ToggleRow("Landscape", state.landscape) { state.rotate() }
        ToggleRow("Dark theme", state.darkTheme) { state.toggleTheme() }
        ToggleRow("Network on", state.online) { state.toggleNetwork() }
        ToggleRow("Log console", state.showConsole) { state.showConsole = !state.showConsole }

        Line()

        ActionButton("Restart app  (Ctrl+R)") { state.restartApp() }
        ActionButton("Take screenshot  (Ctrl+S)") { onCapture() }
        ActionButton("Clear console  (Ctrl+L)") { state.clearLogs() }

        state.lastScreenshot?.let {
            Text("Last screenshot: $it", color = Chrome.dev, fontSize = 9.sp)
        }

        Line()

        SectionLabel("Shortcuts")
        ShortcutRow("Esc", "back")
        ShortcutRow("Ctrl+G", "rotate the screen")
        ShortcutRow("Ctrl+D", "switch theme")
        ShortcutRow("Ctrl+N", "network on/off")
        ShortcutRow("Ctrl+H", "go to the home screen")
    }
}

/** Zoom in 5% steps: avoids Slider, which is deprecated in this Material3 version. */
@Composable
private fun ZoomControl(state: EmulatorState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = { state.zoom = (state.zoom - 0.05f).coerceAtLeast(0.4f) },
            modifier = Modifier.weight(1f),
        ) { Text("-", fontSize = 13.sp) }
        OutlinedButton(
            onClick = { state.zoom = DeviceCatalog.suggestedZoom(state.profile) },
            modifier = Modifier.weight(1.6f),
        ) { Text("fit", fontSize = 11.sp) }
        OutlinedButton(
            onClick = { state.zoom = (state.zoom + 0.05f).coerceAtMost(1.6f) },
            modifier = Modifier.weight(1f),
        ) { Text("+", fontSize = 13.sp) }
    }
}

@Composable
private fun DeviceSelector(state: EmulatorState) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(state.profile.name, fontSize = 12.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DeviceCatalog.all.forEach { profile ->
                DropdownMenuItem(
                    text = {
                        Text(
                            "${profile.name}   ${profile.widthDp}x${profile.heightDp}",
                            fontSize = 12.sp,
                        )
                    },
                    onClick = {
                        state.switchDevice(profile)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Chrome.textMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Line() {
    HorizontalDivider(color = Chrome.border)
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Chrome.text, fontSize = 12.sp)
        Switch(checked = on, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 11.sp)
    }
}

@Composable
private fun ShortcutRow(key: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(key, color = Chrome.text, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        Text(description, color = Chrome.textMuted, fontSize = 10.sp)
    }
}
