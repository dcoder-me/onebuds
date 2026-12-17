package com.example.budsbattery.service

import android.bluetooth.BluetoothAdapter
import android.content.Context
import com.example.budsbattery.bt.PairedDevice
import com.example.budsbattery.bt.findProfileConnectedAudio

/**
 * Whether the buds may be dialled: only while Android still lists them on an audio profile.
 *
 * @description Dialling a channel pages the buds. Buds just put in the case stay powered for a few seconds, so a
 * dial then wakes them and Android reconnects the audio, which looks like the case never closed.
 * @param connected - devices Android lists on an audio profile now
 * @param address - MAC address of the buds, in any letter case
 * @returns true only when the buds themselves are listed
 */
fun mayDial(connected: List<PairedDevice>, address: String): Boolean =
    connected.any { it.address.equals(address, ignoreCase = true) }

/**
 * Asks Android whether the buds are still connected, right before a dial.
 *
 * @param context - app context
 * @param adapter - Bluetooth adapter of the phone
 * @param address - MAC address of the buds
 * @returns true while an audio profile still has the buds
 */
suspend fun budsStillConnected(context: Context, adapter: BluetoothAdapter, address: String): Boolean =
    mayDial(findProfileConnectedAudio(context, adapter), address)
