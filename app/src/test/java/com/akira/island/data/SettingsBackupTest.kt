package com.akira.island.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    private val original = IslandSettings(
        enabled = false,
        language = AppLanguage.ZH,
        cardMedia = false,
        cardCall = false,
        evVpn = true,
        evHotspot = true,
        width = 137,
        height = 44,
        offsetY = -3,
        notch = true,
        cameraGap = 28,
        color = 0xFF123456,
        outline = true,
        outlineWidth = 2.5f,
        accentMode = AccentMode.CUSTOM,
        accentColor = 0xFF00FF00,
        autoUpdateCheck = false,
        skippedVersion = "2.0.0",
        lastSeenVersion = "1.7.4",
        lastUpdateCheck = 123456789L,
        islandVersion = "1.7.4",
        expandStyle = ExpandStyle.FRUIT,
        elasticity = Elasticity.HIGH,
        fxBlur = false,
        tapAction = TapAction.NEXT_TRACK,
        quickActions = listOf(QuickAction.TIMER, QuickAction.CAMERA, QuickAction.LOCK),
        noticeDelayMs = 1500,
        msgAppRules = mapOf("org.example.chat" to AppRule.NEVER, "org.example.mail" to AppRule.ALWAYS),
        messageIconPosition = MessageIconPosition.RIGHT,
        islandFont = IslandFont.CUSTOM,
        customFontName = "MiSans",
        customFontFile = "font_123",
        mediaAllowedApps = setOf("com.spotify.music", "org.example.player"),
        expandedColor = 0xFF102030,
        fineWidth = 1045,
        fineOffsetX = -12,
    )

    private val extras = ExtraSettings(
        controls = true,
        steps = true,
        analogClock = true,
        apps = listOf("com.example.one", "com.spotify.music"),
        contacts = listOf(ContactShortcut("小王", "content://com.android.contacts/contacts/1")),
        weatherEnabled = true,
        weatherCity = "上海",
        latitude = 31.23,
        longitude = 121.47,
        briefEnabled = true,
        briefClockStyle = BriefClockStyle.ANALOG,
    )

    @Test fun defaultExportOmitsPrivateFieldsAndPreservesDestinationOnRestore() {
        val raw = SettingsBackupCodec.encode(original, extras, "test")
        assertFalse(raw.contains("小王") || raw.contains("上海") || raw.contains("31.23") || raw.contains("121.47"))
        val copy = (SettingsBackupCodec.decode(raw) as BackupReadResult.Valid).backup
        assertTrue(copy.privateFieldsOmitted)
        assertTrue(copy.extras.contacts.isEmpty())
        assertEquals(extras, copy.extras.withPersonalDataFrom(extras))
    }

    @Test
    fun backupRoundTripsPreferencesAndDropsDeviceUpdateState() {
        val raw = SettingsBackupCodec.encode(original, extras, "1.7.4", 1_700_000_000_000L, includePrivate = true)
        val decoded = SettingsBackupCodec.decode(raw.toByteArray(Charsets.UTF_8))
        val valid = decoded as BackupReadResult.Valid
        assertEquals(SettingsBackup.FORMAT, valid.backup.format)
        assertEquals("1.7.4", valid.backup.appVersion)
        assertEquals(1_700_000_000_000L, valid.backup.exportedAt)
        assertEquals(original.forBackup(), valid.backup.settings)
        assertEquals(extras, valid.backup.extras)
        assertEquals("", valid.backup.settings.lastSeenVersion)
        assertEquals(0L, valid.backup.settings.lastUpdateCheck)
        assertEquals("", valid.backup.settings.islandVersion)
        assertEquals("2.0.0", valid.backup.settings.skippedVersion)

        val withBom = "\uFEFF" + raw
        assertEquals(valid, SettingsBackupCodec.decode(withBom.toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun futureFieldsAreIgnoredButUnknownFormatIsRejected() {
        val raw = SettingsBackupCodec.encode(original, extras, "1.7.4", 123L)
        val json = Json.parseToJsonElement(raw).jsonObject.toMutableMap()
        json["futureField"] = JsonPrimitive("ignored")
        assertEquals(
            SettingsBackupCodec.decode(raw),
            SettingsBackupCodec.decode(JsonObject(json).toString()),
        )

        val futureFormat = JsonObject(json + ("format" to JsonPrimitive(SettingsBackup.FORMAT + 1))).toString()
        assertNotEquals(raw, futureFormat)
        assertEquals(
            BackupReadResult.Invalid(BackupError.UNSUPPORTED),
            SettingsBackupCodec.decode(futureFormat),
        )
    }

    @Test
    fun malformedMissingOrOversizedBackupsAreRejected() {
        val raw = SettingsBackupCodec.encode(original, extras, "1.7.4", 123L)
        for (bad in listOf("", "{}", "null", "[]", "{broken", raw.dropLast(5), raw.removeRange(100, 120))) {
            assertEquals("must reject: ${bad.take(30)}", BackupReadResult.Invalid(BackupError.INVALID), SettingsBackupCodec.decode(bad))
        }
        assertEquals(
            BackupReadResult.Invalid(BackupError.INVALID),
            SettingsBackupCodec.decode(ByteArray(SettingsBackupCodec.MAX_BYTES + 1) { ' '.code.toByte() }),
        )
    }

    @Test
    fun rejectsInvalidLayoutAndTimeValuesBeforeApplyingAnything() {
        val invalid = listOf(
            original.copy(msgLines = 0), original.copy(scheduleTo = 24), original.copy(timerMinutes = -1),
            original.copy(expandedWidthPercent = 0), original.copy(expandedOutlineRightWidth = Float.MAX_VALUE),
            original.copy(glowPriority = listOf("vpn", "vpn")), original.copy(offsetY = Int.MAX_VALUE),
        )
        invalid.forEach { settings ->
            val raw = SettingsBackupCodec.encode(settings, extras, "1.7.5", 123L)
            assertEquals(BackupReadResult.Invalid(BackupError.INVALID), SettingsBackupCodec.decode(raw))
        }
    }

    @Test
    fun restoredSettingsKeepCurrentDeviceState() {
        val current = IslandSettings(lastSeenVersion = "1.7.5", lastUpdateCheck = 987654321L, islandVersion = "1.7.5")
        val restored = original.forBackup().withDeviceStateFrom(current)
        assertEquals("1.7.5", restored.lastSeenVersion)
        assertEquals(987654321L, restored.lastUpdateCheck)
        assertEquals("1.7.5", restored.islandVersion)
        assertEquals("2.0.0", restored.skippedVersion)
        assertEquals(false, restored.enabled)
        assertEquals(original.color, restored.color)
    }

    @Test
    fun missingCustomFontFallsBackToInterWithoutChangingOtherSettings() {
        val (available, resetWhenAvailable) = original.withRestorableFont { it == "font_123" }
        assertFalse(resetWhenAvailable)
        assertEquals(original, available)

        val (fallback, resetWhenMissing) = original.withRestorableFont { false }
        assertTrue(resetWhenMissing)
        assertEquals(IslandFont.INTER, fallback.islandFont)
        assertEquals("", fallback.customFontName)
        assertEquals("", fallback.customFontFile)
        assertEquals(original.color, fallback.color)

        val systemFont = original.copy(islandFont = IslandFont.SYSTEM)
        assertEquals(systemFont to false, systemFont.withRestorableFont { false })
    }
}
