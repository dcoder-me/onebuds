package com.example.budsbattery.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.budsbattery.data.NoiseMode
import com.example.budsbattery.service.requestNoiseMode
import kotlinx.coroutines.delay

// A pick shows at once; if the buds haven't confirmed it by then, the knob returns to what they report
private const val PICK_TIMEOUT_MS = 2_500L

/** The mode to draw, and how to ask the buds for another. */
data class NoisePick(val shown: NoiseMode?, val pick: (NoiseMode) -> Unit)

/**
 * Shared tap logic for every noise switch in the app, so the screen and the pop-up card answer the same way.
 *
 * @param reported - the mode the buds last reported
 * @returns the mode to show (the tapped one until the buds confirm or time out) and the pick action
 */
@Composable
fun rememberNoisePick(reported: NoiseMode?): NoisePick {
    var pending by remember { mutableStateOf<NoiseMode?>(null) }
    LaunchedEffect(pending, reported) {
        if (pending == null) return@LaunchedEffect
        if (pending != reported) delay(PICK_TIMEOUT_MS)
        pending = null
    }
    return NoisePick(shown = pending ?: reported) { mode ->
        pending = mode
        requestNoiseMode(mode)
    }
}
