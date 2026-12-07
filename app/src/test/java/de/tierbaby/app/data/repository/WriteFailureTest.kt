package de.tierbaby.app.data.repository

import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.testutil.FakeRatingLocalDataSource
import de.tierbaby.app.testutil.FakeSentenceLocalDataSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Was nicht gespeichert ist, darf auch nicht angezeigt werden. */
@OptIn(ExperimentalCoroutinesApi::class)
class WriteFailureTest {

    private val ratingSource = FakeRatingLocalDataSource()
    private val kitten = ANIMALS[0].id
    private val puppy = ANIMALS[1].id

    private fun TestScope.createRepository() = OfflineTierbabyRepository(
        animals = ANIMALS,
        genericLines = GENERIC_LINES,
        sentences = FakeSentenceLocalDataSource(),
        ratingSource = ratingSource,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
    )

    @Test
    fun failedWrite_returnsFalse_andRatingStaysUnchanged() = runTest {
        val repository = createRepository()
        ratingSource.failWrites = true

        assertFalse(repository.markCute(kitten))
        assertFalse(repository.giveHeart(kitten))
        repository.setNickname(kitten, "Mimi")

        assertTrue(repository.getRatingsStream().first().isEmpty())
    }

    @Test
    fun successfulWrite_returnsTrue() = runTest {
        val repository = createRepository()
        assertTrue(repository.markCute(kitten))
        assertTrue(repository.getRatingsStream().first().getValue(kitten).isCute)
    }

    @Test
    fun unknownAnimal_returnsFalse() = runTest {
        assertFalse(createRepository().markCute("gibt-es-nicht"))
    }

    @Test
    fun failedReset_keepsShowingWhatIsStillStored() = runTest {
        val repository = createRepository()
        repository.markCute(kitten)
        ratingSource.failWrites = true

        assertFalse(repository.resetAll())

        assertTrue(repository.getRatingsStream().first().getValue(kitten).isCute)
    }

    @Test
    fun successfulReset_clearsEverything() = runTest {
        val repository = createRepository()
        repository.markCute(kitten)
        assertTrue(repository.resetAll())
        assertTrue(repository.getRatingsStream().first().isEmpty())
    }

    @Test
    fun unreadableDatabase_isNeverTakenAsEmpty_forLaterWrites() = runTest {
        ratingSource.markCute(kitten) // steht schon in der Datenbank
        val repository = createRepository()
        ratingSource.failReads = true

        // Anzeige: leer statt Absturz
        assertTrue(repository.getRatingsStream().first().isEmpty())
        // Schreiben auf diesem Ersatzwert wäre falsch: abgelehnt
        assertFalse(repository.markCute(puppy))

        ratingSource.failReads = false
        assertTrue(repository.markCute(puppy))

        val ratings = repository.getRatingsStream().first()
        assertTrue(ratings.getValue(kitten).isCute) // nicht verloren gegangen
        assertTrue(ratings.getValue(puppy).isCute)
    }

    @Test
    fun unreadableDatabase_isReadAgainOnNextSubscription() = runTest {
        ratingSource.markCute(kitten)
        val repository = createRepository()
        ratingSource.failReads = true
        assertTrue(repository.getRatingsStream().first().isEmpty())

        ratingSource.failReads = false
        assertEquals(setOf(kitten), repository.getRatingsStream().first().keys)
    }
}
