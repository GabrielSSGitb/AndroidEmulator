package __PACKAGE__.emulator.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import __PACKAGE__.AppRoot
import __PACKAGE__.config.AppConfig
import __PACKAGE__.emulator.EmulatorState
import __PACKAGE__.emulator.device.Notch
import __PACKAGE__.runtime.LocalBackDispatcher
import __PACKAGE__.runtime.LocalDeviceInfo
import __PACKAGE__.runtime.LocalToaster
import __PACKAGE__.runtime.Toaster
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val CLOCK = DateTimeFormatter.ofPattern("h:mm a")

/**
 * The virtual device.
 *
 * What makes this an emulator, and not just a resized window, is two lines: the screen
 * box is exactly `device dp x zoom` pixels wide, and inside it LocalDensity becomes
 * `Density(zoom)`. From there on, 1.dp written in the app is worth what it would be
 * worth on the device - the layout breaks here for the same reasons it would break on
 * the phone, not because of the size of the desktop window.
 *
 * @param onArea reports where the screen sits inside the window, for screenshots.
 */
@Composable
fun DeviceScreen(
    state: EmulatorState,
    config: AppConfig,
    modifier: Modifier = Modifier,
    onArea: (x: Int, y: Int, width: Int, height: Int) -> Unit,
) {
    val info = state.deviceInfo
    val profile = state.profile
    val zoom = state.zoom
    val outer = LocalDensity.current

    val screenWidth = with(outer) { (info.widthDp * zoom).toDp() }
    val screenHeight = with(outer) { (info.heightDp * zoom).toDp() }
    val bezel = with(outer) { (profile.bezelDp * zoom).toDp() }
    val outerCorner = with(outer) { ((profile.cornerDp + profile.bezelDp) * zoom).toDp() }
    val innerCorner = with(outer) { (profile.cornerDp * zoom).toDp() }

    val toaster = remember(state) { Toaster { state.showToast(it) } }

    Box(
        modifier = modifier
            .width(screenWidth + bezel * 2)
            .height(screenHeight + bezel * 2)
            .shadow(18.dp, RoundedCornerShape(outerCorner))
            .clip(RoundedCornerShape(outerCorner))
            .background(Chrome.bezel)
            .padding(bezel),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(innerCorner))
                .background(if (info.darkTheme) Color(0xFF101217) else Color(0xFFF7F8FC))
                .onGloballyPositioned { coords ->
                    // Compose hands back physical pixels; AWT (and Robot) work in logical
                    // units. At 150% Windows scaling the two differ by 1.5x.
                    val r = coords.boundsInWindow()
                    val scale = outer.density
                    onArea(
                        (r.left / scale).toInt(),
                        (r.top / scale).toInt(),
                        (r.width / scale).toInt(),
                        (r.height / scale).toInt(),
                    )
                },
        ) {
            // From here inward everything sees the device measurements, not the PC ones.
            CompositionLocalProvider(
                LocalDensity provides Density(zoom, 1f),
                LocalDeviceInfo provides info,
                LocalBackDispatcher provides state.backDispatcher,
                LocalToaster provides toaster,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    StatusBar(state, config)

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        key(state.appKey) { AppRoot() }

                        if (state.atHomeScreen) HomeLauncher(state, config)
                        if (state.showingRecents) Recents(state, config)

                        ToastOverlay(state)
                    }

                    NavBar(state)
                }
            }
        }
    }
}

@Composable
private fun StatusBar(state: EmulatorState, config: AppConfig) {
    val info = state.deviceInfo
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            now = LocalTime.now()
        }
    }

    val textColor = if (info.darkTheme) Color(0xFFE4E6EE) else Color(0xFF14161C)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(state.profile.statusBarDp.dp)
            .background(if (info.darkTheme) Color(0xFF0C0E12) else Color(0xFFEDEFF6)),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                CLOCK.format(now),
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            if (!info.online) {
                Text("offline", color = Color(0xFFFF6B6B), fontSize = 10.sp)
                Spacer(Modifier.width(8.dp))
            }
            if (!config.environment.isProduction) {
                Text(
                    config.environment.id.uppercase(),
                    color = Chrome.dev,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text("100%", color = textColor, fontSize = 10.sp)
        }

        when (state.profile.notch) {
            Notch.HOLE -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color.Black),
            )

            Notch.PILL -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(48.dp)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black),
            )

            Notch.NONE -> Unit
        }
    }
}

@Composable
private fun NavBar(state: EmulatorState) {
    val dark = state.darkTheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(state.profile.navBarDp.dp)
            .background(if (dark) Color(0xFF0C0E12) else Color(0xFFEDEFF6)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavButton("\u25C0", dark) { state.back() }
        NavButton("\u25CF", dark) { state.goHome() }
        NavButton("\u25A0", dark) { state.toggleRecents() }
    }
}

@Composable
private fun NavButton(glyph: String, dark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            color = if (dark) Color(0xFFD5D9E4) else Color(0xFF3A3F4B),
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun HomeLauncher(state: EmulatorState, config: AppConfig) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2140), Color(0xFF0C0E18)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Chrome.accent)
                    .clickable { state.openApp() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    config.appName.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(config.appName, color = Color.White, fontSize = 12.sp)
            Text(
                "Tap the icon to go back to the app",
                color = Color(0xFF8C93A8),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Recents(state: EmulatorState, config: AppConfig) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xCC0B0D12)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            Text("Recent apps", color = Color.White, fontSize = 13.sp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1B2030))
                    .clickable { state.openApp() },
                contentAlignment = Alignment.Center,
            ) {
                Text(config.appName, color = Color.White, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { state.openApp() }) { Text("Resume") }
                OutlinedButton(onClick = { state.restartApp() }) { Text("Close app") }
            }
        }
    }
}

@Composable
private fun ToastOverlay(state: EmulatorState) {
    val toast = state.toast
    LaunchedEffect(toast?.id) {
        val current = toast ?: return@LaunchedEffect
        delay(2200)
        state.clearToast(current.id)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(visible = toast != null, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xE6202633))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = toast?.text.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
