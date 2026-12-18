package de.tierbaby.app.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.data.model.GREETINGS
import de.tierbaby.app.data.model.Nickname
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SqliteRatingLocalDataSourceTest {

    private lateinit var db: TierDb
    private lateinit var dataSource: SqliteRatingLocalDataSource
    private val id = ANIMALS.first().id

    @Before
    fun setUp() {
        db = TierDb(
            context = ApplicationProvider.getApplicationContext(),
            seedAnimals = ANIMALS,
            seedGenericLines = GENERIC_LINES,
            seedGreetings = GREETINGS,
            name = null,
        )
        dataSource = SqliteRatingLocalDataSource(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun messages_areSeededForEveryAnimal() {
        ANIMALS.forEach {
            assertEquals(GREETINGS.getValue(it.id).toSet(), dataSource.readMessages(it.id).toSet())
        }
    }

    @Test
    fun cuteAndHeart_areStoredIndependently() {
        dataSource.giveHeart(id)
        assertTrue(dataSource.readGreetingCandidates().isEmpty())

        dataSource.markCute(id)
        dataSource.markCute(id) // doppelt ist harmlos
        val rating = dataSource.readRatings().getValue(id)
        assertTrue(rating.isCute)
        assertTrue(rating.hasHeart)
        assertEquals(listOf(id), dataSource.readGreetingCandidates().map { it.animalId })
    }

    @Test
    fun markGreeted_remembersTimeAndMessage() {
        dataSource.markCute(id)
        dataSource.markGreeted(id, atMillis = 42, message = "Hallo", askedForName = false)
        val candidate = dataSource.readGreetingCandidates().single()
        assertEquals(42L, candidate.lastGreetedAt)
        assertEquals("Hallo", candidate.lastMessage)
        assertFalse(candidate.hasHeart)
    }

    @Test
    fun unmarkCute_stopsGreetings_butKeepsHeart() {
        dataSource.markCute(id)
        dataSource.giveHeart(id)
        dataSource.markGreeted(id, atMillis = 42, message = "Hallo", askedForName = false)

        dataSource.unmarkCute(id)

        assertTrue(dataSource.readGreetingCandidates().isEmpty())
        val rating = dataSource.readRatings().getValue(id)
        assertFalse(rating.isCute)
        assertTrue(rating.hasHeart)
    }

    @Test
    fun deleteAllRatings_removesEverything() {
        ANIMALS.take(3).forEach {
            dataSource.markCute(it.id)
            dataSource.giveHeart(it.id)
        }
        dataSource.deleteAllRatings()
        assertTrue(dataSource.readRatings().isEmpty())
        // Die Nachrichten selbst (Inhalte) bleiben erhalten
        assertEquals(GREETINGS.getValue(id).size, dataSource.readMessages(id).size)
    }

    @Test
    fun markGreeted_countsMessages_andPlansNextNameQuestion() {
        dataSource.markCute(id)
        dataSource.markGreeted(id, atMillis = 1, message = "a", askedForName = false)
        dataSource.markGreeted(id, atMillis = 2, message = "b", askedForName = false)
        dataSource.markGreeted(id, atMillis = 3, message = "c", askedForName = true)
        val candidate = dataSource.readGreetingCandidates().single()
        assertEquals(3, candidate.greetCount)
        assertEquals(3 + Nickname.PROMPT_INTERVAL, candidate.namePromptAt)
        assertFalse(candidate.namePromptMuted)
    }

    @Test
    fun markGreeted_firstMessageStartsNameDeadline_questionIsRemembered() {
        dataSource.markCute(id)
        dataSource.markGreeted(id, atMillis = 1_000, message = "a", askedForName = false)
        dataSource.markGreeted(id, atMillis = 2_000, message = "b", askedForName = false)
        var candidate = dataSource.readGreetingCandidates().single()
        assertEquals(1_000 + Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS, candidate.namePromptDueAt)
        assertEquals(0L, candidate.lastNamePromptAt)

        dataSource.markGreeted(id, atMillis = 3_000, message = "c", askedForName = true)
        candidate = dataSource.readGreetingCandidates().single()
        assertEquals(3_000L, candidate.lastNamePromptAt)
        assertEquals(1_000 + Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS, candidate.namePromptDueAt)
    }

    @Test
    fun nickname_andMute_areStored() {
        dataSource.markCute(id)
        dataSource.setNickname(id, "Mausi 💕", atMillis = 10)
        dataSource.muteNamePrompt(id)
        assertEquals("Mausi 💕", dataSource.readRatings().getValue(id).nickname)
        val candidate = dataSource.readGreetingCandidates().single()
        assertEquals("Mausi 💕", candidate.nickname)
        assertTrue(candidate.namePromptMuted)
    }

    @Test
    fun nickname_survivesUnmarkCute_butNotReset() {
        dataSource.markCute(id)
        dataSource.setNickname(id, "Mausi", atMillis = 10)
        dataSource.unmarkCute(id)
        assertEquals("Mausi", dataSource.readRatings().getValue(id).nickname)
        dataSource.deleteAllRatings()
        assertTrue(dataSource.readRatings().isEmpty())
    }

    @Test
    fun gestureTimes_areStored() {
        dataSource.markCute(id)
        dataSource.setNickname(id, "Mausi", atMillis = 10)
        assertEquals(10L, dataSource.readGreetingCandidates().single().lastGestureAt)

        dataSource.recordGesture(id, atMillis = 50)
        dataSource.markGreeted(
            id,
            atMillis = 60,
            message = "Bitte?",
            askedForName = false,
            longedForGesture = true,
        )
        val candidate = dataSource.readGreetingCandidates().single()
        assertEquals(50L, candidate.lastGestureAt)
        assertEquals(60L, candidate.lastLongingAt)

        // Ein zweiter Name startet die Uhr nicht neu
        dataSource.setNickname(id, "Mausi Maus", atMillis = 99)
        assertEquals(50L, dataSource.readGreetingCandidates().single().lastGestureAt)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsTooLongNickname() {
        db.writableDatabase.execSQL(
            "INSERT INTO rating(animal_id, nickname) VALUES(?, ?)",
            arrayOf(id, "a".repeat(Nickname.MAX_LENGTH + 1)),
        )
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsInvalidFlag() {
        db.writableDatabase.execSQL("INSERT INTO rating(animal_id, cute) VALUES(?, 2)", arrayOf(id))
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsTooLongMessage() {
        db.writableDatabase.execSQL(
            "INSERT INTO message(animal_id, text) VALUES(?, ?)",
            arrayOf(id, "a".repeat(Validation.MAX_MESSAGE + 1)),
        )
    }
}
