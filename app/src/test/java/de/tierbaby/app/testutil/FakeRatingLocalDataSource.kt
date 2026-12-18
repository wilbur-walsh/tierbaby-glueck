package de.tierbaby.app.testutil

import android.database.sqlite.SQLiteException
import de.tierbaby.app.data.local.GreetingCandidate
import de.tierbaby.app.data.local.RatingLocalDataSource
import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating

/** Bewertungen und Nachrichten im Speicher; verhält sich wie die SQLite-Umsetzung. */
class FakeRatingLocalDataSource(
    private val messages: Map<String, List<String>> = emptyMap(),
) : RatingLocalDataSource {

    private data class Row(
        var cute: Boolean = false,
        var heart: Boolean = false,
        var lastAt: Long = 0,
        var lastMessage: String? = null,
        var nickname: String? = null,
        var greetCount: Int = 0,
        var namePromptAt: Int = Nickname.FIRST_PROMPT_AFTER,
        var muted: Boolean = false,
        var lastGestureAt: Long = 0,
        var lastLongingAt: Long = 0,
        var namePromptDueAt: Long = 0,
        var lastNamePromptAt: Long = 0,
    )

    private val rows = LinkedHashMap<String, Row>()

    /** Simulieren eine kaputte Datenbank (z. B. Speicher voll, gesperrt). */
    var failReads = false
    var failWrites = false

    private fun read() { if (failReads) throw SQLiteException("Lesen fehlgeschlagen") }
    private fun write() { if (failWrites) throw SQLiteException("Schreiben fehlgeschlagen") }
    var readRatingsCalls = 0
        private set

    override fun readRatings(): Map<String, Rating> {
        read()
        readRatingsCalls++
        return rows.mapValues {
            Rating(isCute = it.value.cute, hasHeart = it.value.heart, nickname = it.value.nickname)
        }
    }

    override fun markCute(animalId: String) {
        write()
        rows.getOrPut(animalId) { Row() }.cute = true
    }

    override fun giveHeart(animalId: String) {
        write()
        rows.getOrPut(animalId) { Row() }.heart = true
    }

    override fun unmarkCute(animalId: String) {
        write()
        rows[animalId]?.apply {
            cute = false
            lastAt = 0
            lastMessage = null
        }
    }

    override fun deleteAllRatings() {
        write()
        rows.clear()
    }

    override fun readGreetingCandidates(): List<GreetingCandidate> {
        read()
        return rows.filterValues { it.cute }.map { (id, row) ->
            GreetingCandidate(
                animalId = id,
                hasHeart = row.heart,
                lastGreetedAt = row.lastAt,
                lastMessage = row.lastMessage,
                nickname = row.nickname,
                greetCount = row.greetCount,
                namePromptAt = row.namePromptAt,
                namePromptMuted = row.muted,
                lastGestureAt = row.lastGestureAt,
                lastLongingAt = row.lastLongingAt,
                namePromptDueAt = row.namePromptDueAt,
                lastNamePromptAt = row.lastNamePromptAt,
            )
        }
    }

    override fun readMessages(animalId: String): List<String> {
        read()
        return messages[animalId].orEmpty()
    }

    override fun markGreeted(
        animalId: String,
        atMillis: Long,
        message: String,
        askedForName: Boolean,
        longedForGesture: Boolean,
    ) {
        write()
        rows[animalId]?.apply {
            lastAt = atMillis
            lastMessage = message
            greetCount += 1
            if (askedForName) {
                namePromptAt = greetCount + Nickname.PROMPT_INTERVAL
                lastNamePromptAt = atMillis
            }
            if (longedForGesture) lastLongingAt = atMillis
            if (namePromptDueAt == 0L) {
                namePromptDueAt = atMillis + Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS
            }
        }
    }

    override fun setNickname(animalId: String, name: String, atMillis: Long) {
        write()
        rows.getOrPut(animalId) { Row() }.apply {
            nickname = name
            if (lastGestureAt == 0L) lastGestureAt = atMillis
        }
    }

    override fun recordGesture(animalId: String, atMillis: Long) {
        write()
        rows[animalId]?.lastGestureAt = atMillis
    }

    override fun muteNamePrompt(animalId: String) {
        write()
        rows[animalId]?.muted = true
    }
}
