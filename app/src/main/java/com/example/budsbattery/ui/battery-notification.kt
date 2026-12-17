package com.example.budsbattery.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.example.budsbattery.R
import com.example.budsbattery.bt.AudioDevice
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.NoiseMode

const val BATTERY_NOTIFICATION_ID = 1

/** No picture on a notification button: the label alone shows. */
const val NO_ACTION_ICON = 0

// === NOTE: === Channel importance can't change after creation, so the louder-placed channel needs a new ID
private const val BATTERY_CHANNEL_ID = "buds-battery-live"
private const val OLD_CHANNEL_ID = "buds-battery"

/**
 * Creates the battery channel: shown in the main section (not "Silent"), but with no sound or vibration.
 *
 * @param context - app context
 */
fun createBatteryChannel(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.deleteNotificationChannel(OLD_CHANNEL_ID)
    val channel = NotificationChannel(
        BATTERY_CHANNEL_ID,
        context.getString(R.string.channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
        setSound(null, null)
        enableVibration(false)
        setShowBadge(false)
    }
    manager.createNotificationChannel(channel)
}

/**
 * Builds the ongoing battery notification the sync service runs under.
 *
 * @description Asks Android 16 to promote it to a Live Update (top of the shade, status-bar pill).
 * Only promotable parts are used: text, small icon, a drawn large icon, an accent colour and a plain action, no custom layout.
 * Android or the phone maker may decline; it then stays a normal pinned notification.
 * @param context - app context
 * @param state - saved values and connection flag
 * @param liveUpdate - the app's Live Update switch; off leaves a plain ongoing notification
 * @param others - other headsets sharing the audio, shown as one extra line
 * @returns the notification to post or hand to startForeground
 */
fun buildBatteryNotification(
    context: Context,
    state: BatteryState,
    liveUpdate: Boolean,
    others: List<AudioDevice> = emptyList(),
): Notification {
    val view = budsViewOf(state, System.currentTimeMillis())
    val modelName = context.getString(R.string.app_subtitle)
    val live = liveUpdateTextOf(view)
    val mode = noiseModeOf(state)
    val builder = NotificationCompat.Builder(context, BATTERY_CHANNEL_ID)
        .setSmallIcon(shapeIcon(view.shape))
        .setContentTitle(live.title)
        .setContentText(live.text)
        .setSubText(modelName)
        .setLargeIcon(liveUpdateIcon(context, view))
        .setColor(liveAccentColor(context, view.low))
        .setContentIntent(budsPopupIntent(context))
        .setOngoing(true)
        .setSilent(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        // Battery levels are not private, so the lock screen shows them instead of "Contents hidden"
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setRequestPromotedOngoing(liveUpdate)
    live.chip?.let(builder::setShortCriticalText)
    // Big text is one of the styles a Live Update may use, so the second headset fits without losing the pin
    formatOthersLine(others)?.let { line -> builder.setStyle(NotificationCompat.BigTextStyle().bigText("${live.text}\n$line")) }
    // Only the active mode shows; a tap steps to the next, so the card stays one button wide
    mode?.let { builder.addAction(noiseActionIcon(it), noiseLabel(it), nextNoiseModeIntent(context)) }
    // Moving bar while waiting for the first reading, so the placeholder reads as work in progress
    if (view.waiting) builder.setProgress(0, 0, true)
    return builder.build()
}

/**
 * Re-posts the battery notification with the latest values. Call only while the buds are connected.
 *
 * @param context - app context
 * @param state - saved values and connection flag
 * @param liveUpdate - the app's Live Update switch
 * @param others - other headsets sharing the audio
 */
fun updateBatteryNotification(context: Context, state: BatteryState, liveUpdate: Boolean, others: List<AudioDevice> = emptyList()) {
    context.getSystemService(NotificationManager::class.java)
        .notify(BATTERY_NOTIFICATION_ID, buildBatteryNotification(context, state, liveUpdate, others))
}

/**
 * Picks the noise button's picture in the notification.
 *
 * @description Always none: ColorOS blanks and fades an action icon each time it changes, which read as a flicker
 * on every tap. The label already names the mode.
 * @param mode - the active mode, kept so the choice stays in one place if a fixed picture is wanted later
 * @returns the drawable id, or NO_ACTION_ICON
 */
@Suppress("UNUSED_PARAMETER")
fun noiseActionIcon(mode: NoiseMode): Int = NO_ACTION_ICON
