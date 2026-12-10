package com.barisdincer.circlekeep

import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.presentation.InteractionLogQuery
import com.barisdincer.circlekeep.data.presentation.InteractionLogView
import com.barisdincer.circlekeep.data.presentation.PeopleListQuery
import com.barisdincer.circlekeep.data.presentation.PeopleListView
import com.barisdincer.circlekeep.data.presentation.buildDashboardPresentation
import com.barisdincer.circlekeep.data.presentation.buildInteractionLogPresentation
import com.barisdincer.circlekeep.data.presentation.buildPeopleListItems
import com.barisdincer.circlekeep.data.presentation.buildReportsSummary
import com.barisdincer.circlekeep.data.presentation.extractUniqueTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

class PresentationDomainTest {
    @Test
    fun `people query filters waiting upcoming untagged and Turkish search`() {
        val now = 100L * DAY_MILLIS
        val close = Wave(id = 1, name = "Yakınlar", frequencyDays = 7)
        val people = listOf(
            Person(id = 1, name = "İrem", phoneNumber = "1", waveId = close.id, tags = "Okul, aile", lastInteractionDate = now - 10L * DAY_MILLIS),
            Person(id = 2, name = "Mehmet", phoneNumber = "2", waveId = close.id, tags = "", lastInteractionDate = now - 4L * DAY_MILLIS),
            Person(id = 3, name = "Işıl", phoneNumber = "3", waveId = close.id, tags = "Aile", lastInteractionDate = now - 1L * DAY_MILLIS),
        )

        val waiting = buildPeopleListItems(people, listOf(close), emptyList(), PeopleListQuery(view = PeopleListView.OVERDUE), currentTimeMillis = now)
        val upcoming = buildPeopleListItems(people, listOf(close), emptyList(), PeopleListQuery(view = PeopleListView.UPCOMING), currentTimeMillis = now)
        val untagged = buildPeopleListItems(people, listOf(close), emptyList(), PeopleListQuery(view = PeopleListView.UNTAGGED), currentTimeMillis = now)
        val turkishSearch = buildPeopleListItems(people, listOf(close), emptyList(), PeopleListQuery(searchTerm = "irem"), currentTimeMillis = now)
        val tagSearch = buildPeopleListItems(people, listOf(close), emptyList(), PeopleListQuery(tag = "aile"), currentTimeMillis = now)

        assertEquals(listOf("İrem"), waiting.map { it.person.name })
        assertEquals(listOf("Işıl", "Mehmet"), upcoming.map { it.person.name })
        assertEquals(listOf("Mehmet"), untagged.map { it.person.name })
        assertEquals(listOf("İrem"), turkishSearch.map { it.person.name })
        assertEquals(listOf("Işıl", "İrem"), tagSearch.map { it.person.name })
        assertEquals(listOf("aile", "Okul"), extractUniqueTags(people))
    }

    @Test
    fun `interaction log presentation groups shared events without merging unrelated blank-note calls`() {
        val now = 100L * DAY_MILLIS
        val hour = 60L * 60L * 1000L
        val wave = Wave(id = 1, name = "Arkadaşlar", frequencyDays = 21)
        val people = listOf(
            Person(id = 1, name = "Ayse", phoneNumber = "1", waveId = wave.id),
            Person(id = 2, name = "Mehmet", phoneNumber = "2", waveId = wave.id),
        )
        val logs = listOf(
            // Shared non-empty note on same day -> grouped
            InteractionLog(id = 1, personId = 1, timestamp = now, type = DefaultContactTypes.MEETING, note = "Kahve"),
            InteractionLog(id = 2, personId = 2, timestamp = now + 1_000L, type = DefaultContactTypes.MEETING, note = "Kahve"),
            // Unrelated blank-note calls hours apart -> stay separate!
            InteractionLog(id = 3, personId = 1, timestamp = now - 2 * hour, type = DefaultContactTypes.CALL, note = ""),
            InteractionLog(id = 4, personId = 2, timestamp = now - 5 * hour, type = DefaultContactTypes.CALL, note = ""),
        )

        val presentation = buildInteractionLogPresentation(
            logs = logs,
            people = people,
            waves = listOf(wave),
            contactTypes = emptyList(),
            query = InteractionLogQuery(view = InteractionLogView.ALL),
            currentTimeMillis = now,
        )

        assertEquals(4, presentation.filteredRecordCount)
        assertEquals(3, presentation.eventCount)
        assertEquals(now + 1_000L, presentation.events.first().timestamp)
    }

    @Test
    fun `dashboard presentation exposes full uncapped upcoming count`() {
        val now = 100L * DAY_MILLIS
        val wave = Wave(id = 1, name = "Yakınlar", frequencyDays = 30)
        val people = (1..15).map { idx ->
            Person(id = idx, name = "Kişi $idx", phoneNumber = "$idx", waveId = wave.id, lastInteractionDate = now - 2L * DAY_MILLIS)
        }

        val presentation = buildDashboardPresentation(
            people = people,
            waves = listOf(wave),
            rhythms = emptyList(),
            contactTypes = emptyList(),
            interactions = emptyList(),
            currentTimeMillis = now,
        )

        assertEquals(15, presentation.upcomingCount)
        assertEquals(10, presentation.upcomingContacts.size)
        assertTrue(presentation.isCalm)
    }

    @Test
    fun `reports summary does not cap upcoming count and excludes future logs from 30-day window`() {
        val now = 100L * DAY_MILLIS
        val wave = Wave(id = 1, name = "Yakınlar", frequencyDays = 30)
        val people = (1..12).map { idx ->
            Person(id = idx, name = "Kişi $idx", phoneNumber = "$idx", waveId = wave.id, lastInteractionDate = now - 5L * DAY_MILLIS)
        } + Person(id = 99, name = "Geciken", phoneNumber = "99", waveId = null, customFrequencyDays = 7, lastInteractionDate = now - 10L * DAY_MILLIS)
        val logs = listOf(
            InteractionLog(id = 1, personId = 1, timestamp = now - DAY_MILLIS, type = DefaultContactTypes.CALL),
            InteractionLog(id = 2, personId = 2, timestamp = now + 5L * DAY_MILLIS, type = DefaultContactTypes.CALL),
        )

        val summary = buildReportsSummary(
            people = people,
            waves = listOf(wave),
            rhythms = listOf(PersonContactRhythm(personId = 99, contactTypeKey = DefaultContactTypes.CALL)),
            contactTypes = emptyList(),
            interactions = logs,
            currentTimeMillis = now,
        )

        assertEquals(13, summary.peopleCount)
        assertEquals(1, summary.recentInteractionCount)
        assertEquals(1, summary.reachedPeopleCount)
        assertEquals(12, summary.rhythmRows.first { it.key == "upcoming" }.count)
        assertEquals(1, summary.rhythmRows.first { it.key == "overdue" }.count)
        assertTrue(summary.groupRows.any { it.key == "wave_1" && it.waveId == 1 })
        assertTrue(summary.groupRows.any { it.key == "ungrouped" && it.count == 1 })
    }
}
