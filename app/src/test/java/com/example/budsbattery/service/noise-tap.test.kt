package com.example.budsbattery.service

import com.example.budsbattery.data.NoiseMode
import com.example.budsbattery.ui.nextNoiseMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoiseTapTest {

    @Test
    fun `a tap with no mode steps to the next one`() {
        assertEquals(nextNoiseMode(NoiseMode.OFF), noiseTapTarget(current = NoiseMode.OFF, tapped = null))
    }

    @Test
    fun `nothing happens before the buds report a mode`() {
        assertNull(noiseTapTarget(current = null, tapped = null))
    }

    @Test
    fun `tapping the mode already on does nothing`() {
        assertNull(noiseTapTarget(current = NoiseMode.OFF, tapped = NoiseMode.OFF))
    }
}
