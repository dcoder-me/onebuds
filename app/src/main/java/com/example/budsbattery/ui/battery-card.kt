package com.example.budsbattery.ui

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

private val CARD_PADDING = 20.dp

/** Live battery values and where they come from. */
@Composable
fun BatteryCard() {
    val context = LocalContext.current
    val state by remember { batteryStateFlow(context.applicationContext) }
        .collectAsState(initial = BatteryState(snapshot = null, connected = false))
    val view = budsViewOf(state, System.currentTimeMillis())
    val palette = LocalOsPalette.current

    // A display card, not a button: refreshing lives in the top bar, like the system apps
    GroupCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CARD_PADDING),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BudsPanel(view)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(view.status, fontSize = 15.sp, color = palette.label)
                // Always one line, empty when there's no note, so the note coming and going never moves the page
                Text(view.sourceNote.orEmpty(), fontSize = 12.sp, color = palette.secondary)
            }
        }
    }
}
