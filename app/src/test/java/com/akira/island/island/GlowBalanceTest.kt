package com.akira.island.island

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlowBalanceTest {
    @Test fun mutedColorsAreLeftAlone() {
        assertEquals(1f, glowBalance(Color(0xFF767E90), compact = true), 0.001f) // серо-голубой (бесцветная обложка)
        assertEquals(1f, glowBalance(Color(0xFF2C3855), compact = false), 0.001f)
    }
    @Test fun vividColorsAreToneddownMoreInTheCapsule() {
        val yellow = Color(0xFFFFDE2F) // жёлтый One UI
        val blue = Color(0xFF2F97FF)
        assertTrue(glowBalance(yellow, compact = false) < 0.6f)
        assertTrue(glowBalance(yellow, compact = true) < glowBalance(yellow, compact = false))
        assertTrue(glowBalance(yellow, compact = false) < glowBalance(blue, compact = false))
        assertTrue(glowBalance(Color.White, compact = true) >= 0.4f.let { Math.pow(it.toDouble(), 1.25).toFloat() } - 0.001f)
    }
}
