package com.example.budsbattery.bt

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class ChannelOrderTest {

    private val control = UUID.fromString("0000079a-d102-11e1-9b23-00025b00a5a5")
    private val serial = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

    @Test
    fun `the channel that answered last time is tried first`() {
        assertEquals(listOf(serial, control), channelOrder(listOf(control, serial), lastGood = serial))
    }

    @Test
    fun `with no history the default order stays`() {
        assertEquals(listOf(control, serial), channelOrder(listOf(control, serial), lastGood = null))
    }

    @Test
    fun `an unknown last channel changes nothing`() {
        assertEquals(listOf(control, serial), channelOrder(listOf(control, serial), lastGood = UUID.randomUUID()))
    }
}
