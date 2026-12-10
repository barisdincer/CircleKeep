package com.barisdincer.circlekeep.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class DatabaseSnapshot(
    val contactTypes: List<ContactType>,
    val waves: List<Wave>,
    val people: List<Person>,
    val rhythms: List<PersonContactRhythm>,
    val logs: List<InteractionLog>,
)

@Dao
interface NetworkDao {
    // Contact types
    @Query("SELECT * FROM contact_types ORDER BY sortOrder ASC, label ASC")
    fun getAllContactTypes(): Flow<List<ContactType>>

    @Query("SELECT * FROM contact_types WHERE isActive = 1 ORDER BY sortOrder ASC, label ASC")
    fun getActiveContactTypes(): Flow<List<ContactType>>

    @Query("SELECT * FROM contact_types ORDER BY sortOrder ASC, label ASC")
    suspend fun getContactTypeSnapshot(): List<ContactType>

    @Query("SELECT * FROM contact_types WHERE `key` = :key LIMIT 1")
    suspend fun getContactTypeByKey(key: String): ContactType?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContactTypesIfMissing(types: List<ContactType>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContactType(type: ContactType)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContactTypes(types: List<ContactType>)

    @Query("UPDATE contact_types SET label = :label WHERE `key` = :key")
    suspend fun renameContactType(key: String, label: String)

    @Query("UPDATE contact_types SET isActive = :isActive WHERE `key` = :key")
    suspend fun setContactTypeActive(key: String, isActive: Boolean)

    @Query("DELETE FROM contact_types WHERE `key` = :key")
    suspend fun deleteContactTypeByKey(key: String)

    // Waves
    @Query("SELECT * FROM waves")
    fun getAllWaves(): Flow<List<Wave>>

    @Query("SELECT * FROM waves")
    suspend fun getWaveSnapshot(): List<Wave>

    @Query("SELECT COUNT(*) FROM waves")
    suspend fun getWaveCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWave(wave: Wave)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaves(waves: List<Wave>)

    @Update
    suspend fun updateWave(wave: Wave)

    @Query("DELETE FROM waves WHERE id = :id")
    suspend fun deleteWaveById(id: Int)

    // People
    @Query("SELECT * FROM people ORDER BY name ASC")
    fun getAllPeople(): Flow<List<Person>>

    @Query("SELECT * FROM people ORDER BY name ASC")
    suspend fun getPeopleSnapshot(): List<Person>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Int): Person?

    @Query("SELECT COUNT(*) FROM people WHERE waveId = :waveId")
    suspend fun countPeopleInWave(waveId: Int): Int

    @Query("SELECT COUNT(*) FROM people WHERE preferredContactTypeKey = :key")
    suspend fun countPeopleWithPreferredContactType(key: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPerson(person: Person): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPeople(people: List<Person>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeopleForRestore(people: List<Person>)

    @Update
    suspend fun updatePerson(person: Person)

    @Query("UPDATE people SET waveId = :waveId WHERE id IN (:personIds)")
    suspend fun updatePeopleWave(personIds: List<Int>, waveId: Int?)

    @Query("UPDATE people SET preferredContactTypeKey = :type WHERE id = :personId")
    suspend fun updatePreferredContactType(personId: Int, type: String)

    @Query("UPDATE people SET lastInteractionDate = :date WHERE id = :personId")
    suspend fun updateLastInteraction(personId: Int, date: Long)

    @Query(
        """
        UPDATE people
        SET lastInteractionDate = COALESCE(
            (SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId),
            addedDate
        )
        WHERE id = :personId
        """
    )
    suspend fun refreshLastInteractionFromLogs(personId: Int)

    @Query("UPDATE people SET snoozedUntilDate = NULL WHERE id = :personId")
    suspend fun clearPersonSnooze(personId: Int)

    @Query(
        """
        UPDATE people
        SET lastInteractionDate = CASE
                WHEN lastInteractionDate < :date THEN :date
                ELSE lastInteractionDate
            END,
            lastCallLogSyncDate = CASE
                WHEN lastCallLogSyncDate IS NULL OR lastCallLogSyncDate < :date THEN :date
                ELSE lastCallLogSyncDate
            END
        WHERE id = :personId
        """
    )
    suspend fun updateLastCallLogInteraction(personId: Int, date: Long)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun deletePersonById(id: Int)

    // Person contact rhythms
    @Query("SELECT * FROM person_contact_rhythms")
    fun getAllPersonContactRhythms(): Flow<List<PersonContactRhythm>>

    @Query("SELECT * FROM person_contact_rhythms")
    suspend fun getPersonContactRhythmSnapshot(): List<PersonContactRhythm>

    @Query("SELECT COUNT(*) FROM person_contact_rhythms WHERE contactTypeKey = :key AND isActive = 1")
    suspend fun countPersonContactRhythmsByType(key: String): Int

    @Query("DELETE FROM person_contact_rhythms WHERE contactTypeKey = :key AND isActive = 0")
    suspend fun deleteInactivePersonContactRhythmsByType(key: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonContactRhythms(rhythms: List<PersonContactRhythm>)

    @Query(
        """
        INSERT OR IGNORE INTO person_contact_rhythms(
            personId, contactTypeKey, isActive, customFrequencyDays, lastInteractionDate, snoozedUntilDate
        )
        SELECT id,
               :type,
               1,
               CASE WHEN preferredContactTypeKey = :type THEN customFrequencyDays ELSE NULL END,
               CASE
                   WHEN preferredContactTypeKey = :type THEN lastInteractionDate
                   ELSE COALESCE(
                       (SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId AND type = :type),
                       addedDate
                   )
               END,
               NULL
        FROM people
        WHERE id = :personId
        """
    )
    suspend fun insertPersonContactRhythmIfMissing(personId: Int, type: String)

    @Query("UPDATE person_contact_rhythms SET isActive = :isActive WHERE personId = :personId AND contactTypeKey = :type")
    suspend fun updatePersonContactRhythmActive(personId: Int, type: String, isActive: Boolean)

    @Query("UPDATE person_contact_rhythms SET lastInteractionDate = :date WHERE personId = :personId AND contactTypeKey = :type")
    suspend fun updatePersonContactRhythmLastInteraction(personId: Int, type: String, date: Long)

    @Query("UPDATE person_contact_rhythms SET snoozedUntilDate = :date WHERE personId = :personId AND contactTypeKey = :type")
    suspend fun updatePersonContactRhythmSnooze(personId: Int, type: String, date: Long?)

    @Query("UPDATE person_contact_rhythms SET customFrequencyDays = :customFrequencyDays WHERE personId = :personId AND contactTypeKey = :type")
    suspend fun updatePersonContactRhythmCustomFrequency(personId: Int, type: String, customFrequencyDays: Int?)

    @Query(
        """
        UPDATE person_contact_rhythms
        SET isActive = 1,
            lastInteractionDate = COALESCE(
                (SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId AND type = :type),
                (SELECT addedDate FROM people WHERE id = :personId),
                lastInteractionDate
            ),
            snoozedUntilDate = NULL
        WHERE personId = :personId AND contactTypeKey = :type
        """
    )
    suspend fun refreshPersonContactRhythmFromLogs(personId: Int, type: String)

    @Query(
        """
        UPDATE person_contact_rhythms
        SET lastInteractionDate = COALESCE(
                (SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId AND type = :type),
                (SELECT addedDate FROM people WHERE id = :personId),
                lastInteractionDate
            ),
            snoozedUntilDate = CASE
                WHEN snoozedUntilDate IS NOT NULL AND snoozedUntilDate <= :interactionTimestamp THEN NULL
                ELSE snoozedUntilDate
            END
        WHERE personId = :personId AND contactTypeKey = :type
        """
    )
    suspend fun refreshPersonContactRhythmPreserveActive(personId: Int, type: String, interactionTimestamp: Long)

    // Interactions
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInteractionLog(log: InteractionLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInteractionLogsForRestore(logs: List<InteractionLog>)

    @Query(
        """
        SELECT COUNT(*) FROM interaction_logs
        WHERE personId = :personId AND timestamp = :timestamp AND type = :type AND id != :excludeId
        """
    )
    suspend fun countConflictingInteractionLogs(
        personId: Int,
        timestamp: Long,
        type: String,
        excludeId: Int = -1,
    ): Int

    @Query("SELECT * FROM interaction_logs ORDER BY timestamp DESC")
    fun getAllInteractionLogs(): Flow<List<InteractionLog>>

    @Query("SELECT * FROM interaction_logs ORDER BY timestamp DESC LIMIT 100")
    fun getRecentInteractions(): Flow<List<InteractionLog>>

    @Query("SELECT * FROM interaction_logs WHERE id = :id LIMIT 1")
    suspend fun getInteractionLogById(id: Int): InteractionLog?

    @Query("SELECT * FROM interaction_logs WHERE id IN (:ids)")
    suspend fun getInteractionLogsByIds(ids: List<Int>): List<InteractionLog>

    @Query("SELECT * FROM interaction_logs ORDER BY timestamp DESC")
    suspend fun getInteractionSnapshot(): List<InteractionLog>

    @Query("SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId")
    suspend fun getLatestInteractionTimestampForPerson(personId: Int): Long?

    @Query("SELECT MAX(timestamp) FROM interaction_logs WHERE personId = :personId AND type = :type")
    suspend fun getLatestInteractionTimestampForPersonAndType(personId: Int, type: String): Long?

    @Query("SELECT COUNT(*) FROM interaction_logs WHERE type = :type")
    suspend fun countInteractionLogsByType(type: String): Int

    @Update
    suspend fun updateInteractionLog(log: InteractionLog)

    @Query("DELETE FROM interaction_logs WHERE id = :id")
    suspend fun deleteInteractionLogById(id: Int)

    @Query("DELETE FROM interaction_logs WHERE id IN (:ids)")
    suspend fun deleteInteractionLogsByIds(ids: List<Int>)

    @Query("DELETE FROM interaction_logs")
    suspend fun clearInteractionLogs()

    @Query("DELETE FROM contact_types")
    suspend fun clearContactTypes()

    @Query("DELETE FROM people")
    suspend fun clearPeople()

    @Query("DELETE FROM waves")
    suspend fun clearWaves()

    @Query("DELETE FROM person_contact_rhythms")
    suspend fun clearPersonContactRhythms()

    // Transactional helpers
    suspend fun resolveUniqueTimestamp(personId: Int, baseTimestamp: Long, type: String, excludeId: Int = -1): Long {
        var candidate = baseTimestamp
        while (countConflictingInteractionLogs(personId, candidate, type, excludeId) > 0) {
            candidate += 1L
        }
        return candidate
    }

    @Transaction
    suspend fun insertInteractionLogSafe(log: InteractionLog) {
        val uniqueTimestamp = resolveUniqueTimestamp(log.personId, log.timestamp, log.type)
        insertInteractionLog(log.copy(timestamp = uniqueTimestamp))
    }

    @Transaction
    suspend fun updateInteractionLogSafe(log: InteractionLog) {
        val uniqueTimestamp = resolveUniqueTimestamp(log.personId, log.timestamp, log.type, excludeId = log.id)
        updateInteractionLog(log.copy(timestamp = uniqueTimestamp))
    }

    @Transaction
    suspend fun ensureDefaultWavesIfEmpty(defaultWaves: List<Wave>) {
        if (getWaveCount() > 0) return
        insertWaves(defaultWaves)
    }

    @Transaction
    suspend fun insertPeopleWithRhythms(people: List<Person>) {
        val ids = insertPeople(people)
        ids.zip(people).forEach { (id, person) ->
            val personId = id.toInt()
            if (personId > 0) {
                insertPersonContactRhythmIfMissing(personId, person.preferredContactTypeKey)
            }
        }
    }

    @Transaction
    suspend fun logInteractionAndUpdatePerson(log: InteractionLog) {
        insertInteractionLogSafe(log)
        updatePreferredContactType(log.personId, log.type)
        clearPersonSnooze(log.personId)
        insertPersonContactRhythmIfMissing(log.personId, log.type)
        refreshPersonContactRhythmFromLogs(log.personId, log.type)
        refreshLastInteractionFromLogs(log.personId)
    }

    @Transaction
    suspend fun logInteractionsAndUpdatePeople(logs: List<InteractionLog>) {
        logs.forEach { log ->
            insertInteractionLogSafe(log)
            updatePreferredContactType(log.personId, log.type)
            clearPersonSnooze(log.personId)
            insertPersonContactRhythmIfMissing(log.personId, log.type)
            refreshPersonContactRhythmFromLogs(log.personId, log.type)
            refreshLastInteractionFromLogs(log.personId)
        }
    }

    @Transaction
    suspend fun logCallInteractionAndUpdatePerson(log: InteractionLog) {
        insertInteractionLogSafe(log)
        insertPersonContactRhythmIfMissing(log.personId, log.type)
        refreshPersonContactRhythmPreserveActive(log.personId, log.type, log.timestamp)
        updateLastCallLogInteraction(log.personId, log.timestamp)
    }

    @Transaction
    suspend fun getDatabaseSnapshot(): DatabaseSnapshot {
        return DatabaseSnapshot(
            contactTypes = getContactTypeSnapshot(),
            waves = getWaveSnapshot(),
            people = getPeopleSnapshot(),
            rhythms = getPersonContactRhythmSnapshot(),
            logs = getInteractionSnapshot(),
        )
    }

    @Transaction
    suspend fun replaceAllData(
        contactTypes: List<ContactType>,
        waves: List<Wave>,
        people: List<Person>,
        rhythms: List<PersonContactRhythm>,
        logs: List<InteractionLog>,
        backfillMissingRhythms: Boolean = false,
    ) {
        clearInteractionLogs()
        clearPersonContactRhythms()
        clearPeople()
        clearWaves()
        clearContactTypes()
        insertContactTypes(contactTypes)
        insertWaves(waves)
        insertPeopleForRestore(people)
        if (rhythms.isNotEmpty()) {
            insertPersonContactRhythms(rhythms)
        }
        insertInteractionLogsForRestore(logs)
        if (backfillMissingRhythms && rhythms.isEmpty()) {
            getPeopleSnapshot().forEach { person ->
                insertPersonContactRhythmIfMissing(person.id, person.preferredContactTypeKey)
            }
        }
    }

    @Transaction
    suspend fun updatePersonRhythmSettingsTransaction(
        person: Person,
        rhythmFrequencyDaysByType: Map<String, Int?>,
    ) {
        updatePerson(person)
        if (person.id > 0) {
            insertPersonContactRhythmIfMissing(person.id, person.preferredContactTypeKey)
        }
        rhythmFrequencyDaysByType.forEach { (type, frequencyDays) ->
            if (type.isNotBlank()) {
                insertPersonContactRhythmIfMissing(person.id, type)
                updatePersonContactRhythmCustomFrequency(
                    personId = person.id,
                    type = type,
                    customFrequencyDays = frequencyDays?.takeIf { it > 0 },
                )
            }
        }
    }

    @Transaction
    suspend fun deleteContactTypeIfUnusedTransaction(key: String): RepositoryActionResult {
        val type = getContactTypeByKey(key)
            ?: return RepositoryActionResult(false, "İletişim türü bulunamadı.")
        val peopleCount = countPeopleWithPreferredContactType(key)
        val rhythmCount = countPersonContactRhythmsByType(key)
        val logCount = countInteractionLogsByType(key)
        if (peopleCount > 0 || rhythmCount > 0 || logCount > 0) {
            return RepositoryActionResult(
                success = false,
                message = "Bu tür kişi tercihlerinde veya geçmişte kullanılıyor; önce kullanımı kaldırmalısın.",
            )
        }
        if (type.isDefault) {
            setContactTypeActive(key, false)
        } else {
            deleteInactivePersonContactRhythmsByType(key)
            deleteContactTypeByKey(key)
        }
        return RepositoryActionResult(true, "${type.label} kaldırıldı.")
    }

    @Transaction
    suspend fun updateInteractionLogsTransaction(
        existingLogs: List<InteractionLog>,
        updatedLogs: List<InteractionLog>,
    ) {
        updatedLogs.forEach { updateInteractionLogSafe(it) }
        val affectedPeople = (existingLogs + updatedLogs).map { it.personId }.distinct()
        val affectedRhythms = (existingLogs + updatedLogs).map { it.personId to it.type }.distinct()
        affectedPeople.forEach { refreshLastInteractionFromLogs(it) }
        affectedRhythms.forEach { (personId, type) ->
            val person = getPersonById(personId) ?: return@forEach
            insertPersonContactRhythmIfMissing(personId, type)
            val latest = getLatestInteractionTimestampForPersonAndType(personId, type) ?: person.addedDate
            updatePersonContactRhythmLastInteraction(personId, type, latest)
        }
        updatedLogs.map { it.personId to it.type }.distinct().forEach { (personId, type) ->
            updatePersonContactRhythmActive(personId, type, true)
        }
    }

    @Transaction
    suspend fun replaceInteractionEventTransaction(
        existingLogs: List<InteractionLog>,
        selectedPersonIds: List<Int>,
        type: String,
        trimmedNote: String,
        timestamp: Long,
    ) {
        // Keep one log per remaining person; remove any duplicate logs for the same person too.
        val keptByPerson = linkedMapOf<Int, InteractionLog>()
        val extraDuplicateIds = mutableListOf<Int>()
        existingLogs.forEach { log ->
            if (log.personId in selectedPersonIds && log.personId !in keptByPerson) {
                keptByPerson[log.personId] = log
            } else {
                extraDuplicateIds.add(log.id)
            }
        }

        if (extraDuplicateIds.isNotEmpty()) {
            deleteInteractionLogsByIds(extraDuplicateIds)
        }

        selectedPersonIds.forEach { personId ->
            val existing = keptByPerson[personId]
            if (existing != null) {
                updateInteractionLogSafe(
                    existing.copy(timestamp = timestamp, type = type, note = trimmedNote)
                )
            } else {
                insertInteractionLogSafe(
                    InteractionLog(personId = personId, timestamp = timestamp, type = type, note = trimmedNote)
                )
            }
        }

        val affectedPeople = (existingLogs.map { it.personId } + selectedPersonIds).distinct()
        val affectedRhythms = (
            existingLogs.map { it.personId to it.type } +
                selectedPersonIds.map { it to type }
            ).distinct()

        affectedPeople.forEach { refreshLastInteractionFromLogs(it) }
        affectedRhythms.forEach { (personId, contactType) ->
            val person = getPersonById(personId) ?: return@forEach
            insertPersonContactRhythmIfMissing(personId, contactType)
            val latest = getLatestInteractionTimestampForPersonAndType(personId, contactType) ?: person.addedDate
            updatePersonContactRhythmLastInteraction(personId, contactType, latest)
        }
        selectedPersonIds.forEach { personId ->
            updatePersonContactRhythmActive(personId, type, true)
        }
    }

    @Transaction
    suspend fun deleteInteractionLogsTransaction(existingLogs: List<InteractionLog>) {
        deleteInteractionLogsByIds(existingLogs.map { it.id })
        existingLogs.map { it.personId }.distinct().forEach { refreshLastInteractionFromLogs(it) }
        existingLogs.map { it.personId to it.type }.distinct().forEach { (personId, type) ->
            val person = getPersonById(personId) ?: return@forEach
            insertPersonContactRhythmIfMissing(personId, type)
            val latest = getLatestInteractionTimestampForPersonAndType(personId, type) ?: person.addedDate
            updatePersonContactRhythmLastInteraction(personId, type, latest)
        }
    }
}
