package de.tierbaby.app.notification

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.Greeting
import de.tierbaby.app.data.repository.GreetingRepository
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyGreetingWorkerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val greeting = Greeting(ANIMALS.first(), "Hallo du!", hasHeart = true)
    private val scheduler = FakeScheduler()

    private class FakeGreetingRepository(
        private val greeting: Greeting?,
        private val broken: Boolean = false,
    ) : GreetingRepository {
        var picks = 0
        val marked = mutableListOf<Greeting>()
        override suspend fun pickDailyGreeting(nowMillis: Long): Greeting? {
            picks++
            if (broken) throw SQLiteException("Datenbank gesperrt")
            return greeting
        }

        override suspend fun markGreeted(greeting: Greeting, nowMillis: Long) {
            marked += greeting
        }
    }

    private class FakeNotifier(
        private val allowed: Boolean,
        private val broken: Boolean = false,
    ) : GreetingNotifier {
        val posted = mutableListOf<Greeting>()
        override fun canPost() = allowed
        override fun post(greeting: Greeting) {
            if (broken) throw IllegalStateException("Anzeige fehlgeschlagen")
            posted += greeting
        }

        override fun cancelShown() = Unit
    }

    private class FakeScheduler(var broken: Boolean = false) : GreetingScheduler {
        val nextCalls = mutableListOf<Boolean>()
        override fun scheduleDaily() = Unit
        override fun scheduleNext(greetedToday: Boolean) {
            if (broken) throw IllegalStateException("WorkManager nicht bereit")
            nextCalls += greetedToday
        }

        override fun cancelDaily() = Unit
    }

    private fun time(hour: Int) =
        ZonedDateTime.of(2026, 12, 7, hour, 15, 0, 0, ZoneId.of("Europe/Berlin"))

    private fun worker(repository: GreetingRepository, notifier: GreetingNotifier, hour: Int = 14) =
        TestListenableWorkerBuilder<DailyGreetingWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(
                        appContext: Context,
                        workerClassName: String,
                        workerParameters: WorkerParameters,
                    ): ListenableWorker = DailyGreetingWorker(
                        context = appContext,
                        params = workerParameters,
                        greetingRepository = repository,
                        notifier = notifier,
                        scheduler = scheduler,
                        timePicker = GreetingTimePicker(),
                        now = { time(hour) },
                    )
                },
            )
            .build()

    @Test
    fun postsGreeting_andPlansTomorrow() = runBlocking {
        val notifier = FakeNotifier(allowed = true)
        val result = worker(FakeGreetingRepository(greeting), notifier).doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(greeting), notifier.posted)
        assertEquals(listOf(true), scheduler.nextCalls)
    }

    @Test
    fun atNight_postsNothing_andPicksNewTimeInWindow() = runBlocking {
        val repository = FakeGreetingRepository(greeting)
        val notifier = FakeNotifier(allowed = true)
        worker(repository, notifier, hour = 23).doWork()
        assertTrue(notifier.posted.isEmpty())
        assertEquals(0, repository.picks)
        assertEquals(listOf(false), scheduler.nextCalls)
    }

    @Test
    fun withoutPermission_postsNothing_butTriesAgainTomorrow() = runBlocking {
        val repository = FakeGreetingRepository(greeting)
        val notifier = FakeNotifier(allowed = false)
        worker(repository, notifier).doWork()
        assertEquals(0, repository.picks) // kein Tier „verbraucht“
        assertTrue(notifier.posted.isEmpty())
        assertEquals(listOf(true), scheduler.nextCalls)
    }

    @Test
    fun withoutCuteAnimal_chainEnds() = runBlocking {
        val notifier = FakeNotifier(allowed = true)
        worker(FakeGreetingRepository(null), notifier).doWork()
        assertTrue(notifier.posted.isEmpty())
        assertTrue(scheduler.nextCalls.isEmpty())
    }

    @Test
    fun brokenDatabase_chainContinues_withNewTryToday() = runBlocking {
        val notifier = FakeNotifier(allowed = true)
        val result = worker(FakeGreetingRepository(greeting, broken = true), notifier).doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(notifier.posted.isEmpty())
        assertEquals(listOf(false), scheduler.nextCalls) // nicht beendet, neuer Versuch
    }

    @Test
    fun failingScheduler_doesNotFailWorker_andPostsOnlyOnce() = runBlocking {
        scheduler.broken = true
        val notifier = FakeNotifier(allowed = true)
        val result = worker(FakeGreetingRepository(greeting), notifier).doWork()
        // success statt retry: ein erneuter Lauf würde ein zweites Mal senden
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(greeting), notifier.posted)
    }

    @Test
    fun shownGreeting_isMarkedAsSent() = runBlocking {
        val repository = FakeGreetingRepository(greeting)
        worker(repository, FakeNotifier(allowed = true)).doWork()
        assertEquals(listOf(greeting), repository.marked)
    }

    @Test
    fun failedPost_isNotMarkedAsSent_butChainContinues() = runBlocking {
        val repository = FakeGreetingRepository(greeting)
        worker(repository, FakeNotifier(allowed = true, broken = true)).doWork()
        assertTrue(repository.marked.isEmpty()) // Namensfrage & Reihenfolge bleiben erhalten
        assertEquals(listOf(true), scheduler.nextCalls)
    }
}
