package com.example.budsbattery.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.batteryStateFlow
import com.example.budsbattery.service.startBatteryRead

private val CARD_PADDING = 20.dp

// Cards are big, so they swell only a touch under the finger
private const val CARD_PRESS_SCALE = 1.015f

/** Live battery values and where they come from. Tap the card to ask the buds for fresh values. */
@Composable
fun BatteryCard() {
    val context = LocalContext.current
    val state by remember { batteryStateFlow(context.applicationContext) }
        .collectAsState(initial = BatteryState(snapshot = null, connected = false))
    val view = budsViewOf(state, System.currentTimeMillis())
    val palette = LocalOsPalette.current

    GroupCard(
        modifier = Modifier
            .jelly(pressScale = CARD_PRESS_SCALE)
            .touchGlow(OS_CARD_SHAPE)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                startBatteryRead(context.applicationContext, refresh = true)
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CARD_PADDING),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BudsPanel(view)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(view.status, fontSize = 15.sp, color = palette.label)
                view.sourceNote?.let { Text(it, fontSize = 12.sp, color = palette.secondary) }
            }
        }
    }
}
