package iecxiv.meshfabric.ui.desktop

import android.content.Context
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class FloatingNavMode { NONE, PC, ANDROID }

/** Per-device desktop preferences, keyed by MeshCentral nodeId. */
class FloatingNavStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("floating_nav", Context.MODE_PRIVATE)

    fun mode(nodeId: String): FloatingNavMode =
        runCatching { FloatingNavMode.valueOf(prefs.getString("mode_$nodeId", "NONE") ?: "NONE") }
            .getOrDefault(FloatingNavMode.NONE)

    fun setMode(nodeId: String, mode: FloatingNavMode) {
        prefs.edit().putString("mode_$nodeId", mode.name).apply()
    }

    fun position(nodeId: String): Pair<Float, Float> =
        prefs.getFloat("x_$nodeId", 0.85f) to prefs.getFloat("y_$nodeId", 0.5f)

    fun setPosition(nodeId: String, x: Float, y: Float) {
        prefs.edit().putFloat("x_$nodeId", x).putFloat("y_$nodeId", y).apply()
    }

    /** Send letters and digits as Unicode (KVM command 85) instead of Windows virtual keys. */
    fun androidKeyboard(nodeId: String): Boolean = prefs.getBoolean("android_kbd_$nodeId", false)

    fun setAndroidKeyboard(nodeId: String, enabled: Boolean) {
        prefs.edit().putBoolean("android_kbd_$nodeId", enabled).apply()
    }
}

/** The Android agent maps the physical right button to Back; compensate for swapped buttons. */
internal fun RemoteDesktopViewModel.sendAndroidBack(nodeId: String) =
    performMouseClick(nodeId, 0.5f, 0.5f, isRightClick = !settings(nodeId).value.swapMouseButtons)

/** The Android agent maps the middle button to Home. */
internal fun RemoteDesktopViewModel.sendAndroidHome(nodeId: String) =
    performMiddleClick(nodeId, 0.5f, 0.5f)

@Composable
internal fun DesktopFloatingNav(
    mode: FloatingNavMode,
    areaWidthPx: Float,
    areaHeightPx: Float,
    initialX: Float,
    initialY: Float,
    onMoved: (Float, Float) -> Unit,
    onKey: (Int) -> Unit,
    onAndroidBack: () -> Unit,
    onAndroidHome: () -> Unit
) {
    // The position is a fraction (0..1) of the free travel range (area minus bubble), so it stays
    // proportional when the area changes on rotation. These states are declared before the early
    // return so a transient zero-sized layout during rotation does not reset them.
    var fracX by remember { mutableFloatStateOf(initialX.coerceIn(0f, 1f)) }
    var fracY by remember { mutableFloatStateOf(initialY.coerceIn(0f, 1f)) }
    if (mode == FloatingNavMode.NONE || areaWidthPx <= 0f || areaHeightPx <= 0f) return
    val density = LocalDensity.current
    val bubblePx = with(density) { 44.dp.toPx() }
    val panelWidthPx = with(density) { 150.dp.toPx() }
    val panelHeightPx = with(density) { 160.dp.toPx() }
    var expanded by remember { mutableStateOf(false) }
    val maxX = (areaWidthPx - bubblePx).coerceAtLeast(0f)
    val maxY = (areaHeightPx - bubblePx).coerceAtLeast(0f)
    val x = fracX * maxX
    val y = fracY * maxY
    val shownX = if (expanded) x.coerceAtMost((areaWidthPx - panelWidthPx).coerceAtLeast(0f)) else x
    val shownY = if (expanded) y.coerceAtMost((areaHeightPx - panelHeightPx).coerceAtLeast(0f)) else y

    // The parent centers its children, so anchor to the top-start corner before offsetting.
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset { IntOffset(shownX.roundToInt(), shownY.roundToInt()) }) {
            if (!expanded) {
                Surface(
                    shape = CircleShape,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.size(44.dp)
                        .pointerInput(areaWidthPx, areaHeightPx) {
                            detectDragGestures(
                                onDrag = { change, drag ->
                                    change.consume()
                                    if (maxX > 0f) fracX = ((fracX * maxX + drag.x) / maxX).coerceIn(0f, 1f)
                                    if (maxY > 0f) fracY = ((fracY * maxY + drag.y) / maxY).coerceIn(0f, 1f)
                                },
                                onDragEnd = { onMoved(fracX, fracY) }
                            )
                        }
                        .pointerInput(Unit) { detectTapGestures { expanded = true } }
                ) { Box(contentAlignment = Alignment.Center) { Text("\u2725", fontSize = 20.sp) } }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                ) {
                    Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (mode == FloatingNavMode.PC) NavKey(false, { onKey(0x08) }) { Text("\u232B") }
                            else NavKey(false, onAndroidBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            NavKey(true, { onKey(0x26) }) { Icon(Icons.Default.KeyboardArrowUp, null) }
                            if (mode == FloatingNavMode.PC) NavKey(false, { onKey(0x09) }) { Text("\u21E5") }
                            else NavKey(false, onAndroidHome) { Icon(Icons.Default.Home, null) }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            NavKey(true, { onKey(0x25) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null) }
                            NavKey(false, { onKey(0x0D) }) { Text("\u23CE") }
                            NavKey(true, { onKey(0x27) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Spacer(Modifier.size(40.dp))
                            NavKey(true, { onKey(0x28) }) { Icon(Icons.Default.KeyboardArrowDown, null) }
                            NavKey(false, { expanded = false }) { Text("\u2715") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavKey(repeat: Boolean, onPress: () -> Unit, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val press by rememberUpdatedState(onPress)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(40.dp).pointerInput(repeat) {
            awaitEachGesture {
                awaitFirstDown().consume()
                press()
                val job = if (repeat) scope.launch { delay(400); while (true) { press(); delay(80) } } else null
                waitForUpOrCancellation()
                job?.cancel()
            }
        }
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}
