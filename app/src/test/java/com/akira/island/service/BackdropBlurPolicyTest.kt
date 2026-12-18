package com.akira.island.service

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.*
import org.junit.Test

class BackdropBlurPolicyTest {
    @Test fun `liquid banner stays inside the visible surface at either camera orientation`() {
        val portrait = bannerBlurArea(Rect(10.2f, 55.8f, 302.7f, 103.4f))
        val landscape = bannerBlurArea(Rect(55.8f, 10.2f, 103.4f, 302.7f))
        assertEquals(Rect(11f, 56f, 302f, 103f), portrait)
        assertEquals(Rect(56f, 11f, 103f, 302f), landscape)
        assertEquals(23.5f, bannerBlurRadius(portrait, 2f), 0f)
        assertEquals(23.5f, bannerBlurRadius(landscape, 2f), 0f)
        assertEquals(60f, bannerBlurRadius(Rect(0f, 0f, 400f, 160f), 2f), 0f)
    }

    @Test fun `hidden and subpixel droplets cannot leave a blur window`() {
        assertEquals(Rect.Zero, bannerBlurArea(Rect.Zero))
        assertEquals(Rect.Zero, bannerBlurArea(Rect(1.2f, 0f, 1.8f, 100f)))
        assertEquals(Rect.Zero, bannerBlurArea(Rect(0f, 0f, Float.NaN, 64f)))
    }

    @Test fun `opaque fills do not spend GPU work on an invisible backdrop`() {
        val s = com.akira.island.data.IslandSettings()
        assertFalse(backdropTransmits(s))
        assertTrue(backdropTransmits(s.copy(liquidGlass = true, glassOpacity = 68)))
        assertFalse(backdropTransmits(s.copy(liquidGlass = true, glassOpacity = 100)))
        assertTrue(backdropTransmits(s.copy(islandOpacity = 60)))
        assertTrue(backdropTransmits(s.copy(expandedColorEnabled = true, expandedColor = 0x80000000)))
        assertFalse(backdropTransmits(s.copy(expandedColorEnabled = true, expandedColor = 0x80000000), card = false))
    }
    @Test fun `blur requires every visibility condition and respects all safety gates`() {
        assertTrue(backdropAllowed(true, true, true, true, false, false, false, true))
        val normal = booleanArrayOf(true, true, true, true, false, false, false, true)
        for (index in normal.indices) {
            val f = normal.copyOf(); f[index] = !f[index]
            assertFalse("Gate $index", backdropAllowed(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]))
        }
    }
    @Test fun `old settings keep blur opt in`() {
        assertFalse(com.akira.island.data.IslandSettings().backdropBlur)
        val old = kotlinx.serialization.json.Json.decodeFromString<com.akira.island.data.IslandSettings>("{}")
        assertFalse(old.backdropBlur)
        val saved = kotlinx.serialization.json.Json.encodeToString(com.akira.island.data.IslandSettings.serializer(), old.copy(backdropBlur = true))
        assertTrue(kotlinx.serialization.json.Json.decodeFromString<com.akira.island.data.IslandSettings>(saved).backdropBlur)
    }
}
