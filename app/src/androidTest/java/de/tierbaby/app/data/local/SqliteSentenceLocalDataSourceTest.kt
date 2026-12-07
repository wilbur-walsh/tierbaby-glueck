package de.tierbaby.app.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.data.model.GREETINGS
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SqliteSentenceLocalDataSourceTest {

    private lateinit var db: TierDb
    private lateinit var dataSource: SqliteSentenceLocalDataSource

    @Before
    fun setUp() {
        // name = null: Datenbank nur im Speicher
        db = TierDb(
            context = ApplicationProvider.getApplicationContext(),
            seedAnimals = ANIMALS,
            seedGenericLines = GENERIC_LINES,
            seedGreetings = GREETINGS,
            name = null,
        )
        dataSource = SqliteSentenceLocalDataSource(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun seed_containsEveryCatalogLine() {
        val book = dataSource.readLines()
        ANIMALS.forEach { assertEquals(it.lines.toSet(), book.getValue(it.id).toSet()) }
        assertEquals(GENERIC_LINES.toSet(), book.getValue(null).toSet())
    }

    @Test
    fun seenCount_startsAtZeroAndIncrements() {
        assertEquals(0L, dataSource.readSeenCount())
        assertEquals(1L, dataSource.incrementSeenCount())
        assertEquals(2L, dataSource.incrementSeenCount())
        assertEquals(2L, dataSource.readSeenCount())
        dataSource.resetSeenCount()
        assertEquals(0L, dataSource.readSeenCount())
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsTooLongText() {
        db.writableDatabase.execSQL(
            "INSERT INTO sentence(animal_id, text) VALUES(?, ?)",
            arrayOf("test", "a".repeat(Validation.MAX_LINE + 1)),
        )
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsBlankText() {
        db.writableDatabase.execSQL(
            "INSERT INTO sentence(animal_id, text) VALUES(?, ?)",
            arrayOf("test", "   "),
        )
    }

    @Test(expected = SQLiteConstraintException::class)
    fun database_rejectsNegativeCount() {
        db.writableDatabase.execSQL(
            "UPDATE stat SET value = -1 WHERE key = ?",
            arrayOf(TierDb.KEY_SEEN),
        )
    }
}
