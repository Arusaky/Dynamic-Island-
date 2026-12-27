package com.akira.island.data

import android.content.Context
import com.akira.island.island.IslandType
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Portable snapshot of user preferences. Runtime state and custom font bytes are deliberately not included. */
@Serializable
data class SettingsBackup(
    val format: Int,
    val appVersion: String = "",
    val exportedAt: Long = 0L,
    val settings: IslandSettings,
    val extras: ExtraSettings = ExtraSettings(),
    val privateFieldsOmitted: Boolean = false,
) {
    companion object {
        const val FORMAT = 1
    }
}

enum class BackupError { INVALID, UNSUPPORTED }

sealed interface BackupReadResult {
    data class Valid(val backup: SettingsBackup) : BackupReadResult
    data class Invalid(val error: BackupError) : BackupReadResult
}

data class BackupRestoreResult(val customFontReset: Boolean)

object SettingsBackupCodec {
    const val MIME_TYPE = "application/json"
    const val MAX_BYTES = 2_000_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        prettyPrint = true
    }

    fun encode(
        settings: IslandSettings,
        extras: ExtraSettings,
        appVersion: String,
        exportedAt: Long = System.currentTimeMillis(),
        includePrivate: Boolean = false,
    ): String = json.encodeToString(
        SettingsBackup.serializer(),
        SettingsBackup(SettingsBackup.FORMAT, appVersion, exportedAt, settings.forBackup(),
            (if (includePrivate) extras else extras.withPersonalDataFrom(ExtraSettings())).copy(followVocals = false, pinnedGoogleScore = false),
            privateFieldsOmitted = !includePrivate),
    )

    fun decode(bytes: ByteArray): BackupReadResult {
        if (bytes.size > MAX_BYTES) return BackupReadResult.Invalid(BackupError.INVALID)
        return decode(bytes.toString(Charsets.UTF_8))
    }

    fun decode(raw: String): BackupReadResult {
        if (raw.length > MAX_BYTES || raw.toByteArray(Charsets.UTF_8).size > MAX_BYTES) {
            return BackupReadResult.Invalid(BackupError.INVALID)
        }
        val backup = try {
            json.decodeFromString(SettingsBackup.serializer(), raw.removePrefix("\uFEFF"))
        } catch (_: Exception) {
            return BackupReadResult.Invalid(BackupError.INVALID)
        }
        if (backup.format != SettingsBackup.FORMAT) return BackupReadResult.Invalid(BackupError.UNSUPPORTED)
        val s = backup.settings
        val x = backup.extras
        val priority = IslandSettings().glowPriority
        if (!x.validAppearance() || s.cutoutWidth !in 18..90 || s.thirdScale !in 65..130 ||
            s.alarmDisplayOffset !in -120..120 || s.width !in 1..1000 || s.height !in 1..300 || s.activeExtra !in 0..100 ||
            s.activeWidth !in 0..1000 || s.cameraGap !in 0..500 || s.contentScale !in 30..300 ||
            s.quickActions.distinct().size != s.quickActions.size || s.glowSpread !in 0..500 ||
            s.cornerRadius !in -1..1000 || s.expandedCornerRadius !in -1..1000 || s.notchTopRadius !in 0..500 ||
            s.offsetY !in -1000..1000 || s.offsetX !in -1000..1000 || s.alarmBannerSeconds !in 0..60 ||
            s.durationPercent !in 0..100 || s.expandedMaxHeight !in 1..3000 || s.msgLines !in 1..6 ||
            s.scheduleFrom !in 0..23 || s.scheduleTo !in 0..23 || s.timerMinutes !in 1..99 ||
            x.alarmIconSeconds !in 0..300 || s.alarmLeadHours !in 1..24 || s.notchOffsetY !in -1000..1000 ||
            s.expandedWidthPercent !in 1..100 || s.compactMediaMaxWidth !in 0..1000 ||
            s.islandOpacity !in 0..100 || s.glassOpacity !in 0..100 || s.glowStrength !in 0..100 ||
            listOf(s.outlineWidth, s.expandedOutlineWidth, s.outlineTopWidth, s.outlineRightWidth,
                s.outlineBottomWidth, s.outlineLeftWidth, s.expandedOutlineTopWidth, s.expandedOutlineRightWidth,
                s.expandedOutlineBottomWidth, s.expandedOutlineLeftWidth).any { it !in -1f..100f } ||
            s.glowPriority.size != priority.size || !s.glowPriority.containsAll(priority) ||
            x.apps.size > 6 || x.contacts.size > 6 || x.contacts.any { !it.uri.startsWith("content://com.android.contacts/") } ||
            x.latitude !in -90.0..90.0 || x.longitude !in -180.0..180.0
        ) return BackupReadResult.Invalid(BackupError.INVALID)
        return BackupReadResult.Valid(backup)
    }

    /** Replace all preferences in one go. A custom font from another device falls back to Inter. */
    fun restore(context: Context, backup: SettingsBackup): BackupRestoreResult {
        val (next, resetFont) = backup.settings
            .withDeviceStateFrom(SettingsRepo.current)
            .withRestorableFont { customFontAvailable(context, it) }
        SettingsRepo.update { next }
        // Imported shortcuts cannot opt this device into acting on notifications.
        ExtrasRepo.update {
            val imported = if (backup.privateFieldsOmitted) backup.extras.withPersonalDataFrom(this) else backup.extras
            imported.copy(followVocals = followVocals, pinnedGoogleScore = pinnedGoogleScore, vpnAction = vpnAction && vpnPackage == imported.vpnPackage && imported.vpnAction)
        }
        SettingsRepo.flush()
        ExtrasRepo.flush()
        return BackupRestoreResult(customFontReset = resetFont)
    }

    internal fun customFontAvailable(context: Context, name: String): Boolean {
        if (name.isEmpty() || File(name).name != name) return false
        val file = File(IslandType.fontsDir(context), name)
        return file.isFile && IslandType.isFont(file)
    }
}

/** Update timestamps and service markers belong to the device, not to the backup. */
internal fun ExtraSettings.withPersonalDataFrom(source: ExtraSettings) = copy(
    contacts = source.contacts, weatherCity = source.weatherCity, latitude = source.latitude, longitude = source.longitude,
    weatherEnabled = source.weatherEnabled,
)

internal fun IslandSettings.forBackup(): IslandSettings = copy(
    lastSeenVersion = "",
    lastUpdateCheck = 0L,
    islandVersion = "",
)

internal fun IslandSettings.withDeviceStateFrom(current: IslandSettings): IslandSettings = copy(
    // A settings file must never silently enable removal from Android's shade.
    swipeDismissSystem = swipeDismissSystem && current.swipeDismissSystem,
    lastSeenVersion = current.lastSeenVersion,
    lastUpdateCheck = current.lastUpdateCheck,
    islandVersion = current.islandVersion,
)

internal fun IslandSettings.withRestorableFont(fontAvailable: (String) -> Boolean): Pair<IslandSettings, Boolean> {
    if (islandFont != IslandFont.CUSTOM || fontAvailable(customFontFile)) return this to false
    return copy(islandFont = IslandFont.INTER, customFontName = "", customFontFile = "") to true
}
