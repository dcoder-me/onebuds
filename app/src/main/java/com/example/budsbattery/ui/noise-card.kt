package com.example.budsbattery.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.NoiseMode
import com.example.budsbattery.data.batteryStateFlow
import com.example.budsbattery.service.requestNoiseMode
import kotlinx.coroutines.delay

private const val TITLE = "Noise control"
private const val CONNECT_FIRST = "Connect your buds first"
private const val NOT_CONNECTED = "Not connected"
private const val LABEL_MS = 220
private val CARD_PADDING = 20.dp
private val SECTION_GAP = 16.dp

// A pick shows at once; if the buds haven't confirmed it by then, the knob returns to what they report
private const val PICK_TIMEOUT_MS = 2_500L

/** Noise control on the app screen: the mode pill and the name of the chosen mode. */
@Composable
fun NoiseCard() {
    val context = LocalContext.current
    val state by remember { batteryStateFlow(context.applicationContext) }
        .collectAsState(initial = BatteryState(snapshot = null, connected = false))
    val reported = noiseModeOf(state)
    var pending by remember { mutableStateOf<NoiseMode?>(null) }
    LaunchedEffect(pending, reported) {
        if (pending == null) return@LaunchedEffect
        if (pending != reported) delay(PICK_TIMEOUT_MS)
        pending = null
    }
    val shown = pending ?: reported

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(TITLE)
        GroupCard {
            Column(modifier = Modifier.padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(SECTION_GAP)) {
                NoiseSelector(
                    selected = shown,
                    enabled = state.connected,
                    onSelect = { mode ->
                        pending = mode
                        requestNoiseMode(mode)
                    },
                )
                ModeName(shown, state.connected)
            }
        }
    }
}

// The name slides in from the side the knob moved toward, so the text follows the motion
@Composable
private fun ModeName(mode: NoiseMode?, connected: Boolean) {
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            val direction = if ((targetState?.ordinal ?: 0) >= (initialState?.ordinal ?: 0)) 1 else -1
            (slideInHorizontally(tween(LABEL_MS)) { it / 4 * direction } + fadeIn(tween(LABEL_MS))) togetherWith
                (slideOutHorizontally(tween(LABEL_MS)) { -it / 4 * direction } + fadeOut(tween(LABEL_MS)))
        },
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth(),
        label = "mode name",
    ) { target ->
        val (title, hint) = modeLines(target?.let(::noiseLabel), target?.let(::noiseHint), connected)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = LocalOsPalette.current.label,
                textAlign = TextAlign.Center,
            )
            Text(
                text = hint,
                fontSize = 13.sp,
                color = LocalOsPalette.current.secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The two lines under the noise selector. Disconnected text uses the same two lines, so the card keeps its height.
 *
 * @param label - mode name, or null if unknown
 * @param hint - what the mode does, or null if unknown
 * @param connected - whether the buds are connected
 * @returns title line and hint line
 */
fun modeLines(label: String?, hint: String?, connected: Boolean): Pair<String, String> =
    if (connected) label.orEmpty() to hint.orEmpty() else NOT_CONNECTED to CONNECT_FIRST
