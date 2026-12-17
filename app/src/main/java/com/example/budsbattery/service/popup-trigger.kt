package com.example.budsbattery.service

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.example.budsbattery.ui.BudsPopupActivity
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "PopupTrigger"

// Process-wide: the sync service and the app screen live in the same process
private val appOnScreen = AtomicBoolean(false)

/**
 * Records whether the app's own screen is in front, so a new connection doesn't cover it with the card.
 *
 * @param open - true from onResume, false from onPause
 */
fun markAppOnScreen(open: Boolean) = appOnScreen.set(open)

/**
 * Tells whether the app's own screen is in front.
 *
 * @returns the last value markAppOnScreen recorded
 */
fun isAppOnScreen(): Boolean = appOnScreen.get()

/**
 * Decides whether a new connection should throw up the buds card, the way AirPods do when the case opens.
 *
 * @param wasConnected - the saved state before this sync started
 * @param connected - the state now
 * @param appOpen - true while the app's own screen is in front; it already shows the same values
 * @returns true only on the step from not connected to connected, with the app not in front
 */
fun popupOnConnect(wasConnected: Boolean, connected: Boolean, appOpen: Boolean): Boolean =
    connected && !wasConnected && !appOpen

/**
 * Opens the buds card from the background service.
 *
 * @description Android lets a CompanionDeviceManager-linked app start an activity from the background. Skipped while
 * the screen is off or locked: the card would wait behind the lock screen and jump up long after the case opened.
 * @param context - service context
 */
fun showBudsPopup(context: Context) {
    val screenOn = context.getSystemService(PowerManager::class.java)?.isInteractive == true
    val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false
    if (!screenOn || locked) return
    val intent = Intent(context, BudsPopupActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (error: ActivityNotFoundException) {
        Log.w(TAG, "Couldn't open the buds card", error)
    } catch (error: SecurityException) {
        Log.w(TAG, "Android blocked the buds card from the background", error)
    }
}
