package com.barisdincer.circlekeep.data.presentation

import com.barisdincer.circlekeep.data.ContactReminderCalculator
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.data.DAY_MILLIS
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.LocalCalendarMath
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.Wave

data class ReportsSummary(
    val peopleCount: Int,
    val totalInteractionCount: Int,
    val recentInteractionCount: Int,
    val reachedPeopleCount: Int,
    val rhythmRows: List<ReportMetricRow>,
    val freshnessRows: List<ReportMetricRow>,
    val contactTypeRows: List<ReportMetricRow>,
    val groupRows: List<ReportMetricRow>,
) {
    val recentCoverage: Float = ratio(reachedPeopleCount, peopleCount)
    val waitingCount: Int = rhythmRows
        .filter { it.key == "overdue" || it.key == "today" }
        .sumOf { it.count }
}

data class ReportMetricRow(
    val key: String,
    val label: String,
    val count: Int,
    val progress: Float,
    val waveId: Int? = null,
)

fun buildReportsSummary(
    people: List<Person>,
    waves: List<Wave>,
    rhythms: List<PersonContactRhythm>,
    contactTypes: List<ContactType>,
    interactions: List<InteractionLog>,
    currentTimeMillis: Long = System.currentTimeMillis(),
    utcOffsetMillis: Long = 0L,
): ReportsSummary {
    val activeKeys = contactTypes
        .takeIf { it.isNotEmpty() }
        ?.filter { it.isActive }
        ?.map { it.key }
        ?.toSet()

    val todayStart = LocalCalendarMath.dayStartMillis(currentTimeMillis, utcOffsetMillis)
    val last30Start = todayStart - 29L * DAY_MILLIS
    val existingPersonIds = people.map { it.id }.toSet()
    val recentInteractions = interactions.filter { it.timestamp in last30Start..currentTimeMillis }
    val reachedPeopleCount = recentInteractions
        .map { it.personId }
        .filter { it in existingPersonIds }
        .distinct()
        .size

    val due = ContactReminderCalculator.dueContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    )
    val upcoming = ContactReminderCalculator.nextContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
        limit = Int.MAX_VALUE,
    )
    val snoozed = ContactReminderCalculator.snoozedContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    )

    val rhythmRaw = listOf(
        Triple("overdue", "Geciken", due.count { it.daysOverdue > 0 }),
        Triple("today", "Bugün", due.count { it.daysOverdue == 0L }),
        Triple("upcoming", "Sıradaki", upcoming.size),
        Triple("snoozed", "Ertelenen", snoozed.size),
    )
    val rhythmTotal = rhythmRaw.sumOf { it.third }.coerceAtLeast(1)

    val freshnessRaw = listOf(
        Triple(
            "fresh_14",
            "Son 14 gün",
            people.count {
                LocalCalendarMath.calendarDaysBetween(it.lastInteractionDate, currentTimeMillis, utcOffsetMillis) <= 14
            },
        ),
        Triple(
            "fresh_30",
            "15–30 gün",
            people.count {
                LocalCalendarMath.calendarDaysBetween(it.lastInteractionDate, currentTimeMillis, utcOffsetMillis) in 15..30
            },
        ),
        Triple(
            "fresh_60",
            "31–60 gün",
            people.count {
                LocalCalendarMath.calendarDaysBetween(it.lastInteractionDate, currentTimeMillis, utcOffsetMillis) in 31..60
            },
        ),
        Triple(
            "fresh_old",
            "60+ gün",
            people.count {
                LocalCalendarMath.calendarDaysBetween(it.lastInteractionDate, currentTimeMillis, utcOffsetMillis) > 60
            },
        ),
    )
    val peopleTotal = people.size.coerceAtLeast(1)

    val allTypeCounts = interactions.groupingBy { it.type }.eachCount()
    val typeTotal = allTypeCounts.values.sum().coerceAtLeast(1)
    val topTypeCounts = allTypeCounts.toList()
        .sortedByDescending { it.second }
        .take(5)

    val groupRowsRaw = buildList {
        waves.forEach { wave ->
            add(
                ReportMetricRow(
                    key = "wave_${wave.id}",
                    label = wave.name,
                    count = people.count { it.waveId == wave.id },
                    progress = 0f,
                    waveId = wave.id,
                )
            )
        }
        val ungrouped = people.count { it.waveId == null }
        if (ungrouped > 0 || waves.isEmpty()) {
            add(
                ReportMetricRow(
                    key = "ungrouped",
                    label = "Grup yok",
                    count = ungrouped,
                    progress = 0f,
                    waveId = null,
                )
            )
        }
    }.sortedByDescending { it.count }.take(6)

    return ReportsSummary(
        peopleCount = people.size,
        totalInteractionCount = interactions.size,
        recentInteractionCount = recentInteractions.size,
        reachedPeopleCount = reachedPeopleCount,
        rhythmRows = rhythmRaw.map { (key, label, count) ->
            ReportMetricRow(key, label, count, ratio(count, rhythmTotal))
        },
        freshnessRows = freshnessRaw.map { (key, label, count) ->
            ReportMetricRow(key, label, count, ratio(count, peopleTotal))
        },
        contactTypeRows = topTypeCounts.map { (type, count) ->
            ReportMetricRow(type, ContactTypeLabelResolver.labelFor(type, contactTypes), count, ratio(count, typeTotal))
        },
        groupRows = groupRowsRaw.map { row ->
            row.copy(progress = ratio(row.count, peopleTotal))
        },
    )
}

private fun ratio(value: Int, total: Int): Float {
    return if (total <= 0) 0f else (value.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}
