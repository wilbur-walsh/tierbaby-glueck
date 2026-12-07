package de.tierbaby.app.testutil

import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.GENERIC_LINES
import de.tierbaby.app.data.model.LineBook
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating
import de.tierbaby.app.data.repository.TierbabyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/** Fake statt Mock: verhält sich wie das echte Repository, nur im Speicher. */
class FakeTierbabyRepository(
    override val animals: List<Animal> = ANIMALS,
    genericLines: List<String> = GENERIC_LINES,
) : TierbabyRepository {

    override val defaultLines: LineBook = buildMap<String?, List<String>> {
        animals.forEach { put(it.id, it.lines) }
        put(null, genericLines)
    }

    private val lines = MutableSharedFlow<LineBook>(replay = 1)
    private val seenCount = MutableStateFlow(0L)
    private val ratings = MutableStateFlow<Map<String, Rating>>(emptyMap())
    var recordSeenCalls = 0
        private set

    /** Simuliert eine Datenbank, in die nichts geschrieben werden kann. */
    var failWrites = false

    /** Simuliert, dass die Datenbank neue Sprüche liefert. */
    suspend fun emitLines(book: LineBook) = lines.emit(book)

    fun ratingOf(animalId: String): Rating? = ratings.value[animalId]

    override fun getLinesStream(): Flow<LineBook> = lines
    override fun getSeenCountStream(): Flow<Long> = seenCount
    override fun getRatingsStream(): Flow<Map<String, Rating>> = ratings

    override suspend fun recordSeen() {
        recordSeenCalls++
        seenCount.value += 1
    }

    override suspend fun markCute(animalId: String) = update(animalId) { it.copy(isCute = true) }
    override suspend fun giveHeart(animalId: String) = update(animalId) { it.copy(hasHeart = true) }
    override suspend fun unmarkCute(animalId: String) = update(animalId) { it.copy(isCute = false) }

    val mutedNamePrompts = mutableSetOf<String>()
    val recordedGestures = mutableListOf<String>()

    override suspend fun recordGesture(animalId: String) {
        if (ratings.value[animalId]?.nickname != null) recordedGestures += animalId
    }

    override suspend fun setNickname(animalId: String, name: String): Nickname.Result {
        val result = Nickname.validate(name)
        if (result is Nickname.Result.Valid) update(animalId) { it.copy(nickname = result.name) }
        return result
    }

    override suspend fun muteNamePrompt(animalId: String) {
        mutedNamePrompts += animalId
    }

    override suspend fun resetAll(): Boolean {
        if (failWrites) return false
        ratings.value = emptyMap()
        seenCount.value = 0
        return true
    }

    private fun update(animalId: String, change: (Rating) -> Rating): Boolean {
        if (failWrites || animals.none { it.id == animalId }) return false
        ratings.value = ratings.value + (animalId to change(ratings.value[animalId] ?: Rating()))
        return true
    }
}
