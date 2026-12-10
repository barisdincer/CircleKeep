package com.barisdincer.circlekeep.data

data class DueContact(
    val person: Person,
    val wave: Wave?,
    val contactTypeKey: String,
    val effectiveFrequencyDays: Int,
    val lastInteractionDate: Long,
    val daysSinceLastInteraction: Long,
    val daysOverdue: Long,
    val snoozedUntilDate: Long? = null,
)

object ContactReminderCalculator {
    fun dueContacts(
        people: List<Person>,
        waves: List<Wave>,
        rhythms: List<PersonContactRhythm> = emptyList(),
        activeContactTypeKeys: Set<String>? = null,
        currentTimeMillis: Long = System.currentTimeMillis(),
        utcOffsetMillis: Long = 0L,
    ): List<DueContact> {
        val wavesById = waves.associateBy { it.id }
        val rhythmsByPerson = rhythms.groupBy { it.personId }

        return people.flatMap { person ->
            if (!person.reminderEnabled) return@flatMap emptyList()

            val wave = person.waveId?.let { wavesById[it] }
            val fallbackFrequency = fallbackFrequencyFor(person, wave)
            contactRhythmsFor(person, rhythmsByPerson[person.id].orEmpty(), activeContactTypeKeys)
                .mapNotNull { rhythm ->
                    val effectiveFrequencyDays = rhythm.customFrequencyDays?.takeIf { it > 0 }
                        ?: fallbackFrequency
                        ?: return@mapNotNull null

                    val snoozedUntil = effectiveSnoozeUntil(person, rhythm)
                    if ((snoozedUntil ?: 0L) > currentTimeMillis) return@mapNotNull null

                    val lastInteractionDate = rhythm.lastInteractionDate ?: person.lastInteractionDate
                    val daysSince = LocalCalendarMath.calendarDaysBetween(
                        startMillis = lastInteractionDate,
                        endMillis = currentTimeMillis,
                        utcOffsetMillis = utcOffsetMillis,
                    )
                    val daysOverdue = daysSince - effectiveFrequencyDays
                    if (daysOverdue < 0) return@mapNotNull null

                    DueContact(
                        person = person,
                        wave = wave,
                        contactTypeKey = rhythm.contactTypeKey,
                        effectiveFrequencyDays = effectiveFrequencyDays,
                        lastInteractionDate = lastInteractionDate,
                        daysSinceLastInteraction = daysSince,
                        daysOverdue = daysOverdue,
                        snoozedUntilDate = null,
                    )
                }
        }.sortedWith(
            compareByDescending<DueContact> { it.daysOverdue }
                .thenBy { it.lastInteractionDate }
                .thenBy { turkishSortKey(it.person.name) }
                .thenBy { it.contactTypeKey }
        )
    }

    fun upcomingContacts(
        people: List<Person>,
        waves: List<Wave>,
        rhythms: List<PersonContactRhythm> = emptyList(),
        activeContactTypeKeys: Set<String>? = null,
        withinDays: Int = 7,
        currentTimeMillis: Long = System.currentTimeMillis(),
        utcOffsetMillis: Long = 0L,
    ): List<DueContact> {
        return nextContacts(
            people = people,
            waves = waves,
            rhythms = rhythms,
            activeContactTypeKeys = activeContactTypeKeys,
            currentTimeMillis = currentTimeMillis,
            utcOffsetMillis = utcOffsetMillis,
            limit = Int.MAX_VALUE,
        ).filter { -it.daysOverdue in 1..withinDays }
    }

    fun nextContacts(
        people: List<Person>,
        waves: List<Wave>,
        rhythms: List<PersonContactRhythm> = emptyList(),
        activeContactTypeKeys: Set<String>? = null,
        currentTimeMillis: Long = System.currentTimeMillis(),
        utcOffsetMillis: Long = 0L,
        limit: Int = 10,
    ): List<DueContact> {
        val wavesById = waves.associateBy { it.id }
        val rhythmsByPerson = rhythms.groupBy { it.personId }

        return people.flatMap { person ->
            if (!person.reminderEnabled) return@flatMap emptyList()

            val wave = person.waveId?.let { wavesById[it] }
            val fallbackFrequency = fallbackFrequencyFor(person, wave)
            contactRhythmsFor(person, rhythmsByPerson[person.id].orEmpty(), activeContactTypeKeys)
                .mapNotNull { rhythm ->
                    val effectiveFrequencyDays = rhythm.customFrequencyDays?.takeIf { it > 0 }
                        ?: fallbackFrequency
                        ?: return@mapNotNull null

                    val snoozedUntil = effectiveSnoozeUntil(person, rhythm)
                    if ((snoozedUntil ?: 0L) > currentTimeMillis) return@mapNotNull null

                    val lastInteractionDate = rhythm.lastInteractionDate ?: person.lastInteractionDate
                    val daysSince = LocalCalendarMath.calendarDaysBetween(
                        startMillis = lastInteractionDate,
                        endMillis = currentTimeMillis,
                        utcOffsetMillis = utcOffsetMillis,
                    )
                    val daysUntilDue = effectiveFrequencyDays - daysSince
                    if (daysUntilDue <= 0) return@mapNotNull null

                    DueContact(
                        person = person,
                        wave = wave,
                        contactTypeKey = rhythm.contactTypeKey,
                        effectiveFrequencyDays = effectiveFrequencyDays,
                        lastInteractionDate = lastInteractionDate,
                        daysSinceLastInteraction = daysSince,
                        daysOverdue = -daysUntilDue,
                    )
                }
        }.sortedWith(
            compareBy<DueContact> { -it.daysOverdue }
                .thenBy { turkishSortKey(it.person.name) }
                .thenBy { it.contactTypeKey }
        ).take(limit.coerceAtLeast(0))
    }

    fun snoozedContacts(
        people: List<Person>,
        waves: List<Wave>,
        rhythms: List<PersonContactRhythm> = emptyList(),
        activeContactTypeKeys: Set<String>? = null,
        currentTimeMillis: Long = System.currentTimeMillis(),
        utcOffsetMillis: Long = 0L,
    ): List<DueContact> {
        val wavesById = waves.associateBy { it.id }
        val rhythmsByPerson = rhythms.groupBy { it.personId }

        return people.flatMap { person ->
            if (!person.reminderEnabled) return@flatMap emptyList()

            val wave = person.waveId?.let { wavesById[it] }
            val fallbackFrequency = fallbackFrequencyFor(person, wave)
            contactRhythmsFor(person, rhythmsByPerson[person.id].orEmpty(), activeContactTypeKeys)
                .mapNotNull { rhythm ->
                    val effectiveFrequencyDays = rhythm.customFrequencyDays?.takeIf { it > 0 }
                        ?: fallbackFrequency
                        ?: return@mapNotNull null

                    val snoozedUntil = effectiveSnoozeUntil(person, rhythm)
                    if (snoozedUntil == null || snoozedUntil <= currentTimeMillis) return@mapNotNull null

                    val lastInteractionDate = rhythm.lastInteractionDate ?: person.lastInteractionDate
                    val daysSince = LocalCalendarMath.calendarDaysBetween(
                        startMillis = lastInteractionDate,
                        endMillis = currentTimeMillis,
                        utcOffsetMillis = utcOffsetMillis,
                    )
                    DueContact(
                        person = person,
                        wave = wave,
                        contactTypeKey = rhythm.contactTypeKey,
                        effectiveFrequencyDays = effectiveFrequencyDays,
                        lastInteractionDate = lastInteractionDate,
                        daysSinceLastInteraction = daysSince,
                        daysOverdue = 0,
                        snoozedUntilDate = snoozedUntil,
                    )
                }
        }.sortedWith(
            compareBy<DueContact> { it.snoozedUntilDate ?: Long.MAX_VALUE }
                .thenBy { turkishSortKey(it.person.name) }
                .thenBy { it.contactTypeKey }
        )
    }

    private fun fallbackFrequencyFor(person: Person, wave: Wave?): Int? {
        return person.customFrequencyDays?.takeIf { it > 0 }
            ?: wave?.frequencyDays?.takeIf { it > 0 }
    }

    private fun effectiveSnoozeUntil(person: Person, rhythm: PersonContactRhythm): Long? {
        return rhythm.snoozedUntilDate ?: person.snoozedUntilDate
    }

    private fun contactRhythmsFor(
        person: Person,
        personRhythms: List<PersonContactRhythm>,
        activeContactTypeKeys: Set<String>?,
    ): List<PersonContactRhythm> {
        val resolved = if (personRhythms.isNotEmpty()) {
            personRhythms.filter { it.isActive }.distinctBy { it.contactTypeKey }
        } else {
            listOf(
                PersonContactRhythm(
                    personId = person.id,
                    contactTypeKey = person.preferredContactTypeKey,
                    isActive = true,
                    customFrequencyDays = person.customFrequencyDays,
                    lastInteractionDate = person.lastInteractionDate,
                    snoozedUntilDate = person.snoozedUntilDate,
                )
            )
        }
        return if (activeContactTypeKeys == null) {
            resolved
        } else {
            resolved.filter { it.contactTypeKey in activeContactTypeKeys }
        }
    }
}
