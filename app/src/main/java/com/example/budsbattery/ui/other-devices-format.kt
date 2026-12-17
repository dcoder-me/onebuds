package com.example.budsbattery.ui

import com.example.budsbattery.bt.AudioDevice

private const val SEPARATOR = " · "

/**
 * Names one other headset with its battery, for rows and lines.
 *
 * @param device - a connected headset other than the main buds
 * @returns text such as "OnePlus Buds 3 · 70%", or the bare name when its battery is unknown
 */
fun formatOtherDevice(device: AudioDevice): String =
    device.battery?.let { "${device.name}$SEPARATOR$it%" } ?: device.name

/**
 * Builds the one line the notification adds while another headset shares the audio.
 *
 * @param others - connected headsets other than the main buds
 * @returns text such as "Also on OnePlus Buds 3 · 70%", "Also on X + 1 more", or null when there is none
 */
fun formatOthersLine(others: List<AudioDevice>): String? = when (others.size) {
    0 -> null
    1 -> "Also on ${formatOtherDevice(others.first())}"
    else -> "Also on ${others.first().name} + ${others.size - 1} more"
}

/**
 * Picks the headsets other than the main buds.
 *
 * @param devices - every connected audio device
 * @param mainAddress - MAC address of the main buds, or null when none is known
 * @returns every device whose address differs from the main buds
 */
fun othersOf(devices: List<AudioDevice>, mainAddress: String?): List<AudioDevice> =
    devices.filterNot { it.address.equals(mainAddress, ignoreCase = true) }
