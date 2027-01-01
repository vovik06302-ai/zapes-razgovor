package com.example.ui

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.RecordingEntity
import com.example.data.model.CallDirection
import com.example.data.model.RuleType
import com.example.ui.screens.AutoModeScreen
import com.example.ui.screens.RecordingPlayerSheet
import com.example.ui.screens.RecordingsScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SettingsScreen
import com.example.util.PermissionUtils

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    RECORDINGS("recordings", R.string.nav_recordings, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    RULES("rules", R.string.nav_rules, Icons.Rounded.Contacts, Icons.Outlined.Contacts),
    AUTO("auto", R.string.nav_auto, Icons.Rounded.AutoMode, Icons.Outlined.AutoMode),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun CallRecorderRoot(
    viewModel: MainViewModel,
    incomingCallDirection: CallDirection? = null,
    incomingCallNumber: String = "",
    incomingCallName: String = "",
    onIncomingCallConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppDestination.RECORDINGS) }
    var activePlayerRecordingId by remember { mutableStateOf<Long?>(null) }
    var pendingRuleTypeForPicker by remember { mutableStateOf(RuleType.WHITELIST) }
    var pendingBlockedContactPick by remember { mutableStateOf(false) }
    var startRecordAfterPermission by remember { mutableStateOf(false) }
    var requestedStartupPermissions by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions(context)
        if (granted && startRecordAfterPermission) {
            startRecordAfterPermission = false
            viewModel.startRecording(context)
        } else {
            startRecordAfterPermission = false
        }
    }

    val multiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions(context)
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                if (pendingBlockedContactPick) {
                    viewModel.handlePickedBlockedContact(context, uri)
                } else {
                    viewModel.handlePickedContact(context, uri, pendingRuleTypeForPicker)
                }
            }
        }
        pendingBlockedContactPick = false
    }

    val screeningRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions(context)
    }

    val requestScreeningRole: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
            ) {
                screeningRoleLauncher.launch(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                )
            }
        }
    }

    // Refresh permissions whenever returning to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions(context)
                viewModel.refreshStorage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect one-shot snackbar events
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle launch from incoming call notification
    LaunchedEffect(incomingCallDirection) {
        if (incomingCallDirection != null) {
            currentTab = AppDestination.RECORDINGS
            viewModel.handleIncomingCallLaunch(
                direction = incomingCallDirection,
                phoneNumber = incomingCallNumber,
                contactName = incomingCallName
            )
            onIncomingCallConsumed()
        }
    }

    // Back gesture from secondary tabs goes cleanly back to Recordings
    BackHandler(enabled = currentTab != AppDestination.RECORDINGS) {
        currentTab = AppDestination.RECORDINGS
    }

    LaunchedEffect(state.settings.consentAccepted, state.permissionStatus.allGranted) {
        if (state.settings.consentAccepted &&
            !state.permissionStatus.allGranted &&
            !requestedStartupPermissions
        ) {
            requestedStartupPermissions = true
            multiPermLauncher.launch(PermissionUtils.allRuntimePermissions())
        }
    }

    val requestStartRecording: () -> Unit = {
        when {
            !state.settings.consentAccepted -> {
                // Consent dialog is shown until the user accepts.
            }
            PermissionUtils.checkStatus(context).hasRecordAudio -> {
                viewModel.startRecording(context)
            }
            else -> {
                startRecordAfterPermission = true
                singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val openContactPicker: (RuleType) -> Unit = { ruleType ->
        pendingBlockedContactPick = false
        pendingRuleTypeForPicker = ruleType
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        runCatching {
            contactPickerLauncher.launch(intent)
        }
    }

    val openBlockedContactPicker: () -> Unit = {
        pendingBlockedContactPick = true
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        runCatching {
            contactPickerLauncher.launch(intent)
        }
    }

    val selectedRecording: RecordingEntity? = remember(state.recordings, activePlayerRecordingId) {
        activePlayerRecordingId?.let { id -> state.recordings.firstOrNull { it.id == id } }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppDestination.RECORDINGS -> RecordingsScreen(
                            state = state,
                            onStartRecord = requestStartRecording,
                            onPauseResumeRecord = { viewModel.togglePauseResume(context) },
                            onStopRecord = { viewModel.stopRecording(context) },
                            onUpdatePendingMeta = { name, phone, dir ->
                                viewModel.updateActiveRecordingMeta(context, name, phone, dir)
                            },
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setFilter,
                            onTogglePlayback = viewModel::togglePlayback,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onOpenPlayer = { rec -> activePlayerRecordingId = rec.id },
                            onNavigateToAuto = { currentTab = AppDestination.AUTO }
                        )

                        AppDestination.RULES -> RulesScreen(
                            state = state,
                            onSearchChange = viewModel::setRulesSearchQuery,
                            onPickContact = openContactPicker,
                            onPickBlockedContact = openBlockedContactPicker,
                            onAddRule = viewModel::addOrUpdateRule,
                            onUpdateRule = viewModel::updateRule,
                            onToggleRule = viewModel::toggleRuleEnabled,
                            onDeleteRule = viewModel::deleteRule,
                            onAddBlocked = viewModel::addBlockedCaller,
                            onUpdateBlocked = viewModel::updateBlockedCaller,
                            onToggleBlocked = viewModel::toggleBlockedCaller,
                            onDeleteBlocked = viewModel::deleteBlockedCaller,
                            onToggleBlockingEnabled = { enabled ->
                                viewModel.setCallBlockingEnabled(enabled)
                                if (enabled && !state.permissionStatus.hasCallScreeningRole) {
                                    requestScreeningRole()
                                }
                            },
                            onRequestScreeningRole = requestScreeningRole,
                            onCallNumber = { phone -> viewModel.dialNumber(context, phone) },
                            onRecordForContact = { name, phone ->
                                viewModel.setPendingTarget(name, phone, CallDirection.OUTGOING)
                                currentTab = AppDestination.RECORDINGS
                                if (PermissionUtils.checkStatus(context).hasRecordAudio) {
                                    viewModel.startRecording(context, name, phone, CallDirection.OUTGOING)
                                } else {
                                    startRecordAfterPermission = true
                                    singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            onNavigateToAuto = { currentTab = AppDestination.AUTO }
                        )

                        AppDestination.AUTO -> AutoModeScreen(
                            state = state,
                            onToggleAutoTrigger = { enabled ->
                                viewModel.setAutoTriggerEnabled(enabled)
                                if (enabled && !state.permissionStatus.hasPhoneState) {
                                    multiPermLauncher.launch(PermissionUtils.allRuntimePermissions())
                                }
                            },
                            onSelectMode = viewModel::setRecordingMode,
                            onRequestPermission = { perm -> singlePermLauncher.launch(perm) },
                            onRequestAllPermissions = {
                                multiPermLauncher.launch(PermissionUtils.allRuntimePermissions())
                            },
                            onRequestScreeningRole = requestScreeningRole,
                            onNavigateToRules = { currentTab = AppDestination.RULES }
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            state = state,
                            onSetAudioFormat = viewModel::setAudioFormat,
                            onSetAudioQuality = viewModel::setAudioQuality,
                            onSetAudioSource = viewModel::setAudioSource,
                            onSetVibrateOnStart = viewModel::setVibrateOnStart,
                            onSetConfirmBeforeDelete = viewModel::setConfirmBeforeDelete,
                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                            onSetAutoDelete = viewModel::setAutoDelete,
                            onSetThemeMode = viewModel::setThemeMode,
                            onClearAllRecordings = viewModel::deleteAllRecordings
                        )
                    }
                }
            }
        }
    }

    if (selectedRecording != null) {
        RecordingPlayerSheet(
            recording = selectedRecording,
            playback = state.playback,
            confirmBeforeDelete = state.settings.confirmBeforeDelete,
            onDismiss = {
                viewModel.pausePlayback()
                activePlayerRecordingId = null
            },
            onTogglePlay = { viewModel.togglePlayback(selectedRecording) },
            onSeekTo = viewModel::seekPlayback,
            onSeekRelative = viewModel::seekRelative,
            onSetSpeed = viewModel::setPlaybackSpeed,
            onToggleFavorite = { viewModel.toggleFavorite(selectedRecording) },
            onShare = { viewModel.shareRecording(context, selectedRecording) },
            onCall = { viewModel.dialNumber(context, selectedRecording.phoneNumber) },
            onUpdateMetadata = { name, phone, note, dir ->
                viewModel.updateRecordingMetadata(selectedRecording.id, name, phone, note, dir)
            },
            onDelete = {
                viewModel.deleteRecording(selectedRecording)
                activePlayerRecordingId = null
            }
        )
    }

    if (!state.settings.consentAccepted) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.consent_title)) },
            text = { Text(stringResource(R.string.consent_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.acceptConsent()
                        requestedStartupPermissions = true
                        multiPermLauncher.launch(PermissionUtils.allRuntimePermissions())
                    }
                ) {
                    Text(stringResource(R.string.consent_accept))
                }
            }
        )
    }
}
