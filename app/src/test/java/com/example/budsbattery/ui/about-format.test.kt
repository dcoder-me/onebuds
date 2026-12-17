package com.example.budsbattery.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class AboutFormatTest {

    @Test
    fun `the version reads as name and build number`() {
        assertEquals("1.3.0 (build 8)", versionLabel("1.3.0", 8))
    }

    // A package without a version name still shows its build number instead of "null"
    @Test
    fun `a missing version name falls back to the build number`() {
        assertEquals("build 8", versionLabel(null, 8))
    }
}
