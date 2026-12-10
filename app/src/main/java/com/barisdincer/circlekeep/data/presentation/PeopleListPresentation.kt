package com.barisdincer.circlekeep.data.presentation

import com.barisdincer.circlekeep.data.ContactReminderCalculator
import com.barisdincer.circlekeep.data.LocalCalendarMath
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.data.toTurkishLowercase
import com.barisdincer.circlekeep.data.turkishSortKey

enum class PeopleListView {
    ALL,
    OVERDUE,
    UPCOMING,
    UNTAGGED,
}

enum class PeopleListSort {
    NAME,
    LAST_CONTACT,
    STATUS,
}

data class PeopleListQuery(
    val searchTerm: String = "",
    val view: PeopleListView = PeopleListView.ALL,
    val tag: String? = null,
    val waveId: Int? = null,
    val sort: PeopleListSort = PeopleListSort.NAME,
)

data class PeopleListItem(
    val person: Person,
    val wave: Wave?,
    val daysSinceLastInteraction: Long,
    val daysOverdue: Long?,
    val daysUntilDue: Long?,
    val isSnoozed: Boolean = false,
) {
    val isOverdue: Boolean = (daysOverdue ?: 0L) > 0
    val isDueToday: Boolean = daysOverdue == 0L
    val isUpcoming: Boolean = daysUntilDue != null && daysUntilDue in 1..7
    val hasTags: Boolean = person.tags.splitTags().isNotEmpty()
}

fun buildPeopleListItems(
    people: List<Person>,
    waves: List<Wave>,
    rhythms: List<PersonContactRhythm>,
    query: PeopleListQuery,
    activeContactTypeKeys: Set<String>? = null,
    currentTimeMillis: Long = System.currentTimeMillis(),
    utcOffsetMillis: Long = 0L,
): List<PeopleListItem> {
    val wavesById = waves.associateBy { it.id }
    val dueByPerson = ContactReminderCalculator.dueContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    ).groupBy { it.person.id }
    val upcomingByPerson = ContactReminderCalculator.upcomingContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    ).groupBy { it.person.id }
    val snoozedPersonIds = ContactReminderCalculator.snoozedContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    ).map { it.person.id }.toSet()

    val normalizedQueryTag = query.tag?.trim()?.toTurkishLowercase()

    val items = people.map { person ->
        val dueContacts = dueByPerson[person.id].orEmpty()
        val upcomingContacts = upcomingByPerson[person.id].orEmpty()
        val daysSince = LocalCalendarMath.calendarDaysBetween(
            startMillis = person.lastInteractionDate,
            endMillis = currentTimeMillis,
            utcOffsetMillis = utcOffsetMillis,
        )
        PeopleListItem(
            person = person,
            wave = person.waveId?.let { wavesById[it] },
            daysSinceLastInteraction = daysSince,
            daysOverdue = dueContacts.maxOfOrNull { it.daysOverdue },
            daysUntilDue = upcomingContacts.minOfOrNull { -it.daysOverdue },
            isSnoozed = dueContacts.isEmpty() && person.id in snoozedPersonIds,
        )
    }

    return items
        .filter { it.matchesSearch(query.searchTerm) }
        .filter { item ->
            normalizedQueryTag == null ||
                item.person.tags.splitTags().any { it.toTurkishLowercase() == normalizedQueryTag }
        }
        .filter { item -> query.waveId?.let { item.person.waveId == it } ?: true }
        .filter { item ->
            when (query.view) {
                PeopleListView.ALL -> true
                PeopleListView.OVERDUE -> item.isOverdue || item.isDueToday
                PeopleListView.UPCOMING -> item.isUpcoming
                PeopleListView.UNTAGGED -> !item.hasTags
            }
        }
        .sort(query.sort)
}

fun String.splitTags(): List<String> {
    val seen = linkedSetOf<String>()
    val result = mutableListOf<String>()
    split(",").forEach { raw ->
        val trimmed = raw.trim()
        if (trimmed.isNotEmpty() && seen.add(trimmed.toTurkishLowercase())) {
            result.add(trimmed)
        }
    }
    return result
}

fun extractUniqueTags(people: List<Person>): List<String> {
    val seen = linkedMapOf<String, String>()
    people.forEach { person ->
        person.tags.splitTags().forEach { tag ->
            seen.putIfAbsent(tag.toTurkishLowercase(), tag)
        }
    }
    return seen.values.sortedByTurkish { it }
}

private fun PeopleListItem.matchesSearch(searchTerm: String): Boolean {
    val query = searchTerm.trim()
    if (query.isEmpty()) return true
    return listOf(
        person.name,
        person.phoneNumber,
        person.notes,
        person.memoryNotes,
        person.nextConversationHint,
        person.tags,
        wave?.name.orEmpty(),
    ).any { it.containsTurkishIgnoreCase(query) }
}

private fun List<PeopleListItem>.sort(sort: PeopleListSort): List<PeopleListItem> {
    return when (sort) {
        PeopleListSort.NAME -> sortedByTurkish { it.person.name }
        PeopleListSort.LAST_CONTACT -> sortedWith(
            compareByDescending<PeopleListItem> { it.person.lastInteractionDate }
                .thenBy { turkishSortKey(it.person.name) }
        )
        PeopleListSort.STATUS -> sortedWith(
            compareByDescending<PeopleListItem> { it.daysOverdue ?: Long.MIN_VALUE }
                .thenBy { it.daysUntilDue ?: Long.MAX_VALUE }
                .thenBy { turkishSortKey(it.person.name) }
        )
    }
}
