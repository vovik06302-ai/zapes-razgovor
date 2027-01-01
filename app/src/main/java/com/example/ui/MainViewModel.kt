package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.CallRecorderApp
import com.example.data.local.BlockedCallerEntity
import com.example.data.local.PhoneRuleEntity
import com.example.data.local.RecordingEntity
import com.example.data.model.AppSettings
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioFormatOption
import com.example.data.model.AudioQualityOption
import com.example.data.model.AudioSourceOption
import com.example.data.model.AutoDeleteOption
import com.example.data.model.CallDirection
import com.example.data.model.RecordingFilter
import com.example.data.model.RecordingMode
import com.example.data.model.RuleType
import com.example.di.AppContainer
import com.example.service.CallRecordingService
import com.example.service.LiveRecordingState
import com.example.service.PlaybackUiState
import com.example.util.CallIdentityResolver
import com.example.util.CallerPickItem
import com.example.util.PermissionStatus
import com.example.util.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MainUiState(
    val recordings: List<RecordingEntity> = emptyList(),
    val filteredRecordings: List<RecordingEntity> = emptyList(),
    val totalDurationMillis: Long = 0L,
    val rules: List<PhoneRuleEntity> = emptyList(),
    val blockedCallers: List<BlockedCallerEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val liveRecording: LiveRecordingState = LiveRecordingState(),
    val playback: PlaybackUiState = PlaybackUiState(),
    val searchQuery: String = "",
    val selectedFilter: RecordingFilter = RecordingFilter.ALL,
    val rulesSearchQuery: String = "",
    val storageBytes: Long = 0L,
    val permissionStatus: PermissionStatus = PermissionStatus(false, false, false),
    val pendingContactName: String = "",
    val pendingPhoneNumber: String = "",
    val pendingDirection: CallDirection = CallDirection.INCOMING,
    val contactChoices: List<CallerPickItem> = emptyList(),
    val callLogChoices: List<CallerPickItem> = emptyList(),
    val pickerLoading: Boolean = false
)

class MainViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(RecordingFilter.ALL)
    private val _rulesSearchQuery = MutableStateFlow("")
    private val _storageBytes = MutableStateFlow(0L)
    private val _permissionStatus = MutableStateFlow(PermissionUtils.checkStatus(application))
    private val _pendingMeta = MutableStateFlow(Triple("", "", CallDirection.INCOMING))
    private val _contactChoices = MutableStateFlow<List<CallerPickItem>>(emptyList())
    private val _callLogChoices = MutableStateFlow<List<CallerPickItem>>(emptyList())
    private val _pickerLoading = MutableStateFlow(false)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            container.recordingRepository.allRecordings,
            container.phoneRuleRepository.allRules,
            container.blockedCallerRepository.allBlocked,
            container.settingsRepository.settingsFlow
        ) { recs, rules, blocked, settings ->
            CoreBundle(recs, rules, blocked, settings)
        },
        combine(
            container.recordingStateHolder.state,
            container.audioPlayerManager.state,
            _permissionStatus
        ) { live, play, perms -> Triple(live, play, perms) },
        combine(
            _searchQuery,
            _selectedFilter,
            _rulesSearchQuery,
            _storageBytes,
            _pendingMeta
        ) { q, f, rq, bytes, pending ->
            FilterBundle(q, f, rq, bytes, pending)
        },
        combine(
            _contactChoices,
            _callLogChoices,
            _pickerLoading
        ) { contacts, calls, loading ->
            PickerBundle(contacts, calls, loading)
        }
    ) { core, runtime, bundle, picker ->
        val recordings = core.recordings
        val rules = core.rules
        val blockedCallers = core.blockedCallers
        val settings = core.settings
        val (live, playback, perms) = runtime

        val filtered = recordings.filter { rec ->
            val matchesFilter = when (bundle.filter) {
                RecordingFilter.ALL -> true
                RecordingFilter.INCOMING -> rec.direction == CallDirection.INCOMING.name
                RecordingFilter.OUTGOING -> rec.direction == CallDirection.OUTGOING.name
                RecordingFilter.FAVORITES -> rec.isFavorite
                RecordingFilter.MANUAL -> rec.direction == CallDirection.MANUAL.name
            }
            val query = bundle.query.trim().lowercase()
            val matchesQuery = query.isEmpty() ||
                rec.contactName.lowercase().contains(query) ||
                rec.phoneNumber.lowercase().contains(query) ||
                rec.note.lowercase().contains(query)
            matchesFilter && matchesQuery
        }

        MainUiState(
            recordings = recordings,
            filteredRecordings = filtered,
            totalDurationMillis = recordings.sumOf { it.durationMillis },
            rules = rules,
            blockedCallers = blockedCallers,
            settings = settings,
            liveRecording = live,
            playback = playback,
            searchQuery = bundle.query,
            selectedFilter = bundle.filter,
            rulesSearchQuery = bundle.rulesQuery,
            storageBytes = bundle.storageBytes,
            permissionStatus = perms,
            pendingContactName = bundle.pendingMeta.first,
            pendingPhoneNumber = bundle.pendingMeta.second,
            pendingDirection = bundle.pendingMeta.third,
            contactChoices = picker.contacts,
            callLogChoices = picker.calls,
            pickerLoading = picker.loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            permissionStatus = PermissionUtils.checkStatus(application)
        )
    )

    init {
        refreshStorage()
        viewModelScope.launch {
            val settings = container.settingsRepository.getSnapshot()
            if (settings.autoDelete.days > 0) {
                val removed = container.recordingRepository.applyAutoDelete(settings.autoDelete.days)
                if (removed > 0) refreshStorage()
            }
        }
        viewModelScope.launch {
            container.recordingStateHolder.state.collect { live ->
                val error = live.lastErrorMessage
                if (error != null) {
                    _snackbarEvents.tryEmit(error)
                    container.recordingStateHolder.clearError()
                }
                if (live.lastSavedRecordingId != null) {
                    refreshStorage()
                    _snackbarEvents.tryEmit("Запись сохранена")
                    container.recordingStateHolder.clearLastSaved()
                }
            }
        }
    }

    fun refreshPermissions(context: Context) {
        _permissionStatus.value = PermissionUtils.checkStatus(context)
    }

    fun refreshStorage() {
        viewModelScope.launch {
            _storageBytes.value = container.recordingRepository.computeStorageBytes()
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: RecordingFilter) {
        _selectedFilter.value = filter
    }

    fun setRulesSearchQuery(query: String) {
        _rulesSearchQuery.value = query
    }

    fun setPendingTarget(contactName: String, phoneNumber: String, direction: CallDirection) {
        _pendingMeta.value = Triple(contactName, phoneNumber, direction)
    }

    fun startRecording(
        context: Context,
        contactName: String = _pendingMeta.value.first,
        phoneNumber: String = _pendingMeta.value.second,
        direction: CallDirection = _pendingMeta.value.third
    ) {
        container.audioPlayerManager.stop()
        if (!uiState.value.settings.consentAccepted) {
            _snackbarEvents.tryEmit("Сначала подтвердите согласие на запись разговоров")
            return
        }
        CallRecordingService.start(
            context = context,
            contactName = contactName,
            phoneNumber = phoneNumber,
            direction = direction
        )
    }

    fun acceptConsent() {
        viewModelScope.launch {
            container.settingsRepository.setConsentAccepted(true)
        }
    }

    fun togglePauseResume(context: Context) {
        CallRecordingService.togglePauseResume(context)
    }

    fun updateActiveRecordingMeta(
        context: Context,
        contactName: String,
        phoneNumber: String,
        direction: CallDirection
    ) {
        _pendingMeta.value = Triple(contactName, phoneNumber, direction)
        if (container.recordingStateHolder.state.value.isRecording) {
            CallRecordingService.updateMetadata(context, contactName, phoneNumber, direction)
        }
    }

    fun stopRecording(context: Context) {
        CallRecordingService.stop(context)
    }

    fun togglePlayback(recording: RecordingEntity) {
        if (container.recordingStateHolder.state.value.isRecording) {
            _snackbarEvents.tryEmit("Сначала остановите активную запись")
            return
        }
        container.audioPlayerManager.togglePlay(recording)
    }

    fun pausePlayback() {
        container.audioPlayerManager.pause()
    }

    fun seekPlayback(positionMillis: Long) {
        container.audioPlayerManager.seekTo(positionMillis)
    }

    fun seekRelative(deltaMillis: Long) {
        val current = container.audioPlayerManager.state.value
        seekPlayback(current.positionMillis + deltaMillis)
    }

    fun setPlaybackSpeed(speed: Float) {
        container.audioPlayerManager.setSpeed(speed)
    }

    fun toggleFavorite(recording: RecordingEntity) {
        viewModelScope.launch {
            container.recordingRepository.toggleFavorite(recording.id, recording.isFavorite)
        }
    }

    fun updateRecordingMetadata(
        id: Long,
        contactName: String,
        phoneNumber: String,
        note: String,
        direction: CallDirection
    ) {
        viewModelScope.launch {
            container.recordingRepository.updateMetadata(id, contactName, phoneNumber, note, direction)
            _snackbarEvents.tryEmit("Данные записи обновлены")
        }
    }

    fun deleteRecording(recording: RecordingEntity) {
        viewModelScope.launch {
            container.audioPlayerManager.stopIfPlaying(recording.id)
            container.recordingRepository.deleteRecording(recording)
            refreshStorage()
            _snackbarEvents.tryEmit("Запись удалена")
        }
    }

    fun deleteAllRecordings() {
        viewModelScope.launch {
            container.audioPlayerManager.stop()
            container.recordingRepository.deleteAll()
            refreshStorage()
            _snackbarEvents.tryEmit("Все записи удалены")
        }
    }

    fun addOrUpdateRule(
        contactName: String,
        phoneNumber: String,
        ruleType: RuleType,
        note: String = ""
    ) {
        if (phoneNumber.isBlank()) {
            _snackbarEvents.tryEmit("Введите номер телефона")
            return
        }
        viewModelScope.launch {
            container.phoneRuleRepository.addOrUpdateRule(contactName, phoneNumber, ruleType, note)
            val listName = if (ruleType == RuleType.WHITELIST) "«Записывать»" else "«Исключения»"
            _snackbarEvents.tryEmit("Номер добавлен в список $listName")
        }
    }

    fun updateRule(rule: PhoneRuleEntity) {
        viewModelScope.launch {
            container.phoneRuleRepository.updateRule(rule)
            _snackbarEvents.tryEmit("Правило обновлено")
        }
    }

    fun toggleRuleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            container.phoneRuleRepository.toggleEnabled(id, enabled)
        }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch {
            container.phoneRuleRepository.deleteRule(id)
            _snackbarEvents.tryEmit("Номер удалён из списка")
        }
    }

    fun setCallBlockingEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setCallBlockingEnabled(enabled) }
    }

    fun addBlockedCaller(
        displayName: String,
        phoneNumber: String,
        matchByName: Boolean,
        note: String = ""
    ) {
        if (phoneNumber.isBlank() && displayName.isBlank()) {
            _snackbarEvents.tryEmit("Укажите номер или название компании")
            return
        }
        viewModelScope.launch {
            container.blockedCallerRepository.addOrUpdate(displayName, phoneNumber, matchByName, note)
            _snackbarEvents.tryEmit("Добавлено в список блокировки")
        }
    }

    fun updateBlockedCaller(rule: BlockedCallerEntity) {
        if (rule.phoneNumber.isBlank() && rule.displayName.isBlank()) {
            _snackbarEvents.tryEmit("Укажите номер или название компании")
            return
        }
        viewModelScope.launch {
            container.blockedCallerRepository.update(rule)
            _snackbarEvents.tryEmit("Правило блокировки обновлено")
        }
    }

    fun toggleBlockedCaller(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            container.blockedCallerRepository.toggleEnabled(id, enabled)
        }
    }

    fun deleteBlockedCaller(id: Long) {
        viewModelScope.launch {
            container.blockedCallerRepository.delete(id)
            _snackbarEvents.tryEmit("Удалено из списка блокировки")
        }
    }

    fun handlePickedContact(context: Context, uri: Uri, ruleType: RuleType) {
        viewModelScope.launch {
            runCatching {
                val picked = readPickedContact(context, uri)
                if (picked.phone.isNotBlank()) {
                    container.phoneRuleRepository.addOrUpdateRule(picked.name, picked.phone, ruleType)
                    _snackbarEvents.tryEmit("Контакт «${picked.label}» добавлен")
                } else {
                    _snackbarEvents.tryEmit("У выбранного контакта не найден номер телефона")
                }
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось прочитать контакт")
            }
        }
    }

    fun loadContactChoices(context: Context) {
        viewModelScope.launch {
            _pickerLoading.value = true
            _contactChoices.value = withContext(Dispatchers.IO) {
                CallIdentityResolver.loadContactChoices(context)
            }
            _pickerLoading.value = false
        }
    }

    fun loadCallLogChoices(context: Context) {
        viewModelScope.launch {
            _pickerLoading.value = true
            _callLogChoices.value = withContext(Dispatchers.IO) {
                CallIdentityResolver.loadCallLogChoices(context)
            }
            _pickerLoading.value = false
        }
    }

    fun addPickedCaller(
        item: CallerPickItem,
        forBlockList: Boolean,
        ruleType: RuleType
    ) {
        if (item.phoneNumber.isBlank() && item.blockName.isBlank()) {
            _snackbarEvents.tryEmit("У выбранной записи нет номера и названия")
            return
        }
        if (forBlockList) {
            addBlockedCaller(
                displayName = item.blockName,
                phoneNumber = item.phoneNumber,
                matchByName = item.blockName.isNotBlank()
            )
        } else if (item.phoneNumber.isBlank()) {
            _snackbarEvents.tryEmit("Для этого списка нужен номер телефона")
        } else {
            addOrUpdateRule(item.contactName.ifBlank { item.companyName }, item.phoneNumber, ruleType)
        }
    }

    fun handlePickedBlockedContact(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val picked = readPickedContact(context, uri)
                val blockName = picked.company.ifBlank { picked.name }
                if (picked.phone.isBlank() && blockName.isBlank()) {
                    _snackbarEvents.tryEmit("У выбранного контакта нет номера и названия")
                    return@runCatching
                }
                container.blockedCallerRepository.addOrUpdate(
                    displayName = blockName,
                    phoneNumber = picked.phone,
                    matchByName = blockName.isNotBlank()
                )
                _snackbarEvents.tryEmit("«${blockName.ifBlank { picked.phone }}» добавлен в блокировку")
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось прочитать контакт")
            }
        }
    }

    private fun readPickedContact(context: Context, uri: Uri): PickedContact {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID
        )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty() else ""
                val contactId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val company = CallIdentityResolver.lookupCompanyName(context, contactId)
                return PickedContact(name = name, phone = phone, company = company)
            }
        }
        return PickedContact()
    }

    fun shareRecording(context: Context, recording: RecordingEntity) {
        val file = File(recording.filePath)
        if (!file.exists()) {
            _snackbarEvents.tryEmit("Файл не найден для отправки")
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val mime = if (recording.audioFormat == AudioFormatOption.THREE_GP.name) {
                AudioFormatOption.THREE_GP.mimeType
            } else {
                AudioFormatOption.M4A.mimeType
            }
            val title = recording.contactName.ifBlank { recording.phoneNumber.ifBlank { "Запись разговора" } }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Поделиться записью"))
        }.onFailure {
            _snackbarEvents.tryEmit("Не удалось открыть меню отправки")
        }
    }

    fun dialNumber(context: Context, phoneNumber: String) {
        if (phoneNumber.isBlank()) {
            _snackbarEvents.tryEmit("Номер телефона не указан")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phoneNumber.trim()}"))
            context.startActivity(intent)
        }.onFailure {
            _snackbarEvents.tryEmit("Не удалось открыть приложение телефона")
        }
    }

    fun setAutoTriggerEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setAutoTriggerEnabled(enabled) }
    }

    fun setRecordingMode(mode: RecordingMode) {
        viewModelScope.launch { container.settingsRepository.setRecordingMode(mode) }
    }

    fun setAudioFormat(format: AudioFormatOption) {
        viewModelScope.launch { container.settingsRepository.setAudioFormat(format) }
    }

    fun setAudioQuality(quality: AudioQualityOption) {
        viewModelScope.launch { container.settingsRepository.setAudioQuality(quality) }
    }

    fun setAudioSource(source: AudioSourceOption) {
        viewModelScope.launch { container.settingsRepository.setAudioSource(source) }
    }

    fun setVibrateOnStart(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setVibrateOnStart(enabled) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setConfirmBeforeDelete(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setKeepScreenOn(enabled) }
    }

    fun setAutoDelete(option: AutoDeleteOption) {
        viewModelScope.launch {
            container.settingsRepository.setAutoDelete(option)
            if (option.days > 0) {
                val deleted = container.recordingRepository.applyAutoDelete(option.days)
                if (deleted > 0) {
                    refreshStorage()
                    _snackbarEvents.tryEmit("Удалено устаревших записей: $deleted")
                }
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
    }

    fun handleIncomingCallLaunch(
        direction: CallDirection,
        phoneNumber: String = "",
        contactName: String = ""
    ) {
        _pendingMeta.value = Triple(contactName, phoneNumber, direction)
        _snackbarEvents.tryEmit(
            if (direction == CallDirection.INCOMING) {
                "Обнаружен входящий звонок — нажмите «Начать запись»"
            } else {
                "Активный разговор — нажмите «Начать запись»"
            }
        )
    }

    private data class CoreBundle(
        val recordings: List<RecordingEntity>,
        val rules: List<PhoneRuleEntity>,
        val blockedCallers: List<BlockedCallerEntity>,
        val settings: AppSettings
    )

    private data class PickedContact(
        val name: String = "",
        val phone: String = "",
        val company: String = ""
    ) {
        val label: String get() = name.ifBlank { phone }
    }

    private data class PickerBundle(
        val contacts: List<CallerPickItem>,
        val calls: List<CallerPickItem>,
        val loading: Boolean
    )

    private data class FilterBundle(
        val query: String,
        val filter: RecordingFilter,
        val rulesQuery: String,
        val storageBytes: Long,
        val pendingMeta: Triple<String, String, CallDirection>
    )

    companion object {
        fun factory(app: CallRecorderApp): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(app, app.container) as T
                }
            }
    }
}
