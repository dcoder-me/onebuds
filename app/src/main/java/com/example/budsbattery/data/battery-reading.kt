package com.example.budsbattery.data

// One bud or the case. Charging is the flag the buds send with the level.
data class BatteryLevel(val percent: Int, val charging: Boolean)

// Null means unknown: the part is out of reach, dead, or sent an invalid value.
data class BatteryReading(
    val left: BatteryLevel?,
    val right: BatteryLevel?,
    val case: BatteryLevel?,
)

// Which route gave the values. The highest-ranked open route wins. The vendor channel ranks top because it
// also reports which bud sits in the case, so the levels and the case come from the same source
enum class ReadSource(val rank: Int) {
    FAST_PAIR_ADVERT(0),
    MESSAGE_STREAM(1),
    VENDOR_CHANNEL(2),
    ;

    // Sent by the buds over a live link, not the lagging broadcast
    val direct: Boolean
        get() = this != FAST_PAIR_ADVERT
}

// The latest reading as sent. The case is in it only while a bud sits in the case, like AirPods.
data class BatterySnapshot(
    val reading: BatteryReading,
    val savedAtMillis: Long,
    val source: ReadSource? = null,
)

// Last saved values, whether the buds are connected, when this connection began, whether the
// buds report a bud in the case, and their noise mode (both null until the buds say so during this connection).
data class BatteryState(
    val snapshot: BatterySnapshot?,
    val connected: Boolean,
    val connectedAtMillis: Long? = null,
    val budInCase: Boolean? = null,
    val noiseMode: NoiseMode? = null,
    val leftInCase: Boolean? = null,
    val rightInCase: Boolean? = null,
)
