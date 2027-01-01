package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioFormatOption
import com.example.data.model.AudioQualityOption
import com.example.data.model.AudioSourceOption
import com.example.data.model.AutoDeleteOption
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.FormatUtils

@Composable
fun SettingsScreen(
    state: MainUiState,
    onSetAudioFormat: (AudioFormatOption) -> Unit,
    onSetAudioQuality: (AudioQualityOption) -> Unit,
    onSetAudioSource: (AudioSourceOption) -> Unit,
    onSetVibrateOnStart: (Boolean) -> Unit,
    onSetConfirmBeforeDelete: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetAutoDelete: (AutoDeleteOption) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onClearAllRecordings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFormatDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val settings = state.settings
    val storageQuotaBytes = 500L * 1024L * 1024L // Visual 500 MB indicator baseline
    val storageFraction = (state.storageBytes.toFloat() / storageQuotaBytes.toFloat()).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.settings_screen_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Audio Section
            item(key = "audio_section") {
                SettingsGroupCard(title = stringResource(R.string.settings_audio_section)) {
                    SettingsClickRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Формат файла",
                        value = settings.audioFormat.titleRu,
                        onClick = { showFormatDialog = true },
                        testTag = "settings_format_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsClickRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "Качество записи",
                        value = "${settings.audioQuality.titleRu} (${settings.audioQuality.subtitleRu})",
                        onClick = { showQualityDialog = true },
                        testTag = "settings_quality_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsClickRow(
                        icon = Icons.Rounded.Mic,
                        title = "Источник аудио",
                        value = settings.audioSource.titleRu,
                        onClick = { showSourceDialog = true },
                        testTag = "settings_source_row"
                    )
                }
            }

            // Behavior Section
            item(key = "behavior_section") {
                SettingsGroupCard(title = stringResource(R.string.settings_behavior_section)) {
                    SettingsSwitchRow(
                        title = "Вибрация при старте записи",
                        subtitle = "Короткий отклик в момент начала записи",
                        checked = settings.vibrateOnStart,
                        onCheckedChange = onSetVibrateOnStart
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        title = "Подтверждать удаление записей",
                        subtitle = "Запрашивать подтверждение перед удалением файла",
                        checked = settings.confirmBeforeDelete,
                        onCheckedChange = onSetConfirmBeforeDelete
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsSwitchRow(
                        title = "Не выключать экран при записи",
                        subtitle = "Удобно для контроля уровня звука во время разговора",
                        checked = settings.keepScreenOnWhileRecording,
                        onCheckedChange = onSetKeepScreenOn
                    )
                }
            }

            // Storage Section
            item(key = "storage_section") {
                SettingsGroupCard(title = stringResource(R.string.settings_storage_section)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SdStorage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Занято записями", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = FormatUtils.formatFileSize(state.storageBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { storageFraction.coerceAtLeast(if (state.storageBytes > 0L) 0.03f else 0f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Файлов: ${state.recordings.size} · Локальное хранилище приложения",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    SettingsClickRow(
                        icon = Icons.Rounded.AutoDelete,
                        title = "Автоудаление старых записей",
                        value = "${settings.autoDelete.labelRu} (кроме избранного)",
                        onClick = { showAutoDeleteDialog = true },
                        testTag = "settings_autodelete_row"
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        enabled = state.recordings.isNotEmpty(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(
                            1.dp,
                            if (state.recordings.isNotEmpty()) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_all_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Очистить все записи")
                    }
                }
            }

            // Appearance Section
            item(key = "appearance_section") {
                SettingsGroupCard(title = stringResource(R.string.settings_appearance_section)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Тема оформления", style = MaterialTheme.typography.titleSmall)
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AppThemeMode.entries.size
                                ),
                                modifier = Modifier.testTag("theme_option_${mode.name.lowercase()}")
                            ) {
                                Text(mode.labelRu, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // About Section
            item(key = "about_section") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Запись звонков",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Версия 1.2 · Записи хранятся только на устройстве. На Android 10+ линия звонка обычно недоступна.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormatDialog) {
        OptionPickerDialog(
            title = "Формат аудиофайла",
            options = AudioFormatOption.entries.map { it to it.titleRu },
            selected = settings.audioFormat,
            onDismiss = { showFormatDialog = false },
            onSelect = {
                onSetAudioFormat(it)
                showFormatDialog = false
            }
        )
    }

    if (showQualityDialog) {
        OptionPickerDialog(
            title = "Качество записи",
            options = AudioQualityOption.entries.map { it to "${it.titleRu} — ${it.subtitleRu}" },
            selected = settings.audioQuality,
            onDismiss = { showQualityDialog = false },
            onSelect = {
                onSetAudioQuality(it)
                showQualityDialog = false
            }
        )
    }

    if (showSourceDialog) {
        OptionPickerDialog(
            title = "Источник аудио",
            options = AudioSourceOption.entries.map { it to "${it.titleRu}\n${it.subtitleRu}" },
            selected = settings.audioSource,
            onDismiss = { showSourceDialog = false },
            onSelect = {
                onSetAudioSource(it)
                showSourceDialog = false
            }
        )
    }

    if (showAutoDeleteDialog) {
        OptionPickerDialog(
            title = "Автоудаление записей",
            options = AutoDeleteOption.entries.map { it to it.labelRu },
            selected = settings.autoDelete,
            onDismiss = { showAutoDeleteDialog = false },
            onSelect = {
                onSetAutoDelete(it)
                showAutoDeleteDialog = false
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(stringResource(R.string.dialog_clear_all_title)) },
            text = { Text(stringResource(R.string.dialog_clear_all_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllRecordings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Удалить всё")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
private fun SettingsClickRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
