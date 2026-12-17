package com.example.budsbattery.ui

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.budsbattery.R
import com.example.budsbattery.bt.connectedAudioFlow
import com.example.budsbattery.bt.preferredBudsAddress
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.batteryStateFlow
import com.example.budsbattery.service.startBatteryRead
import kotlinx.coroutines.delay

private const val AUTO_CLOSE_MS = 6_000L
// About as long as the ColorOS notification-open animation
private const val REVEAL_FALLBACK_MS = 420L
private const val CLOCK_TICK_MS = 30_000L
private const val FLING_CLOSE_VELOCITY = 1_200f
private const val HANDLE_ALPHA = 0.4f
private val SECTION_GAP = 18.dp
private val CARD_PADDING = 20.dp
private val CARD_CORNER = 32.dp
private val HANDLE_WIDTH = 32.dp
private val HANDLE_HEIGHT = 4.dp
private val SWIPE_CLOSE_DISTANCE = 72.dp

/**
 * AirPods-style card that slides up from the bottom. Opened from the tile, the notification or the case opening.
 * Only the card is frosted: swipe it down or tap outside to close. It hides by itself a few seconds after the last touch,
 * and carries the noise switch so the common action needs no trip into the app.
 */
class BudsPopupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fitPopupWindow(this)
        // The card slides itself in and out (see openPopupWindow); the system's own transitions stay off
        overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
        parkPopupWindow(this)
        // Ask for fresh values now (also restarts a sync that died)
        startBatteryRead(applicationContext, refresh = true)
        setContent {
            BudsTheme {
                PopupScreen(
                    onClosed = { offset -> closePopupWindow(this, offset) },
                    onDrag = { offset -> dragPopupWindow(this, offset) },
                    onDragCancel = { offset -> settlePopupWindow(this, offset) },
                )
            }
        }
    }

    private var revealed = false

    // === NOTE: === A notification tap first plays ColorOS's own stretch animation; sliding before it ends hid the
    // slide. That callback doesn't always come for this small window, so a short timer reveals the card regardless.
    override fun onEnterAnimationComplete() {
        super.onEnterAnimationComplete()
        reveal()
    }

    override fun onResume() {
        super.onResume()
        window.decorView.postDelayed(::reveal, REVEAL_FALLBACK_MS)
    }

    private fun reveal() {
        if (revealed || isFinishing) return
        revealed = true
        openPopupWindow(this)
    }

    // The window is only the card; a touch anywhere else arrives here and closes it, then reaches the app behind
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_OUTSIDE) {
            closePopupWindow(this)
            return true
        }
        return super.onTouchEvent(event)
    }
}

/**
 * Builds the intent the tile and notification use to open the card.
 *
 * @param context - any context
 * @returns an immutable pending intent
 */
fun budsPopupIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, BudsPopupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    PendingIntent.FLAG_IMMUTABLE,
)


@Composable
private fun PopupScreen(onClosed: (dragged: Float) -> Unit, onDrag: (Float) -> Unit, onDragCancel: (Float) -> Unit) {
    val context = LocalContext.current
    val state by remember { batteryStateFlow(context.applicationContext) }
        .collectAsState(initial = BatteryState(snapshot = null, connected = false))
    // "read 2h ago" keeps counting while the card is open
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(CLOCK_TICK_MS)
            value = System.currentTimeMillis()
        }
    }
    // Every touch restarts the countdown, so the card never slides away mid-use
    var touchedAt by remember { mutableLongStateOf(0L) }
    val closeDistance = with(LocalDensity.current) { SWIPE_CLOSE_DISTANCE.toPx() }
    LaunchedEffect(touchedAt) {
        delay(AUTO_CLOSE_MS)
        onClosed(0f)
    }
    PopupCard(
        view = budsViewOf(state, now),
        othersLine = othersLine(),
        onDrag = { offset ->
            touchedAt = System.currentTimeMillis()
            onDrag(offset)
        },
        onDragEnd = { offset, velocity ->
            if (offset > 0f && (velocity > FLING_CLOSE_VELOCITY || offset > closeDistance)) onClosed(offset) else onDragCancel(offset)
        },
    ) {
        PopupNoise(state, onTouched = { touchedAt = System.currentTimeMillis() })
    }
}

@Composable
private fun PopupCard(
    view: BudsView,
    othersLine: String?,
    onDrag: (Float) -> Unit,
    onDragEnd: (offset: Float, velocity: Float) -> Unit,
    actions: @Composable () -> Unit,
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { delta ->
        dragOffset = (dragOffset + delta).coerceAtLeast(0f)
        onDrag(dragOffset)
    }
    val shape = RoundedCornerShape(CARD_CORNER)
    Card(
        shape = shape,
        // The window paints the frosted fill behind the card; the card adds only the light and the content
        // === NOTE: === A see-through container matches no theme colour, so Compose would fall back to black text
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .contourGlow(shape)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    onDragEnd(dragOffset, velocity)
                    dragOffset = 0f
                },
            ),
    ) {
        Column(modifier = Modifier.padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
            DragHandle(modifier = Modifier.align(Alignment.CenterHorizontally))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.app_subtitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(view.status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                othersLine?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = LocalOsPalette.current.battery) }
            }
            BudsPanel(view)
            actions()
        }
    }
}

// Only while connected: a dimmed switch on a card that closes by itself just invites a dead tap
@Composable
private fun PopupNoise(state: BatteryState, onTouched: () -> Unit) {
    if (!state.connected) return
    val (shown, pick) = rememberNoisePick(noiseModeOf(state))
    NoiseSelector(
        selected = shown,
        enabled = true,
        onSelect = { mode ->
            onTouched()
            pick(mode)
        },
    )
}

@Composable
private fun DragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(HANDLE_WIDTH, HANDLE_HEIGHT)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = HANDLE_ALPHA), RoundedCornerShape(HANDLE_HEIGHT / 2)),
    )
}

// The second headset during audio sharing, so the card shows both pairs like the notification does
@Composable
private fun othersLine(): String? {
    val context = LocalContext.current.applicationContext
    val devices by remember { connectedAudioFlow(context) }.collectAsState(initial = emptyList())
    val mainAddress by produceState<String?>(null, devices) { value = preferredBudsAddress(context) }
    return formatOthersLine(othersOf(devices, mainAddress))
}
