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

/** Schlägt das Speichern fehl, darf die tägliche Nachricht nicht für alle enden. */
class UseCaseFailureTest {

    private val repository = FakeTierbabyRepository()
    private val scheduler = FakeGreetingScheduler()
    private val notifier = FakeGreetingNotifier()
    private val kitten = ANIMALS[0].id

    @Test
    fun stopGreetings_whenNotSaved_keepsDailyWork() = runTest {
        repository.markCute(kitten)
        repository.failWrites = true

        StopGreetingsUseCase(repository, scheduler, notifier)(kitten)

        assertEquals(0, scheduler.cancelCalls)
        assertEquals(1, notifier.cancelCalls) // die angezeigte Nachricht verschwindet trotzdem
    }

    @Test
    fun reset_whenNotDeleted_reportsIt_andKeepsGreetingsForCuteAnimals() = runTest {
        repository.markCute(kitten)
        repository.failWrites = true

        val deleted = ResetAppUseCase(repository, scheduler, notifier)()

        assertFalse(deleted)
        assertTrue(repository.ratingOf(kitten)!!.isCute)
        assertEquals(1, scheduler.cancelCalls)
        assertEquals(1, scheduler.scheduleCalls) // wieder angelegt
    }

    @Test
    fun reset_whenDeleted_reportsIt_andPlansNothing() = runTest {
        repository.markCute(kitten)

        assertTrue(ResetAppUseCase(repository, scheduler, notifier)())
        assertEquals(0, scheduler.scheduleCalls)
    }
}
