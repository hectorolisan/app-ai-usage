package dev.hectorolisan.aiusage

import dev.hectorolisan.aiusage.ui.appColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ThemeTest {
    @Test
    fun darkModeUsesLightBrandTone() {
        val light = appColors(dark = false)
        val dark = appColors(dark = true)
        assertEquals(light.primary, light.brand)
        assertNotEquals(dark.primary, dark.brand)
    }

    @Test
    fun settingsRoundTrip() {
        val s = MemorySettings()
        s.set(TOKEN_KEY, "abc")
        assertEquals("abc", s.get(TOKEN_KEY))
    }
}
