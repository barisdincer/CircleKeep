package com.barisdincer.circlekeep.data.presentation

import com.barisdincer.circlekeep.data.ContactReminderCalculator
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.data.DueContact
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.Wave

data class DashboardPresentation(
    val overdueCount: Int = 0,
    val todayCount: Int = 0,
    val upcomingCount: Int = 0,
    val snoozedCount: Int = 0,
    val totalPeopleCount: Int = 0,
    val recentInteractionCount: Int = 0,
    val focusContacts: List<DashboardContactItem> = emptyList(),
    val upcomingContacts: List<DashboardContactItem> = emptyList(),
    val snoozedContacts: List<DashboardContactItem> = emptyList(),
    val nextContact: DashboardContactItem? = null,
) {
    val waitingCount: Int = overdueCount + todayCount
    val isCalm: Boolean = waitingCount == 0
}

data class DashboardContactItem(
    val personId: Int,
    val personName: String,
    val phoneNumber: String = "",
    val nextConversationHint: String = "",
    val waveId: Int? = null,
    val waveName: String?,
    val contactTypeKey: String,
    val contactTypeLabel: String,
    val effectiveFrequencyDays: Int,
    val lastInteractionDate: Long = 0L,
    val daysSinceLastInteraction: Long,
    val daysOverdue: Long,
    val isDue: Boolean = false,
    val snoozedUntilDate: Long? = null,
)

fun buildDashboardPresentation(
    people: List<Person>,
    waves: List<Wave>,
    rhythms: List<PersonContactRhythm>,
    contactTypes: List<ContactType>,
    interactions: List<InteractionLog>,
    currentTimeMillis: Long = System.currentTimeMillis(),
    utcOffsetMillis: Long = 0L,
): DashboardPresentation {
    val activeKeys = contactTypes
        .takeIf { it.isNotEmpty() }
        ?.filter { it.isActive }
        ?.map { it.key }
        ?.toSet()

    val due = ContactReminderCalculator.dueContacts(
        people = people,
        waves = waves,
        rhythms = rhythms,
        activeContactTypeKeys = activeKeys,
        currentTimeMillis = currentTimeMillis,
        utcOffsetMillis = utcOffsetMillis,
    )
    val allUpcoming = ContactReminderCalculator.nextContacts(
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

    val focusItems = due.map { it.toDashboardItem(contactTypes, isDue = true) }
    val upcomingItems = allUpcoming.take(10).map { it.toDashboardItem(contactTypes, isDue = false) }
    val snoozedItems = snoozed.map { it.toDashboardItem(contactTypes, isDue = false) }

    return DashboardPresentation(
        overdueCount = due.count { it.daysOverdue > 0 },
        todayCount = due.count { it.daysOverdue == 0L },
        upcomingCount = allUpcoming.size,
        snoozedCount = snoozed.size,
        totalPeopleCount = people.size,
        recentInteractionCount = interactions.size,
        focusContacts = focusItems,
        upcomingContacts = upcomingItems,
        snoozedContacts = snoozedItems,
        nextContact = upcomingItems.firstOrNull(),
    )
}

private fun DueContact.toDashboardItem(
    contactTypes: List<ContactType>,
    isDue: Boolean,
): DashboardContactItem = DashboardContactItem(
    personId = person.id,
    personName = person.name,
    phoneNumber = person.phoneNumber,
    nextConversationHint = person.nextConversationHint,
    waveId = wave?.id,
    waveName = wave?.name,
    contactTypeKey = contactTypeKey,
    contactTypeLabel = ContactTypeLabelResolver.labelFor(contactTypeKey, contactTypes),
    effectiveFrequencyDays = effectiveFrequencyDays,
    lastInteractionDate = lastInteractionDate,
    daysSinceLastInteraction = daysSinceLastInteraction,
    daysOverdue = daysOverdue,
    isDue = isDue,
    snoozedUntilDate = snoozedUntilDate,
)
