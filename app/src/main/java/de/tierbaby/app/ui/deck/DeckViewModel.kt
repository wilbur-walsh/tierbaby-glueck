package de.tierbaby.app.ui.deck

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.tierbaby.app.TierbabyApplication
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.LineBook
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating
import de.tierbaby.app.data.repository.TierbabyRepository
import de.tierbaby.app.domain.ResetAppUseCase
import de.tierbaby.app.notification.GreetingScheduler
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Kartenstapel-Logik. Kennt weder Context noch Activity; Daten kommen über das Repository.
 * Ausgabe: [uiState]. Eingaben: [onCardSwiped], [onHeartGiven], [onResetConfirmed] und
 * der Namensdialog ([onNamePromptRequested], [onNameSubmitted], [onNameDeclined],
 * [onAskLater], [onNeverAskAgain], [onNamePromptDismissed]).
 * Abmelden einzelner Tierbabys gibt es bewusst nur in der Push-Nachricht.
 */
class DeckViewModel(
    private val repository: TierbabyRepository,
    private val greetingScheduler: GreetingScheduler,
    private val resetApp: ResetAppUseCase,
    private val random: Random = Random.Default,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private var lineBook: LineBook = repository.defaultLines
    private val drawPile = ArrayList<Animal>()
    private var lastDrawn: Animal? = null
    private var nextKey = 0L

    /** [letter]: Text der Push-Nachricht, über die das Tierbaby geöffnet wurde. */
    private data class DrawnCard(
        val key: Long,
        val animal: Animal,
        val line: String,
        val letter: String? = null,
    )
    private data class Deck(val top: DrawnCard, val under: DrawnCard)

    // Die ersten Karten entstehen sofort aus dem Katalog im Speicher (kein Warten auf SQLite).
    private val deck = MutableStateFlow(Deck(drawCard(), drawCard()))

    /** Welches Tier gerade nach einem Namen fragt; der Schritt ergibt sich daraus. */
    private data class NamePrompt(val animal: Animal, val step: NamePromptStep)
    // Überlebt auch, wenn Android die App im Hintergrund beendet: die offene Frage bleibt.
    private val namePrompt = MutableStateFlow(restoreNamePrompt())

    /** Zuletzt neu gesüßte Karte, solange „Rückgängig“ angeboten wird. */
    private val cuteUndo = MutableStateFlow<DrawnCard?>(null)

    val uiState: StateFlow<DeckUiState> = combine(
        deck,
        repository.getSeenCountStream().onStart { emit(INITIAL_SEEN) },
        repository.getRatingsStream().onStart { emit(emptyMap()) },
        namePrompt,
        cuteUndo,
    ) { d, seen, ratings, prompt, undo ->
        DeckUiState(
            topCard = d.top.toUiState(ratings),
            underCard = d.under.toUiState(ratings),
            seenCount = seen.coerceAtLeast(INITIAL_SEEN),
            hasCuteAnimals = ratings.values.any { it.isCute },
            namePrompt = prompt?.let {
                NamePromptUiState(
                    animal = it.animal,
                    hasHeart = ratings[it.animal.id]?.hasHeart == true,
                    step = it.step,
                )
            },
            cuteUndo = undo?.let { CuteUndoUiState(id = it.key, animal = it.animal) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeckUiState(
            topCard = deck.value.top.toUiState(emptyMap()),
            underCard = deck.value.under.toUiState(emptyMap()),
            seenCount = INITIAL_SEEN,
        ),
    )

    init {
        // Vor den Sammlern unten: die schreiben sonst den frisch gemischten Stapel weg.
        restoreTopCard()
        viewModelScope.launch {
            repository.getLinesStream().collect { if (it.isNotEmpty()) lineBook = it }
        }
        viewModelScope.launch {
            namePrompt.collect {
                savedState[KEY_PROMPT_ANIMAL] = it?.animal?.id
                savedState[KEY_PROMPT_STEP] = it?.step?.name
            }
        }
        viewModelScope.launch {
            // Das Briefchen der obersten Karte überlebt, wenn Android die App beendet:
            // Die Push-Nachricht ist dann schon weg, nachlesen geht nur noch hier.
            deck.collect { d ->
                val letter = d.top.letter
                savedState[KEY_LETTER_ANIMAL] = if (letter != null) d.top.animal.id else null
                savedState[KEY_LETTER] = letter
            }
        }
        viewModelScope.launch { repository.recordSeen() } // die erste Karte zählt mit
        viewModelScope.launch {
            // Selbstheilung: Gibt es süße Tierbabys, muss eine Nachricht geplant sein.
            // Ersetzt dabei auch den festen 9-Uhr-Plan älterer Versionen.
            val anyCute = repository.getRatingsStream().first().values.any { it.isCute }
            if (anyCute) greetingScheduler.scheduleDaily()
        }
    }

    /**
     * Die oberste Karte wurde weggewischt: die untere rückt nach, eine neue kommt darunter.
     * Nach rechts gewischt heißt „süß“: das Tierbaby meldet sich ab jetzt per Push.
     */
    fun onCardSwiped(direction: SwipeDirection) {
        val current = deck.value
        deck.value = Deck(top = current.under, under = drawCard())
        viewModelScope.launch {
            if (direction == SwipeDirection.Right) {
                val animalId = current.top.animal.id
                val wasCute = repository.getRatingsStream().first()[animalId]?.isCute == true
                // Nur planen, was gespeichert ist: Sonst fände der Worker kein Tierbaby.
                if (repository.markCute(animalId)) {
                    greetingScheduler.scheduleDaily()
                    // Rückgängig nur, wenn sich etwas geändert hat: War es schon süß, bleibt es.
                    cuteUndo.value = if (wasCute) null else current.top
                }
            }
            repository.recordSeen()
        }
    }

    /**
     * „Rückgängig“ nach dem Süßen: Das Tierbaby ist nicht mehr süß und meldet sich nicht,
     * seine Karte kommt wieder nach oben. Ist danach kein Tierbaby mehr süß, endet auch die
     * tägliche Hintergrundarbeit. Herz und Name bleiben unberührt.
     */
    fun onUndoCute() {
        val card = cuteUndo.value ?: return
        cuteUndo.value = null
        deck.value = Deck(top = card.copy(key = nextKey++), under = deck.value.top)
        viewModelScope.launch {
            if (repository.unmarkCute(card.animal.id)) {
                val anyCuteLeft = repository.getRatingsStream().first().values.any { it.isCute }
                if (!anyCuteLeft) greetingScheduler.cancelDaily()
            }
        }
    }

    /** Die Leiste „Rückgängig“ ist abgelaufen oder wurde weggewischt: Süß bleibt süß. */
    fun onUndoDismissed() {
        cuteUndo.value = null
    }

    /** Die oberste Karte bekommt ein Herz: ihre Augen funkeln ab jetzt. */
    fun onHeartGiven() {
        val animalId = deck.value.top.animal.id
        viewModelScope.launch { repository.giveHeart(animalId) }
    }

    /**
     * Alles löschen und neu anfangen wie beim ersten Start: frisch gemischter Stapel,
     * keine Bewertungen, keine Herzen, Zähler beginnt wieder bei der ersten Karte.
     */
    fun onResetConfirmed() {
        cuteUndo.value = null
        viewModelScope.launch {
            resetApp()
            drawPile.clear()
            lastDrawn = null
            deck.value = Deck(drawCard(), drawCard())
            repository.recordSeen()
        }
    }

    /** Eine liebe Geste wurde gegeben; das Repository merkt sich den Zeitpunkt. */
    fun onGestureGiven(animalId: String) {
        viewModelScope.launch { repository.recordGesture(animalId) }
    }

    /**
     * Eine Push-Nachricht wurde angetippt: Ihr Tierbaby kommt oben auf den Stapel, die
     * bisherige Karte rutscht darunter. Die Nachricht [message] steht zum Nachlesen auf
     * der Karte, bis sie weggewischt wird.
     */
    fun onShowAnimalRequested(animalId: String, message: String? = null) {
        val animal = repository.animals.firstOrNull { it.id == animalId } ?: return
        val current = deck.value
        deck.value = if (current.top.animal == animal) {
            // Liegt schon oben: nur die Nachricht dazulegen, die Karte bleibt dieselbe.
            current.copy(top = current.top.copy(letter = message ?: current.top.letter))
        } else {
            Deck(
                top = DrawnCard(
                    key = nextKey++,
                    animal = animal,
                    line = lineFor(animal),
                    letter = message,
                ),
                under = current.top,
            )
        }
    }

    /**
     * Eine Push-Nachricht hat nach einem Namen gefragt und wurde angetippt: Das Tierbaby
     * kommt mit seiner Nachricht nach oben, darüber öffnet sich der Namensdialog.
     */
    fun onNamePromptRequested(animalId: String, message: String? = null) {
        val animal = repository.animals.firstOrNull { it.id == animalId } ?: return
        onShowAnimalRequested(animalId, message)
        namePrompt.value = NamePrompt(animal, NamePromptStep.AskForName)
    }

    /**
     * Speichert den Namen. Die Eingabe ist in der Oberfläche schon geprüft; das Repository
     * prüft erneut. Nur bei gültigem Namen schließt sich der Dialog.
     */
    fun onNameSubmitted(name: String) {
        val prompt = namePrompt.value ?: return
        if (Nickname.validate(name) !is Nickname.Result.Valid) return
        namePrompt.value = null
        viewModelScope.launch { repository.setNickname(prompt.animal.id, name) }
    }

    /** „Nein danke“: als Nächstes fragen, ob später erneut gefragt werden soll. */
    fun onNameDeclined() {
        namePrompt.update { it?.copy(step = NamePromptStep.Declined) }
    }

    /**
     * „Später fragen“. Der nächste Termin (5 Nachrichten später) wurde schon beim Senden
     * der Frage gespeichert; hier ist nichts weiter zu tun.
     */
    fun onAskLater() {
        namePrompt.value = null
    }

    /** „Nicht mehr fragen“. */
    fun onNeverAskAgain() {
        val prompt = namePrompt.value ?: return
        namePrompt.value = null
        viewModelScope.launch { repository.muteNamePrompt(prompt.animal.id) }
    }

    /** Dialog ohne Wahl geschlossen: wie „Später fragen“. */
    fun onNamePromptDismissed() {
        namePrompt.value = null
    }

    /**
     * Nach einem Neustart durch Android: Das Tierbaby mit Briefchen kommt wieder nach oben.
     * Ohne Brief, aber mit offenem Namensdialog, kommt dessen Tierbaby nach oben, damit
     * Dialog und Karte zusammenpassen.
     */
    private fun restoreTopCard() {
        val letterAnimal = savedState.get<String>(KEY_LETTER_ANIMAL)
        val letter = savedState.get<String>(KEY_LETTER)
        when {
            letterAnimal != null && letter != null -> onShowAnimalRequested(letterAnimal, letter)
            else -> namePrompt.value?.let { onShowAnimalRequested(it.animal.id) }
        }
    }

    private fun restoreNamePrompt(): NamePrompt? {
        val id = savedState.get<String>(KEY_PROMPT_ANIMAL) ?: return null
        val animal = repository.animals.firstOrNull { it.id == id } ?: return null
        val step = NamePromptStep.entries
            .firstOrNull { it.name == savedState.get<String>(KEY_PROMPT_STEP) }
            ?: NamePromptStep.AskForName
        return NamePrompt(animal, step)
    }

    /** Ziehen ohne Zurücklegen: jedes Tier einmal pro Runde, nie zweimal direkt hintereinander. */
    private fun drawAnimal(): Animal {
        if (drawPile.isEmpty()) {
            drawPile.addAll(repository.animals.shuffled(random))
            if (drawPile.size > 1 && drawPile.last() == lastDrawn) {
                drawPile.add(0, drawPile.removeAt(drawPile.lastIndex))
            }
        }
        return drawPile.removeAt(drawPile.lastIndex).also { lastDrawn = it }
    }

    private fun lineFor(animal: Animal): String {
        val own = lineBook[animal.id].orEmpty().ifEmpty { animal.lines }
        val generic = lineBook[null].orEmpty()
        val pool = if (generic.isEmpty() || random.nextFloat() < OWN_LINE_SHARE) own else generic
        return pool.randomOrNull(random) ?: own.randomOrNull(random).orEmpty()
    }

    private fun drawCard(): DrawnCard {
        val animal = drawAnimal()
        return DrawnCard(key = nextKey++, animal = animal, line = lineFor(animal))
    }

    private fun DrawnCard.toUiState(ratings: Map<String, Rating>): CardUiState {
        val rating = ratings[animal.id]
        return CardUiState(
            key = key,
            animal = animal,
            line = line,
            isCute = rating?.isCute == true,
            hasHeart = rating?.hasHeart == true,
            nickname = rating?.nickname,
            // Belohnen mit Gesten gibt es nur für Tierbabys mit Namen
            gestures = if (rating?.nickname != null) Gesture.entries else emptyList(),
            letter = letter,
        )
    }

    companion object {
        private const val INITIAL_SEEN = 1L
        private const val OWN_LINE_SHARE = 0.6f
        private const val KEY_PROMPT_ANIMAL = "namePromptAnimal"
        private const val KEY_PROMPT_STEP = "namePromptStep"
        private const val KEY_LETTER_ANIMAL = "letterAnimal"
        private const val KEY_LETTER = "letter"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as TierbabyApplication).container
                DeckViewModel(
                    repository = container.tierbabyRepository,
                    greetingScheduler = container.greetingScheduler,
                    resetApp = container.resetApp,
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
