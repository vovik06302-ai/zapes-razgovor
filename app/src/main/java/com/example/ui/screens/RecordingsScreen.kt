package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.RecordingEntity
import com.example.data.model.CallDirection
import com.example.data.model.RecordingFilter
import com.example.ui.MainUiState
import com.example.ui.components.ContactInitialsAvatar
import com.example.ui.components.LiveWaveformBars
import com.example.ui.components.PulsingLiveDot
import com.example.ui.theme.HeroAccentCyan
import com.example.ui.theme.HeroDeepTeal
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveRecordRed
import com.example.ui.theme.StarGold
import com.example.util.FormatUtils

@Composable
fun RecordingsScreen(
    state: MainUiState,
    onStartRecord: () -> Unit,
    onPauseResumeRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onUpdatePendingMeta: (name: String, phone: String, direction: CallDirection) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (RecordingFilter) -> Unit,
    onTogglePlayback: (RecordingEntity) -> Unit,
    onToggleFavorite: (RecordingEntity) -> Unit,
    onOpenPlayer: (RecordingEntity) -> Unit,
    onNavigateToAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "limitation_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.recording_limit_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Compact Top Bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.recordings_screen_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (state.settings.autoTriggerEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onNavigateToAuto() }
                                .testTag("mode_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (state.settings.autoTriggerEnabled) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.settings.autoTriggerEnabled) {
                                        "Авто: ${state.settings.recordingMode.shortLabelRu}"
                                    } else {
                                        "Автозапуск выкл."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.settings.autoTriggerEnabled) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) onSearchChange("")
                        },
                        modifier = Modifier.testTag("recordings_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(
                                if (searchExpanded) R.string.cd_clear_search else R.string.cd_search
                            )
                        )
                    }
                }
            }

            // Expandable Search
            item(key = "search") {
                AnimatedVisibility(
                    visible = searchExpanded || state.searchQuery.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.recordings_search_hint)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recordings_search_input")
                    )
                }
            }

            // Hero Acoustic Recorder Card
            item(key = "hero_recorder") {
                HeroRecorderCard(
                    state = state,
                    onStartRecord = onStartRecord,
                    onPauseResumeRecord = onPauseResumeRecord,
                    onStopRecord = onStopRecord,
                    onTagContact = { showTagDialog = true }
                )
            }

            // Summary Stats Row
            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        label = "Записей",
                        value = state.recordings.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Длительность",
                        value = FormatUtils.formatTotalDurationCompact(state.totalDurationMillis),
                        modifier = Modifier.weight(1.35f)
                    )
                    StatMiniCard(
                        label = "Номеров",
                        value = state.rules.count { it.isEnabled }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Filter Chips
            item(key = "filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(RecordingFilter.entries) { filter ->
                        FilterChip(
                            selected = state.selectedFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.labelRu, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // Empty States or Recordings List
            if (state.recordings.isEmpty()) {
                item(key = "empty_all") {
                    EmptyRecordingsState(
                        title = stringResource(R.string.recordings_empty_title),
                        subtitle = stringResource(R.string.recordings_empty_subtitle),
                        showIllustration = true
                    )
                }
            } else if (state.filteredRecordings.isEmpty()) {
                item(key = "empty_filtered") {
                    EmptyRecordingsState(
                        title = stringResource(R.string.recordings_filtered_empty_title),
                        subtitle = stringResource(R.string.recordings_filtered_empty_subtitle),
                        showIllustration = false
                    )
                }
            } else {
                items(
                    items = state.filteredRecordings,
                    key = { it.id }
                ) { recording ->
                    val isPlaying = state.playback.activeRecordingId == recording.id && state.playback.isPlaying
                    RecordingItemCard(
                        recording = recording,
                        isPlaying = isPlaying,
                        onClick = { onOpenPlayer(recording) },
                        onTogglePlay = { onTogglePlayback(recording) },
                        onToggleFavorite = { onToggleFavorite(recording) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (showTagDialog) {
        val currentName = if (state.liveRecording.isRecording) state.liveRecording.contactName else state.pendingContactName
        val currentPhone = if (state.liveRecording.isRecording) state.liveRecording.phoneNumber else state.pendingPhoneNumber
        val currentDir = if (state.liveRecording.isRecording) state.liveRecording.direction else state.pendingDirection

        TagContactDialog(
            initialName = currentName,
            initialPhone = currentPhone,
            initialDirection = currentDir,
            onDismiss = { showTagDialog = false },
            onSave = { name, phone, dir ->
                onUpdatePendingMeta(name, phone, dir)
                showTagDialog = false
            }
        )
    }
}

@Composable
private fun HeroRecorderCard(
    state: MainUiState,
    onStartRecord: () -> Unit,
    onPauseResumeRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onTagContact: () -> Unit
) {
    val live = state.liveRecording
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_acoustic_hero)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = HeroDeepTeal),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_recorder_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_acoustic_hero,
                contentDescription = stringResource(R.string.cd_hero_wave),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                HeroDeepTeal.copy(alpha = 0.90f),
                                HeroDeepTeal.copy(alpha = 0.72f),
                                HeroDeepTeal.copy(alpha = 0.56f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulsingLiveDot(isActive = live.isRecording && !live.isPaused)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                live.isRecording && live.isPaused -> stringResource(R.string.status_recording_paused)
                                live.isRecording -> stringResource(R.string.status_recording_live)
                                else -> stringResource(R.string.status_ready)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { onTagContact() }
                            .testTag("hero_tag_contact_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAddAlt1,
                                contentDescription = null,
                                tint = HeroAccentCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            val targetName = if (live.isRecording) live.contactName else state.pendingContactName
                            val targetPhone = if (live.isRecording) live.phoneNumber else state.pendingPhoneNumber
                            Text(
                                text = targetName.ifBlank { targetPhone.ifBlank { "Контакт" } },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (live.isRecording) {
                    Text(
                        text = FormatUtils.formatDuration(live.elapsedMillis),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    LiveWaveformBars(
                        amplitudes = live.amplitudes,
                        activeColor = if (live.isPaused) Color.White.copy(alpha = 0.55f) else HeroAccentCyan,
                        inactiveColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPauseResumeRecord,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (live.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (live.isPaused) R.string.action_resume_recording else R.string.action_pause_recording
                                ),
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onStopRecord,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LiveRecordRed,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_stop_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_stop_recording), maxLines = 1)
                        }
                    }
                } else {
                    Text(
                        text = "${state.settings.audioFormat.name.replace("THREE_GP", "3GP")} · ${state.settings.audioQuality.titleRu}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.settings.recordingMode.descriptionRu,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onStartRecord,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveRecordRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("hero_start_record_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FiberManualRecord,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_start_recording),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecordingItemCard(
    recording: RecordingEntity,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val direction = CallDirection.fromName(recording.direction)
    val title = recording.contactName.ifBlank {
        recording.phoneNumber.ifBlank { stringResource(R.string.unknown_number) }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (isPlaying) 3.dp else 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPlaying) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("recording_card_${recording.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                ContactInitialsAvatar(
                    name = recording.contactName,
                    phone = recording.phoneNumber,
                    size = 48.dp
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(
                            when (direction) {
                                CallDirection.INCOMING -> MaterialTheme.colorScheme.primaryContainer
                                CallDirection.OUTGOING -> MaterialTheme.colorScheme.secondaryContainer
                                CallDirection.MANUAL -> MaterialTheme.colorScheme.tertiaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (direction) {
                            CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
                            CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
                            CallDirection.MANUAL -> Icons.Rounded.Mic
                        },
                        contentDescription = direction.labelRu,
                        tint = when (direction) {
                            CallDirection.INCOMING -> MaterialTheme.colorScheme.onPrimaryContainer
                            CallDirection.OUTGOING -> MaterialTheme.colorScheme.onSecondaryContainer
                            CallDirection.MANUAL -> MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (recording.contactName.isNotBlank() && recording.phoneNumber.isNotBlank()) {
                    Text(
                        text = recording.phoneNumber,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = FormatUtils.formatDisplayDateTime(recording.timestampMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = FormatUtils.formatDuration(recording.durationMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("recording_fav_${recording.id}")
            ) {
                Icon(
                    imageVector = if (recording.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = stringResource(
                        if (recording.isFavorite) R.string.cd_unfavorite else R.string.cd_favorite
                    ),
                    tint = if (recording.isFavorite) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }

            FilledIconButton(
                onClick = onTogglePlay,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isPlaying) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isPlaying) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                ),
                modifier = Modifier.testTag("recording_play_${recording.id}")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRecordingsState(
    title: String,
    subtitle: String,
    showIllustration: Boolean
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_recordings)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showIllustration) {
            AsyncImage(
                model = R.drawable.img_empty_recordings,
                contentDescription = stringResource(R.string.cd_empty_recordings),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(168.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TagContactDialog(
    initialName: String,
    initialPhone: String,
    initialDirection: CallDirection,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, direction: CallDirection) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var direction by remember { mutableStateOf(initialDirection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Подписать запись") },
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
                    label = { Text("Номер телефона") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CallDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = direction == dir,
                            onClick = { direction = dir },
                            label = {
                                Text(
                                    text = when (dir) {
                                        CallDirection.INCOMING -> "Вход."
                                        CallDirection.OUTGOING -> "Исход."
                                        CallDirection.MANUAL -> "Ручн."
                                    },
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, phone, direction) }) {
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
