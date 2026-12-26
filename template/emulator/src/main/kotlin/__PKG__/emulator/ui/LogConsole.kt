package __PACKAGE__.emulator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import __PACKAGE__.core.LogLevel
import __PACKAGE__.emulator.EmulatorState

/**
 * The emulator console: mirrors AppLog live, with a filter.
 * It is this emulator's logcat - with no adb in the middle.
 */
@Composable
fun LogConsole(state: EmulatorState, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val visible = state.visibleLogs

    LaunchedEffect(visible.size) {
        if (visible.isNotEmpty()) listState.scrollToItem(visible.lastIndex)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .background(Color(0xFF0A0C11))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Console  (${visible.size})",
                color = Chrome.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = state.logFilter,
                onValueChange = { state.logFilter = it },
                modifier = Modifier.width(220.dp).height(44.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                placeholder = { Text("filter", fontSize = 11.sp) },
            )
            TextButton(onClick = { state.clearLogs() }) { Text("Clear", fontSize = 11.sp) }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            items(visible) { entry ->
                Text(
                    text = entry.format(),
                    color = levelColor(entry.level),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

private fun levelColor(level: LogLevel): Color = when (level) {
    LogLevel.DEBUG -> Color(0xFF8C93A8)
    LogLevel.INFO -> Color(0xFFCED4E4)
    LogLevel.WARN -> Color(0xFFFFC46B)
    LogLevel.ERROR -> Color(0xFFFF7A7A)
}
