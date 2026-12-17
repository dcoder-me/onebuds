package com.example.budsbattery.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budsbattery.R
import com.example.budsbattery.bt.AudioDevice
import com.example.budsbattery.bt.connectedAudioFlow
import com.example.budsbattery.bt.preferredBudsAddress
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.batteryStateFlow

/**
 * Every connected headset: the main buds with their live battery, any other pair sharing the audio with the
 * battery the phone reads for it, and a shortcut to the system's audio sharing switch.
 */
@Composable
fun DevicesCard() {
    val context = LocalContext.current.applicationContext
    val devices by remember { connectedAudioFlow(context) }.collectAsState(initial = emptyList())
    val state by remember { batteryStateFlow(context) }.collectAsState(initial = BatteryState(snapshot = null, connected = false))
    // Re-read when the device list changes: the buds may have been linked meanwhile
    val mainAddress by produceState<String?>(null, devices) { value = preferredBudsAddress(context) }
    val main = devices.firstOrNull { it.address.equals(mainAddress, ignoreCase = true) }
    val others = othersOf(devices, main?.address)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(stringResource(R.string.section_devices))
        GroupCard {
            if (devices.isEmpty()) GroupRow(stringResource(R.string.no_devices), body = stringResource(R.string.no_devices_body), leading = R.drawable.ic_headphones)
            main?.let { MainBudsRow(it, state) }
            for (device in others) {
                if (main != null || device != others.first()) RowDivider()
                OtherDeviceRow(device)
            }
            RowDivider()
            AudioSharingRow()
        }
    }
}

@Composable
private fun MainBudsRow(device: AudioDevice, state: BatteryState) {
    val view = budsViewOf(state, System.currentTimeMillis())
    val levels = formatBudsLine(view).takeIf { view.connected && it.isNotEmpty() }
    val inUse = stringResource(R.string.device_in_use)
    GroupRow(device.name, body = levels?.let { "$inUse · $it" } ?: inUse, leading = R.drawable.ic_buds)
}

@Composable
private fun OtherDeviceRow(device: AudioDevice) {
    val body = device.battery?.let { stringResource(R.string.device_battery, it) } ?: stringResource(R.string.device_connected)
    GroupRow(device.name, body = body, leading = R.drawable.ic_headphones) {
        device.battery?.let { BatteryBadge(it) }
    }
}

@Composable
private fun AudioSharingRow() {
    val context = LocalContext.current
    GroupRow(
        title = stringResource(R.string.audio_sharing),
        body = stringResource(R.string.audio_sharing_body),
        leading = R.drawable.ic_audio_share,
        onClick = { openAudioSharing(context) },
    ) { RowChevron() }
}

@Composable
private fun BatteryBadge(percent: Int) {
    val palette = LocalOsPalette.current
    Text("$percent%", fontSize = 15.sp, color = if (percent <= LOW_PERCENT) palette.low else palette.battery, modifier = Modifier)
}
