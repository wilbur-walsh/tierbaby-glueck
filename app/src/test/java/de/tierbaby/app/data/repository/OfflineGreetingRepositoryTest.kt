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

    // Erste Namensfrage bei vielen süßen Tierbabys: Frist statt wochenlangem Warten.

    private val others = ANIMALS.filter { it != kitten && it != puppy }.take(9)

    @Test
    fun manyAnimals_overdueFirstNameQuestion_jumpsTheQueue() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        assertFalse(repository.greet(nowMillis = day)!!.asksForName)
        others.forEach { dataSource.markCute(it.id) }

        // Reihum wären jetzt die 9 neuen dran, das Kätzchen erst ab Tag 11.
        val meanwhile = (2L..7L).map { repository.greet(nowMillis = it * day)!! }
        assertTrue(meanwhile.none { it.animal == kitten || it.asksForName })

        // Eine Woche nach seiner ersten Nachricht fragt es vor der Reihe nach dem Namen.
        val dayEight = repository.greet(nowMillis = 8 * day)!!
        assertEquals(kitten, dayEight.animal)
        assertTrue(dayEight.asksForName)
    }

    @Test
    fun overdueNameQuestions_atMostEveryOtherMessage() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.markCute(puppy.id)
        val repository = createRepository()
        val firstTwo = setOf(
            repository.greet(nowMillis = day)!!.animal,
            repository.greet(nowMillis = day + 1)!!.animal,
        )
        assertEquals(setOf(kitten, puppy), firstTwo)
        others.forEach { dataSource.markCute(it.id) }
        (2L..7L).forEach { repository.greet(nowMillis = it * day) }

        val dayEight = repository.greet(nowMillis = 8 * day + 1)!!
        val dayNine = repository.greet(nowMillis = 9 * day)!!
        val dayTen = repository.greet(nowMillis = 10 * day)!!

        assertTrue(dayEight.asksForName)
        // Direkt danach ist wieder ein anderes Tierbaby reihum dran, ohne Namensfrage.
        assertTrue(dayNine.animal in others)
        assertFalse(dayNine.asksForName)
        assertTrue(dayTen.asksForName)
        assertEquals(setOf(kitten, puppy), setOf(dayEight.animal, dayTen.animal))
    }

    @Test
    fun fewAnimals_questionsStayCountBased() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        val askedOnDay = (1L..18L).filter {
            repository.greet(nowMillis = it * day)!!.asksForName
        }
        assertEquals(listOf(3L, 8L, 13L, 18L), askedOnDay)
    }

    @Test
    fun afterFirstQuestion_noMoreQueueJumping() = runTest {
        dataSource.markCute(kitten.id)
        val repository = createRepository()
        repository.greet(nowMillis = day)
        others.forEach { dataSource.markCute(it.id) }
        (2L..8L).forEach { repository.greet(nowMillis = it * day) } // Tag 8: erste Frage

        // Unbeantwortet: Die nächste Frage kommt wie bisher erst 5 Nachrichten später.
        val later = (9L..40L).map { repository.greet(nowMillis = it * day)!! }
        assertTrue(later.none { it.animal == kitten && it.asksForName })
    }

    @Test
    fun mutedOrNamed_neverJumpTheQueue() = runTest {
        dataSource.markCute(kitten.id)
        dataSource.markCute(puppy.id)
        val repository = createRepository()
        repository.greet(nowMillis = day)
        repository.greet(nowMillis = day + 1)
        dataSource.muteNamePrompt(kitten.id)
        dataSource.setNickname(puppy.id, "Wuffi", atMillis = day)
        dataSource.recordGesture(puppy.id, atMillis = 9 * day) // keine Sehnsucht
        others.forEach { dataSource.markCute(it.id) }

        val greetings = (2L..9L).map { repository.greet(nowMillis = it * day)!! }
        assertTrue(greetings.none { it.animal == kitten || it.animal == puppy })
    }

    @Test
    fun overdueAnimalWithoutMessages_isSkipped_nextOverdueAsks() = runTest {
        val messages = HashMap(GREETINGS)
        val source = FakeRatingLocalDataSource(messages = messages)
        val repository = OfflineGreetingRepository(
            animals = ANIMALS,
            fallbackMessages = messages,
            ratingSource = source,
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
            random = Random(7),
        )
        source.markCute(kitten.id)
        repository.greet(nowMillis = day)
        source.markCute(puppy.id)
        repository.greet(nowMillis = day + 1)
        others.forEach { source.markCute(it.id) }
        (2L..7L).forEach { repository.greet(nowMillis = it * day) }

        messages.remove(kitten.id) // Kätzchen hätte die älteste Frist, aber keine Nachricht
        val dayEight = repository.greet(nowMillis = 8 * day + 1)!!

        assertEquals(puppy, dayEight.animal)
        assertTrue(dayEight.asksForName)
    }

    @Test
    fun longing_goesBeforeOverdueNameQuestion_whichFollowsNextDay() = runTest {
        dataSource.markCute(puppy.id)
        val repository = createRepository()
        repository.greet(nowMillis = day) // Frist des Welpen: Tag 8
        dataSource.markCute(kitten.id)
        dataSource.setNickname(kitten.id, "Mausi", atMillis = 5 * day) // Sehnsucht ab Tag 8
        others.forEach { dataSource.markCute(it.id) }
        (2L..7L).forEach { repository.greet(nowMillis = it * day) }

        val dayEight = repository.greet(nowMillis = 8 * day)!!
        val dayNine = repository.greet(nowMillis = 9 * day)!!

        assertEquals(kitten, dayEight.animal)
        assertTrue(dayEight.longsForGesture)
        assertFalse(dayEight.asksForName)
        assertEquals(puppy, dayNine.animal)
        assertTrue(dayNine.asksForName)
    }

    @Test
    fun tenAnimalsAtOnce_everyoneAsksWithinTwoWeeks_withoutNagging() = runTest {
        val ten = listOf(kitten) + others
        ten.forEach { dataSource.markCute(it.id) }
        val repository = createRepository()
        val greetings = (1L..40L).map { it to repository.greet(nowMillis = it * day)!! }

        ten.forEach { animal ->
            val own = greetings.filter { it.second.animal == animal }
            val firstDay = own.first().first
            val firstQuestion = own.first { it.second.asksForName }.first
            assertTrue("${animal.id}: $firstDay → $firstQuestion", firstQuestion - firstDay <= 14)
        }
        // Reihum ohne Frist wäre die erste Frage erst nach rund 3 Wochen gekommen.
        assertTrue(greetings.count { it.second.asksForName } <= greetings.size / 2)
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
