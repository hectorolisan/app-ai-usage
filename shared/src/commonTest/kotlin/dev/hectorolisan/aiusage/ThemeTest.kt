package dev.hectorolisan.aiusage

import dev.hectorolisan.aiusage.ui.Accent
import dev.hectorolisan.aiusage.ui.appColors
import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeTest {
    @Test
    fun parsesAccentKeyWithFallback() {
        assertEquals(Accent.Teal, Accent.fromKey("teal"))
        assertEquals(Accent.Default, Accent.fromKey("nope"))
        assertEquals(Accent.Default, Accent.fromKey(null))
    }

    @Test
    fun darkModeUsesLightBrandTone() {
        assertEquals(Accent.Blue.primary, appColors(Accent.Blue, dark = false).brand)
        assertEquals(Accent.Blue.brandDark, appColors(Accent.Blue, dark = true).brand)
    }

    @Test
    fun settingsRoundTrip() {
        val s = MemorySettings()
        s.set(ACCENT_KEY, Accent.Rose.name)
        assertEquals(Accent.Rose, Accent.fromKey(s.get(ACCENT_KEY)))
    }
}
