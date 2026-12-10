package com.barisdincer.circlekeep

import com.barisdincer.circlekeep.data.ContactReminderCalculator
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.NetworkBackupCodec
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.PersonContactRhythm
import com.barisdincer.circlekeep.data.PhoneNumberNormalizer
import com.barisdincer.circlekeep.data.ThemePalette
import com.barisdincer.circlekeep.data.UserPreferences
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.groupMemberRhythm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NetworkDomainTest {
    @Test
    fun `normalizes Turkish and international phone numbers without cross-country collision`() {
        assertEquals("905321234567", PhoneNumberNormalizer.normalize("0532 123 45 67"))
        assertEquals("905321234567", PhoneNumberNormalizer.normalize("5321234567"))
        assertEquals("447911123456", PhoneNumberNormalizer.normalize("+44 7911 123456"))
        assertTrue(PhoneNumberNormalizer.matches("+90 532 123 45 67", "0532 123 45 67"))
        assertFalse(PhoneNumberNormalizer.matches("+44 532 123 45 67", "+90 532 123 45 67"))
    }

    @Test
    fun `due contacts excludes paused people and sorts by overdue days`() {
        val now = 100L * DAY_MILLIS
        val closeFriends = Wave(id = 1, name = "Close Friends", frequencyDays = 7)
        val monthly = Wave(id = 2, name = "Monthly", frequencyDays = 30)

        val dueLater = Person(
            id = 1,
            name = "A",
            phoneNumber = "5321111111",
            waveId = closeFriends.id,
            lastInteractionDate = now - 8L * DAY_MILLIS,
        )
        val dueFirst = Person(
            id = 2,
            name = "B",
            phoneNumber = "5322222222",
            waveId = monthly.id,
            lastInteractionDate = now - 45L * DAY_MILLIS,
        )
        val paused = Person(
            id = 3,
            name = "C",
            phoneNumber = "5323333333",
            waveId = closeFriends.id,
            reminderEnabled = false,
            lastInteractionDate = now - 20L * DAY_MILLIS,
        )

        val dueContacts = ContactReminderCalculator.dueContacts(
            people = listOf(dueLater, dueFirst, paused),
            waves = listOf(closeFriends, monthly),
            currentTimeMillis = now,
        )

        assertEquals(listOf("B", "A"), dueContacts.map { it.person.name })
        assertEquals(15, dueContacts.first().daysOverdue)
    }

    @Test
    fun `ungrouped person with per-type rhythm frequency is tracked`() {
        val now = 100L * DAY_MILLIS
        val person = Person(
            id = 1,
            name = "Deniz",
            phoneNumber = "5321111111",
            waveId = null,
            customFrequencyDays = null,
            lastInteractionDate = now - 20L * DAY_MILLIS,
        )
        val rhythms = listOf(
            PersonContactRhythm(
                personId = 1,
                contactTypeKey = DefaultContactTypes.MEETING,
                isActive = true,
                customFrequencyDays = 14,
                lastInteractionDate = now - 16L * DAY_MILLIS,
            )
        )

        val due = ContactReminderCalculator.dueContacts(
            people = listOf(person),
            waves = emptyList(),
            rhythms = rhythms,
            currentTimeMillis = now,
        )

        assertEquals(1, due.size)
        assertEquals(DefaultContactTypes.MEETING, due.single().contactTypeKey)
        assertEquals(2L, due.single().daysOverdue)
    }

    @Test
    fun `inactive contact types and invalid wave frequencies are suppressed`() {
        val now = 100L * DAY_MILLIS
        val badWave = Wave(id = 1, name = "Broken", frequencyDays = 0)
        val goodWave = Wave(id = 2, name = "Good", frequencyDays = 7)
        val person1 = Person(id = 1, name = "A", phoneNumber = "1", waveId = badWave.id, lastInteractionDate = now - 10L * DAY_MILLIS)
        val person2 = Person(id = 2, name = "B", phoneNumber = "2", waveId = goodWave.id, lastInteractionDate = now - 10L * DAY_MILLIS)
        val rhythms = listOf(
            PersonContactRhythm(personId = 2, contactTypeKey = "CUSTOM_OLD", isActive = true, lastInteractionDate = now - 10L * DAY_MILLIS)
        )

        val due = ContactReminderCalculator.dueContacts(
            people = listOf(person1, person2),
            waves = listOf(badWave, goodWave),
            rhythms = rhythms,
            activeContactTypeKeys = setOf(DefaultContactTypes.CALL),
            currentTimeMillis = now,
        )

        assertTrue(due.isEmpty())
    }

    @Test
    fun `calendar day math makes evening call due on morning of target day in Turkey UTC+3`() {
        val turkeyOffset = 3L * 60L * 60L * 1000L
        val mondayEveningLocal = 100L * DAY_MILLIS + 18L * 60L * 60L * 1000L - turkeyOffset
        val nextMondayMorningLocal = 107L * DAY_MILLIS + 9L * 60L * 60L * 1000L - turkeyOffset
        val wave = Wave(id = 1, name = "Yakınlar", frequencyDays = 7)
        val person = Person(id = 1, name = "Elif", phoneNumber = "1", waveId = 1, lastInteractionDate = mondayEveningLocal)

        val due = ContactReminderCalculator.dueContacts(
            people = listOf(person),
            waves = listOf(wave),
            currentTimeMillis = nextMondayMorningLocal,
            utcOffsetMillis = turkeyOffset,
        )

        assertEquals(1, due.size)
        assertEquals(0L, due.single().daysOverdue)
        assertNull(due.single().snoozedUntilDate)
    }

    @Test
    fun `contact type resolver preserves custom key without mutating to CALL`() {
        val resolved = ContactTypeLabelResolver.resolve("CUSTOM_COFFEE", emptyList())
        assertEquals("CUSTOM_COFFEE", resolved.key)
        assertEquals("Özel temas", resolved.label)

        val renamed = ContactTypeLabelResolver.labelFor(
            DefaultContactTypes.CALL,
            listOf(ContactType(key = DefaultContactTypes.CALL, label = "Telefon", isDefault = true)),
        )
        assertEquals("Telefon", renamed)
    }

    @Test
    fun `user preferences auto derives Turkish initials and resolves all four palettes`() {
        val prefs = UserPreferences(displayName = "İrem Aydın", initials = "")
        assertEquals("İA", prefs.displayInitials)
        assertEquals(ThemePalette.SAGE, ThemePalette.fromKey("sage"))
        assertEquals(ThemePalette.INK, ThemePalette.fromKey("ink"))
        assertEquals(ThemePalette.OLIVE, ThemePalette.fromKey("olive"))
        assertEquals(ThemePalette.PLUM, ThemePalette.fromKey("plum"))
        assertEquals(ThemePalette.SAGE, ThemePalette.fromKey("unknown"))
    }

    @Test
    fun `group member rhythm tolerates invalid group frequency and reflects snooze`() {
        val now = 100L * DAY_MILLIS
        val invalidGroup = Wave(id = 1, name = "Custom", frequencyDays = 0)
        val person = Person(id = 1, name = "A", phoneNumber = "5321111111", waveId = invalidGroup.id, lastInteractionDate = now)

        val rhythm = groupMemberRhythm(person, invalidGroup, now)

        assertEquals(1, rhythm.effectiveFrequencyDays)
        assertEquals(1L, rhythm.daysUntilDue)

        val validGroup = Wave(id = 2, name = "Friends", frequencyDays = 7)
        val snoozedPerson = Person(
            id = 2,
            name = "B",
            phoneNumber = "5322222222",
            waveId = validGroup.id,
            lastInteractionDate = now - 10L * DAY_MILLIS,
            snoozedUntilDate = now + 2L * DAY_MILLIS,
        )
        val snoozedRhythm = groupMemberRhythm(snoozedPerson, validGroup, now)
        assertTrue(snoozedRhythm.isSnoozed)
        assertFalse(snoozedRhythm.isOverdue)
    }

    @Test
    fun `backup decode rejects unsupported version and sanitizes broken references`() {
        val futureBackup = """{"version": 99, "waves": [], "people": [], "interactionLogs": []}"""
        val failed = runCatching { NetworkBackupCodec.decode(futureBackup) }.isFailure
        assertTrue(failed)

        val dirtyBackup = """
            {
              "version": 3,
              "waves": [{"id": 1, "name": "Yakınlar", "frequencyDays": 7}],
              "people": [{
                "id": 10,
                "name": "Ayse",
                "phoneNumber": "5321111111",
                "waveId": "",
                "addedDate": 1000,
                "lastInteractionDate": 1000
              }],
              "personContactRhythms": [],
              "interactionLogs": [
                {"id": 1, "personId": 10, "timestamp": 1000, "type": "CALL"},
                {"id": 2, "personId": 999, "timestamp": 2000, "type": "CALL"}
              ]
            }
        """.trimIndent()

        val decoded = NetworkBackupCodec.decode(dirtyBackup)
        assertNull(decoded.people.single().waveId)
        assertEquals(1, decoded.logs.size)
        assertEquals(10, decoded.logs.single().personId)
        assertTrue(decoded.hasExplicitRhythms)
    }

    @Test
    fun `old backup decodes with safe defaults`() {
        val oldBackup = """
            {
              "version": 1,
              "waves": [{"id": 1, "name": "Friends", "frequencyDays": 21}],
              "people": [{
                "id": 1,
                "name": "Ayse",
                "phoneNumber": "5321111111",
                "normalizedPhoneNumber": "905321111111",
                "waveId": 1,
                "notes": "",
                "tags": "",
                "reminderEnabled": true,
                "addedDate": 1000,
                "lastInteractionDate": 1000
              }],
              "interactionLogs": [
                {"id": 1, "personId": 1, "timestamp": 1000, "type": "CALL"},
                {"id": 2, "personId": 1, "timestamp": 2000, "type": "MEETING"}
              ]
            }
        """.trimIndent()

        val decoded = NetworkBackupCodec.decode(oldBackup)

        assertEquals(DefaultContactTypes.all.map { it.key }, decoded.contactTypes.map { it.key })
        assertEquals(DefaultContactTypes.CALL, decoded.people.first().preferredContactTypeKey)
        assertEquals(listOf(DefaultContactTypes.CALL, DefaultContactTypes.MEETING), decoded.rhythms.map { it.contactTypeKey })
        assertEquals(2000L, decoded.rhythms.first { it.contactTypeKey == DefaultContactTypes.MEETING }.lastInteractionDate)
        assertFalse(decoded.hasExplicitRhythms)
    }

    private companion object {
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}
