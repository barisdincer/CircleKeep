package com.barisdincer.circlekeep.data

import kotlinx.coroutines.flow.Flow

class NetworkRepository(private val networkDao: NetworkDao) {

    val allContactTypes: Flow<List<ContactType>> = networkDao.getAllContactTypes()
    val activeContactTypes: Flow<List<ContactType>> = networkDao.getActiveContactTypes()
    val allWaves: Flow<List<Wave>> = networkDao.getAllWaves()
    val allPeople: Flow<List<Person>> = networkDao.getAllPeople()
    val allPersonContactRhythms: Flow<List<PersonContactRhythm>> = networkDao.getAllPersonContactRhythms()
    val allInteractions: Flow<List<InteractionLog>> = networkDao.getAllInteractionLogs()
    val recentInteractions: Flow<List<InteractionLog>> = networkDao.getRecentInteractions()

    suspend fun ensureDefaultContactTypes() {
        networkDao.insertContactTypesIfMissing(DefaultContactTypes.all)
    }

    suspend fun ensureDefaultWaves() {
        networkDao.ensureDefaultWavesIfEmpty(
            listOf(
                Wave(name = "Yakınlar", frequencyDays = 7),
                Wave(name = "Arkadaşlar", frequencyDays = 21),
                Wave(name = "Tanıdıklar", frequencyDays = 60),
            )
        )
    }

    suspend fun insertContactType(label: String): RepositoryActionResult {
        val trimmedLabel = label.trim()
        if (trimmedLabel.isBlank()) {
            return RepositoryActionResult(false, "İletişim türü adı boş olamaz.")
        }
        val existing = networkDao.getContactTypeSnapshot()
        if (existing.any { it.label.toTurkishLowercase() == trimmedLabel.toTurkishLowercase() }) {
            return RepositoryActionResult(false, "Bu isimde bir iletişim türü zaten var.")
        }
        val nextSortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 2) + 1
        networkDao.insertContactType(
            ContactType(
                key = "CUSTOM_${System.currentTimeMillis()}_$nextSortOrder",
                label = trimmedLabel,
                isDefault = false,
                isActive = true,
                sortOrder = nextSortOrder,
            )
        )
        return RepositoryActionResult(true, "$trimmedLabel eklendi.")
    }

    suspend fun renameContactType(key: String, label: String): RepositoryActionResult {
        val trimmedLabel = label.trim()
        if (key.isBlank() || trimmedLabel.isBlank()) {
            return RepositoryActionResult(false, "İletişim türü adı boş olamaz.")
        }
        val existing = networkDao.getContactTypeSnapshot()
        if (existing.any { it.key != key && it.label.toTurkishLowercase() == trimmedLabel.toTurkishLowercase() }) {
            return RepositoryActionResult(false, "Bu isimde bir iletişim türü zaten var.")
        }
        networkDao.renameContactType(key, trimmedLabel)
        return RepositoryActionResult(true, "$trimmedLabel olarak güncellendi.")
    }

    suspend fun setContactTypeActive(key: String, isActive: Boolean): RepositoryActionResult {
        if (key.isBlank()) return RepositoryActionResult(false, "İletişim türü bulunamadı.")
        networkDao.setContactTypeActive(key, isActive)
        return RepositoryActionResult(
            success = true,
            message = if (isActive) "İletişim türü yeniden etkinleştirildi." else "İletişim türü gizlendi.",
        )
    }

    suspend fun deleteContactTypeIfUnused(key: String): RepositoryActionResult {
        if (key.isBlank()) return RepositoryActionResult(false, "İletişim türü bulunamadı.")
        return networkDao.deleteContactTypeIfUnusedTransaction(key)
    }

    suspend fun insertWave(wave: Wave): RepositoryActionResult {
        val trimmedName = wave.name.trim()
        if (trimmedName.isBlank() || wave.frequencyDays <= 0) {
            return RepositoryActionResult(false, "Grup adı ve gün sayısı geçerli olmalı.")
        }
        val duplicate = networkDao.getWaveSnapshot()
            .any { it.name.toTurkishLowercase() == trimmedName.toTurkishLowercase() }
        if (duplicate) {
            return RepositoryActionResult(false, "Bu isimde bir grup zaten var.")
        }
        networkDao.insertWave(wave.copy(name = trimmedName))
        return RepositoryActionResult(true, "$trimmedName eklendi.")
    }

    suspend fun updateWave(wave: Wave): RepositoryActionResult {
        val trimmedName = wave.name.trim()
        if (trimmedName.isBlank() || wave.frequencyDays <= 0) {
            return RepositoryActionResult(false, "Grup adı ve gün sayısı geçerli olmalı.")
        }
        val duplicate = networkDao.getWaveSnapshot()
            .any { it.id != wave.id && it.name.toTurkishLowercase() == trimmedName.toTurkishLowercase() }
        if (duplicate) {
            return RepositoryActionResult(false, "Bu isimde bir grup zaten var.")
        }
        networkDao.updateWave(wave.copy(name = trimmedName))
        return RepositoryActionResult(true, "$trimmedName güncellendi.")
    }

    suspend fun deleteWaveIfUnused(id: Int): RepositoryActionResult {
        val peopleCount = networkDao.countPeopleInWave(id)
        if (peopleCount > 0) {
            return RepositoryActionResult(
                success = false,
                message = "Bu grupta $peopleCount kişi var; silmeden önce kişileri başka gruba taşımalısın.",
            )
        }
        networkDao.deleteWaveById(id)
        return RepositoryActionResult(true, "Grup kaldırıldı.")
    }

    suspend fun insertPerson(person: Person): Long {
        val id = networkDao.insertPerson(person.withNormalizedPhone()).toInt()
        if (id > 0) {
            networkDao.insertPersonContactRhythmIfMissing(id, person.preferredContactTypeKey)
        }
        return id.toLong()
    }

    suspend fun insertPerson(
        person: Person,
        initialInteractionType: String?,
        initialInteractionTimestamp: Long?,
        initialInteractionNote: String = "",
    ): Long {
        val personId = insertPerson(
            person.withNormalizedPhone().copy(
                lastInteractionDate = initialInteractionTimestamp ?: person.lastInteractionDate
            )
        ).toInt()
        if (personId > 0 && initialInteractionType != null && initialInteractionTimestamp != null) {
            logInteraction(
                personId = personId,
                type = initialInteractionType,
                note = initialInteractionNote,
                timestamp = initialInteractionTimestamp,
            )
        }
        return personId.toLong()
    }

    suspend fun insertPeople(people: List<Person>) {
        if (people.isEmpty()) return
        networkDao.insertPeopleWithRhythms(people.map { it.withNormalizedPhone() })
    }

    suspend fun updatePerson(person: Person): RepositoryActionResult {
        val trimmedName = person.name.trim()
        if (trimmedName.isBlank()) {
            return RepositoryActionResult(false, "Kişi adı boş olamaz.")
        }
        val sanitized = person.copy(name = trimmedName).withNormalizedPhone()
        networkDao.updatePerson(sanitized)
        if (sanitized.id > 0) {
            networkDao.insertPersonContactRhythmIfMissing(sanitized.id, sanitized.preferredContactTypeKey)
        }
        return RepositoryActionResult(true, "$trimmedName güncellendi.")
    }

    suspend fun updatePersonRhythmSettings(
        person: Person,
        rhythmFrequencyDaysByType: Map<String, Int?>,
    ): RepositoryActionResult {
        if (person.id <= 0) return RepositoryActionResult(false, "Kişi bulunamadı.")
        val trimmedName = person.name.trim()
        if (trimmedName.isBlank()) return RepositoryActionResult(false, "Kişi adı boş olamaz.")
        networkDao.updatePersonRhythmSettingsTransaction(
            person = person.copy(name = trimmedName).withNormalizedPhone(),
            rhythmFrequencyDaysByType = rhythmFrequencyDaysByType,
        )
        return RepositoryActionResult(true, "$trimmedName ritimleri güncellendi.")
    }

    suspend fun deletePerson(id: Int): RepositoryActionResult {
        val person = networkDao.getPersonById(id)
            ?: return RepositoryActionResult(false, "Kişi bulunamadı.")
        networkDao.deletePersonById(id)
        return RepositoryActionResult(true, "${person.name} silindi.")
    }

    suspend fun updatePeopleWave(personIds: List<Int>, waveId: Int?): RepositoryActionResult {
        val distinctIds = personIds.distinct().filter { it > 0 }
        if (distinctIds.isEmpty()) return RepositoryActionResult(false, "Kişi seçilmedi.")
        networkDao.updatePeopleWave(distinctIds, waveId)
        val message = if (waveId == null) {
            "${distinctIds.size} kişi gruptan çıkarıldı."
        } else {
            "${distinctIds.size} kişi gruba eklendi."
        }
        return RepositoryActionResult(true, message)
    }

    suspend fun setPersonContactRhythmActive(
        personId: Int,
        contactTypeKey: String,
        isActive: Boolean,
    ): RepositoryActionResult {
        networkDao.getPersonById(personId)
            ?: return RepositoryActionResult(false, "Kişi bulunamadı.")
        if (contactTypeKey.isBlank()) {
            return RepositoryActionResult(false, "İletişim türü bulunamadı.")
        }
        networkDao.insertPersonContactRhythmIfMissing(personId, contactTypeKey)
        networkDao.updatePersonContactRhythmActive(personId, contactTypeKey, isActive)
        if (isActive) {
            networkDao.updatePreferredContactType(personId, contactTypeKey)
        }
        return RepositoryActionResult(
            success = true,
            message = if (isActive) "İletişim türü takibe alındı." else "İletişim türü takipten çıkarıldı.",
        )
    }

    suspend fun logInteraction(
        personId: Int,
        type: String,
        note: String = "",
        timestamp: Long = System.currentTimeMillis(),
    ) {
        val log = InteractionLog(personId = personId, timestamp = timestamp, type = type, note = note.trim())
        networkDao.logInteractionAndUpdatePerson(log)
    }

    suspend fun logInteractions(
        personIds: List<Int>,
        type: String,
        note: String = "",
        timestamp: Long = System.currentTimeMillis(),
    ): Int {
        val distinctIds = personIds.distinct().filter { it > 0 }
        if (distinctIds.isEmpty()) return 0
        val logs = distinctIds.map { personId ->
            InteractionLog(personId = personId, timestamp = timestamp, type = type, note = note.trim())
        }
        networkDao.logInteractionsAndUpdatePeople(logs)
        return distinctIds.size
    }

    suspend fun updateInteractionLog(log: InteractionLog): RepositoryActionResult {
        val existing = networkDao.getInteractionLogById(log.id)
            ?: return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        val updated = log.copy(note = log.note.trim())
        networkDao.updateInteractionLogsTransaction(listOf(existing), listOf(updated))
        return RepositoryActionResult(true, "Temas kaydı güncellendi.")
    }

    suspend fun updateInteractionLogs(logs: List<InteractionLog>): RepositoryActionResult {
        val ids = logs.map { it.id }.filter { it > 0 }.distinct()
        if (ids.isEmpty()) return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        val existingLogs = networkDao.getInteractionLogsByIds(ids)
        if (existingLogs.isEmpty()) return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        val existingById = existingLogs.associateBy { it.id }
        val updatedLogs = logs.filter { it.id in existingById }.map { it.copy(note = it.note.trim()) }
        networkDao.updateInteractionLogsTransaction(existingLogs, updatedLogs)
        return RepositoryActionResult(true, "${updatedLogs.size} temas kaydı güncellendi.")
    }

    suspend fun replaceInteractionEvent(
        existingLogIds: List<Int>,
        personIds: List<Int>,
        type: String,
        note: String,
        timestamp: Long,
    ): RepositoryActionResult {
        val existingIds = existingLogIds.filter { it > 0 }.distinct()
        val selectedPersonIds = personIds.filter { it > 0 }.distinct()
        if (existingIds.isEmpty()) return RepositoryActionResult(false, "Etkinlik bulunamadı.")
        if (selectedPersonIds.isEmpty()) return RepositoryActionResult(false, "Etkinlikte en az bir kişi kalmalı.")
        val existingLogs = networkDao.getInteractionLogsByIds(existingIds)
        if (existingLogs.isEmpty()) return RepositoryActionResult(false, "Etkinlik bulunamadı.")

        networkDao.replaceInteractionEventTransaction(
            existingLogs = existingLogs,
            selectedPersonIds = selectedPersonIds,
            type = type,
            trimmedNote = note.trim(),
            timestamp = timestamp,
        )
        return RepositoryActionResult(true, "${selectedPersonIds.size} kişilik etkinlik güncellendi.")
    }

    suspend fun deleteInteractionLog(id: Int): RepositoryActionResult {
        val existing = networkDao.getInteractionLogById(id)
            ?: return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        networkDao.deleteInteractionLogsTransaction(listOf(existing))
        return RepositoryActionResult(true, "Temas kaydı silindi.")
    }

    suspend fun deleteInteractionLogs(ids: List<Int>): RepositoryActionResult {
        val distinctIds = ids.filter { it > 0 }.distinct()
        if (distinctIds.isEmpty()) return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        val existingLogs = networkDao.getInteractionLogsByIds(distinctIds)
        if (existingLogs.isEmpty()) return RepositoryActionResult(false, "Temas kaydı bulunamadı.")
        networkDao.deleteInteractionLogsTransaction(existingLogs)
        return RepositoryActionResult(true, "${existingLogs.size} temas kaydı silindi.")
    }

    suspend fun snoozePersonContactType(personId: Int, type: String, untilDate: Long) {
        networkDao.insertPersonContactRhythmIfMissing(personId, type)
        networkDao.updatePersonContactRhythmSnooze(personId, type, untilDate)
    }

    /** Logs a synced phone call if newer than [lastSyncedBefore] and returns true only when inserted. */
    suspend fun logCallInteraction(
        person: Person,
        timestamp: Long,
        lastSyncedBefore: Long = person.lastCallLogSyncDate ?: 0L,
    ): Boolean {
        if (timestamp <= lastSyncedBefore) return false
        val log = InteractionLog(personId = person.id, timestamp = timestamp, type = DefaultContactTypes.CALL)
        networkDao.logCallInteractionAndUpdatePerson(log)
        return true
    }

    suspend fun getDatabaseSnapshot(): DatabaseSnapshot = networkDao.getDatabaseSnapshot()
    suspend fun getPeopleSnapshot(): List<Person> = networkDao.getPeopleSnapshot()
    suspend fun getWaveSnapshot(): List<Wave> = networkDao.getWaveSnapshot()
    suspend fun getContactTypeSnapshot(): List<ContactType> = networkDao.getContactTypeSnapshot()
    suspend fun getInteractionSnapshot(): List<InteractionLog> = networkDao.getInteractionSnapshot()
    suspend fun getPersonContactRhythmSnapshot(): List<PersonContactRhythm> = networkDao.getPersonContactRhythmSnapshot()

    suspend fun replaceAllData(
        contactTypes: List<ContactType>,
        waves: List<Wave>,
        people: List<Person>,
        rhythms: List<PersonContactRhythm>,
        logs: List<InteractionLog>,
        backfillMissingRhythms: Boolean = false,
    ) {
        networkDao.replaceAllData(
            contactTypes = contactTypes.ifEmpty { DefaultContactTypes.all },
            waves = waves,
            people = people.map { it.withNormalizedPhone() },
            rhythms = rhythms,
            logs = logs,
            backfillMissingRhythms = backfillMissingRhythms,
        )
    }

    private fun Person.withNormalizedPhone(): Person {
        return copy(normalizedPhoneNumber = PhoneNumberNormalizer.normalize(phoneNumber))
    }
}
