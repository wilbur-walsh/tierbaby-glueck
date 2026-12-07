package de.tierbaby.app.data.repository

import de.tierbaby.app.data.local.RatingLocalDataSource
import de.tierbaby.app.data.local.SentenceLocalDataSource
import de.tierbaby.app.data.local.Validation
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.LineBook
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Repository, das nur lokal arbeitet (kein Netz). Datenbankwerte werden nach dem
 * ersten Lesen im Speicher gehalten. Schreibvorgänge aktualisieren diesen Cache nur, wenn sie
 * gelungen sind: Die Anzeige zeigt nie etwas, das nicht gespeichert ist.
 */
class OfflineTierbabyRepository(
    override val animals: List<Animal>,
    genericLines: List<String>,
    private val sentences: SentenceLocalDataSource,
    private val ratingSource: RatingLocalDataSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) : TierbabyRepository {

    override val defaultLines: LineBook = buildMap<String?, List<String>> {
        animals.forEach { put(it.id, it.lines) }
        put(null, genericLines)
    }

    private val knownIds: Set<String> = animals.mapTo(HashSet()) { it.id }
    private val mutex = Mutex()
    private val lines = MutableStateFlow<LineBook?>(null)
    private val seenCount = MutableStateFlow<Long?>(null)
    private val ratings = MutableStateFlow<Map<String, Rating>?>(null)

    /**
     * true, sobald [ratings] wirklich aus der Datenbank stammt. Nach einem Lesefehler steht dort
     * nur ein leerer Ersatzwert für die Anzeige; darauf wird nie aufgebaut.
     */
    private var ratingsFromDb = false

    override fun getLinesStream(): Flow<LineBook> = lines
        .onStart { mutex.withLock { loadIfMissing(lines, defaultLines) { sentences.readLines() } } }
        .filterNotNull()

    override fun getSeenCountStream(): Flow<Long> = seenCount
        .onStart { mutex.withLock { loadIfMissing(seenCount, 0L) { sentences.readSeenCount() } } }
        .filterNotNull()

    override fun getRatingsStream(): Flow<Map<String, Rating>> = ratings
        .onStart {
            mutex.withLock {
                // Nicht lesbar: leer anzeigen, beim nächsten Zugriff erneut lesen.
                if (trustedRatings() == null && ratings.value == null) ratings.value = emptyMap()
            }
        }
        .filterNotNull()

    override suspend fun recordSeen() {
        mutex.withLock {
            val current = seenCount.value ?: 0L
            seenCount.value = safeIo(ioDispatcher, current + 1) { sentences.incrementSeenCount() }
        }
    }

    override suspend fun markCute(animalId: String) =
        updateRating(animalId, write = { ratingSource.markCute(it) }) { it.copy(isCute = true) }

    override suspend fun unmarkCute(animalId: String) =
        updateRating(animalId, write = { ratingSource.unmarkCute(it) }) {
            it.copy(isCute = false)
        }

    override suspend fun resetAll(): Boolean = mutex.withLock {
        val deleted = safeWrite(ioDispatcher) {
            ratingSource.deleteAllRatings()
            sentences.resetSeenCount()
        }
        if (deleted) {
            ratings.value = emptyMap()
            ratingsFromDb = true
            seenCount.value = 0L
        } else {
            // Vielleicht wurde nur ein Teil gelöscht: den tatsächlichen Stand neu lesen.
            ratingsFromDb = false
            trustedRatings()
        }
        deleted
    }

    override suspend fun setNickname(animalId: String, name: String): Nickname.Result {
        val result = Nickname.validate(name)
        if (result is Nickname.Result.Valid) {
            val now = clock()
            updateRating(animalId, write = { ratingSource.setNickname(it, result.name, now) }) {
                it.copy(nickname = result.name)
            }
        }
        return result
    }

    override suspend fun recordGesture(animalId: String) {
        if (!Validation.isKnownAnimal(animalId, knownIds)) return
        mutex.withLock {
            val current = trustedRatings() ?: return
            if (current[animalId]?.nickname == null) return // Gesten nur mit Namen
            safeIo(ioDispatcher, Unit) { ratingSource.recordGesture(animalId, clock()) }
        }
    }

    override suspend fun muteNamePrompt(animalId: String) {
        if (!Validation.isKnownAnimal(animalId, knownIds)) return
        mutex.withLock { safeIo(ioDispatcher, Unit) { ratingSource.muteNamePrompt(animalId) } }
    }

    override suspend fun giveHeart(animalId: String) =
        updateRating(animalId, write = { ratingSource.giveHeart(it) }) { it.copy(hasHeart = true) }

    /** Gibt true zurück, wenn gespeichert wurde. Nur dann ändert sich der Cache. */
    private suspend fun updateRating(
        animalId: String,
        write: (String) -> Unit,
        change: (Rating) -> Rating,
    ): Boolean {
        if (!Validation.isKnownAnimal(animalId, knownIds)) return false
        return mutex.withLock {
            // Ohne gelesenen Stand würde der Cache auf einem leeren Ersatzwert aufbauen.
            val current = trustedRatings() ?: return@withLock false
            if (!safeWrite(ioDispatcher) { write(animalId) }) return@withLock false
            ratings.value = current + (animalId to change(current[animalId] ?: Rating()))
            true
        }
    }

    /** Muss unter [mutex] aufgerufen werden. */
    private suspend fun <T : Any> loadIfMissing(
        target: MutableStateFlow<T?>,
        fallback: T,
        read: () -> T,
    ): T = target.value ?: safeIo(ioDispatcher, fallback, read).also { target.value = it }

    /**
     * Bewertungen, wie sie in der Datenbank stehen; null, wenn sie nicht lesbar ist.
     * Muss unter [mutex] aufgerufen werden.
     */
    private suspend fun trustedRatings(): Map<String, Rating>? {
        if (ratingsFromDb) return ratings.value
        val read = safeIo<Map<String, Rating>?>(ioDispatcher, fallback = null) {
            ratingSource.readRatings()
        } ?: return null
        ratings.value = read
        ratingsFromDb = true
        return read
    }
}
