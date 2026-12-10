package com.barisdincer.circlekeep.data

import org.json.JSONArray
import org.json.JSONObject

object NetworkBackupCodec {
    private const val CURRENT_VERSION = 3
    private const val MIN_SUPPORTED_VERSION = 1

    fun encode(
        contactTypes: List<ContactType>,
        waves: List<Wave>,
        people: List<Person>,
        rhythms: List<PersonContactRhythm> = emptyList(),
        logs: List<InteractionLog>,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): String {
        return JSONObject()
            .put("version", CURRENT_VERSION)
            .put("exportedAt", exportedAtMillis)
            .put("contactTypes", JSONArray(contactTypes.map { it.toJson() }))
            .put("waves", JSONArray(waves.map { it.toJson() }))
            .put("people", JSONArray(people.map { it.toJson() }))
            .put("personContactRhythms", JSONArray(rhythms.map { it.toJson() }))
            .put("interactionLogs", JSONArray(logs.map { it.toJson() }))
            .toString(2)
    }

    fun decode(
        json: String,
        fallbackNowMillis: Long = System.currentTimeMillis(),
    ): NetworkBackup {
        val root = JSONObject(json)
        val version = root.optInt("version", CURRENT_VERSION)
        if (version < MIN_SUPPORTED_VERSION || version > CURRENT_VERSION) {
            throw IllegalArgumentException(
                "Desteklenmeyen yedek sürümü: $version (desteklenen: $MIN_SUPPORTED_VERSION–$CURRENT_VERSION)."
            )
        }

        val contactTypes = root.optJSONArray("contactTypes")
            ?.mapObjects { it.toContactType() }
            ?.ifEmpty { DefaultContactTypes.all }
            ?: DefaultContactTypes.all
        val waves = root.getJSONArray("waves").mapObjects { it.toWave() }
        val validWaveIds = waves.map { it.id }.toSet()

        val rawPeople = root.getJSONArray("people").mapObjects { it.toPerson(fallbackNowMillis) }
        val people = rawPeople.map { person ->
            val safeWaveId = person.waveId?.takeIf { it in validWaveIds }
            person.copy(waveId = safeWaveId)
        }
        val validPersonIds = people.map { it.id }.toSet()

        val logs = root.getJSONArray("interactionLogs")
            .mapObjects { it.toInteractionLog() }
            .filter { it.personId in validPersonIds }

        val rhythmsArray = root.optJSONArray("personContactRhythms")
        val hasExplicitRhythms = rhythmsArray != null
        val rhythms = rhythmsArray
            ?.mapObjects { it.toPersonContactRhythm() }
            ?.filter { it.personId in validPersonIds }
            ?: fallbackRhythmsFromLegacyBackup(people, logs)

        return NetworkBackup(
            version = version,
            contactTypes = contactTypes,
            waves = waves,
            people = people,
            rhythms = rhythms,
            logs = logs,
            hasExplicitRhythms = hasExplicitRhythms,
        )
    }

    private fun ContactType.toJson(): JSONObject = JSONObject()
        .put("key", key)
        .put("label", label)
        .put("isDefault", isDefault)
        .put("isActive", isActive)
        .put("sortOrder", sortOrder)

    private fun Wave.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("frequencyDays", frequencyDays)

    private fun Person.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("phoneNumber", phoneNumber)
        .put("normalizedPhoneNumber", normalizedPhoneNumber)
        .putNullable("contactLookupKey", contactLookupKey)
        .putNullable("waveId", waveId)
        .put("notes", notes)
        .put("tags", tags)
        .put("preferredContactTypeKey", preferredContactTypeKey)
        .putNullable("customFrequencyDays", customFrequencyDays)
        .put("memoryNotes", memoryNotes)
        .put("nextConversationHint", nextConversationHint)
        .put("importantDateLabel", importantDateLabel)
        .putNullable("importantDateMillis", importantDateMillis)
        .put("reminderEnabled", reminderEnabled)
        .put("addedDate", addedDate)
        .put("lastInteractionDate", lastInteractionDate)
        .putNullable("lastCallLogSyncDate", lastCallLogSyncDate)
        .putNullable("snoozedUntilDate", snoozedUntilDate)

    private fun PersonContactRhythm.toJson(): JSONObject = JSONObject()
        .put("personId", personId)
        .put("contactTypeKey", contactTypeKey)
        .put("isActive", isActive)
        .putNullable("customFrequencyDays", customFrequencyDays)
        .putNullable("lastInteractionDate", lastInteractionDate)
        .putNullable("snoozedUntilDate", snoozedUntilDate)

    private fun InteractionLog.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("personId", personId)
        .put("timestamp", timestamp)
        .put("type", type)
        .put("note", note)

    private fun JSONObject.toContactType(): ContactType = ContactType(
        key = getString("key"),
        label = getString("label"),
        isDefault = optBoolean("isDefault", false),
        isActive = optBoolean("isActive", true),
        sortOrder = optInt("sortOrder", 0),
    )

    private fun JSONObject.toWave(): Wave = Wave(
        id = getInt("id"),
        name = getString("name"),
        frequencyDays = getInt("frequencyDays").coerceAtLeast(1),
    )

    private fun JSONObject.toPerson(fallbackNowMillis: Long): Person {
        val phoneNumber = optString("phoneNumber", "")
        return Person(
            id = getInt("id"),
            name = getString("name"),
            phoneNumber = phoneNumber,
            normalizedPhoneNumber = optString("normalizedPhoneNumber")
                .ifBlank { PhoneNumberNormalizer.normalize(phoneNumber) },
            contactLookupKey = optNullableString("contactLookupKey"),
            waveId = optNullableInt("waveId"),
            notes = optString("notes"),
            tags = optString("tags"),
            preferredContactTypeKey = optString("preferredContactTypeKey", DefaultContactTypes.CALL)
                .ifBlank { DefaultContactTypes.CALL },
            customFrequencyDays = optNullableInt("customFrequencyDays")?.takeIf { it > 0 },
            memoryNotes = optString("memoryNotes"),
            nextConversationHint = optString("nextConversationHint"),
            importantDateLabel = optString("importantDateLabel"),
            importantDateMillis = optNullableLong("importantDateMillis"),
            reminderEnabled = optBoolean("reminderEnabled", true),
            addedDate = optNullableLong("addedDate") ?: fallbackNowMillis,
            lastInteractionDate = optNullableLong("lastInteractionDate") ?: fallbackNowMillis,
            lastCallLogSyncDate = optNullableLong("lastCallLogSyncDate"),
            snoozedUntilDate = optNullableLong("snoozedUntilDate"),
        )
    }

    private fun JSONObject.toPersonContactRhythm(): PersonContactRhythm = PersonContactRhythm(
        personId = getInt("personId"),
        contactTypeKey = getString("contactTypeKey"),
        isActive = optBoolean("isActive", true),
        customFrequencyDays = optNullableInt("customFrequencyDays")?.takeIf { it > 0 },
        lastInteractionDate = optNullableLong("lastInteractionDate"),
        snoozedUntilDate = optNullableLong("snoozedUntilDate"),
    )

    private fun JSONObject.toInteractionLog(): InteractionLog = InteractionLog(
        id = getInt("id"),
        personId = getInt("personId"),
        timestamp = getLong("timestamp"),
        type = getString("type"),
        note = optString("note"),
    )

    private fun fallbackRhythmsFromLegacyBackup(
        people: List<Person>,
        logs: List<InteractionLog>,
    ): List<PersonContactRhythm> {
        val peopleById = people.associateBy { it.id }
        val rhythmsByKey = linkedMapOf<Pair<Int, String>, PersonContactRhythm>()

        people.forEach { person ->
            rhythmsByKey[person.id to person.preferredContactTypeKey] = PersonContactRhythm(
                personId = person.id,
                contactTypeKey = person.preferredContactTypeKey,
                isActive = true,
                customFrequencyDays = person.customFrequencyDays,
                lastInteractionDate = person.lastInteractionDate,
                snoozedUntilDate = person.snoozedUntilDate,
            )
        }

        logs.groupBy { it.personId to it.type }.forEach { (key, typedLogs) ->
            val person = peopleById[key.first] ?: return@forEach
            rhythmsByKey[key] = PersonContactRhythm(
                personId = key.first,
                contactTypeKey = key.second,
                isActive = true,
                customFrequencyDays = if (key.second == person.preferredContactTypeKey) person.customFrequencyDays else null,
                lastInteractionDate = typedLogs.maxOfOrNull { it.timestamp },
                snoozedUntilDate = if (key.second == person.preferredContactTypeKey) person.snoozedUntilDate else null,
            )
        }

        return rhythmsByKey.values.toList()
    }

    private fun <T> JSONArray.mapObjects(mapper: (JSONObject) -> T): List<T> {
        return (0 until length()).map { index -> mapper(getJSONObject(index)) }
    }

    private fun JSONObject.putNullable(name: String, value: Any?): JSONObject {
        return put(name, value ?: JSONObject.NULL)
    }

    private fun JSONObject.optNullableString(name: String): String? {
        if (!has(name) || isNull(name)) return null
        return optString(name).takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optNullableInt(name: String): Int? {
        if (!has(name) || isNull(name)) return null
        val value = opt(name)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun JSONObject.optNullableLong(name: String): Long? {
        if (!has(name) || isNull(name)) return null
        val value = opt(name)
        return when (value) {
            is Number -> value.toLong()
            is String -> value.trim().toLongOrNull()
            else -> null
        }
    }
}

data class NetworkBackup(
    val version: Int = 3,
    val contactTypes: List<ContactType>,
    val waves: List<Wave>,
    val people: List<Person>,
    val rhythms: List<PersonContactRhythm>,
    val logs: List<InteractionLog>,
    val hasExplicitRhythms: Boolean = true,
)
