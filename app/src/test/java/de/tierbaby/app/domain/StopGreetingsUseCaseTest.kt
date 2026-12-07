package de.tierbaby.app.domain

import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.testutil.FakeGreetingNotifier
import de.tierbaby.app.testutil.FakeGreetingScheduler
import de.tierbaby.app.testutil.FakeTierbabyRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StopGreetingsUseCaseTest {

    private val repository = FakeTierbabyRepository()
    private val scheduler = FakeGreetingScheduler()
    private val notifier = FakeGreetingNotifier()
    private val stopGreetings = StopGreetingsUseCase(repository, scheduler, notifier)
    private val kitten = ANIMALS[0].id
    private val puppy = ANIMALS[1].id

    @Test
    fun stoppingOneOfTwo_keepsDailyWork() = runTest {
        repository.markCute(kitten)
        repository.markCute(puppy)

        stopGreetings(kitten)

        assertFalse(repository.ratingOf(kitten)!!.isCute)
        assertTrue(repository.ratingOf(puppy)!!.isCute)
        assertEquals(0, scheduler.cancelCalls)
        assertEquals(1, notifier.cancelCalls)
    }

    @Test
    fun stoppingLastCuteAnimal_cancelsDailyWork() = runTest {
        repository.markCute(kitten)

        stopGreetings(kitten)

        assertEquals(1, scheduler.cancelCalls)
    }

    @Test
    fun heart_staysAfterStopping() = runTest {
        repository.markCute(kitten)
        repository.giveHeart(kitten)

        stopGreetings(kitten)

        assertTrue(repository.ratingOf(kitten)!!.hasHeart)
    }
}
