package __PACKAGE__.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import __PACKAGE__.domain.model.Task
import __PACKAGE__.domain.repository.TaskRepository
import __PACKAGE__.runtime.BackHandler
import __PACKAGE__.runtime.LocalToaster
import __PACKAGE__.ui.components.InfoRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE_TIME = DateTimeFormatter.ofPattern("MM/dd/yyyy h:mm a").withZone(ZoneId.systemDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskId: String,
    repository: TaskRepository,
    onBack: () -> Unit,
    onToggle: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    var task by remember(taskId) { mutableStateOf<Task?>(null) }
    val toaster = LocalToaster.current

    // The emulator's back button lands here before the screen closes.
    BackHandler { onBack() }

    LaunchedEffect(taskId) { task = repository.find(taskId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("< Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        val current = task
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (current == null) {
                Text("Task not found.", style = MaterialTheme.typography.bodyMedium)
                return@Column
            }

            Text(current.title, style = MaterialTheme.typography.headlineSmall)
            if (current.description.isNotBlank()) {
                Text(
                    current.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    InfoRow("Identifier", current.id)
                    InfoRow("Priority", current.priority.label)
                    InfoRow("Status", if (current.done) "Done" else "Pending")
                    InfoRow(
                        "Created",
                        if (current.createdAt == 0L) "sample" else DATE_TIME.format(Instant.ofEpochMilli(current.createdAt)),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onToggle(current.id)
                        task = current.copy(done = !current.done)
                        toaster.show(if (current.done) "Reopened" else "Completed")
                    },
                ) { Text(if (current.done) "Reopen" else "Complete") }

                OutlinedButton(
                    onClick = {
                        onRemove(current.id)
                        toaster.show("Removed")
                        onBack()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) { Text("Remove") }
            }
        }
    }
}
