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
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineTierbabyRepositoryTest {

    private val dataSource = FakeSentenceLocalDataSource()
    private val ratingSource = FakeRatingLocalDataSource()

    private fun TestScope.createRepository() = OfflineTierbabyRepository(
        animals = ANIMALS,
        genericLines = GENERIC_LINES,
        sentences = dataSource,
        ratingSource = ratingSource,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
    )

    @Test
    fun lines_areReadFromDatabaseOnlyOnce() = runTest {
        val repository = createRepository()
        repository.getLinesStream().first()
        repository.getLinesStream().first()
        assertEquals(1, dataSource.readLinesCalls)
    }

    @Test
    fun recordSeen_updatesSeenCountStream() = runTest {
        val repository = createRepository()
        repository.recordSeen()
        repository.recordSeen()
        assertEquals(2L, repository.getSeenCountStream().first())
        assertEquals(0, dataSource.readSeenCalls) // Wert war schon im Speicher
    }

    @Test
    fun defaultLines_coverEveryAnimalAndGenericLines() {
        val repository = OfflineTierbabyRepository(
            ANIMALS, GENERIC_LINES, dataSource, ratingSource, UnconfinedTestDispatcher(),
        )
        ANIMALS.forEach { assertEquals(it.lines, repository.defaultLines[it.id]) }
        assertEquals(GENERIC_LINES, repository.defaultLines[null])
    }

    @Test
    fun markCute_and_giveHeart_updateRatingsStream() = runTest {
        val repository = createRepository()
        val id = ANIMALS.first().id

        repository.markCute(id)
        repository.giveHeart(id)

        val rating = repository.getRatingsStream().first().getValue(id)
        assertTrue(rating.isCute)
        assertTrue(rating.hasHeart)
        assertEquals(1, ratingSource.readRatingsCalls) // danach nur noch aus dem Speicher
    }

    @Test
    fun unknownAnimalIds_areIgnored() = runTest {
        val repository = createRepository()
        repository.markCute("gibt-es-nicht")
        assertTrue(repository.getRatingsStream().first().isEmpty())
    }

    @Test
    fun unmarkCute_keepsHeart() = runTest {
        val repository = createRepository()
        val id = ANIMALS.first().id
        repository.markCute(id)
        repository.giveHeart(id)

        repository.unmarkCute(id)

        val rating = repository.getRatingsStream().first().getValue(id)
        assertTrue(!rating.isCute && rating.hasHeart)
    }

    @Test
    fun resetAll_clearsRatingsAndCounter() = runTest {
        val repository = createRepository()
        repository.markCute(ANIMALS.first().id)
        repository.recordSeen()

        repository.resetAll()

        assertTrue(repository.getRatingsStream().first().isEmpty())
        assertEquals(0L, repository.getSeenCountStream().first())
        assertEquals(0L, dataSource.readSeenCount())
        assertTrue(ratingSource.readRatings().isEmpty())
    }

    @Test
    fun gesture_isRecordedOnlyForNamedAnimals() = runTest {
        var now = 1_000L
        val repository = OfflineTierbabyRepository(
            animals = ANIMALS,
            genericLines = GENERIC_LINES,
            sentences = dataSource,
            ratingSource = ratingSource,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            clock = { now },
        )
        val id = ANIMALS.first().id
        ratingSource.markCute(id)

        repository.recordGesture(id) // ohne Namen: ignoriert
        assertEquals(0L, ratingSource.readGreetingCandidates().single().lastGestureAt)

        repository.setNickname(id, "Mausi")
        assertEquals(1_000L, ratingSource.readGreetingCandidates().single().lastGestureAt)

        now = 5_000L
        repository.recordGesture(id)
        assertEquals(5_000L, ratingSource.readGreetingCandidates().single().lastGestureAt)
    }
}
