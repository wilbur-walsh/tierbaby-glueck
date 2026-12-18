package de.tierbaby.app.data.repository

import de.tierbaby.app.data.local.GreetingCandidate
import de.tierbaby.app.data.local.RatingLocalDataSource
import de.tierbaby.app.data.local.Validation
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.Greeting
import de.tierbaby.app.data.model.Longing
import de.tierbaby.app.data.model.Nickname
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Wählt fair aus: Es meldet sich immer ein Tierbaby, das am längsten nicht dran war
 * (bei Gleichstand per Zufall). Die Nachricht ist zufällig, aber nie zweimal
 * hintereinander dieselbe.
 *
 * Namensfrage: Hat das Tierbaby noch keinen Namen, fragt seine 3. Nachricht danach.
 * Ohne Antwort oder bei „Nein danke“ kommt die Frage 5 Nachrichten später erneut,
 * bis ein Name vergeben oder „Nicht mehr fragen“ gewählt wurde. Bei vielen süßen
 * Tierbabys dauert es reihum lange bis zur 3. Nachricht. Deshalb ist die erste Frage eine
 * Woche nach seiner ersten Nachricht fällig, und das Tierbaby darf dafür vor der Reihe
 * dran sein, aber höchstens jede zweite Nachricht: Die anderen kommen weiter dran.
 *
 * Sehnsucht: Ein Tierbaby mit Namen, das 3 Tage keine Geste bekam, bittet statt der
 * normalen Nachricht lieb um eine. Es bleibt bei höchstens einer Push-Nachricht pro Tag.
 */
class OfflineGreetingRepository(
    animals: List<Animal>,
    private val fallbackMessages: Map<String, List<String>>,
    private val ratingSource: RatingLocalDataSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val random: Random = Random.Default,
) : GreetingRepository {

    private val animalsById: Map<String, Animal> = animals.associateBy { it.id }

    // Bewusst ohne safeIo: Ein Datenbankfehler soll beim Worker ankommen, nicht als null.
    override suspend fun pickDailyGreeting(nowMillis: Long): Greeting? =
        withContext(ioDispatcher) { pick(nowMillis) }

    override suspend fun markGreeted(greeting: Greeting, nowMillis: Long) =
        withContext(ioDispatcher) {
            ratingSource.markGreeted(
                animalId = greeting.animal.id,
                atMillis = nowMillis.coerceAtLeast(0L),
                message = greeting.message,
                askedForName = greeting.asksForName,
                longedForGesture = greeting.longsForGesture,
            )
        }

    private fun pick(nowMillis: Long): Greeting? {
        val now = nowMillis.coerceAtLeast(0L)
        val candidates = ratingSource.readGreetingCandidates()
            .filter { Validation.isKnownAnimal(it.animalId, animalsById.keys) }
        if (candidates.isEmpty()) return null

        // Sehnsucht geht vor: Wer lange keine Geste bekam, darf heute lieb darum bitten.
        val longing = candidates.filter { isLonging(it, now) }
        if (longing.isNotEmpty()) return longingGreeting(longing)

        overdueNamePrompt(candidates, now)?.let { return it }

        // Wer keine gültige Nachricht hat, wird übersprungen; dann ist der Nächste dran.
        var pool = candidates
        while (pool.isNotEmpty()) {
            val longestWaiting = pool.minOf { it.lastGreetedAt }
            val chosen = pool.filter { it.lastGreetedAt == longestWaiting }.random(random)
            val messages = messagesOf(chosen)
            if (messages.isNotEmpty()) return greeting(chosen, messages, now)
            pool = pool - chosen
        }
        return null
    }

    /**
     * Ein Tierbaby, dessen erste Namensfrage überfällig ist, kommt vor der Reihe dran: das mit
     * der ältesten Frist. Nicht direkt nach einer anderen Namensfrage, damit nicht nur noch
     * gefragt wird.
     */
    private fun overdueNamePrompt(candidates: List<GreetingCandidate>, now: Long): Greeting? {
        val latest = candidates.maxBy { it.lastGreetedAt }
        val lastWasNamePrompt =
            latest.lastGreetedAt > 0 && latest.lastNamePromptAt == latest.lastGreetedAt
        if (lastWasNamePrompt) return null

        var pool = candidates.filter { isNamePromptOverdue(it, now) }
        while (pool.isNotEmpty()) {
            val earliest = pool.minOf { it.namePromptDueAt }
            val chosen = pool.filter { it.namePromptDueAt == earliest }.random(random)
            val messages = messagesOf(chosen)
            if (messages.isNotEmpty()) return greeting(chosen, messages, now)
            pool = pool - chosen
        }
        return null
    }

    private fun messagesOf(candidate: GreetingCandidate): List<String> =
        ratingSource.readMessages(candidate.animalId).ifEmpty {
            fallbackMessages[candidate.animalId].orEmpty().mapNotNull(Validation::message)
        }

    private fun greeting(chosen: GreetingCandidate, messages: List<String>, now: Long) =
        Greeting(
            animal = animalsById.getValue(chosen.animalId),
            message = pickFresh(messages, chosen.lastMessage),
            hasHeart = chosen.hasHeart,
            nickname = chosen.nickname,
            asksForName = shouldAskForName(chosen, now),
        )

    /**
     * Nur Tierbabys mit Namen (nur die können Gesten bekommen), die seit
     * [Longing.AFTER_MILLIS] keine Geste bekamen und so lange auch nicht mehr gebeten haben.
     */
    private fun isLonging(candidate: GreetingCandidate, now: Long): Boolean =
        candidate.nickname != null &&
            candidate.lastGestureAt > 0 &&
            now - candidate.lastGestureAt >= Longing.AFTER_MILLIS &&
            now - candidate.lastLongingAt >= Longing.AFTER_MILLIS

    /** Es bittet, wer am längsten auf eine Geste wartet. */
    private fun longingGreeting(longing: List<GreetingCandidate>): Greeting? {
        val oldest = longing.minOf { it.lastGestureAt }
        val chosen = longing.filter { it.lastGestureAt == oldest }.random(random)
        val messages = Longing.MESSAGES.mapNotNull(Validation::message)
        if (messages.isEmpty()) return null
        return Greeting(
            animal = animalsById.getValue(chosen.animalId),
            message = pickFresh(messages, chosen.lastMessage),
            hasHeart = chosen.hasHeart,
            nickname = chosen.nickname,
            longsForGesture = true,
        )
    }

    /** Zufällig, aber nie zweimal hintereinander dieselbe Nachricht. */
    private fun pickFresh(messages: List<String>, last: String?): String =
        messages.filter { it != last }.ifEmpty { messages }.random(random)

    private fun shouldAskForName(candidate: GreetingCandidate, now: Long): Boolean {
        val thisMessageNumber = candidate.greetCount + 1
        val byCount =
            thisMessageNumber >= maxOf(candidate.namePromptAt, Nickname.FIRST_PROMPT_AFTER)
        return mayAskForName(candidate) && (byCount || isNamePromptOverdue(candidate, now))
    }

    private fun mayAskForName(candidate: GreetingCandidate): Boolean =
        candidate.nickname == null && !candidate.namePromptMuted

    /** Noch nie gefragt, und die Frist ([GreetingCandidate.namePromptDueAt]) ist abgelaufen. */
    private fun isNamePromptOverdue(candidate: GreetingCandidate, now: Long): Boolean =
        mayAskForName(candidate) &&
            candidate.lastNamePromptAt == 0L &&
            candidate.namePromptDueAt > 0 &&
            now >= candidate.namePromptDueAt
}
