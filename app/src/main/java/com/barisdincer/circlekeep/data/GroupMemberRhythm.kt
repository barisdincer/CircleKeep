package com.barisdincer.circlekeep.data

data class GroupMemberRhythm(
    val effectiveFrequencyDays: Int,
    val daysSinceLastInteraction: Long,
    val daysUntilDue: Long,
    val isReminderEnabled: Boolean = true,
    val isSnoozed: Boolean = false,
) {
    val isOverdue: Boolean = isReminderEnabled && !isSnoozed && daysUntilDue < 0
    val isDueToday: Boolean = isReminderEnabled && !isSnoozed && daysUntilDue == 0L
    val needsAttention: Boolean = isOverdue || isDueToday
}

fun groupMemberRhythm(
    person: Person,
    wave: Wave,
    nowMillis: Long = System.currentTimeMillis(),
    rhythms: List<PersonContactRhythm> = emptyList(),
    activeContactTypeKeys: Set<String>? = null,
    utcOffsetMillis: Long = 0L,
): GroupMemberRhythm {
    val fallbackFrequency = person.customFrequencyDays?.takeIf { it > 0 }
        ?: wave.frequencyDays.takeIf { it > 0 }
        ?: 1

    if (!person.reminderEnabled) {
        val daysSince = LocalCalendarMath.calendarDaysBetween(
            startMillis = person.lastInteractionDate,
            endMillis = nowMillis,
            utcOffsetMillis = utcOffsetMillis,
        )
        return GroupMemberRhythm(
            effectiveFrequencyDays = fallbackFrequency,
            daysSinceLastInteraction = daysSince,
            daysUntilDue = fallbackFrequency - daysSince,
            isReminderEnabled = false,
            isSnoozed = false,
        )
    }

    val due = ContactReminderCalculator.dueContacts(
        people = listOf(person),
        waves = listOf(wave),
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = nowMillis,
        utcOffsetMillis = utcOffsetMillis,
    )
    if (due.isNotEmpty()) {
        val mostUrgent = due.first()
        return GroupMemberRhythm(
            effectiveFrequencyDays = mostUrgent.effectiveFrequencyDays,
            daysSinceLastInteraction = mostUrgent.daysSinceLastInteraction,
            daysUntilDue = -mostUrgent.daysOverdue,
            isReminderEnabled = true,
            isSnoozed = false,
        )
    }

    val next = ContactReminderCalculator.nextContacts(
        people = listOf(person),
        waves = listOf(wave),
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = nowMillis,
        utcOffsetMillis = utcOffsetMillis,
        limit = 1,
    )
    if (next.isNotEmpty()) {
        val nearest = next.first()
        return GroupMemberRhythm(
            effectiveFrequencyDays = nearest.effectiveFrequencyDays,
            daysSinceLastInteraction = nearest.daysSinceLastInteraction,
            daysUntilDue = -nearest.daysOverdue,
            isReminderEnabled = true,
            isSnoozed = false,
        )
    }

    val snoozed = ContactReminderCalculator.snoozedContacts(
        people = listOf(person),
        waves = listOf(wave),
        rhythms = rhythms,
        activeContactTypeKeys = activeContactTypeKeys,
        currentTimeMillis = nowMillis,
        utcOffsetMillis = utcOffsetMillis,
    )
    val daysSince = LocalCalendarMath.calendarDaysBetween(
        startMillis = person.lastInteractionDate,
        endMillis = nowMillis,
        utcOffsetMillis = utcOffsetMillis,
    )
    return GroupMemberRhythm(
        effectiveFrequencyDays = snoozed.firstOrNull()?.effectiveFrequencyDays ?: fallbackFrequency,
        daysSinceLastInteraction = daysSince,
        daysUntilDue = fallbackFrequency - daysSince,
        isReminderEnabled = true,
        isSnoozed = snoozed.isNotEmpty(),
    )
}

fun GroupMemberRhythm.statusLabel(): String {
    return when {
        !isReminderEnabled -> "Hatırlatma kapalı"
        isSnoozed -> "Ertelendi"
        isOverdue -> "${-daysUntilDue} gün gecikti"
        isDueToday -> "Bugün"
        else -> "$daysUntilDue gün kaldı"
    }
}
