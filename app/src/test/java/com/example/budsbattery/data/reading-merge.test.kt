package com.example.budsbattery.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingMergeTest {

    private val l50 = BatteryLevel(50, charging = false)
    private val r100 = BatteryLevel(100, charging = false)
    private val case70 = BatteryLevel(70, charging = false)
    private val full = BatteryReading(l50, r100, case70)

    @Test
    fun `a bud missing from a partial frame keeps its last value`() {
        val partial = BatteryReading(left = null, right = r100, case = null)
        assertEquals(l50, mergeReading(full, partial, budInCase = true).left)
    }

    @Test
    fun `the case keeps its last value while a bud is in the case`() {
        val partial = BatteryReading(left = l50, right = null, case = null)
        assertEquals(case70, mergeReading(full, partial, budInCase = true).case)
    }

    @Test
    fun `the case hides once no bud is in the case`() {
        val partial = BatteryReading(left = l50, right = r100, case = null)
        assertEquals(null, mergeReading(full, partial, budInCase = false).case)
    }

    @Test
    fun `the case hides when nobody said where the buds are`() {
        val partial = BatteryReading(left = l50, right = r100, case = null)
        assertEquals(null, mergeReading(full, partial, budInCase = null).case)
    }

    @Test
    fun `new values always win`() {
        val fresh = BatteryReading(BatteryLevel(40, true), BatteryLevel(90, false), BatteryLevel(60, true))
        assertEquals(fresh, mergeReading(full, fresh, budInCase = true))
    }

    @Test
    fun `the first reading is taken as sent`() {
        val first = BatteryReading(left = l50, right = null, case = null)
        assertEquals(first, mergeReading(null, first, budInCase = true))
    }
}
