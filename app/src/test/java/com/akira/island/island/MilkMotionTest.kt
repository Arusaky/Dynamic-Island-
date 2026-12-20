package com.akira.island.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.ui.geometry.Rect
import com.akira.island.core.*
import androidx.compose.ui.graphics.Color
import com.akira.island.data.IslandMaterial
import com.akira.island.data.IslandSettings
import org.junit.Assert.*
import org.junit.Test

class MilkMotionTest {
    @Test fun subPixelNeckNeverInvertsItsClampRange() {
        for (i in 0..1000) {
            val w = milkPose(i / 1000f, 1008f, 250f, 504f, 54f, 3f).bounds.width
            for (aim in listOf(-500f, 0f, 504f, 1900f)) {
                assertEquals(504f, neckTarget(aim, 504f, w, w / 2))
                assertTrue(neckTarget(aim, 504f, w, 24f) in (504f - w / 2)..(504f + w / 2))
            }
        }
    }

    @Test fun aBeadFallsThenSpreadsAndRevealsIconBeforeText() {
        for (height in listOf(72f, 120f, 265f)) {
            for (origin in listOf(12f, 168f, 325f)) {
                fun pose(t: Float) = milkPose(t, 336f, height, origin, 18f, 1f)
                assertTrue(pose(0f).bounds.isEmpty)
                assertTrue(pose(.12f).neck > 0f)
                assertEquals(0f, pose(.26f).neck)
                assertEquals(origin, pose(.3f).bounds.center.x, .001f)
                assertTrue(pose(.3f).bounds.height > pose(.3f).bounds.width)
                assertTrue(pose(.46f).bounds.width > pose(.46f).bounds.height)
                assertEquals(0f, pose(.5f).icon)
                assertTrue(pose(.7f).icon > pose(.7f).heading)
                assertTrue(pose(.7f).heading > pose(.7f).body)
                var lastWidth = 0f
                for (i in 1..120) {
                    val p = pose(i / 120f)
                    assertTrue(p.bounds.width + .001f >= lastWidth)
                    assertTrue(p.bounds.height > 0f)
                    assertTrue(p.icon >= p.heading && p.heading >= p.body)
                    lastWidth = p.bounds.width
                }
                assertEquals(Rect(0f, 0f, 336f, height), pose(1f).bounds)
                assertEquals(1f, pose(1f).body)
            }
        }
    }

    @Test fun newDropHitsBeforeTheRippleReplacesThePreviousContent() {
        assertTrue(milkImpact(.2f).neck > 0f)
        assertTrue(milkImpact(.25f).bead > 0f)
        assertEquals(0f, milkImpact(MILK_IMPACT).reveal)
        assertTrue(milkImpact(MILK_IMPACT).wave > 0f)
        assertTrue(milkImpact(.6f).wave < 0f)
        assertTrue(milkImpact(.6f).reveal > 0f)
        assertEquals(MilkImpact(1f, 0f, 0f, 0f, 1f), milkImpact(1f))
    }

    @Test fun allMaterialsRespectTheCardFillAndFallBackToTheIsland() {
        val s = IslandSettings(color = 0xff990000, expandedColor = 0xff331199, expandedColorEnabled = true)
        assertEquals(Color.Black, milkBase(IslandSettings()))
        assertEquals(Color.Green, milkAccent(Color.Black, Color.Green))
        assertEquals(Color.White, milkInk(milkAccent(Color.White, Color.White)))
        for (material in IslandMaterial.entries) {
            assertEquals(Color(s.expandedColor), milkBase(s.withMaterial(material)))
            assertEquals(Color(s.color), milkBase(s.withMaterial(material).copy(expandedColorEnabled = false)))
        }
    }

    @Test fun cancellingTheBeadDoesNotFlashPreviouslyInvisibleText() {
        val opening = MilkInkMotion()
        for (i in 0..100) {
            val t = i / 100f
            val closing = opening.towardExit(true, t)
            for (j in i downTo 0) {
                val reverse = j / 100f
                val reopening = closing.towardExit(false, reverse)
                for (alpha in listOf(::milkIcon, ::milkHeading, ::milkBody)) {
                    assertTrue(alpha(closing.at(reverse)) <= alpha(opening.at(t)))
                    assertEquals(alpha(closing.at(reverse)), alpha(reopening.at(reverse)), .0001f)
                    assertEquals(1f, alpha(reopening.at(1f)), .0001f)
                }
            }
        }
    }

    @Test fun waveReachesBothCornersAndStartsOnTheRimForOffsetCutouts() {
        for (width in listOf(20f, 290f, 336f, 480f)) {
            for (origin in listOf(-18f, 48f, width / 2, width - 48f, width + 18f)) {
                val x = milkImpactX(origin, width, 1f)
                assertEquals(width - x, milkImpactX(width - origin, width, 1f), .001f)
                if (width > 72f) assertTrue(x in 36f..(width - 36f))
                if (origin in 36f..(width - 36f)) assertEquals(origin, x, .001f)
                for (height in listOf(72f, 120f, 215f)) {
                    assertEquals(0f, milkWaveRadius(MILK_IMPACT, width, height, x), 0f)
                    var previous = 0f
                    for (i in 0..100) {
                        val radius = milkWaveRadius(i / 100f, width, height, x)
                        assertTrue(radius.isFinite() && radius >= previous)
                        previous = radius
                    }
                    for (edge in listOf(0f, width)) {
                        val end = kotlin.math.hypot(edge - x, height / MILK_ASPECT)
                        assertTrue(previous * MILK_CLEAR + .001f >= end)
                    }
                }
            }
        }
    }

    @Test fun sameConversationRenewsReadingTimeOnlyForNewTextAndAnEmptyQueue() {
        val chat = AppMessage("chat", "app.chat", "Messages", "Hello", null, null, null)
        val old = Notice("Alex", icon = Icons.Rounded.ChatBubble, tint = Color.Blue,
            style = NoticeStyle.MESSAGE, message = chat)
        val next = old.copy(message = chat.copy(text = "See you tomorrow"))
        assertTrue(old.renewsMilkTimeout(next, queueEmpty = true))
        val repeated = Notice(old.title, icon = old.icon, tint = old.tint, style = old.style, message = chat)
            .copy(id = old.id)
        assertFalse(old.sameMilkContent(repeated))
        assertFalse(old.matchesMilkDelivery(repeated))
        assertFalse(old.matchesMilkDelivery(next))
        assertFalse(old.matchesMilkDelivery(null))
        assertTrue(old.matchesMilkDelivery(old.copy(message = chat.copy(accent = Color.Red))))
        assertFalse(old.matchesMilkDelivery(old.copy(id = old.id + 1)))
        assertTrue(old.renewsMilkTimeout(repeated, queueEmpty = true))
        assertFalse(old.renewsMilkTimeout(next, queueEmpty = false))
        assertFalse(old.renewsMilkTimeout(old.copy(message = chat.copy(accent = Color.Red)), true))
        assertFalse(old.renewsMilkTimeout(next.copy(id = old.id + 1), true))
        assertFalse(old.renewsMilkTimeout(null, true))
    }

    @Test fun glassTextUsesTheMoreLegibleInk() {
        assertEquals(Color.White, milkInk(Color.Black))
        for (material in listOf(IslandMaterial.GLASS, IslandMaterial.FROSTED)) {
            val settings = IslandSettings(color = 0xffaaaaaa).withMaterial(material)
            assertEquals(Color(0xff17171b), milkInk(milkBase(settings)))
        }
    }

    @Test fun playerFitsThroughoutExpansionAndReversal() {
        for (hz in listOf(60, 120)) {
            val steps = hz / 2
            var previous = 0f
            for (frame in 0..2 * steps) {
                val i = minOf(frame, 2 * steps - frame)
                val w = 132 + 228 * i / steps
                val h = 36 + 204 * i / steps
                val scale = liquidScale(360f, 240f, w, h)
                assertTrue(if (frame <= steps) scale > previous else scale < previous)
                assertTrue(360 * scale <= w + .001f && 240 * scale <= h + .001f)
                assertEquals(1f, liquidScale(132f, 36f, w, h))
                previous = scale
            }
            assertEquals(.15f, previous, .0001f)
        }
        assertEquals(1f, liquidScale(360f, 240f, 395, 270))
        assertEquals(.5f, liquidScale(360f, 240f, 180, 190))
    }
}
