package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PeopleAlt
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RecordingMode
import com.example.data.model.RuleType
import com.example.ui.MainUiState
import com.example.ui.theme.HeroDeepTeal
import com.example.ui.theme.HeroSurfaceTeal
import com.example.ui.theme.SuccessGreenLight
import com.example.ui.theme.WarningAmberLight
import com.example.util.FormatUtils

@Composable
fun AutoModeScreen(
    state: MainUiState,
    onToggleAutoTrigger: (Boolean) -> Unit,
    onSelectMode: (RecordingMode) -> Unit,
    onRequestPermission: (String) -> Unit,
    onRequestAllPermissions: () -> Unit,
    onRequestScreeningRole: () -> Unit,
    onNavigateToRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val whitelistCount = state.rules.count { it.ruleType == RuleType.WHITELIST.name && it.isEnabled }
    val blacklistCount = state.rules.count { it.ruleType == RuleType.BLACKLIST.name && it.isEnabled }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.auto_screen_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "limitation_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.recording_limit_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.recording_limit_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Master Auto-Trigger Hero Card
            item(key = "master_auto_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = HeroDeepTeal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HeroDeepTeal, HeroSurfaceTeal)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneInTalk,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.auto_master_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.auto_master_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = state.settings.autoTriggerEnabled,
                                onCheckedChange = onToggleAutoTrigger,
                                modifier = Modifier.testTag("auto_master_switch")
                            )
                        }
                    }
                }
            }

            // Mode Selection Title
            item(key = "mode_title") {
                Text(
                    text = stringResource(R.string.auto_mode_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // 4 Recording Mode Cards
            item(key = "mode_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RecordingMode.entries.forEach { mode ->
                        val selected = state.settings.recordingMode == mode
                        val badgeText = when (mode) {
                            RecordingMode.SELECTED_ONLY -> "Выбрано: $whitelistCount"
                            RecordingMode.EXCLUDE_LIST -> "Исключено: $blacklistCount"
                            else -> null
                        }
                        ModeOptionCard(
                            mode = mode,
                            selected = selected,
                            icon = when (mode) {
                                RecordingMode.ALL_CALLS -> Icons.Rounded.AllInclusive
                                RecordingMode.SELECTED_ONLY -> Icons.Rounded.PeopleAlt
                                RecordingMode.EXCLUDE_LIST -> Icons.Rounded.Block
                                RecordingMode.MANUAL_ONLY -> Icons.Rounded.TouchApp
                            },
                            badgeText = badgeText,
                            onSelect = { onSelectMode(mode) },
                            onBadgeClick = if (badgeText != null) onNavigateToRules else null
                        )
                    }
                }
            }

            // Permissions Checklist Card
            item(key = "permissions_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.auto_permissions_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (!state.permissionStatus.allGranted) {
                                Button(
                                    onClick = onRequestAllPermissions,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("request_all_permissions_button")
                                ) {
                                    Text("Выдать все", maxLines = 1)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.Mic,
                            title = "Микрофон (RECORD_AUDIO)",
                            subtitle = "Необходим для записи разговора в файл",
                            granted = state.permissionStatus.hasRecordAudio,
                            onRequest = { onRequestPermission(Manifest.permission.RECORD_AUDIO) }
                        )
                        Spacer(Modifier.height(10.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.PhoneInTalk,
                            title = "Состояние звонка (READ_PHONE_STATE)",
                            subtitle = "Определяет момент входящего и активного вызова",
                            granted = state.permissionStatus.hasPhoneState,
                            onRequest = { onRequestPermission(Manifest.permission.READ_PHONE_STATE) }
                        )
                        Spacer(Modifier.height(10.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Уведомления (POST_NOTIFICATIONS)",
                            subtitle = "Показывает статус записи и запасное уведомление",
                            granted = state.permissionStatus.hasNotifications,
                            onRequest = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    onRequestPermission(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.History,
                            title = "Журнал звонков (READ_CALL_LOG)",
                            subtitle = "Нужен, чтобы узнать номер собеседника на Android 10+",
                            granted = state.permissionStatus.hasCallLog,
                            onRequest = { onRequestPermission(Manifest.permission.READ_CALL_LOG) }
                        )
                        Spacer(Modifier.height(10.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.Contacts,
                            title = "Контакты (READ_CONTACTS)",
                            subtitle = "Подставляет имя и компанию, нужны для блокировки по названию",
                            granted = state.permissionStatus.hasContacts,
                            onRequest = { onRequestPermission(Manifest.permission.READ_CONTACTS) }
                        )
                        Spacer(Modifier.height(10.dp))
                        PermissionRowItem(
                            icon = Icons.Rounded.Call,
                            title = "Роль фильтрации звонков",
                            subtitle = "Нужна, чтобы узнать номер и блокировать входящие вызовы",
                            granted = state.permissionStatus.hasCallScreeningRole,
                            onRequest = onRequestScreeningRole
                        )
                    }
                }
            }

            // Real last call event detected
            item(key = "last_event") {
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
                            imageVector = Icons.Rounded.HistoryToggleOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.auto_last_event_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            val ts = state.settings.lastCallEventTimeMillis
                            Text(
                                text = if (ts > 0L) {
                                    "${FormatUtils.callStateLabelRu(state.settings.lastCallState)} · ${FormatUtils.formatDisplayDateTime(ts)}"
                                } else {
                                    stringResource(R.string.auto_last_event_none)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Privacy & Compliance transparency card
            item(key = "privacy_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.auto_privacy_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.auto_privacy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeOptionCard(
    mode: RecordingMode,
    selected: Boolean,
    icon: ImageVector,
    badgeText: String?,
    onSelect: () -> Unit,
    onBadgeClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onSelect() }
            .testTag("mode_card_${mode.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mode.titleRu,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = mode.descriptionRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (badgeText != null && onBadgeClick != null) {
                    TextButton(
                        onClick = onBadgeClick,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("$badgeText →", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            RadioButton(
                selected = selected,
                onClick = onSelect
            )
        }
    }
}

@Composable
private fun PermissionRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Разрешено",
                tint = SuccessGreenLight,
                modifier = Modifier.size(24.dp)
            )
        } else {
            TextButton(onClick = onRequest) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = WarningAmberLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Разрешить", color = WarningAmberLight)
            }
        }
    }
}
