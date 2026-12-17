package com.example.budsbattery.service

import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import com.example.budsbattery.bt.AudioDevice
import com.example.budsbattery.bt.MEDIA_PROFILE_ACTIONS
import com.example.budsbattery.bt.connectedAudioFlow
import com.example.budsbattery.bt.PairedDevice
import com.example.budsbattery.bt.findConnectedBuds
import com.example.budsbattery.bt.findProfileConnectedAudio
import com.example.budsbattery.bt.isLeaving
import com.example.budsbattery.bt.linkMoveTarget
import com.example.budsbattery.bt.preferredBudsAddress
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.batteryStateFlow
import com.example.budsbattery.data.isSelectedDevice
import com.example.budsbattery.data.liveUpdateFlow
import com.example.budsbattery.data.readBatteryState
import com.example.budsbattery.data.saveConnected
import com.example.budsbattery.data.saveSelectedAddress
import com.example.budsbattery.ui.BATTERY_NOTIFICATION_ID
import com.example.budsbattery.ui.buildBatteryNotification
import com.example.budsbattery.ui.createBatteryChannel
import com.example.budsbattery.ui.othersOf
import com.example.budsbattery.ui.updateBatteryNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "BatteryReadService"
private const val DETECT_ATTEMPTS = 6
private const val DETECT_WAIT_MS = 2_000L

// The audio profile clears about half a second after the link; looking over 1.5 s catches it without
// mistaking a one-bud link drop, where the profile stays up, for the buds leaving
private val PROFILE_RECHECK_WAITS_MS = listOf(0L, 250L, 500L, 750L)

// Android drops notification updates above 5 a second, which could lose the newest one; 4 a second stays under
private const val NOTIFICATION_GAP_MS = 250L

/** Intent action that asks a running sync for fresh values now. */
const val ACTION_REFRESH = "com.example.budsbattery.action.REFRESH"

/**
 * Keeps battery in sync for as long as the buds stay connected, under an ongoing notification.
 * Ends when Android reports the buds disconnected.
 */
class BatteryReadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var syncing: Job? = null

    // Set by whichever path saves "disconnected" first; the other one must not write it again later
    private val endSaved = AtomicBoolean(false)
    private var linkCheck: Job? = null

    // A new address restarts the routes on it, for buds whose other earbud takes over the link
    private val budsAddress = MutableStateFlow<String?>(null)

    // The name tells the other earbud of this pair apart from a second headset during audio sharing
    @Volatile
    private var budsName: String = ""

    // Kept current so a repeat start (tile tap, card open) re-posts real values, not "Reading…"
    @Volatile
    private var latestState = BatteryState(snapshot = null, connected = true)

    // Other headsets sharing the audio, for the notification's extra line
    private val others = MutableStateFlow<List<AudioDevice>>(emptyList())

    // startForeground can't suspend, so the switch is kept current here
    @Volatile
    private var liveUpdate = true

    // The buds leaving media audio ends the sync at once; a bare link drop is checked against the profiles first,
    // since one bud can drop the link while the buds stay connected
    private val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val address = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)?.address
            val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, BluetoothProfile.STATE_CONNECTED)
            if (intent.action != BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                if (isLeaving(budsAddress.value, address, state)) onBudsLeft("${intent.action} says the buds left")
                return
            }
            if (!isSelectedDevice(budsAddress.value, address)) return
            linkCheck?.cancel()
            linkCheck = scope.launch { onLinkDropped() }
        }
    }

    // === NOTE: === Saved before stopping: the sync's own cleanup waits for Bluetooth connects that cannot be
    // interrupted, which kept the card on "Connected" for about 20 s after the buds left
    private fun onBudsLeft(reason: String) {
        Log.d(TAG, "$reason; sync ends")
        scope.launch {
            saveEnd()
            stopSelf()
        }
    }

    // Written once per sync: a late write from a finished sync would mark buds that reconnected meanwhile as gone
    private suspend fun saveEnd() {
        if (!endSaved.compareAndSet(false, true)) return
        saveConnected(this, false)
        refreshSurfaces(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // These are protected broadcasts only the system can send, so exporting is safe
        val dropFilter = IntentFilter(BluetoothDevice.ACTION_ACL_DISCONNECTED).apply {
            for (action in MEDIA_PROFILE_ACTIONS) addAction(action)
        }
        registerReceiver(disconnectReceiver, dropFilter, RECEIVER_EXPORTED)
        scope.launch { batteryStateFlow(applicationContext).collect { latestState = it } }
        scope.launch { liveUpdateFlow(applicationContext).collect { liveUpdate = it } }
        scope.launch {
            combine(connectedAudioFlow(applicationContext), budsAddress, ::othersOf).collect { others.value = it }
        }
        scope.launch { drawNotification() }
        // Separate from the notification: a widget redraw can take seconds and must not hold it up
        scope.launch { batteryStateFlow(applicationContext).conflate().collect { refreshHomeSurfaces(applicationContext) } }
    }

    // === NOTE: === The single place that draws the notification during a sync. Readings only save; this follows
    // the saved state, skipping states that were already replaced, so the newest one always lands
    private suspend fun drawNotification() {
        combine(batteryStateFlow(applicationContext), liveUpdateFlow(applicationContext), others, ::Triple).conflate().collect { (state, live, sharing) ->
            if (state.connected) updateBatteryNotification(this, state, live, sharing)
            delay(NOTIFICATION_GAP_MS)
        }
    }

    // === NOTE: === True wireless buds can drop and remake the Bluetooth link when a bud goes in or out of the case.
    // That used to end the sync and show "Not connected" mid-use. The audio profiles decide instead: none left
    // means the buds are gone; a different address means the other earbud now holds the link
    private suspend fun onLinkDropped() {
        val adapter = getSystemService(BluetoothManager::class.java)?.adapter
        val tracked = PairedDevice(budsName, budsAddress.value ?: return)
        val buds = adapter?.let { awaitGone(PROFILE_RECHECK_WAITS_MS) { linkMoveTarget(tracked, findProfileConnectedAudio(this, it)) } }
        when {
            buds == null -> onBudsLeft("Link dropped and no audio profile has the buds")
            !buds.address.equals(tracked.address, ignoreCase = true) -> {
                Log.d(TAG, "Link moved to ${buds.address}")
                saveSelectedAddress(this, buds.address)
                budsAddress.value = buds.address
            }
            else -> Log.d(TAG, "Link dropped but the buds are still connected; sync continues")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createBatteryChannel(this)
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_REFRESH) refreshes.tryEmit(Unit)
        if (syncing?.isActive != true) syncing = scope.launch { syncWhileConnected() }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(disconnectReceiver)
        scope.cancel()
        super.onDestroy()
    }

    // A permission revoked after the start check makes startForeground throw; stop quietly instead
    private fun enterForeground(): Boolean = try {
        startForeground(BATTERY_NOTIFICATION_ID, buildBatteryNotification(this, foregroundState(), liveUpdate, others.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        true
    } catch (error: SecurityException) {
        Log.w(TAG, "Not allowed to run in the foreground", error)
        false
    }

    // === NOTE: === Android needs startForeground on every start, and this used to post a blank state each time,
    // so a tap on the tile wiped the live values until the next reading. A running sync reuses the saved state;
    // a new one shows "Reading…", since saved values belong to the last connection
    private fun foregroundState(): BatteryState {
        val state = latestState
        return if (syncing?.isActive == true && state.connected) state else BatteryState(snapshot = null, connected = true)
    }

    // The Bluetooth link comes up a moment before the audio profiles, so look a few times before giving up
    private suspend fun awaitConnectedBuds(adapter: BluetoothAdapter): PairedDevice? {
        repeat(DETECT_ATTEMPTS) { attempt ->
            findConnectedBuds(this, adapter, preferredBudsAddress(this))?.let { return it }
            if (attempt < DETECT_ATTEMPTS - 1) delay(DETECT_WAIT_MS)
        }
        return null
    }

    private suspend fun syncWhileConnected() {
        val adapter = getSystemService(BluetoothManager::class.java)?.adapter
        val buds = adapter?.let { awaitConnectedBuds(it) }
        if (adapter == null || buds == null) {
            Log.d(TAG, "No buds connected, nothing to sync")
            stopSelf()
            return
        }
        saveSelectedAddress(this, buds.address)
        val wasConnected = readBatteryState(this).connected
        saveConnected(this, true)
        if (popupOnConnect(wasConnected, connected = true, appOpen = isAppOnScreen())) showBudsPopup(this)
        budsName = buds.name
        budsAddress.value = buds.address
        try {
            budsAddress.filterNotNull().collectLatest { address -> runBatterySync(applicationContext, adapter, address, refreshes) }
        } finally {
            withContext(NonCancellable) { saveEnd() }
            stopSelf()
        }
    }
}
