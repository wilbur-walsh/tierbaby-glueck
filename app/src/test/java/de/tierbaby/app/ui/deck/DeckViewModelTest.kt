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

    @Test
    fun tappedPush_showsAnimalOnTop_withItsMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val previousTop = viewModel.uiState.value.topCard
        val wanted = ANIMALS.first { it != previousTop.animal }

        viewModel.onShowAnimalRequested(wanted.id, "Piep! Ich hab dich lieb!")

        val top = viewModel.uiState.value.topCard
        assertEquals(wanted, top.animal)
        assertEquals("Piep! Ich hab dich lieb!", top.letter)
        assertEquals(previousTop.key, viewModel.uiState.value.underCard.key)
    }

    @Test
    fun tappedPush_forAnimalAlreadyOnTop_keepsCard_andAddsMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val top = viewModel.uiState.value.topCard

        viewModel.onShowAnimalRequested(top.animal.id, "Hallo du!")

        val now = viewModel.uiState.value.topCard
        assertEquals(top.key, now.key)
        assertEquals("Hallo du!", now.letter)
    }

    @Test
    fun message_staysUntilCardIsSwipedAway() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val wanted = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }
        viewModel.onShowAnimalRequested(wanted.id, "Lies mich in Ruhe")
        viewModel.onHeartGiven()
        assertEquals("Lies mich in Ruhe", viewModel.uiState.value.topCard.letter)

        viewModel.onCardSwiped(SwipeDirection.Left)

        assertNull(viewModel.uiState.value.topCard.letter)
    }

    @Test
    fun tappedNamePush_showsAnimalWithMessage_andOpensDialog() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val wanted = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }

        viewModel.onNamePromptRequested(wanted.id, "Schnurr!")

        val state = viewModel.uiState.value
        assertEquals(wanted, state.topCard.animal)
        assertEquals("Schnurr!", state.topCard.letter)
        assertEquals(wanted, state.namePrompt?.animal)
    }

    @Test
    fun tappedPush_forUnknownAnimal_changesNothing() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val before = viewModel.uiState.value.topCard

        viewModel.onShowAnimalRequested("gibt-es-nicht", "Hallo")

        assertEquals(before, viewModel.uiState.value.topCard)
    }

    @Test
    fun tappedPush_leavesUnderCardWithoutMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val wanted = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }

        viewModel.onShowAnimalRequested(wanted.id, "Nur für dich")

        assertEquals("Nur für dich", viewModel.uiState.value.topCard.letter)
        assertNull(viewModel.uiState.value.underCard.letter)
    }

    @Test
    fun cardsWithoutPush_haveNoMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        assertNull(viewModel.uiState.value.topCard.letter)
        assertNull(viewModel.uiState.value.underCard.letter)
        viewModel.onCardSwiped(SwipeDirection.Right)
        assertNull(viewModel.uiState.value.topCard.letter)
    }

    @Test
    fun tappedPush_withoutMessage_showsAnimalWithoutMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val wanted = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }

        viewModel.onShowAnimalRequested(wanted.id)

        assertEquals(wanted, viewModel.uiState.value.topCard.animal)
        assertNull(viewModel.uiState.value.topCard.letter)
    }

    @Test
    fun tappedPush_withoutMessage_keepsExistingMessageOnTopCard() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val top = viewModel.uiState.value.topCard
        viewModel.onShowAnimalRequested(top.animal.id, "Erste Nachricht")

        viewModel.onShowAnimalRequested(top.animal.id)

        assertEquals("Erste Nachricht", viewModel.uiState.value.topCard.letter)
        assertEquals(top.key, viewModel.uiState.value.topCard.key)
    }

    @Test
    fun tappedPush_forAnimalAlreadyOnTop_replacesOlderMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val top = viewModel.uiState.value.topCard
        viewModel.onShowAnimalRequested(top.animal.id, "Alt")

        viewModel.onShowAnimalRequested(top.animal.id, "Neu")

        assertEquals("Neu", viewModel.uiState.value.topCard.letter)
    }

    @Test
    fun tappedNamePush_forAnimalAlreadyOnTop_keepsCard_andAddsMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val top = viewModel.uiState.value.topCard

        viewModel.onNamePromptRequested(top.animal.id, "Wie heiße ich?")

        val state = viewModel.uiState.value
        assertEquals(top.key, state.topCard.key)
        assertEquals("Wie heiße ich?", state.topCard.letter)
        assertEquals(top.animal, state.namePrompt?.animal)
    }

    @Test
    fun tappedNamePush_withoutMessage_opensDialogWithoutMessage() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val wanted = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }

        viewModel.onNamePromptRequested(wanted.id)

        assertNull(viewModel.uiState.value.topCard.letter)
        assertEquals(wanted, viewModel.uiState.value.namePrompt?.animal)
    }

    @Test
    fun tappedNamePush_forUnknownAnimal_changesNothing() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val before = viewModel.uiState.value

        viewModel.onNamePromptRequested("gibt-es-nicht", "Hallo")

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun message_staysOnPromotedCard_whenAnotherPushPushesItBack() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val first = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }
        viewModel.onShowAnimalRequested(first.id, "Erste")
        val second = ANIMALS.first { it != first }
        viewModel.onShowAnimalRequested(second.id, "Zweite")
        assertEquals("Zweite", viewModel.uiState.value.topCard.letter)

        // Die Erste wurde nie weggewischt, ihre Nachricht bleibt also erhalten.
        viewModel.onCardSwiped(SwipeDirection.Left)

        assertEquals(first, viewModel.uiState.value.topCard.animal)
        assertEquals("Erste", viewModel.uiState.value.topCard.letter)
    }

    @Test
    fun letter_survivesProcessDeath() = runTest {
        val animal = ANIMALS[3]
        createViewModel().onShowAnimalRequested(animal.id, "Ich hab an dich gedacht!")

        // Neuer Prozess: dasselbe SavedStateHandle, neues ViewModel (anders gemischt)
        val restored = createViewModel(seed = 7)
        subscribe(restored)

        val top = restored.uiState.value.topCard
        assertEquals(animal, top.animal)
        assertEquals("Ich hab an dich gedacht!", top.letter)
    }

    @Test
    fun swipedLetter_isNotRestored() = runTest {
        val first = createViewModel()
        first.onShowAnimalRequested(ANIMALS[3].id, "Hallo!")
        first.onCardSwiped(SwipeDirection.Left)

        val restored = createViewModel(seed = 7)
        subscribe(restored)

        assertNull(restored.uiState.value.topCard.letter)
    }

    @Test
    fun restoredNamePrompt_bringsItsAnimalToTop() = runTest {
        val animal = ANIMALS[4]
        createViewModel().onNamePromptRequested(animal.id)

        val restored = createViewModel(seed = 7)
        subscribe(restored)

        assertEquals(animal, restored.uiState.value.namePrompt!!.animal)
        assertEquals(animal, restored.uiState.value.topCard.animal)
    }

    @Test
    fun swipeRight_onNewAnimal_offersUndo() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal

        viewModel.onCardSwiped(SwipeDirection.Right)

        assertEquals(animal, viewModel.uiState.value.cuteUndo?.animal)
    }

    @Test
    fun swipeLeft_offersNoUndo() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)

        viewModel.onCardSwiped(SwipeDirection.Left)

        assertNull(viewModel.uiState.value.cuteUndo)
    }

    @Test
    fun swipeRight_onAlreadyCuteAnimal_offersNoUndo_soItStaysCute() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        repository.markCute(animal.id)

        viewModel.onCardSwiped(SwipeDirection.Right)

        assertNull(viewModel.uiState.value.cuteUndo)
        assertTrue(repository.ratingOf(animal.id)!!.isCute)
    }

    @Test
    fun undo_makesAnimalNotCute_andBringsItsCardBackOnTop() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val swiped = viewModel.uiState.value.topCard
        viewModel.onCardSwiped(SwipeDirection.Right)
        val nowOnTop = viewModel.uiState.value.topCard

        viewModel.onUndoCute()

        val state = viewModel.uiState.value
        assertFalse(repository.ratingOf(swiped.animal.id)!!.isCute)
        assertEquals(swiped.animal, state.topCard.animal)
        assertFalse(state.topCard.isCute)
        assertEquals(nowOnTop.key, state.underCard.key)
        assertNull(state.cuteUndo)
    }

    @Test
    fun undo_ofTheOnlyCuteAnimal_stopsDailyWork() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onCardSwiped(SwipeDirection.Right)

        viewModel.onUndoCute()

        assertEquals(1, scheduler.cancelCalls)
    }

    @Test
    fun undo_whileOtherAnimalsStayCute_keepsDailyWork() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val other = ANIMALS.first { it != viewModel.uiState.value.topCard.animal }
        repository.markCute(other.id)
        viewModel.onCardSwiped(SwipeDirection.Right)

        viewModel.onUndoCute()

        assertEquals(0, scheduler.cancelCalls)
        assertTrue(repository.ratingOf(other.id)!!.isCute)
    }

    @Test
    fun undo_keepsHeart() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onHeartGiven()
        viewModel.onCardSwiped(SwipeDirection.Right)

        viewModel.onUndoCute()

        assertTrue(repository.ratingOf(animal.id)!!.hasHeart)
    }

    @Test
    fun dismissed_keepsAnimalCute_andEndsOffer() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val animal = viewModel.uiState.value.topCard.animal
        viewModel.onCardSwiped(SwipeDirection.Right)

        viewModel.onUndoDismissed()
        viewModel.onUndoCute() // kommt zu spät: nichts passiert mehr

        assertTrue(repository.ratingOf(animal.id)!!.isCute)
        assertNull(viewModel.uiState.value.cuteUndo)
    }

    @Test
    fun secondCuteSwipe_replacesOffer_undoAffectsOnlyTheLastOne() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        val first = viewModel.uiState.value.topCard.animal
        viewModel.onCardSwiped(SwipeDirection.Right)
        val second = viewModel.uiState.value.topCard.animal
        val firstOffer = viewModel.uiState.value.cuteUndo!!.id
        viewModel.onCardSwiped(SwipeDirection.Right)

        assertEquals(second, viewModel.uiState.value.cuteUndo?.animal)
        assertNotEquals(firstOffer, viewModel.uiState.value.cuteUndo?.id)
        viewModel.onUndoCute()

        assertTrue(repository.ratingOf(first.id)!!.isCute)
        assertFalse(repository.ratingOf(second.id)!!.isCute)
    }

    @Test
    fun reset_endsOffer() = runTest {
        val viewModel = createViewModel()
        subscribe(viewModel)
        viewModel.onCardSwiped(SwipeDirection.Right)

        viewModel.onResetConfirmed()

        assertNull(viewModel.uiState.value.cuteUndo)
    }
}
