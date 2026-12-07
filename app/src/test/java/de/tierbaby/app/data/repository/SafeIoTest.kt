package de.tierbaby.app.data.repository

import android.database.sqlite.SQLiteException
import de.tierbaby.app.data.local.SentenceLocalDataSource
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.data.model.LineBook
import de.tierbaby.app.testutil.FakeRatingLocalDataSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ein kaputter Datenbankzugriff darf die App nicht abstürzen lassen. */
@OptIn(ExperimentalCoroutinesApi::class)
class SafeIoTest {

    private class BrokenSentences : SentenceLocalDataSource {
        override fun readLines(): LineBook = throw SQLiteException("kaputt")
        override fun readSeenCount(): Long = throw SQLiteException("kaputt")
        override fun incrementSeenCount(): Long = throw SQLiteException("kaputt")
        override fun resetSeenCount() = throw SQLiteException("kaputt")
    }

    @Test
    fun brokenDatabase_fallsBackInsteadOfCrashing() = runTest {
        val repository = OfflineTierbabyRepository(
            animals = ANIMALS,
            genericLines = GENERIC_LINES,
            sentences = BrokenSentences(),
            ratingSource = FakeRatingLocalDataSource(),
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )

        assertEquals(repository.defaultLines, repository.getLinesStream().first())
        repository.recordSeen()
        assertEquals(1L, repository.getSeenCountStream().first())
        repository.resetAll()
    }
}
