package com.example.budsbattery.ui

import com.example.budsbattery.bt.AudioDevice
import com.example.budsbattery.bt.validBattery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val FRIEND = AudioDevice("OnePlus Buds 3", "11:22:33:44:55:66", battery = 70)
private val SPEAKER = AudioDevice("JBL Go", "AA:BB:CC:DD:EE:FF", battery = null)

class OtherDevicesFormatTest {

    @Test
    fun `one other device shows its name and battery`() {
        assertEquals("Also on OnePlus Buds 3 · 70%", formatOthersLine(listOf(FRIEND)))
    }

    @Test
    fun `a device that keeps its battery to itself shows only its name`() {
        assertEquals("Also on JBL Go", formatOthersLine(listOf(SPEAKER)))
    }

    @Test
    fun `two other devices are counted instead of listed`() {
        assertEquals("Also on OnePlus Buds 3 + 1 more", formatOthersLine(listOf(FRIEND, SPEAKER)))
    }

    @Test
    fun `no other device means no line`() {
        assertNull(formatOthersLine(emptyList()))
    }

    @Test
    fun `a battery outside 0 to 100 is unknown`() {
        assertNull(validBattery(-1))
        assertNull(validBattery(-100))
        assertNull(validBattery(101))
        assertEquals(0, validBattery(0))
        assertEquals(100, validBattery(100))
    }
}

class DropDeviceTest {

    @Test
    fun `a device that dropped leaves the list at once, matched in any letter case`() {
        val buds = com.example.budsbattery.bt.AudioDevice("Buds", "98:47:44:EB:39:1A", 50)
        val other = com.example.budsbattery.bt.AudioDevice("Other", "11:22:33:44:55:66", null)
        org.junit.Assert.assertEquals(listOf(other), com.example.budsbattery.bt.dropDevice(listOf(buds, other), "98:47:44:eb:39:1a"))
    }
}
