package com.example.budsbattery.ui

import com.example.budsbattery.data.BatteryLevel
import com.example.budsbattery.data.BatteryReading
import com.example.budsbattery.data.BatterySnapshot
import com.example.budsbattery.data.BatteryState
import com.example.budsbattery.data.ReadSource

private const val SEPARATOR = " · "

/** At or below this a part shows in red. */
const val LOW_PERCENT = 20

// One bud or the case as shown. Live means read during this connection. In case is where the buds say a bud is,
// known only while connected
data class PartView(val level: BatteryLevel, val live: Boolean, val inCase: Boolean? = null)

// Which picture the tile, notification and Live Update show. A lone bud keeps its side.
enum class BudsShape { LEFT_BUD, RIGHT_BUD, TWO_BUDS, WITH_CASE }

/**
 * Everything every surface shows, derived once from the saved state.
 *
 * @property waiting - connected, but nothing read yet during this connection
 */
data class BudsView(
    val left: PartView?,
    val right: PartView?,
    val case: PartView?,
    val connected: Boolean,
    val waiting: Boolean,
    val status: String,
    val sourceNote: String?,
) {
    val shape: BudsShape
        get() = when {
            case?.live == true -> BudsShape.WITH_CASE
            right == null && left != null -> BudsShape.LEFT_BUD
            left == null && right != null -> BudsShape.RIGHT_BUD
            else -> BudsShape.TWO_BUDS
        }

    // The bud that runs out first, so the chip and the ring show it
    val lowerBud: PartView?
        get() = listOfNotNull(left, right).minByOrNull { it.level.percent }

    // The part the chip, the ring and the colour follow: the case while a bud sits in it, else the lower bud
    val focus: PartView?
        get() = case ?: lowerBud

    val low: Boolean
        get() = focus?.let { it.level.percent <= LOW_PERCENT } == true

    val budsCharging: Boolean
        get() = left?.level?.charging == true || right?.level?.charging == true

    // Bolt on the chip and ring: buds charging (in the case) or the focused part itself charging
    val focusCharging: Boolean
        get() = budsCharging || focus?.level?.charging == true
}

/**
 * Turns the saved state into what the screen shows. Values from an earlier connection are never shown as live,
 * and the case shows only while connected with a bud in the case.
 *
 * @param state - saved values, connection flag and connection start
 * @param nowMillis - current time in epoch milliseconds
 * @returns the view every surface draws from
 */
fun budsViewOf(state: BatteryState, nowMillis: Long): BudsView {
    val snapshot = state.snapshot
    val fresh = snapshot != null && snapshot.savedAtMillis >= (state.connectedAtMillis ?: Long.MIN_VALUE)
    return when {
        snapshot == null -> emptyView(state.connected)
        // Buds and case change fast, so last connection's values are hidden until this one answers
        state.connected && !fresh -> emptyView(connected = true)
        state.connected -> liveView(state, snapshot)
        else -> pastView(snapshot, nowMillis)
    }
}

private fun emptyView(connected: Boolean) = BudsView(
    left = null,
    right = null,
    case = null,
    connected = connected,
    waiting = connected,
    status = if (connected) "Connecting…" else "Not connected${SEPARATOR}not read yet",
    sourceNote = null,
)

private fun liveView(state: BatteryState, snapshot: BatterySnapshot) = partsOf(snapshot, live = true, state.budInCase).let { parts ->
    parts.copy(left = parts.left?.copy(inCase = state.leftInCase), right = parts.right?.copy(inCase = state.rightInCase))
}.copy(
    connected = true,
    status = "Connected",
    sourceNote = sourceNoteOf(snapshot.source),
)

private fun pastView(snapshot: BatterySnapshot, nowMillis: Long) = partsOf(snapshot, live = false).copy(
    status = "Not connected${SEPARATOR}last seen ${formatAge(snapshot.savedAtMillis, nowMillis)}",
)

private fun partsOf(snapshot: BatterySnapshot, live: Boolean, budInCase: Boolean? = null) = BudsView(
    left = snapshot.reading.left?.let { PartView(it, live) },
    right = snapshot.reading.right?.let { PartView(it, live) },
    case = snapshot.reading.case?.takeIf { live && (budInCase ?: anyBudCharging(snapshot.reading)) }?.let { PartView(it, live) },
    connected = false,
    waiting = false,
    status = "",
    sourceNote = null,
)

// === NOTE: === The buds keep sending the case's last level after leaving it, so the case byte alone proves nothing.
// Their own in-case status decides; a charging bud is the fallback until it arrives (full buds stop charging)
private fun anyBudCharging(reading: BatteryReading): Boolean =
    reading.left?.charging == true || reading.right?.charging == true

// Plain words only: live values need no note, and the broadcast only says when its numbers change
private fun sourceNoteOf(source: ReadSource?): String? = when (source) {
    ReadSource.FAST_PAIR_ADVERT -> "Updates when you open the case"
    ReadSource.MESSAGE_STREAM, ReadSource.VENDOR_CHANNEL, null -> null
}

/**
 * The same buds shown as old values: dimmed, and without the case, which changes too fast to show from memory.
 *
 * @description Used by the ring panel while a new connection hasn't answered yet, so the rings hold their place
 * instead of blanking and refilling from zero.
 * @returns a view with both buds marked not live, no case, and no waiting spinner
 */
fun BudsView.asStale(): BudsView = copy(
    left = left?.copy(live = false),
    right = right?.copy(live = false),
    case = null,
    waiting = false,
)

/**
 * Words for where a bud is.
 *
 * @param inCase - true in the case, false out of it, null when unknown
 * @returns "In case", "Out of case", or null to show nothing
 */
fun placeLabel(inCase: Boolean?): String? = when (inCase) {
    true -> "In case"
    false -> "Out of case"
    null -> null
}
