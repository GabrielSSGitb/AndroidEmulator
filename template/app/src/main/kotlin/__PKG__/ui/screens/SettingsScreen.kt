package __PACKAGE__.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import __PACKAGE__.config.AppConfig
import __PACKAGE__.runtime.BackHandler
import __PACKAGE__.runtime.LocalDeviceInfo
import __PACKAGE__.ui.components.InfoRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(config: AppConfig, onBack: () -> Unit) {
    val device = LocalDeviceInfo.current

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { TextButton(onClick = onBack) { Text("< Back") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section("Environment") {
                InfoRow("Profile", config.environment.id.uppercase())
                InfoRow("Production", if (config.environment.isProduction) "yes" else "no")
                InfoRow("API", config.apiBaseUrl)
                InfoRow("Timeout", "${config.requestTimeoutMs} ms")
                InfoRow("Data", if (config.useSampleData) "in-memory sample" else "file on disk")
                InfoRow("Log", config.logLevel)
            }

            Section("Emulated device") {
                InfoRow("Model", device.name)
                InfoRow("Screen", "${device.widthDp} x ${device.heightDp} dp")
                InfoRow("Orientation", device.orientation.name.lowercase())
                InfoRow("Theme", if (device.darkTheme) "dark" else "light")
                InfoRow("Network", if (device.online) "online" else "offline")
            }

            Text(
                text = "These values come from config/${config.environment.id}.properties. " +
                    "Run with ./run --real to see the production profile.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) { content() }
        }
    }
}
