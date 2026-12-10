package com.barisdincer.circlekeep.data.presentation

import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.data.DAY_MILLIS
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.LocalCalendarMath
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish

private const val BATCH_WINDOW_MILLIS = 60_000L

enum class InteractionLogView {
    ALL,
    LAST_30_DAYS,
    CALLS,
    MESSAGES,
    MEETINGS,
}

data class InteractionLogQuery(
    val searchTerm: String = "",
    val view: InteractionLogView = InteractionLogView.ALL,
    val contactTypeKey: String? = null,
    val waveId: Int? = null,
    val startMillis: Long? = null,
    val endMillis: Long? = null,
)

data class InteractionLogPresentation(
    val totalRecordCount: Int,
    val filteredRecordCount: Int,
    val eventCount: Int,
    val events: List<InteractionLogEvent>,
)

data class InteractionLogEvent(
    val logs: List<InteractionLog>,
    val timestamp: Long,
    val type: String,
    val typeLabel: String,
    val note: String,
    val personIds: List<Int>,
    val participantNames: List<String>,
    val waveNames: List<String>,
) {
    val ids: List<Int> = logs.map { it.id }
    val participantCount: Int = personIds.size
}

fun buildInteractionLogPresentation(
    logs: List<InteractionLog>,
    people: List<Person>,
    waves: List<Wave>,
    contactTypes: List<ContactType>,
    query: InteractionLogQuery,
    currentTimeMillis: Long = System.currentTimeMillis(),
    utcOffsetMillis: Long = 0L,
): InteractionLogPresentation {
    val peopleById = people.associateBy { it.id }
    val wavesById = waves.associateBy { it.id }
    val last30Start = LocalCalendarMath.dayStartMillis(currentTimeMillis, utcOffsetMillis) - 29L * DAY_MILLIS

    val filteredLogs = logs.filter { log ->
        val person = peopleById[log.personId]
        val wave = person?.waveId?.let { wavesById[it] }
        val typeLabel = ContactTypeLabelResolver.labelFor(log.type, contactTypes)
        log.matchesView(query.view, last30Start, currentTimeMillis) &&
            query.contactTypeKey?.let { log.type == it } != false &&
            query.waveId?.let { person?.waveId == it } != false &&
            query.startMillis?.let { log.timestamp >= it } != false &&
            query.endMillis?.let { log.timestamp <= it } != false &&
            log.matchesSearch(query.searchTerm, person, wave, typeLabel)
    }

    val events = groupLogsIntoEvents(
        logs = filteredLogs,
        peopleById = peopleById,
        wavesById = wavesById,
        contactTypes = contactTypes,
        utcOffsetMillis = utcOffsetMillis,
    )

    return InteractionLogPresentation(
        totalRecordCount = logs.size,
        filteredRecordCount = filteredLogs.size,
        eventCount = events.size,
        events = events,
    )
}

fun groupLogsIntoEvents(
    logs: List<InteractionLog>,
    peopleById: Map<Int, Person>,
    wavesById: Map<Int, Wave>,
    contactTypes: List<ContactType>,
    utcOffsetMillis: Long = 0L,
): List<InteractionLogEvent> {
    if (logs.isEmpty()) return emptyList()

    val grouped = linkedMapOf<EventGroupKey, MutableList<InteractionLog>>()
    logs.sortedByDescending { it.timestamp }.forEach { log ->
        val trimmedNote = log.note.trim()
        val dayIndex = LocalCalendarMath.dayIndex(log.timestamp, utcOffsetMillis)
        val key = if (trimmedNote.isNotEmpty()) {
            // Same local day + type + shared non-empty note belong to the same event.
            EventGroupKey(dayIndex = dayIndex, type = log.type, note = trimmedNote, batchBucket = null)
        } else {
            // Blank-note logs only merge if logged together in the same batch (e.g. group touch),
            // never merging unrelated phone calls made hours apart on the same day.
            EventGroupKey(
                dayIndex = dayIndex,
                type = log.type,
                note = "",
                batchBucket = log.timestamp.floorDiv(BATCH_WINDOW_MILLIS),
            )
        }
        grouped.getOrPut(key) { mutableListOf() }.add(log)
    }

    return grouped.map { (key, groupedLogs) ->
        val sortedLogs = groupedLogs.sortedBy { it.personId }
        val distinctPersonIds = sortedLogs.map { it.personId }.distinct()
        val participants = distinctPersonIds
            .mapNotNull { peopleById[it] }
            .sortedByTurkish { it.name }
        InteractionLogEvent(
            logs = sortedLogs,
            timestamp = sortedLogs.maxOf { it.timestamp },
            type = key.type,
            typeLabel = ContactTypeLabelResolver.labelFor(key.type, contactTypes),
            note = key.note,
            personIds = distinctPersonIds,
            participantNames = participants.map { it.name },
            waveNames = participants
                .map { person -> person.waveId?.let { wavesById[it]?.name } ?: "Grup yok" }
                .distinct(),
        )
    }.sortedWith(
        compareByDescending<InteractionLogEvent> { it.timestamp }
            .thenByDescending { it.ids.maxOrNull() ?: 0 }
    )
}

private data class EventGroupKey(
    val dayIndex: Long,
    val type: String,
    val note: String,
    val batchBucket: Long?,
)

private fun InteractionLog.matchesView(
    view: InteractionLogView,
    last30Start: Long,
    currentTimeMillis: Long,
): Boolean = when (view) {
    InteractionLogView.ALL -> true
    InteractionLogView.LAST_30_DAYS -> timestamp in last30Start..currentTimeMillis
    InteractionLogView.CALLS -> type == DefaultContactTypes.CALL
    InteractionLogView.MESSAGES -> type == DefaultContactTypes.MESSAGE
    InteractionLogView.MEETINGS -> type == DefaultContactTypes.MEETING
}

private fun InteractionLog.matchesSearch(
    searchTerm: String,
    person: Person?,
    wave: Wave?,
    typeLabel: String,
): Boolean {
    val query = searchTerm.trim()
    if (query.isEmpty()) return true
    return listOf(
        person?.name.orEmpty(),
        person?.phoneNumber.orEmpty(),
        person?.tags.orEmpty(),
        wave?.name.orEmpty(),
        note,
        type,
        typeLabel,
    ).any { it.containsTurkishIgnoreCase(query) }
}
