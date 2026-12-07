package de.tierbaby.app.data.repository

import de.tierbaby.app.data.local.Validation
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.GREETINGS
import de.tierbaby.app.data.model.Greeting
import de.tierbaby.app.data.model.Longing
import de.tierbaby.app.testutil.FakeRatingLocalDataSource
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineGreetingRepositoryTest {

    private val kitten = ANIMALS.first { it.id == "kaetzchen" }
    private val puppy = ANIMALS.first { it.id == "welpi" }
    private val dataSource = FakeRatingLocalDataSource(messages = GREETINGS)

    private fun TestScope.createRepository(seed: Int = 7) = OfflineGreetingRepository(
        animals = ANIMALS,
        fallbackMessages = GREETINGS,
        ratingSource = dataSource,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        random = Random(seed),
    )

    @Test
    fun noCuteAnimal_noGreeting() = runTest {
        dataSource.giveHeart(kitten.id) // Herz allein reicht nicht
        assertNull(createRepository().greet(nowMillis = 1_000))
    }

    @Test
    fun greeting_comesFromCuteAnimal_withOneOfItsMessages() = runTest {
        dataSource.markCute(kitten.id)
        val greeting = createRepository().greet(nowMillis = 1_000)!!
        assertEquals(kitten, greeting.animal)
        assertTrue(greeting.message in GREETINGS.getValue(kitten.id))
    }

    @Test
    fun animalsTakeTurns() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.markCute(puppy.id)
        val repository = createRepository()
        val first = repository.greet(nowMillis = 1_000)!!.animal
        val second = repository.greet(nowMillis = 2_000)!!.animal
        val third = repository.greet(nowMillis = 3_000)!!.animal
        assertNotEquals(first, second)
        assertEquals(first, third)
    }

    @Test
    fun sameMessage_neverTwiceInARow() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        var previous = repository.greet(nowMillis = 1)!!.message
        for (day in 2L..60L) {
            val message = repository.greet(nowMillis = day)!!.message
            assertNotEquals(previous, message)
            previous = message
        }
    }

    @Test
    fun greeting_carriesHeart_forSparklingPicture() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.giveHeart(kitten.id)
        assertTrue(createRepository().greet(nowMillis = 1)!!.hasHeart)
    }

    @Test
    fun everyAnimal_hasSeveralValidGreetings() {
        ANIMALS.forEach { animal ->
            val messages = GREETINGS[animal.id].orEmpty()
            assertTrue("${animal.id} braucht mehrere Nachrichten", messages.size >= 3)
            messages.forEach { assertTrue(it, Validation.message(it) != null) }
        }
    }

    @Test
    fun nameQuestion_comesWithThirdMessage() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        val asks = (1L..3L).map { repository.greet(nowMillis = it)!!.asksForName }
        assertEquals(listOf(false, false, true), asks)
    }

    @Test
    fun withoutAnswer_askedAgainEveryFiveMessages() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        val askedAt = (1L..18L).filter {
            repository.greet(nowMillis = it)!!.asksForName
        }
        assertEquals(listOf(3L, 8L, 13L, 18L), askedAt)
    }

    @Test
    fun neverAskedAgain_afterMuting() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        repeat(3) { day -> repository.greet(nowMillis = day.toLong() + 1) }
        dataSource.muteNamePrompt(kitten.id)
        val later = (4L..30L).map { repository.greet(nowMillis = it)!!.asksForName }
        assertTrue(later.none { it })
    }

    @Test
    fun withName_noQuestion_andNameIsUsed() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = 1)
        val repository = createRepository()
        val greetings = (1L..10L).map { repository.greet(nowMillis = it)!! }
        assertTrue(greetings.none { it.asksForName })
        assertEquals("Mausi", greetings.first().displayName)
    }

    @Test
    fun countIsPerAnimal() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.markCute(puppy.id)
        val repository = createRepository()
        // abwechselnd: nach 6 Nachrichten hat jedes Tier 3 geschickt
        val greetings = (1L..6L).map { repository.greet(nowMillis = it)!! }
        assertEquals(2, greetings.count { it.asksForName })
        assertTrue(greetings.take(4).none { it.asksForName })
    }

    private val day = Longing.AFTER_MILLIS / 3

    @Test
    fun namedAnimal_withoutGesture_asksForOneAfterThreeDays() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = 0 + day)
        val repository = createRepository()

        val early = repository.greet(nowMillis = day * 3)!!
        val longing = repository.greet(nowMillis = day * 4)!!

        assertFalse(early.longsForGesture)
        assertTrue(longing.longsForGesture)
        assertTrue(longing.message in Longing.MESSAGES)
        assertEquals("Mausi", longing.displayName)
    }

    @Test
    fun longing_isNotRepeatedDaily() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = day)
        val repository = createRepository()
        val longs = (4L..12L).map {
            repository.greet(nowMillis = it * day)!!.longsForGesture
        }
        // Tag 4 bittet, dann erst wieder nach 3 Tagen: Tag 7 und Tag 10
        assertEquals(listOf(true, false, false, true, false, false, true, false, false), longs)
    }

    @Test
    fun gesture_resetsLonging() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = day)
        val repository = createRepository()
        dataSource.recordGesture(kitten.id, atMillis = day * 3)
        assertFalse(repository.greet(nowMillis = day * 5)!!.longsForGesture)
        assertTrue(repository.greet(nowMillis = day * 6)!!.longsForGesture)
    }

    @Test
    fun animalWithoutName_neverLongs() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        val longs = (1L..20L).map {
            repository.greet(nowMillis = it * day)!!.longsForGesture
        }
        assertTrue(longs.none { it })
    }

    @Test
    fun longingAnimal_goesFirst_butStillOnlyOneMessagePerDay() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.markCute(puppy.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = day)
        val repository = createRepository()
        val greeting = repository.greet(nowMillis = day * 4)!!
        assertEquals(kitten, greeting.animal)
        assertTrue(greeting.longsForGesture)
    }

    @Test
    fun picking_aloneStoresNothing_onlyMarkGreetedCounts() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()

        val greeting = repository.pickDailyGreeting(nowMillis = 1_000)!!
        assertEquals(0, dataSource.readGreetingCandidates().single().greetCount)

        repository.markGreeted(greeting, nowMillis = 1_000)
        val stored = dataSource.readGreetingCandidates().single()
        assertEquals(1, stored.greetCount)
        assertEquals(greeting.message, stored.lastMessage)
        assertEquals(1_000L, stored.lastGreetedAt)
    }

    /** Wie der Worker: auswählen, anzeigen, danach als gesendet merken. */
    private suspend fun OfflineGreetingRepository.greet(nowMillis: Long): Greeting? =
        pickDailyGreeting(nowMillis)?.also { markGreeted(it, nowMillis) }
}
