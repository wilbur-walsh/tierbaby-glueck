package de.tierbaby.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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

/** Update von Datenbank-Version 4 auf 5: Nutzerdaten bleiben, die Namensfrist wird gesetzt. */
@RunWith(AndroidJUnit4::class)
class TierDbMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val neverAsked = ANIMALS[0].id
    private val alreadyAsked = ANIMALS[1].id
    private val neverGreeted = ANIMALS[2].id
    private val named = ANIMALS[3].id
    private var db: TierDb? = null

    @Before
    fun setUp() {
        context.deleteDatabase(NAME)
    }

    @After
    fun tearDown() {
        db?.close()
        context.deleteDatabase(NAME)
    }

    @Test
    fun upgradeFrom4To5_keepsData_andStartsNameDeadline() {
        createVersion4Database()

        val dataSource = SqliteRatingLocalDataSource(openCurrentVersion())
        val candidates = dataSource.readGreetingCandidates().associateBy { it.animalId }
        val ratings = dataSource.readRatings()

        // Nutzerdaten unverändert
        assertEquals(setOf(neverAsked, alreadyAsked, neverGreeted), candidates.keys)
        assertEquals(2, candidates.getValue(neverAsked).greetCount)
        assertEquals("Hallo", candidates.getValue(neverAsked).lastMessage)
        assertEquals(8, candidates.getValue(alreadyAsked).namePromptAt)
        assertEquals("Mausi", ratings.getValue(named).nickname)
        assertTrue(ratings.getValue(named).hasHeart)
        assertFalse(ratings.getValue(named).isCute)

        // Frist ab der letzten Nachricht; wer noch nie gegrüßt hat, startet sie erst dann
        val week = Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS
        assertEquals(1_000 + week, candidates.getValue(neverAsked).namePromptDueAt)
        assertEquals(5_000 + week, candidates.getValue(alreadyAsked).namePromptDueAt)
        assertEquals(0L, candidates.getValue(neverGreeted).namePromptDueAt)

        // Wer schon gefragt hat, gilt als „früher gefragt“ und springt nicht mehr vor
        assertEquals(0L, candidates.getValue(neverAsked).lastNamePromptAt)
        assertEquals(1L, candidates.getValue(alreadyAsked).lastNamePromptAt)
        assertEquals(0L, candidates.getValue(neverGreeted).lastNamePromptAt)
    }

    @Test
    fun afterUpgrade_newMessagesAreStoredWithDeadline() {
        createVersion4Database()
        val dataSource = SqliteRatingLocalDataSource(openCurrentVersion())

        dataSource.markGreeted(neverGreeted, atMillis = 9_000, message = "Hi", askedForName = false)

        val candidate = dataSource.readGreetingCandidates().single { it.animalId == neverGreeted }
        assertEquals(9_000 + Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS, candidate.namePromptDueAt)
    }

    /**
     * Legt die Tabelle `rating` so an, wie Version 4 sie hinterlassen hat. Die anderen
     * Tabellen fasst die Migration nicht an.
     */
    private fun createVersion4Database() {
        val file = context.getDatabasePath(NAME)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL(
                """
                CREATE TABLE rating(
                    animal_id TEXT PRIMARY KEY NOT NULL,
                    cute INTEGER NOT NULL DEFAULT 0,
                    heart INTEGER NOT NULL DEFAULT 0,
                    last_greeted_at INTEGER NOT NULL DEFAULT 0,
                    last_message TEXT,
                    greet_count INTEGER NOT NULL DEFAULT 0,
                    nickname TEXT,
                    name_prompt_at INTEGER NOT NULL DEFAULT ${Nickname.FIRST_PROMPT_AFTER},
                    name_prompt_muted INTEGER NOT NULL DEFAULT 0,
                    last_gesture_at INTEGER NOT NULL DEFAULT 0,
                    last_longing_at INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            val insert = "INSERT INTO rating(animal_id, cute, heart, last_greeted_at, " +
                "last_message, greet_count, nickname, name_prompt_at) " +
                "VALUES(?, ?, ?, ?, ?, ?, ?, ?)"
            old.execSQL(insert, arrayOf<Any?>(neverAsked, 1, 0, 1_000, "Hallo", 2, null, 3))
            old.execSQL(insert, arrayOf<Any?>(alreadyAsked, 1, 0, 5_000, "Huhu", 5, null, 8))
            old.execSQL(insert, arrayOf<Any?>(neverGreeted, 1, 0, 0, null, 0, null, 3))
            old.execSQL(insert, arrayOf<Any?>(named, 0, 1, 0, null, 0, "Mausi", 3))
            old.version = 4
        }
    }

    private fun openCurrentVersion(): TierDb = TierDb(
        context = context,
        seedAnimals = ANIMALS,
        seedGenericLines = GENERIC_LINES,
        seedGreetings = GREETINGS,
        name = NAME,
    ).also { db = it }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
