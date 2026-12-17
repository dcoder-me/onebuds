package com.example.budsbattery.bt

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import com.example.budsbattery.service.hasBluetoothPermission
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private const val TAG = "AudioDevices"

// === NOTE: === Hidden in the SDK but sent to any app with BLUETOOTH_CONNECT; it is how Settings shows "Battery: 50%"
private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
private const val UNKNOWN_LEVEL = -1
private const val MAX_PERCENT = 100

// A connect sends several profile events in a burst; one lookup after it settles is enough
private const val SETTLE_MS = 400L

/** A connected Bluetooth audio device and the battery the phone knows for it, if any. */
data class AudioDevice(val name: String, val address: String, val battery: Int?)

/**
 * Keeps a battery level only when it is a real percentage.
 *
 * @param level - level from Android, where -1 means unknown and -100 means disconnected
 * @returns the level from 0 to 100, or null
 */
fun validBattery(level: Int): Int? = level.takeIf { it in 0..MAX_PERCENT }

/**
 * Watches every connected Bluetooth audio device with its battery, such as two pairs during audio sharing.
 *
 * @description The battery is the one the phone itself reads over the hands-free link, so it works for any brand,
 * not only Realme. Emits again on every connect, disconnect and battery change, for as long as it is collected.
 * @param context - app context
 * @returns the connected devices now and after every change; empty without Bluetooth or its permission
 */
fun connectedAudioFlow(context: Context): Flow<List<AudioDevice>> {
    val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
    if (adapter == null || !hasBluetoothPermission(context)) return flowOf(emptyList())
    return callbackFlow {
        val levels = ConcurrentHashMap<String, Int>()
        val pokes = Channel<Unit>(Channel.CONFLATED)
        val shown = AtomicReference<List<AudioDevice>>(emptyList())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                if (intent.action == ACTION_BATTERY_LEVEL_CHANGED && device != null) {
                    levels[device.address.uppercase()] = intent.getIntExtra(EXTRA_BATTERY_LEVEL, UNKNOWN_LEVEL)
                }
                // A drop shows at once, so this list never says "In use" after the battery card says disconnected
                if (intent.action == BluetoothDevice.ACTION_ACL_DISCONNECTED && device != null) {
                    trySend(shown.updateAndGet { dropDevice(it, device.address) })
                }
                pokes.trySend(Unit)
            }
        }
        val filter = IntentFilter(ACTION_BATTERY_LEVEL_CHANGED).apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            for (action in AUDIO_PROFILE_ACTIONS) addAction(action)
        }
        // These are protected broadcasts only the system can send, so exporting is safe
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        launch {
            for (poke in pokes) {
                delay(SETTLE_MS)
                val devices = findConnectedAudio(context, adapter).map { found ->
                    val level = levels[found.address.uppercase()] ?: systemBattery(adapter, found.address)
                    AudioDevice(found.name, found.address, level?.let(::validBattery))
                }
                shown.set(devices)
                send(devices)
            }
        }
        pokes.trySend(Unit)
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}

/**
 * Removes one device from the list.
 *
 * @param devices - devices shown now
 * @param address - MAC address of the device that dropped, in any letter case
 * @returns the list without that device
 */
fun dropDevice(devices: List<AudioDevice>, address: String): List<AudioDevice> =
    devices.filterNot { it.address.equals(address, ignoreCase = true) }

// === HACK: === getBatteryLevel is a system API; the broadcast above is the main source, this only fills the gap
// until the first change arrives. Android may block the call; it then stays unknown until the broadcast lands
private fun systemBattery(adapter: BluetoothAdapter, address: String): Int? = try {
    val device = adapter.getRemoteDevice(address)
    (BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as? Int)
} catch (error: ReflectiveOperationException) {
    Log.d(TAG, "Battery level not readable: ${error.javaClass.simpleName}")
    null
} catch (error: SecurityException) {
    Log.w(TAG, "Bluetooth permission missing", error)
    null
} catch (error: IllegalArgumentException) {
    Log.w(TAG, "Bad address $address", error)
    null
}
