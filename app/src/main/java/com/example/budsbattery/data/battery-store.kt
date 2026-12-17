package com.example.budsbattery.data

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.batteryDataStore by preferencesDataStore(name = "battery")

private const val UNKNOWN_PERCENT = -1

private data class PartKeys(val percent: Preferences.Key<Int>, val charging: Preferences.Key<Boolean>)

private val leftKeys = PartKeys(intPreferencesKey("left_percent"), booleanPreferencesKey("left_charging"))
private val rightKeys = PartKeys(intPreferencesKey("right_percent"), booleanPreferencesKey("right_charging"))
private val caseKeys = PartKeys(intPreferencesKey("case_percent"), booleanPreferencesKey("case_charging"))
private val savedAtKey = longPreferencesKey("saved_at")
private val sourceKey = stringPreferencesKey("source")
private val connectedKey = booleanPreferencesKey("connected")
private val connectedAtKey = longPreferencesKey("connected_at")
private val budInCaseKey = booleanPreferencesKey("bud_in_case")
private val leftInCaseKey = booleanPreferencesKey("left_in_case")
private val rightInCaseKey = booleanPreferencesKey("right_in_case")
private val noiseModeKey = stringPreferencesKey("noise_mode")

/**
 * Reads the last saved values and the connection flag.
 *
 * @param context - app context used to open the DataStore file
 * @returns the saved state; snapshot is null until the first reading is saved
 */
suspend fun readBatteryState(context: Context): BatteryState = batteryStateFlow(context).first()

/**
 * Watches the saved values, so a screen can update as soon as a new reading lands.
 *
 * @param context - app context used to open the DataStore file
 * @returns a flow that emits the state now and after every save
 */
fun batteryStateFlow(context: Context): Flow<BatteryState> = context.batteryDataStore.data.map(::toBatteryState)

private fun toBatteryState(prefs: Preferences): BatteryState = BatteryState(
    snapshot = snapshotOf(prefs),
    connected = prefs[connectedKey] ?: false,
    connectedAtMillis = prefs[connectedAtKey],
    budInCase = prefs[budInCaseKey],
    leftInCase = prefs[leftInCaseKey],
    rightInCase = prefs[rightInCaseKey],
    noiseMode = prefs[noiseModeKey]?.let { name -> NoiseMode.entries.firstOrNull { it.name == name } },
)

private fun snapshotOf(prefs: Preferences): BatterySnapshot? = prefs[savedAtKey]?.let { savedAt ->
    BatterySnapshot(
        reading = BatteryReading(
            left = readPart(prefs, leftKeys),
            right = readPart(prefs, rightKeys),
            case = readPart(prefs, caseKeys),
        ),
        savedAtMillis = savedAt,
        source = prefs[sourceKey]?.let { name -> ReadSource.entries.firstOrNull { it.name == name } },
    )
}

/**
 * Saves a reading merged into the last one, in a single write so two routes can't interleave.
 *
 * @description A part missing from the reading keeps its last value; see [mergeReading] for the case rule.
 * @param context - app context used to open the DataStore file
 * @param reading - values just read
 * @param source - route that gave the values
 * @param nowMillis - current time in epoch milliseconds
 */
suspend fun saveReading(context: Context, reading: BatteryReading, source: ReadSource, nowMillis: Long) {
    context.batteryDataStore.edit { prefs ->
        val last = BatteryReading(readPart(prefs, leftKeys), readPart(prefs, rightKeys), readPart(prefs, caseKeys))
        val merged = mergeReading(last, reading, prefs[budInCaseKey])
        writePart(prefs, leftKeys, merged.left)
        writePart(prefs, rightKeys, merged.right)
        writePart(prefs, caseKeys, merged.case)
        prefs[savedAtKey] = nowMillis
        prefs[sourceKey] = source.name
    }
}

/**
 * Stores whether the buds are connected right now. A new connection also stamps its start,
 * so values from the last connection are never shown as live.
 *
 * @param context - app context used to open the DataStore file
 * @param connected - true while the read service is listening
 * @param nowMillis - current time in epoch milliseconds
 */
suspend fun saveConnected(context: Context, connected: Boolean, nowMillis: Long = System.currentTimeMillis()) {
    context.batteryDataStore.edit { prefs ->
        prefs[connectedKey] = connected
        // The last connection's in-case status and noise mode say nothing about this one
        prefs.remove(budInCaseKey)
        prefs.remove(leftInCaseKey)
        prefs.remove(rightInCaseKey)
        prefs.remove(noiseModeKey)
        if (connected) prefs[connectedAtKey] = nowMillis
    }
}

/**
 * Stores whether the buds report a bud in the case. Cleared on every connect and disconnect.
 *
 * @param context - app context used to open the DataStore file
 * @param budInCase - true while at least one bud sits in the case
 */
suspend fun saveBudInCase(context: Context, budInCase: Boolean) {
    context.batteryDataStore.edit { prefs -> prefs[budInCaseKey] = budInCase }
}

/**
 * Stores where each bud is. A bud the frame doesn't name keeps its last place. Cleared on every connect and disconnect.
 *
 * @param context - app context used to open the DataStore file
 * @param left - true in the case, false out of it, null to keep the last place
 * @param right - same for the right bud
 */
suspend fun saveBudPlaces(context: Context, left: Boolean?, right: Boolean?) {
    context.batteryDataStore.edit { prefs ->
        left?.let { prefs[leftInCaseKey] = it }
        right?.let { prefs[rightInCaseKey] = it }
    }
}

/**
 * Stores the noise mode the buds report. Cleared on every connect and disconnect.
 *
 * @param context - app context used to open the DataStore file
 * @param mode - mode the buds are in now
 */
suspend fun saveNoiseMode(context: Context, mode: NoiseMode) {
    context.batteryDataStore.edit { prefs -> prefs[noiseModeKey] = mode.name }
}

private fun readPart(prefs: Preferences, keys: PartKeys): BatteryLevel? {
    val percent = prefs[keys.percent] ?: UNKNOWN_PERCENT
    if (percent == UNKNOWN_PERCENT) return null
    return BatteryLevel(percent, charging = prefs[keys.charging] ?: false)
}

private fun writePart(prefs: MutablePreferences, keys: PartKeys, level: BatteryLevel?) {
    prefs[keys.percent] = level?.percent ?: UNKNOWN_PERCENT
    prefs[keys.charging] = level?.charging ?: false
}
