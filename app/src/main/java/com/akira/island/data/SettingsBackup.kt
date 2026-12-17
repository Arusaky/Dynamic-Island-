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
    ): String = json.encodeToString(
        SettingsBackup.serializer(),
        SettingsBackup(SettingsBackup.FORMAT, appVersion, exportedAt, settings.forBackup(), extras),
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
        return BackupReadResult.Valid(backup)
    }

    /** Replace all preferences in one go. A custom font from another device falls back to Inter. */
    fun restore(context: Context, backup: SettingsBackup): BackupRestoreResult {
        val (next, resetFont) = backup.settings
            .withDeviceStateFrom(SettingsRepo.current)
            .withRestorableFont { customFontAvailable(context, it) }
        SettingsRepo.update { next }
        ExtrasRepo.update { backup.extras }
        return BackupRestoreResult(customFontReset = resetFont)
    }

    internal fun customFontAvailable(context: Context, name: String): Boolean {
        if (name.isEmpty() || File(name).name != name) return false
        val file = File(IslandType.fontsDir(context), name)
        return file.isFile && IslandType.isFont(file)
    }
}

/** Update timestamps and service markers belong to the device, not to the backup. */
internal fun IslandSettings.forBackup(): IslandSettings = copy(
    lastSeenVersion = "",
    lastUpdateCheck = 0L,
    islandVersion = "",
)

internal fun IslandSettings.withDeviceStateFrom(current: IslandSettings): IslandSettings = copy(
    lastSeenVersion = current.lastSeenVersion,
    lastUpdateCheck = current.lastUpdateCheck,
    islandVersion = current.islandVersion,
)

internal fun IslandSettings.withRestorableFont(fontAvailable: (String) -> Boolean): Pair<IslandSettings, Boolean> {
    if (islandFont != IslandFont.CUSTOM || fontAvailable(customFontFile)) return this to false
    return copy(islandFont = IslandFont.INTER, customFontName = "", customFontFile = "") to true
}
