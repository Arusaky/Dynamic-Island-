package com.akira.island.island

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.akira.island.core.LyricsStatus
import com.akira.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandRenderingRegressionTest {
    @Test
    fun undershootingTheCornerSpringStillDrawsASquareCard() {
        val radius = mutableStateOf((-0.25f).dp)
        val shape = AnimatedIslandShape(radius, notch = false, topRadius = 0)
        val size = Size(240f, 86f)
        assertTrue(shape.createOutline(size, LayoutDirection.Ltr, Density(2f)) is Outline.Rectangle)
        radius.value = 10.dp
        assertTrue(shape.createOutline(size, LayoutDirection.Ltr, Density(2f)) is Outline.Rounded)
    }

    @Test
    fun darkArtworkColorsAreBrightenedAndBrightArtworkColorsArePreserved() {
        assertTrue(equalizerTint(Color.Black).luminance() >= 0.24f)
        val bright = Color(0xFF8CE5FF)
        assertEquals(bright, equalizerTint(bright))
    }

    @Test
    fun hidesMissingLyricsStatusOnlyWhenEnabled() {
        assertEquals(LyricsStatus.MISSING, visibleLyricsStatus("k", IslandSettings(lyricsEnabled = true, lyricsHideNotFound = false), "k" to LyricsStatus.MISSING))
        assertNull(visibleLyricsStatus("k", IslandSettings(lyricsEnabled = true, lyricsHideNotFound = true), "k" to LyricsStatus.MISSING))
        assertEquals(LyricsStatus.LOADING, visibleLyricsStatus("k", IslandSettings(lyricsEnabled = true, lyricsHideNotFound = true), "k" to LyricsStatus.LOADING))
        assertNull(visibleLyricsStatus("k", IslandSettings(lyricsEnabled = false, lyricsHideNotFound = false), "k" to LyricsStatus.MISSING))
        assertNull(visibleLyricsStatus("k", IslandSettings(lyricsEnabled = true, lyricsHideNotFound = false), "other" to LyricsStatus.MISSING))
        assertNull(visibleLyricsStatus("k", IslandSettings(lyricsEnabled = true, lyricsHideNotFound = false), "k" to LyricsStatus.FOUND))
    }
}
