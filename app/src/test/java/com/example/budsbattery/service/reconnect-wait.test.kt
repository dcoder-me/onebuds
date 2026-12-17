package com.example.budsbattery.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReconnectWaitTest {

    @Test
    fun `the first connect starts at once`() {
        assertEquals(0L, reconnectWait(failures = 0, afterSession = false))
    }

    @Test
    fun `after the buds hang up it pauses, so a disconnect can stop the sync first`() {
        // Buds put in the case close the channel first and drop the link a few seconds later
        assertTrue(reconnectWait(failures = 0, afterSession = true) >= 4_000L)
    }

    @Test
    fun `repeated failures back off`() {
        assertTrue(reconnectWait(failures = 3, afterSession = false) > reconnectWait(failures = 1, afterSession = false))
    }
}
