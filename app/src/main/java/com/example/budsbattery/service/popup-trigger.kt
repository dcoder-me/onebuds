package com.example.budsbattery.service

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.example.budsbattery.ui.BudsPopupActivity

private const val TAG = "PopupTrigger"

/**
 * Decides whether a new connection should throw up the buds card, the way AirPods do when the case opens.
 *
 * @param wasConnected - the saved state before this sync started
 * @param connected - the state now
 * @returns true only on the step from not connected to connected
 */
fun popupOnConnect(wasConnected: Boolean, connected: Boolean): Boolean = connected && !wasConnected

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
