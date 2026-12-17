package com.example.budsbattery.data

/**
 * Folds a new reading into the last one, so a partial frame from the buds doesn't blank what it left out.
 *
 * @description The buds often send only the parts that changed (such as just the right bud). A bud left out keeps
 * its last level. The case keeps its last level only while the buds say a bud is in the case, so an old case level
 * never lingers once both buds are out.
 * @param last - the reading saved before, or null if none
 * @param incoming - the reading just sent
 * @param budInCase - whether the buds report a bud in the case, or null if they haven't said
 * @returns the reading to save and show
 */
fun mergeReading(last: BatteryReading?, incoming: BatteryReading, budInCase: Boolean?): BatteryReading {
    if (last == null) return incoming
    return BatteryReading(
        left = incoming.left ?: last.left,
        right = incoming.right ?: last.right,
        case = incoming.case ?: last.case.takeIf { budInCase == true },
    )
}
