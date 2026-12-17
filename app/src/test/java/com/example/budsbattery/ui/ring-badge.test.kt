package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RingBadgeTest {

    @Test
    fun `a charging bud shows the bolt`() {
        assertEquals(RingBadge.BOLT, ringBadgeOf(charging = true))
    }

    // The noise button already names the mode; a mode badge on the ring made the whole picture fade on every tap
    @Test
    fun `the ring carries no noise mode, so a mode tap leaves the picture unchanged`() {
        assertEquals(RingBadge.NONE, ringBadgeOf(charging = false))
    }
}

class NoiseActionIconTest {

    // ColorOS blanks and fades an action icon whenever it changes; the label already names the mode
    @Test
    fun `the notification button picture never changes between modes`() {
        val icons = com.example.budsbattery.data.NoiseMode.entries.map(::noiseActionIcon).toSet()
        assertEquals(setOf(NO_ACTION_ICON), icons)
    }
}
