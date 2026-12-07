package de.tierbaby.app.domain

import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.testutil.FakeGreetingNotifier
import de.tierbaby.app.testutil.FakeGreetingScheduler
import de.tierbaby.app.testutil.FakeTierbabyRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResetAppUseCaseTest {

    private val repository = FakeTierbabyRepository()
    private val scheduler = FakeGreetingScheduler()
    private val notifier = FakeGreetingNotifier()
    private val resetApp = ResetAppUseCase(repository, scheduler, notifier)

    @Test
    fun reset_deletesAllUserData_andStopsNotifications() = runTest {
        ANIMALS.take(3).forEach {
            repository.markCute(it.id)
            repository.giveHeart(it.id)
        }
        repeat(5) { repository.recordSeen() }

        resetApp()

        assertTrue(repository.getRatingsStream().first().isEmpty())
        assertEquals(0L, repository.getSeenCountStream().first())
        assertEquals(1, scheduler.cancelCalls)
        assertEquals(1, notifier.cancelCalls)
    }
}
