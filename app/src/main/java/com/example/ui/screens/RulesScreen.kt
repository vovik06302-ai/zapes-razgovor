package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.PhoneRuleEntity
import com.example.data.model.RuleType
import com.example.ui.MainUiState
import com.example.ui.components.ContactInitialsAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RulesScreen(
    state: MainUiState,
    onSearchChange: (String) -> Unit,
    onPickContact: (RuleType) -> Unit,
    onAddRule: (name: String, phone: String, ruleType: RuleType, note: String) -> Unit,
    onUpdateRule: (PhoneRuleEntity) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onCallNumber: (String) -> Unit,
    onRecordForContact: (name: String, phone: String) -> Unit,
    onNavigateToAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(RuleType.WHITELIST) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<PhoneRuleEntity?>(null) }

    val whitelistCount = state.rules.count { it.ruleType == RuleType.WHITELIST.name }
    val blacklistCount = state.rules.count { it.ruleType == RuleType.BLACKLIST.name }

    val filteredRules = remember(state.rules, selectedTab, state.rulesSearchQuery) {
        val q = state.rulesSearchQuery.trim().lowercase()
        state.rules.filter { rule ->
            rule.ruleType == selectedTab.name && (
                q.isEmpty() ||
                    rule.contactName.lowercase().contains(q) ||
                    rule.phoneNumber.lowercase().contains(q) ||
                    rule.note.lowercase().contains(q)
                )
        }
    }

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
                    text = stringResource(R.string.rules_screen_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Active mode banner
            item(key = "mode_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigateToAuto() }
                        .testTag("rules_mode_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Режим: ${state.settings.recordingMode.titleRu}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Нажмите, чтобы изменить правило автозаписи",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Segmented Tabs
            item(key = "segmented_tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == RuleType.WHITELIST,
                        onClick = { selectedTab = RuleType.WHITELIST },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("rules_tab_whitelist")
                    ) {
                        Text("${stringResource(R.string.rules_tab_whitelist)} ($whitelistCount)", maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedTab == RuleType.BLACKLIST,
                        onClick = { selectedTab = RuleType.BLACKLIST },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("rules_tab_blacklist")
                    ) {
                        Text("${stringResource(R.string.rules_tab_blacklist)} ($blacklistCount)", maxLines = 1)
                    }
                }
            }

            // Add actions
            item(key = "add_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPickContact(selectedTab) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rules_pick_contact_button")
                    ) {
                        Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.rules_pick_contact), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rules_add_manual_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.rules_add_manual), maxLines = 1)
                    }
                }
            }

            // Search bar when there are rules in current tab
            if (state.rules.any { it.ruleType == selectedTab.name }) {
                item(key = "rules_search") {
                    OutlinedTextField(
                        value = state.rulesSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.rules_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.rulesSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rules_search_input")
                    )
                }
            }

            if (filteredRules.isEmpty()) {
                item(key = "empty_rules") {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_rules)
                    } else {
                        null
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_rules,
                            contentDescription = stringResource(R.string.cd_empty_rules),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(156.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(28.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(
                                if (selectedTab == RuleType.WHITELIST) {
                                    R.string.rules_empty_whitelist_title
                                } else {
                                    R.string.rules_empty_blacklist_title
                                }
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(
                                if (selectedTab == RuleType.WHITELIST) {
                                    R.string.rules_empty_whitelist_subtitle
                                } else {
                                    R.string.rules_empty_blacklist_subtitle
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items = filteredRules, key = { it.id }) { rule ->
                    RuleItemCard(
                        rule = rule,
                        onToggleEnabled = { onToggleRule(rule.id, !rule.isEnabled) },
                        onCall = { onCallNumber(rule.phoneNumber) },
                        onRecord = { onRecordForContact(rule.contactName, rule.phoneNumber) },
                        onEdit = { editingRule = rule },
                        onDelete = { onDeleteRule(rule.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        RuleEditorDialog(
            title = if (selectedTab == RuleType.WHITELIST) "Добавить номер для записи" else "Добавить исключение",
            initialName = "",
            initialPhone = "",
            initialNote = "",
            initialType = selectedTab,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, type, note ->
                onAddRule(name, phone, type, note)
                showAddDialog = false
            }
        )
    }

    editingRule?.let { rule ->
        RuleEditorDialog(
            title = "Редактировать правило",
            initialName = rule.contactName,
            initialPhone = rule.phoneNumber,
            initialNote = rule.note,
            initialType = RuleType.fromName(rule.ruleType),
            onDismiss = { editingRule = null },
            onSave = { name, phone, type, note ->
                onUpdateRule(
                    rule.copy(
                        contactName = name,
                        phoneNumber = phone,
                        ruleType = type.name,
                        note = note
                    )
                )
                editingRule = null
            }
        )
    }
}

@Composable
private fun RuleItemCard(
    rule: PhoneRuleEntity,
    onToggleEnabled: () -> Unit,
    onCall: () -> Unit,
    onRecord: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayTitle = rule.contactName.ifBlank { rule.phoneNumber }
    val isWhitelist = rule.ruleType == RuleType.WHITELIST.name

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (rule.isEnabled) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContactInitialsAvatar(
                    name = rule.contactName,
                    phone = rule.phoneNumber,
                    size = 46.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (rule.isEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (rule.contactName.isNotBlank()) {
                        Text(
                            text = rule.phoneNumber,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (rule.note.isNotBlank()) {
                        Text(
                            text = rule.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = rule.isEnabled,
                    onCheckedChange = { onToggleEnabled() },
                    modifier = Modifier.testTag("rule_switch_${rule.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isWhitelist) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        text = if (isWhitelist) "Записывать" else "Исключение",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isWhitelist) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                if (isWhitelist) {
                    IconButton(onClick = onRecord) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_record_for_contact),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onCall) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = stringResource(R.string.cd_call),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleEditorDialog(
    title: String,
    initialName: String,
    initialPhone: String,
    initialNote: String,
    initialType: RuleType,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, type: RuleType, note: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var note by remember { mutableStateOf(initialNote) }
    var type by remember { mutableStateOf(initialType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя контакта") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Номер телефона *") },
                    placeholder = { Text("+7 900 123-45-67") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Комментарий (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(option.labelRu) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, type, note) },
                enabled = phone.isNotBlank()
            ) {
                Text(stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
