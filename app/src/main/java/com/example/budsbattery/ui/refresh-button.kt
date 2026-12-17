package com.example.budsbattery.ui

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.example.budsbattery.R
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.batteryStateFlow
import com.example.budsbattery.service.startBatteryRead
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil

private const val FULL_TURN = 360f
private const val TURN_MS = 700
// Long enough for the buds to answer; a refresh that never lands still stops on its own
private const val MAX_SPIN_MS = 6_000L

/**
 * The top bar's refresh button: spins while the buds are asked for fresh values, and says so when they aren't connected.
 *
 * @param hazeState - blur source behind the glass, or null for the plain glass fill
 */
@Composable
fun RefreshButton(hazeState: HazeState?) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val state by remember { batteryStateFlow(context.applicationContext) }
        .collectAsState(initial = BatteryState(snapshot = null, connected = false))
    val angle = remember { Animatable(0f) }
    var tappedAt by remember { mutableStateOf<Long?>(null) }
    val notConnected = stringResource(R.string.connect_buds_first)

    LaunchedEffect(tappedAt) {
        val since = tappedAt ?: return@LaunchedEffect
        withTimeoutOrNull(MAX_SPIN_MS) {
            // One turn at least, so even an instant answer is seen
            do {
                angle.animateTo(angle.value + FULL_TURN, tween(TURN_MS, easing = LinearEasing))
            } while (state.connected && !refreshLanded(since, state.snapshot?.savedAtMillis))
        }
        angle.animateTo(settleAngle(angle.value), spring())
        tappedAt = null
    }

    GlassCircleButton(R.drawable.ic_refresh, stringResource(R.string.refresh), hazeState, Modifier.rotate(angle.value)) {
        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
        if (!state.connected) Toast.makeText(context, notConnected, Toast.LENGTH_SHORT).show()
        startBatteryRead(context.applicationContext, refresh = true)
        if (tappedAt == null) tappedAt = System.currentTimeMillis()
    }
}

/**
 * Where a spinning arrow comes to rest: the end of its current turn, so it never snaps backwards.
 *
 * @param angle - current rotation in degrees
 * @returns the next whole turn at or after it
 */
fun settleAngle(angle: Float): Float = ceil(angle / FULL_TURN) * FULL_TURN

/**
 * Whether the values asked for have arrived.
 *
 * @param tappedAtMillis - when refresh was tapped
 * @param savedAtMillis - when the shown values were saved, or null if none
 * @returns true once values newer than the tap are saved
 */
fun refreshLanded(tappedAtMillis: Long, savedAtMillis: Long?): Boolean = savedAtMillis != null && savedAtMillis > tappedAtMillis
