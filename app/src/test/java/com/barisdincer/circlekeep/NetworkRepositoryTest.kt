package com.barisdincer.circlekeep

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.barisdincer.circlekeep.data.AppDatabase
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.NetworkRepository
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.Wave
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NetworkRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: NetworkRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NetworkRepository(database.networkDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `used group delete is blocked`() = runBlocking {
        repository.insertWave(Wave(id = 1, name = "Yakınlar", frequencyDays = 7))
        repository.insertPerson(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = 1))

        val result = repository.deleteWaveIfUnused(1)

        assertFalse(result.success)
        assertTrue(result.message.contains("kişi"))
        assertEquals(listOf("Yakınlar"), repository.getWaveSnapshot().map { it.name })
    }

    @Test
    fun `unused group can be deleted`() = runBlocking {
        repository.insertWave(Wave(id = 1, name = "Boş grup", frequencyDays = 14))

        val result = repository.deleteWaveIfUnused(1)

        assertTrue(result.success)
        assertTrue(repository.getWaveSnapshot().isEmpty())
    }

    @Test
    fun `multiple existing people can be moved into and out of group`() = runBlocking {
        repository.insertWave(Wave(id = 1, name = "Yakınlar", frequencyDays = 7))
        repository.insertPerson(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = null))
        repository.insertPerson(Person(id = 2, name = "Mehmet", phoneNumber = "5322222222", waveId = null))

        val addResult = repository.updatePeopleWave(listOf(1, 2, 2), 1)
        assertTrue(addResult.success)
        assertTrue(addResult.message.contains("eklendi"))

        val removeResult = repository.updatePeopleWave(listOf(1), null)
        assertTrue(removeResult.success)
        assertTrue(removeResult.message.contains("çıkarıldı"))
        val peopleById = repository.getPeopleSnapshot().associateBy { it.id }
        assertNull(peopleById[1]?.waveId)
        assertEquals(1, peopleById[2]?.waveId)
    }

    @Test
    fun `editing and inserting duplicate timestamp logs resolves unique collisions without crash or overwrite`() = runBlocking {
        val ts = 1_700_000_000_000L
        repository.insertPerson(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = null))

        repository.logInteraction(personId = 1, type = DefaultContactTypes.CALL, note = "İlk not", timestamp = ts)
        repository.logInteraction(personId = 1, type = DefaultContactTypes.CALL, note = "İkinci not", timestamp = ts)

        val logs = repository.getInteractionSnapshot().sortedBy { it.id }
        assertEquals(2, logs.size)
        assertEquals(listOf("İlk not", "İkinci not"), logs.map { it.note })

        // Editing second log to exact timestamp of first must not crash with SQLiteConstraintException.
        val editResult = repository.updateInteractionLog(logs[1].copy(timestamp = logs[0].timestamp))
        assertTrue(editResult.success)
        assertEquals(2, repository.getInteractionSnapshot().size)
    }

    @Test
    fun `logging interaction clears stale person-level snooze`() = runBlocking {
        repository.insertPerson(
            Person(
                id = 1,
                name = "Ayse",
                phoneNumber = "5321111111",
                waveId = null,
                snoozedUntilDate = 9_999_999_999_999L,
            )
        )

        repository.logInteraction(personId = 1, type = DefaultContactTypes.CALL, timestamp = 1_000L)

        assertNull(repository.getPeopleSnapshot().single().snoozedUntilDate)
    }

    @Test
    fun `call log sync returns boolean accurately and preserves disabled call rhythm`() = runBlocking {
        repository.insertPerson(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = null, addedDate = 10L, lastInteractionDate = 10L))
        repository.setPersonContactRhythmActive(1, DefaultContactTypes.CALL, false)
        val person = repository.getPeopleSnapshot().single()

        val firstInsert = repository.logCallInteraction(person, timestamp = 100L)
        assertTrue(firstInsert)

        val refreshedPerson = repository.getPeopleSnapshot().single()
        val duplicateInsert = repository.logCallInteraction(refreshedPerson, timestamp = 100L)
        assertFalse(duplicateInsert)

        val callRhythm = repository.getPersonContactRhythmSnapshot().single { it.contactTypeKey == DefaultContactTypes.CALL }
        assertFalse(callRhythm.isActive)
        assertEquals(100L, callRhythm.lastInteractionDate)
    }

    @Test
    fun `bulk insertPeople creates initial contact rhythms`() = runBlocking {
        repository.insertPeople(
            listOf(
                Person(name = "Ayse", phoneNumber = "5321111111", waveId = null),
                Person(name = "Mehmet", phoneNumber = "5322222222", waveId = null),
            )
        )

        assertEquals(2, repository.getPeopleSnapshot().size)
        assertEquals(2, repository.getPersonContactRhythmSnapshot().size)
    }

    @Test
    fun `replacing grouped event removes duplicate logs for same person cleanly`() = runBlocking {
        repository.insertPerson(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = null, addedDate = 10L, lastInteractionDate = 10L))
        repository.insertPerson(Person(id = 2, name = "Mehmet", phoneNumber = "5322222222", waveId = null, addedDate = 20L, lastInteractionDate = 20L))
        repository.logInteraction(1, DefaultContactTypes.MEETING, "Kahve", 100L)
        repository.logInteraction(1, DefaultContactTypes.MEETING, "Kahve", 110L)
        repository.logInteraction(2, DefaultContactTypes.MEETING, "Kahve", 120L)
        val ids = repository.getInteractionSnapshot().map { it.id }

        val result = repository.replaceInteractionEvent(
            existingLogIds = ids,
            personIds = listOf(1),
            type = DefaultContactTypes.CALL,
            note = "Güncel",
            timestamp = 500L,
        )

        assertTrue(result.success)
        val remaining = repository.getInteractionSnapshot()
        assertEquals(1, remaining.size)
        assertEquals(1, remaining.single().personId)
        assertEquals(500L, remaining.single().timestamp)
    }

    @Test
    fun `unused default contact type is hidden and seed does not reactivate it`() = runBlocking {
        repository.ensureDefaultContactTypes()

        val result = repository.deleteContactTypeIfUnused(DefaultContactTypes.MEETING)
        repository.ensureDefaultContactTypes()

        val meeting = repository.getContactTypeSnapshot().first { it.key == DefaultContactTypes.MEETING }
        assertTrue(result.success)
        assertFalse(meeting.isActive)
    }

    @Test
    fun `used contact type delete is blocked`() = runBlocking {
        val type = ContactType(key = "CUSTOM_COFFEE", label = "Kahve", isActive = true, sortOrder = 10)
        database.networkDao().insertContactType(type)
        repository.insertPerson(
            Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = null, preferredContactTypeKey = type.key)
        )

        val result = repository.deleteContactTypeIfUnused(type.key)
        assertFalse(result.success)
    }

    @Test
    fun `replaceAllData respects explicit empty rhythms when backfill is false`() = runBlocking {
        repository.replaceAllData(
            contactTypes = DefaultContactTypes.all,
            waves = listOf(Wave(id = 1, name = "Yakınlar", frequencyDays = 7)),
            people = listOf(Person(id = 1, name = "Ayse", phoneNumber = "5321111111", waveId = 1)),
            rhythms = emptyList(),
            logs = emptyList(),
            backfillMissingRhythms = false,
        )

        assertTrue(repository.getPersonContactRhythmSnapshot().isEmpty())
    }
}
