package com.akira.island.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.akira.island.core.Lang
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.BackupError
import com.akira.island.data.BackupReadResult
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.IslandFont
import com.akira.island.data.SettingsBackup
import com.akira.island.data.SettingsBackupCodec
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.Group
import com.akira.island.ui.GroupItem
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui
import com.akira.island.update.UpdateChecker
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saves all user preferences as a JSON file, or replaces them from a verified backup. */
@Composable
fun BackupScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImport by remember { mutableStateOf<SettingsBackup?>(null) }

    var askPrivacy by remember { mutableStateOf(false) }
    var includePrivate by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(SettingsBackupCodec.MIME_TYPE)) { uri ->
        val consent = includePrivate
        includePrivate = false
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val settings = SettingsRepo.current
            val extras = ExtrasRepo.state.value
            val version = UpdateChecker.currentVersion(context)
            val saved = withContext(Dispatchers.IO) {
                writeBackup(context, uri, SettingsBackupCodec.encode(settings, extras, version, includePrivate = consent))
            }
            Toast.makeText(
                context,
                if (saved) tr("Резервная копия сохранена.", "Backup saved.")
                else tr("Не удалось сохранить резервную копию. Попробуйте ещё раз.", "Couldn't save the backup. Try again."),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val result = readBackup(context, uri)) {
                is BackupReadResult.Valid -> pendingImport = result.backup
                is BackupReadResult.Invalid -> Toast.makeText(
                    context,
                    if (result.error == BackupError.UNSUPPORTED) tr(
                        "Резервная копия создана более новой версией приложения. Обновите приложение и попробуйте снова.",
                        "This backup is from a newer app version. Update the app and try again.",
                    ) else tr(
                        "Не удалось прочитать резервную копию. Настройки не изменены.",
                        "Couldn't read this backup. No settings were changed.",
                    ),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    Page(tr("Резервная копия", "Backup & restore"), onBack) {
        InfoText(
            tr(
                "В резервную копию входят все настройки приложения: настройки острова, оформление, правила уведомлений, язык и дополнительная панель. Разрешения Android, оптимизация батареи и данные о шагах не сохраняются.",
                "A backup includes all app preferences: island settings, appearance, notification rules, language and extra controls. Android permissions, battery optimization and step counts are not included.",
            ),
        )
        Group {
            GroupItem(
                Pos.First, Icons.Rounded.Save,
                tr("Экспортировать настройки", "Export settings"),
                tr("Сохранить резервную копию в файл .json", "Save a .json backup file"),
                color = Tile.Green,
                onClick = {
                    val extras = ExtrasRepo.state.value
                    includePrivate = false
                    if (extras.contacts.isNotEmpty() || extras.weatherCity.isNotBlank() ||
                        extras.latitude != 0.0 || extras.longitude != 0.0) askPrivacy = true
                    else exportLauncher.launch(defaultBackupName())
                },
            ) { Arrow() }
            GroupItem(
                Pos.Last, Icons.Rounded.Restore,
                tr("Импортировать настройки", "Import settings"),
                tr("Восстановить настройки из файла .json", "Restore settings from a .json backup file"),
                color = Tile.Indigo,
                onClick = { importLauncher.launch(arrayOf(SettingsBackupCodec.MIME_TYPE, "text/plain", "application/octet-stream")) },
            ) { Arrow() }
        }
        SettingsHint(
            tr(
                "Резервная копия — это обычный JSON-файл. В ней могут содержаться выбранные приложения, правила уведомлений, ярлыки, контакты и город для погоды. Не выкладывайте файл в открытый доступ.",
                "The backup is plain JSON. It may contain your chosen apps, notification rules, shortcuts, contacts and weather location. Don't share it publicly.",
            ),
        )
    }

    if (askPrivacy) AlertDialog(
        onDismissRequest = { askPrivacy = false },
        containerColor = Ui.Card,
        title = { Text(tr("Личные данные", "Personal data")) },
        text = { Text(tr("Включить контакты и местоположение для погоды? Их сможет прочитать любой, у кого есть файл.",
            "Include contacts and weather location? Anyone with the file can read them.")) },
        confirmButton = {
            TextButton(onClick = { askPrivacy = false; exportLauncher.launch(defaultBackupName()) }) {
                Text(tr("Без личных данных", "Exclude personal data"))
            }
        },
        dismissButton = {
            TextButton(onClick = { askPrivacy = false; includePrivate = true; exportLauncher.launch(defaultBackupName()) }) {
                Text(tr("Включить в копию", "Include in backup"))
            }
        },
    )
    val backup = pendingImport
    if (backup != null) {
        ImportConfirmDialog(
            backup,
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                val result = SettingsBackupCodec.restore(context, backup)
                Toast.makeText(
                    context,
                    if (result.customFontReset) tr(
                        "Настройки восстановлены. Свой шрифт не найден на этом устройстве — используется Inter.",
                        "Settings restored. The custom font isn't on this device, so Inter is used instead.",
                    ) else tr("Настройки восстановлены.", "Settings restored."),
                    Toast.LENGTH_LONG,
                ).show()
            },
        )
    }
}

@Composable
private fun ImportConfirmDialog(backup: SettingsBackup, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val context = LocalContext.current
    val customFontMissing = backup.settings.islandFont == IslandFont.CUSTOM &&
        !SettingsBackupCodec.customFontAvailable(context, backup.settings.customFontFile)
    val exportedAt = if (backup.exportedAt > 0L) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Lang.locale).format(Date(backup.exportedAt))
    } else "—"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ui.Card,
        title = { Text(tr("Импортировать настройки?", "Import settings?")) },
        text = {
            Column {
                Text(
                    trf(
                        "Резервная копия от версии {0}, экспортирована {1}.",
                        "Backup from version {0}, exported {1}.",
                        backup.appVersion.ifBlank { "—" },
                        exportedAt,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    tr(
                        if (backup.privateFieldsOmitted) "Контакты и местоположение для погоды останутся прежними. Другие настройки будут заменены." else "Импорт заменит все текущие настройки, включая язык интерфейса. Разрешения Android останутся как есть.",
                        if (backup.privateFieldsOmitted) "Contacts and weather location will stay unchanged. Other settings will be replaced." else "Importing replaces all current settings, including the interface language. Android permissions stay as they are.",
                    ),
                )
                if (customFontMissing) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr(
                            "В этой копии выбран свой шрифт, но на устройстве его файла нет. После импорта будет использован шрифт Inter.",
                            "This backup selects a custom font that isn't on this device. Inter will be used after importing.",
                        ),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(tr("Импортировать", "Import"), color = Ui.Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Отмена", "Cancel"), color = Ui.Sub)
            }
        },
    )
}

private fun defaultBackupName(): String =
    "DynamicIsland-backup-${SimpleDateFormat("yyyyMMdd-HHmm", Locale.ROOT).format(Date())}.json"

private suspend fun readBackup(context: Context, uri: Uri): BackupReadResult = withContext(Dispatchers.IO) {
    val bytes: ByteArray? = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > SettingsBackupCodec.MAX_BYTES) return@use null
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    if (bytes == null) BackupReadResult.Invalid(BackupError.INVALID) else SettingsBackupCodec.decode(bytes)
}

private suspend fun writeBackup(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    try {
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
        output.use { stream ->
            stream.write(text.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}
