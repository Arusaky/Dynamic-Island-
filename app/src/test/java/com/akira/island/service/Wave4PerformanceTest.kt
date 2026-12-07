package com.akira.island.service

import androidx.compose.ui.unit.sp
import com.akira.island.face.FaceLogReader
import com.akira.island.island.alarmDay
import com.akira.island.island.clockText
import com.akira.island.island.isWakeUp
import com.akira.island.island.shortcutInitials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.ZoneId
import java.time.ZonedDateTime

class Wave4PerformanceTest {
    @Test
    fun stepPersistenceThrottleRespects30sAndDayRollover() {
        assertTrue(shouldPersistSteps(nowMs = 1_000L, lastPersistMs = 0L, dayChanged = false))
        assertFalse(shouldPersistSteps(nowMs = 15_000L, lastPersistMs = 1_000L, dayChanged = false))
        assertTrue(shouldPersistSteps(nowMs = 15_000L, lastPersistMs = 1_000L, dayChanged = true))
        assertTrue(shouldPersistSteps(nowMs = 31_000L, lastPersistMs = 1_000L, dayChanged = false))
    }

    @Test
    fun faceLogReaderParsesBinaryLoggerEntryWithoutByteBuffer() {
        val tag = "Biometrics/Auth"
        val msg = "onAuthenticated(true)"
        val payload = byteArrayOf(4) + tag.toByteArray() + byteArrayOf(0) + msg.toByteArray() + byteArrayOf(0)
        val header = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
            .putShort(payload.size.toShort())
            .putShort(28.toShort())
            .putInt(4242)
            .putInt(4243)
            .putInt(1_700_000_000)
            .putInt(500_000_000)
            .putInt(0)
            .putInt(1000)
            .array()
        val stream = ByteArrayInputStream(header + payload)
        val rec = FaceLogReader.read(stream)!!
        assertEquals(4242, rec.pid)
        assertEquals(1000, rec.uid)
        assertEquals(1_700_000_000_500L, rec.wallMs)
        assertEquals(tag, rec.tag)
        assertEquals(msg, rec.message)
        assertNull(FaceLogReader.read(stream))
    }

    @Test(expected = IllegalArgumentException::class)
    fun faceLogReaderRejectsInvalidHeaderSize() {
        val bad = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            .putShort(8.toShort())
            .putShort(12.toShort())
            .array()
        FaceLogReader.read(ByteArrayInputStream(bad))
    }

    @Test
    fun alarmAndShortcutHelpersWorkWithJavaTimeAndPrecompiledRegex() {
        val zone = ZoneId.systemDefault()
        val morning = ZonedDateTime.of(2026, 5, 10, 7, 30, 0, 0, zone).toInstant().toEpochMilli()
        val night = ZonedDateTime.of(2026, 5, 10, 22, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertTrue(isWakeUp(morning))
        assertFalse(isWakeUp(night))
        val styled = clockText("7:30 AM", 16.sp)
        assertEquals("7:30 AM", styled.text)
        assertTrue(styled.spanStyles.isNotEmpty())
        assertTrue(alarmDay(morning, night).isNotEmpty())
        assertEquals("GM", shortcutInitials("  Google   Maps "))
    }
}
