package com.barisdincer.circlekeep.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.NetworkBackup
import com.barisdincer.circlekeep.data.NetworkBackupCodec
import com.barisdincer.circlekeep.data.NetworkRepository
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.presentation.DashboardPresentation
import com.barisdincer.circlekeep.data.presentation.ReportsSummary
import com.barisdincer.circlekeep.data.presentation.buildDashboardPresentation
import com.barisdincer.circlekeep.data.presentation.buildReportsSummary
import com.barisdincer.circlekeep.data.presentation.extractUniqueTags
import com.barisdincer.circlekeep.device.CallLogSyncManager
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NetworkViewModel(private val repository: NetworkRepository) : ViewModel() {
    private val _currentTimeMillis = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMillis: StateFlow<Long> = _currentTimeMillis.asStateFlow()

    private val _syncState = MutableStateFlow(SyncUiState())
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _managementMessage = MutableStateFlow<String?>(null)
    val managementMessage: StateFlow<String?> = _managementMessage.asStateFlow()

    private val _uiMessage = MutableStateFlow<String?>(null)
    val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

    val contactTypes: StateFlow<List<ContactType>> = repository.allContactTypes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeContactTypes: StateFlow<List<ContactType>> = repository.activeContactTypes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DefaultContactTypes.all)

    val waves: StateFlow<List<Wave>> = repository.allWaves
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val people: StateFlow<List<Person>> = repository.allPeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personContactRhythms: StateFlow<List<PersonContactRhythm>> = repository.allPersonContactRhythms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInteractions: StateFlow<List<InteractionLog>> = repository.allInteractions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uniqueTags: StateFlow<List<String>> = repository.allPeople
        .map { extractUniqueTags(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val coreDataFlow = combine(
        repository.allPeople,
        repository.allWaves,
        repository.allPersonContactRhythms,
        repository.allContactTypes,
        repository.allInteractions,
    ) { people, waves, rhythms, types, interactions ->
        CoreDataBundle(people, waves, rhythms, types, interactions)
    }

    val dashboardPresentation: StateFlow<DashboardPresentation> = combine(
        coreDataFlow,
        _currentTimeMillis,
    ) { bundle, now ->
        buildDashboardPresentation(
            people = bundle.people,
            waves = bundle.waves,
            rhythms = bundle.rhythms,
            contactTypes = bundle.types,
            interactions = bundle.interactions,
            currentTimeMillis = now,
            utcOffsetMillis = TimeZone.getDefault().getOffset(now).toLong(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardPresentation())

    val reportsSummary: StateFlow<ReportsSummary> = combine(
        coreDataFlow,
        _currentTimeMillis,
    ) { bundle, now ->
        buildReportsSummary(
            people = bundle.people,
            waves = bundle.waves,
            rhythms = bundle.rhythms,
            contactTypes = bundle.types,
            interactions = bundle.interactions,
            currentTimeMillis = now,
            utcOffsetMillis = TimeZone.getDefault().getOffset(now).toLong(),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ReportsSummary(0, 0, 0, 0, emptyList(), emptyList(), emptyList(), emptyList()),
    )

    fun refreshTime() {
        _currentTimeMillis.value = System.currentTimeMillis()
    }

    fun addContactType(label: String) {
        viewModelScope.launch { _managementMessage.value = repository.insertContactType(label).message }
    }

    fun renameContactType(key: String, label: String) {
        viewModelScope.launch { _managementMessage.value = repository.renameContactType(key, label).message }
    }

    fun setContactTypeActive(key: String, isActive: Boolean) {
        viewModelScope.launch { _managementMessage.value = repository.setContactTypeActive(key, isActive).message }
    }

    fun deleteContactType(key: String) {
        viewModelScope.launch { _managementMessage.value = repository.deleteContactTypeIfUnused(key).message }
    }

    fun addWave(name: String, frequencyDays: Int) {
        viewModelScope.launch {
            _managementMessage.value = repository.insertWave(Wave(name = name, frequencyDays = frequencyDays)).message
        }
    }

    fun updateWave(wave: Wave) {
        viewModelScope.launch { _managementMessage.value = repository.updateWave(wave).message }
    }

    fun deleteWave(id: Int) {
        viewModelScope.launch { _managementMessage.value = repository.deleteWaveIfUnused(id).message }
    }

    fun clearManagementMessage() {
        _managementMessage.value = null
    }

    fun addPerson(
        name: String,
        phoneNumber: String,
        waveId: Int?,
        contactLookupKey: String? = null,
        initialInteractionType: String? = null,
        initialInteractionTimestamp: Long? = null,
        initialInteractionNote: String = "",
        customFrequencyDays: Int? = null,
    ) {
        viewModelScope.launch {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                _uiMessage.value = "Kişi adı boş olamaz."
                return@launch
            }
            repository.insertPerson(
                person = Person(
                    name = trimmedName,
                    phoneNumber = phoneNumber.trim(),
                    contactLookupKey = contactLookupKey,
                    waveId = waveId,
                    preferredContactTypeKey = initialInteractionType ?: DefaultContactTypes.CALL,
                    customFrequencyDays = customFrequencyDays?.takeIf { it > 0 },
                ),
                initialInteractionType = initialInteractionType,
                initialInteractionTimestamp = initialInteractionTimestamp,
                initialInteractionNote = initialInteractionNote,
            )
            _uiMessage.value = "$trimmedName kaydedildi."
        }
    }

    fun addPeople(people: List<Person>) {
        if (people.isEmpty()) return
        viewModelScope.launch {
            repository.insertPeople(people)
            _uiMessage.value = "${people.size} kişi içe aktarıldı."
        }
    }

    fun updatePerson(person: Person) {
        viewModelScope.launch { _uiMessage.value = repository.updatePerson(person).message }
    }

    fun updatePersonRhythmSettings(person: Person, rhythmFrequencyDaysByType: Map<String, Int?>) {
        viewModelScope.launch {
            _uiMessage.value = repository.updatePersonRhythmSettings(person, rhythmFrequencyDaysByType).message
        }
    }

    fun setPersonContactRhythmActive(personId: Int, contactTypeKey: String, isActive: Boolean) {
        viewModelScope.launch {
            _uiMessage.value = repository.setPersonContactRhythmActive(personId, contactTypeKey, isActive).message
        }
    }

    fun deletePerson(id: Int) {
        viewModelScope.launch { _uiMessage.value = repository.deletePerson(id).message }
    }

    fun movePeopleToWave(personIds: List<Int>, waveId: Int?) {
        viewModelScope.launch { _uiMessage.value = repository.updatePeopleWave(personIds, waveId).message }
    }

    fun logInteraction(personId: Int, type: String, note: String = "", timestamp: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            repository.logInteraction(personId, type, note, timestamp)
            _uiMessage.value = "Temas kaydedildi."
        }
    }

    fun logInteractions(personIds: List<Int>, type: String, note: String = "", timestamp: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            val count = repository.logInteractions(personIds, type, note, timestamp)
            if (count > 0) {
                _uiMessage.value = "$count kişi için temas kaydedildi."
            }
        }
    }

    fun updateInteractionLog(log: InteractionLog) {
        viewModelScope.launch { _uiMessage.value = repository.updateInteractionLog(log).message }
    }

    fun replaceInteractionEvent(
        existingLogIds: List<Int>,
        personIds: List<Int>,
        type: String,
        note: String,
        timestamp: Long,
    ) {
        viewModelScope.launch {
            _uiMessage.value = repository.replaceInteractionEvent(
                existingLogIds = existingLogIds,
                personIds = personIds,
                type = type,
                note = note,
                timestamp = timestamp,
            ).message
        }
    }

    fun deleteInteractionLog(id: Int) {
        viewModelScope.launch { _uiMessage.value = repository.deleteInteractionLog(id).message }
    }

    fun deleteInteractionLogs(ids: List<Int>) {
        viewModelScope.launch { _uiMessage.value = repository.deleteInteractionLogs(ids).message }
    }

    fun snoozeContactTypeUntil(personId: Int, contactTypeKey: String, untilDate: Long) {
        viewModelScope.launch {
            repository.snoozePersonContactType(personId, contactTypeKey, untilDate)
            _uiMessage.value = "Hatırlatma ertelendi."
        }
    }

    fun syncCallLog(context: Context) {
        if (_syncState.value.isSyncing) return
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            _syncState.value = _syncState.value.copy(isSyncing = true, message = "Arama kayıtları kontrol ediliyor...")
            runCatching {
                CallLogSyncManager.sync(appContext, repository)
            }.onSuccess { result ->
                _syncState.value = SyncUiState(
                    isSyncing = false,
                    permissionGranted = result.permissionGranted,
                    matchedCalls = result.matchedCalls,
                    lastSyncedAt = if (result.permissionGranted) System.currentTimeMillis() else _syncState.value.lastSyncedAt,
                    message = when {
                        !result.permissionGranted -> "Arama kaydı izni gerekiyor."
                        result.matchedCalls == 0 -> "Yeni arama eşleşmesi bulunamadı."
                        else -> "${result.matchedCalls} yeni arama eşleşti."
                    },
                )
            }.onFailure {
                _syncState.value = _syncState.value.copy(
                    isSyncing = false,
                    message = "Arama kayıtları okunamadı.",
                )
            }
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            _backupState.value = BackupUiState(isBusy = true, message = "Yedek hazırlanıyor...")
            runCatching {
                val snapshot = repository.getDatabaseSnapshot()
                val json = NetworkBackupCodec.encode(
                    contactTypes = snapshot.contactTypes,
                    waves = snapshot.waves,
                    people = snapshot.people,
                    rhythms = snapshot.rhythms,
                    logs = snapshot.logs,
                )
                appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Hedef dosya açılamadı.")
                snapshot
            }.onSuccess { snapshot ->
                _backupState.value = BackupUiState(
                    message = "${snapshot.people.size} kişi ve ${snapshot.logs.size} temas yedeklendi."
                )
            }.onFailure {
                _backupState.value = BackupUiState(message = "Yedek kaydedilemedi: ${it.message ?: "Bilinmeyen hata"}")
            }
        }
    }

    fun previewBackupFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            _backupState.value = BackupUiState(isBusy = true)
            runCatching {
                val json = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Yedek dosyası okunamadı.")
                NetworkBackupCodec.decode(json)
            }.onSuccess { backup ->
                _backupState.value = BackupUiState(pendingRestore = backup)
            }.onFailure {
                _backupState.value = BackupUiState(message = "Yedek okunamadı: ${it.message ?: "Geçersiz dosya"}")
            }
        }
    }

    fun confirmRestoreBackup() {
        val backup = _backupState.value.pendingRestore ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _backupState.value = BackupUiState(isBusy = true, message = "Yedek geri yükleniyor...")
            runCatching {
                repository.replaceAllData(
                    contactTypes = backup.contactTypes,
                    waves = backup.waves,
                    people = backup.people,
                    rhythms = backup.rhythms,
                    logs = backup.logs,
                    backfillMissingRhythms = !backup.hasExplicitRhythms,
                )
            }.onSuccess {
                _backupState.value = BackupUiState(
                    message = "${backup.people.size} kişi ve ${backup.logs.size} temas geri yüklendi."
                )
            }.onFailure {
                _backupState.value = BackupUiState(message = "Geri yükleme başarısız: ${it.message ?: "Bilinmeyen hata"}")
            }
        }
    }

    fun dismissPendingRestore() {
        _backupState.value = _backupState.value.copy(pendingRestore = null)
    }

    fun clearUiMessage() {
        _uiMessage.value = null
    }
}

private data class CoreDataBundle(
    val people: List<Person>,
    val waves: List<Wave>,
    val rhythms: List<PersonContactRhythm>,
    val types: List<ContactType>,
    val interactions: List<InteractionLog>,
)

class NetworkViewModelFactory(private val repository: NetworkRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NetworkViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NetworkViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
