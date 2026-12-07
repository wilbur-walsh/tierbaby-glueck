package de.tierbaby.app.ui.deck

import androidx.lifecycle.SavedStateHandle
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.domain.ResetAppUseCase
import de.tierbaby.app.testutil.FakeGreetingNotifier
import de.tierbaby.app.testutil.FakeGreetingScheduler
import de.tierbaby.app.testutil.FakeTierbabyRepository
import de.tierbaby.app.testutil.MainDispatcherRule
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeckViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeTierbabyRepository()
    private val scheduler = FakeGreetingScheduler()
    private val notifier = FakeGreetingNotifier()

    private val savedState = SavedStateHandle()

    private fun createViewModel(seed: Int = 42) = DeckViewModel(
        repository = repository,
        greetingScheduler = scheduler,
        resetApp = ResetAppUseCase(repository, scheduler, notifier),
        random = Random(seed),
        savedState = savedState,
    )

    /** uiState nutzt WhileSubscribed: ohne Abonnent würde er nicht aktualisiert. */
    private fun TestScope.subscribe(viewModel: DeckViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    @Test
    fun initialState_isAvailableImmediately_withTwoDifferentAnimals() {
        val state = createViewModel().uiState.value
        assertNotEquals(state.topCard.animal.id, state.underCard.animal.id)
        assertNotEquals(state.topCard.key, state.underCard.key)
        assertTrue(state.topCard.line.isNotBlank())
    }

    @Test
    fun onCardSwiped_promotesUnderCardToTop() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val under = viewModel.uiState.value.underCard

        viewModel.onCardSwiped(SwipeDirection.Left)

        assertEquals(under, viewModel.uiState.value.topCard)
    }

    @Test
    fun seenCount_countsFirstCardAndEverySwipe() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        repeat(3) { viewModel.onCardSwiped(SwipeDirection.Left) }

        assertEquals(4, repository.recordSeenCalls)
        assertEquals(4L, viewModel.uiState.value.seenCount)
    }

    @Test
    fun sameAnimal_neverAppearsTwiceInARow() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        repeat(500) {
            val before = viewModel.uiState.value.topCard.animal.id
            viewModel.onCardSwiped(SwipeDirection.Left)
            assertNotEquals(before, viewModel.uiState.value.topCard.animal.id)
        }
    }

    @Test
    fun everyAnimal_appearsOncePerRound() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val seen = mutableSetOf<String>()
        repeat(ANIMALS.size) {
            seen += viewModel.uiState.value.topCard.animal.id
            viewModel.onCardSwiped(SwipeDirection.Left)
        }
        assertEquals(ANIMALS.size, seen.size)
    }

    @Test
    fun linesFromRepository_areUsedForNewCards() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        val book = buildMap<String?, List<String>> {
            ANIMALS.forEach { put(it.id, listOf("Eigener Test")) }
            put(null, listOf("Für alle"))
        }
        repository.emitLines(book)
        // Nach zwei Wischern liegt eine Karte oben, die nach dem Laden gezogen wurde
        repeat(2) { viewModel.onCardSwiped(SwipeDirection.Left) }

        assertTrue(viewModel.uiState.value.topCard.line in setOf("Eigener Test", "Für alle"))
    }

    @Test
    fun swipeRight_marksAnimalCute_andSchedulesDailyGreeting() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal

        viewModel.onCardSwiped(SwipeDirection.Right)

        assertTrue(repository.ratingOf(animal.id)!!.isCute)
        assertEquals(1, scheduler.scheduleCalls)
    }

    @Test
    fun swipeLeft_doesNotRateOrSchedule() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal

        viewModel.onCardSwiped(SwipeDirection.Left)

        assertNull(repository.ratingOf(animal.id))
        assertEquals(0, scheduler.scheduleCalls)
    }

    @Test
    fun heart_makesTopCardSparkle() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertFalse(viewModel.uiState.value.topCard.hasHeart)

        viewModel.onHeartGiven()

        assertTrue(viewModel.uiState.value.topCard.hasHeart)
        assertFalse(viewModel.uiState.value.topCard.isCute)
    }

    @Test
    fun cuteAnimal_staysMarked_whenItComesBack() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onCardSwiped(SwipeDirection.Right)

        // spätestens nach zwei Runden kommt es wieder
        repeat(ANIMALS.size * 2) {
            if (viewModel.uiState.value.topCard.animal == animal) {
                assertTrue(viewModel.uiState.value.topCard.isCute)
                return@runTest
            }
            viewModel.onCardSwiped(SwipeDirection.Left)
        }
        throw AssertionError("Tier ist nicht wiedergekommen")
    }

    @Test
    fun reset_clearsEverything_andStopsGreetings() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onHeartGiven()
        viewModel.onCardSwiped(SwipeDirection.Right)
        repeat(3) { viewModel.onCardSwiped(SwipeDirection.Left) }

        viewModel.onResetConfirmed()

        val state = viewModel.uiState.value
        assertEquals(1L, state.seenCount) // nur die neue erste Karte
        assertFalse(state.topCard.isCute || state.topCard.hasHeart)
        assertFalse(state.underCard.isCute || state.underCard.hasHeart)
        ANIMALS.forEach { assertNull(repository.ratingOf(it.id)) }
        assertEquals(1, scheduler.cancelCalls)
        assertEquals(1, notifier.cancelCalls)
    }

    @Test
    fun appStart_withCuteAnimal_makesSureGreetingIsScheduled() = runTest {
        repository.markCute(ANIMALS.first().id)
        createViewModel()
        assertEquals(1, scheduler.scheduleCalls)
    }

    @Test
    fun openNamePrompt_survivesProcessDeath() = runTest {
        val animal = ANIMALS[2]
        createViewModel().apply {
            onNamePromptRequested(animal.id)
            onNameDeclined()
        }

        // Neuer Prozess: dasselbe SavedStateHandle, neues ViewModel
        val restored = createViewModel()
        subscribe(restored)

        val prompt = restored.uiState.value.namePrompt!!
        assertEquals(animal, prompt.animal)
        assertEquals(NamePromptStep.Declined, prompt.step)
    }

    @Test
    fun closedNamePrompt_isNotRestored() = runTest {
        createViewModel().apply {
            onNamePromptRequested(ANIMALS[2].id)
            onAskLater()
        }
        val restored = createViewModel()
        subscribe(restored)
        assertNull(restored.uiState.value.namePrompt)
    }

    @Test
    fun hasCuteAnimals_followsRatings() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertFalse(viewModel.uiState.value.hasCuteAnimals)

        viewModel.onCardSwiped(SwipeDirection.Right)
        assertTrue(viewModel.uiState.value.hasCuteAnimals)

        viewModel.onResetConfirmed()
        assertFalse(viewModel.uiState.value.hasCuteAnimals)
    }

    @Test
    fun swipeRight_whenNotSaved_schedulesNothing() = runTest {
        val viewModel = createViewModel()
        repository.failWrites = true

        viewModel.onCardSwiped(SwipeDirection.Right)

        assertEquals(0, scheduler.scheduleCalls)
    }

    @Test
    fun swipeRight_whenSaved_schedulesGreeting() = runTest {
        val viewModel = createViewModel()

        viewModel.onCardSwiped(SwipeDirection.Right)

        assertEquals(1, scheduler.scheduleCalls)
    }

    @Test
    fun appStart_withoutCuteAnimal_schedulesNothing() = runTest {
        createViewModel()
        assertEquals(0, scheduler.scheduleCalls)
    }

    @Test
    fun namePrompt_opensForRequestedAnimal() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = ANIMALS.first()

        viewModel.onNamePromptRequested(animal.id)

        val prompt = viewModel.uiState.value.namePrompt!!
        assertEquals(animal, prompt.animal)
        assertEquals(NamePromptStep.AskForName, prompt.step)
    }

    @Test
    fun namePrompt_ignoresUnknownAnimal() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onNamePromptRequested("gibt-es-nicht")
        assertNull(viewModel.uiState.value.namePrompt)
    }

    @Test
    fun invalidName_isNotSaved_andDialogStaysOpen() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = ANIMALS.first()
        viewModel.onNamePromptRequested(animal.id)

        viewModel.onNameSubmitted("   ")

        assertNull(repository.ratingOf(animal.id)?.nickname)
        assertTrue(viewModel.uiState.value.namePrompt != null)
    }

    @Test
    fun validName_isSaved_andShownOnCard() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onNamePromptRequested(animal.id)

        viewModel.onNameSubmitted("  Mausi ")

        assertEquals("Mausi", repository.ratingOf(animal.id)?.nickname)
        assertEquals("Mausi", viewModel.uiState.value.topCard.nickname)
        assertNull(viewModel.uiState.value.namePrompt)
    }

    @Test
    fun decline_thenAskLater_closesWithoutMuting() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = ANIMALS.first()
        viewModel.onNamePromptRequested(animal.id)

        viewModel.onNameDeclined()
        assertEquals(NamePromptStep.Declined, viewModel.uiState.value.namePrompt?.step)
        viewModel.onAskLater()

        assertNull(viewModel.uiState.value.namePrompt)
        assertTrue(repository.mutedNamePrompts.isEmpty())
    }

    @Test
    fun decline_thenNeverAsk_mutesThisAnimal() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = ANIMALS.first()
        viewModel.onNamePromptRequested(animal.id)

        viewModel.onNameDeclined()
        viewModel.onNeverAskAgain()

        assertNull(viewModel.uiState.value.namePrompt)
        assertEquals(setOf(animal.id), repository.mutedNamePrompts)
    }

    @Test
    fun animalWithoutName_offersNoGestures() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        assertTrue(viewModel.uiState.value.topCard.gestures.isEmpty())
        assertTrue(viewModel.uiState.value.underCard.gestures.isEmpty())
    }

    @Test
    fun animalWithName_offersAllGestures() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onNamePromptRequested(animal.id)

        viewModel.onNameSubmitted("Mausi")

        assertEquals(Gesture.entries, viewModel.uiState.value.topCard.gestures)
    }

    @Test
    fun gesture_isRecorded_forNamedAnimal() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onNamePromptRequested(animal.id)
        viewModel.onNameSubmitted("Mausi")

        viewModel.onGestureGiven(animal.id)

        assertEquals(listOf(animal.id), repository.recordedGestures)
    }

    @Test
    fun showAnimalRequest_putsAnimalOnTop() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val previousTop = viewModel.uiState.value.topCard
        val under = viewModel.uiState.value.underCard.animal
        val wanted = ANIMALS.first { it != previousTop.animal && it != under }

        viewModel.onShowAnimalRequested(wanted.id)

        assertEquals(wanted, viewModel.uiState.value.topCard.animal)
        assertEquals(previousTop, viewModel.uiState.value.underCard)
    }
}
