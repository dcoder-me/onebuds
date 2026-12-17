package com.example.budsbattery.service

import com.example.budsbattery.bt.PairedDevice
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialGateTest {

    private val buds = PairedDevice("realme Buds T310", "98:47:44:EB:39:1A")

    @Test
    fun `buds Android still lists as connected may be dialled`() {
        assertTrue(mayDial(listOf(buds), "98:47:44:eb:39:1a"))
    }

    @Test
    fun `buds that left are never dialled, so a dial can't wake them in the case`() {
        assertFalse(mayDial(emptyList(), buds.address))
    }

    @Test
    fun `another headset being connected doesn't count`() {
        assertFalse(mayDial(listOf(PairedDevice("Other", "11:22:33:44:55:66")), buds.address))
    }
}
