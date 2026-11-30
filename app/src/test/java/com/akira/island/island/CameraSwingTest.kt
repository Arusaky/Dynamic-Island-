package com.akira.island.island

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraSwingTest {
    private val band = IntSize(360, 560)
    private val card = IntSize(300, 150)

    private fun pose(progress: Float, rotation: Int) = cameraSwingPose(progress, rotation, band, card, 30, 30f, 8f)

    @Test fun previousSmoothSettingSelectsTheNewStyleAndRespectsReducedMotion() {
        val saved = Json.decodeFromString<IslandSettings>("""{"expandStyle":"SMOOTH"}""")
        assertEquals(ExpandStyle.SWING, saved.expandStyle)
        assertTrue(saved.cameraSwing)
        assertFalse(saved.copy(reduceEffects = true).cameraSwing)
        assertFalse(saved.copy(expandStyle = ExpandStyle.FRUIT).cameraSwing)
        assertFalse(saved.copy(expandStyle = ExpandStyle.HYPEROS).cameraSwing)
    }

    @Test fun topCameraStartsAtTheCapsuleAndSettlesBelowIt() {
        assertEquals(Offset.Zero, pose(0f, 0).offset)
        val moving = pose(0.4f, 0)
        assertTrue(moving.angle in -16f..-1f)
        assertTrue(moving.offset.y > 0f)
        val open = pose(1f, 0)
        assertEquals(0f, open.angle, 0.001f)
        assertEquals(38f, open.offset.y, 0.001f)
        assertEquals(188f, open.bottom, 0.001f)
    }

    @Test fun bothSideCamerasSettleAtTheUpperEdgeWithAnUprightPanel() {
        assertEquals(Offset.Zero, pose(0f, -90).offset)
        assertEquals(Offset.Zero, pose(0f, 90).offset)
        assertTrue(pose(0.18f, -90).angle - 90f in -30f..0f)
        val movingLeft = pose(0.42f, -90)
        val movingRight = pose(0.42f, 90)
        assertEquals(movingLeft.angle, -movingRight.angle, 0.001f)
        assertEquals(movingLeft.offset.x, -movingRight.offset.x, 0.001f)
        assertTrue(movingLeft.angle - 90f in -22f..-1f)
        val left = pose(1f, -90)
        val right = pose(1f, 90)
        assertEquals(90f, left.angle, 0.001f)
        assertEquals(-90f, right.angle, 0.001f)
        assertEquals(97f, left.offset.x, 0.001f)
        assertEquals(-97f, right.offset.x, 0.001f)
        assertEquals(113f, left.offset.y, 0.001f)
        assertEquals(left.offset.y, right.offset.y, 0.001f)
    }

    @Test fun wideTallCardFitsWhileTiltedAndReturnsToFullSize() {
        val large = IntSize(336, 271)
        val travelling = cameraSwingPose(0.4f, 0, band, large, 12, 30f, 8f)
        assertTrue(travelling.scale in 0.8f..0.99f)
        assertTrue(travelling.bottom <= band.height)
        val settled = cameraSwingPose(1f, 0, band, large, 12, 30f, 8f)
        assertEquals(1f, settled.scale, 0.001f)
    }

    @Test fun aShortPreviewReservesSpaceForTheCameraAfterTheCardSettles() {
        val size = IntSize(336, 160)
        val shortBand = IntSize(360, 180)
        val settled = cameraSwingPose(1f, 0, shortBand, size, 12, 30f, 8f)
        assertEquals(38f, settled.bottom - size.height * settled.scale, 0.001f)
        assertEquals(180f, settled.bottom, 0.001f)
    }
}
