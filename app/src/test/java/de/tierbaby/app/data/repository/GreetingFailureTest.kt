package de.tierbaby.app.data.repository

import android.database.sqlite.SQLiteException
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GREETINGS
import de.tierbaby.app.testutil.FakeRatingLocalDataSource
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

/** „Nichts zu senden“ und „Datenbank kaputt“ müssen unterscheidbar sein. */
@OptIn(ExperimentalCoroutinesApi::class)
class GreetingFailureTest {

    private val kitten = ANIMALS[0].id
    private val puppy = ANIMALS[1].id

    private fun TestScope.createRepository(
        source: FakeRatingLocalDataSource,
        fallback: Map<String, List<String>> = GREETINGS,
    ) = OfflineGreetingRepository(
        animals = ANIMALS,
        fallbackMessages = fallback,
        ratingSource = source,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        random = Random(1),
    )

    @Test
    fun unreadableDatabase_throws_insteadOfReturningNull() = runTest {
        val source = FakeRatingLocalDataSource(messages = GREETINGS)
        source.markCute(kitten)
        source.failReads = true
        try {
            createRepository(source).pickDailyGreeting(nowMillis = 1_000)
            fail("Ein Datenbankfehler darf nicht wie „kein Tierbaby“ aussehen")
        } catch (expected: SQLiteException) {
            // richtig
        }
    }

    @Test
    fun animalWithoutMessages_isSkipped_nextOneGreets() = runTest {
        val withoutKitten = GREETINGS - kitten
        val source = FakeRatingLocalDataSource(messages = withoutKitten)
        source.markCute(kitten)
        source.markCute(puppy)
        val repository = createRepository(source, fallback = withoutKitten)

        repeat(5) { day ->
            assertEquals(puppy, repository.pickDailyGreeting(nowMillis = day + 1L)!!.animal.id)
        }
    }

    @Test
    fun onlyAnimalsWithoutMessages_nothingToSend() = runTest {
        val withoutKitten = GREETINGS - kitten
        val source = FakeRatingLocalDataSource(messages = withoutKitten)
        source.markCute(kitten)
        assertNull(createRepository(source, withoutKitten).pickDailyGreeting(nowMillis = 1_000))
    }
}
