package de.tierbaby.app.data.local

import de.tierbaby.app.data.model.Nickname
import de.tierbaby.app.data.model.Rating

/** Ein süß bewertetes Tierbaby, das sich melden darf. */
data class GreetingCandidate(
    val animalId: String,
    val hasHeart: Boolean,
    val lastGreetedAt: Long,
    val lastMessage: String?,
    val nickname: String? = null,
    /** Wie viele Push-Nachrichten dieses Tier schon geschickt hat. */
    val greetCount: Int = 0,
    /** Ab dieser Nachrichtennummer wird (wieder) nach einem Namen gefragt. */
    val namePromptAt: Int = Nickname.FIRST_PROMPT_AFTER,
    val namePromptMuted: Boolean = false,
    /** Wann es zuletzt eine Geste bekam (bzw. seinen Namen); 0 = nie. */
    val lastGestureAt: Long = 0,
    /** Wann es zuletzt per Push um eine Geste gebeten hat; 0 = nie. */
    val lastLongingAt: Long = 0,
    /** Ab wann die erste Namensfrage fällig ist; 0 = noch keine Nachricht geschickt. */
    val namePromptDueAt: Long = 0,
    /** Wann es zuletzt nach einem Namen gefragt hat; 0 = nie, 1 = früher (vor Version 5). */
    val lastNamePromptAt: Long = 0,
)

/**
 * Lokale Datenquelle für Bewertungen und Push-Nachrichten. Blockierend: die Repositories
 * rufen sie immer auf dem IO-Dispatcher auf.
 */
interface RatingLocalDataSource {
    fun readRatings(): Map<String, Rating>
    fun markCute(animalId: String)

    /** Nimmt die Süß-Bewertung zurück: das Tierbaby meldet sich nicht mehr. Das Herz bleibt. */
    fun unmarkCute(animalId: String)
    fun giveHeart(animalId: String)

    /** Löscht alle Bewertungen und Herzen. */
    fun deleteAllRatings()

    /** Alle süß bewerteten Tierbabys. */
    fun readGreetingCandidates(): List<GreetingCandidate>
    fun readMessages(animalId: String): List<String>

    /**
     * Merkt sich die gesendete Nachricht und zählt mit. [askedForName] = diese Nachricht
     * hat nach einem Namen gefragt: die nächste Frage kommt [Nickname.PROMPT_INTERVAL]
     * Nachrichten später, falls bis dahin kein Name vergeben wurde. Die erste Nachricht
     * startet die Frist [Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS] für die erste Frage.
     */
    fun markGreeted(
        animalId: String,
        atMillis: Long,
        message: String,
        askedForName: Boolean,
        longedForGesture: Boolean = false,
    )

    /**
     * [name] muss vorher mit [Nickname.validate] geprüft sein. Startet beim ersten Namen
     * auch die Uhr für die Sehnsucht nach Gesten ([atMillis]).
     */
    fun setNickname(animalId: String, name: String, atMillis: Long)

    /** Das Tierbaby hat gerade eine liebe Geste bekommen. */
    fun recordGesture(animalId: String, atMillis: Long)

    /** „Nicht mehr fragen“. */
    fun muteNamePrompt(animalId: String)
}

/** Umsetzung mit SQLite. */
class SqliteRatingLocalDataSource(private val db: TierDb) : RatingLocalDataSource {

    override fun readRatings(): Map<String, Rating> {
        val result = HashMap<String, Rating>()
        val sql = "SELECT animal_id, cute, heart, nickname FROM rating"
        db.readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                result[c.getString(0)] = Rating(
                    isCute = c.getInt(1) == 1,
                    hasHeart = c.getInt(2) == 1,
                    nickname = if (c.isNull(3)) null else validNickname(c.getString(3)),
                )
            }
        }
        return result
    }

    override fun markCute(animalId: String) = setFlag(animalId, "cute")

    override fun giveHeart(animalId: String) = setFlag(animalId, "heart")

    override fun unmarkCute(animalId: String) {
        db.writableDatabase.execSQL(
            "UPDATE rating SET cute = 0, last_greeted_at = 0, last_message = NULL " +
                "WHERE animal_id = ?",
            arrayOf(animalId),
        )
    }

    override fun deleteAllRatings() {
        db.writableDatabase.execSQL("DELETE FROM rating")
    }

    /** [column] ist immer eine feste Konstante aus dieser Klasse, nie eine Eingabe. */
    private fun setFlag(animalId: String, column: String) {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            // Kein UPSERT: das gibt es erst ab SQLite 3.24 (Android 11).
            w.execSQL("INSERT OR IGNORE INTO rating(animal_id) VALUES(?)", arrayOf(animalId))
            w.execSQL("UPDATE rating SET $column = 1 WHERE animal_id = ?", arrayOf(animalId))
            w.setTransactionSuccessful()
        } finally {
            w.endTransaction()
        }
    }

    override fun readGreetingCandidates(): List<GreetingCandidate> {
        val result = ArrayList<GreetingCandidate>()
        db.readableDatabase.rawQuery(
            "SELECT animal_id, heart, last_greeted_at, last_message, nickname, greet_count, " +
                "name_prompt_at, name_prompt_muted, last_gesture_at, last_longing_at, " +
                "name_prompt_due_at, last_name_prompt_at FROM rating WHERE cute = 1",
            null,
        ).use { c ->
            while (c.moveToNext()) {
                result += GreetingCandidate(
                    animalId = c.getString(0),
                    hasHeart = c.getInt(1) == 1,
                    lastGreetedAt = c.getLong(2),
                    lastMessage = if (c.isNull(3)) null else c.getString(3),
                    nickname = if (c.isNull(4)) null else validNickname(c.getString(4)),
                    greetCount = c.getInt(5),
                    namePromptAt = c.getInt(6),
                    namePromptMuted = c.getInt(7) == 1,
                    lastGestureAt = c.getLong(8),
                    lastLongingAt = c.getLong(9),
                    namePromptDueAt = c.getLong(10),
                    lastNamePromptAt = c.getLong(11),
                )
            }
        }
        return result
    }

    override fun readMessages(animalId: String): List<String> {
        val result = ArrayList<String>()
        val sql = "SELECT text FROM message WHERE animal_id = ?"
        db.readableDatabase.rawQuery(sql, arrayOf(animalId)).use { c ->
            while (c.moveToNext()) Validation.message(c.getString(0))?.let(result::add)
        }
        return result
    }

    override fun markGreeted(
        animalId: String,
        atMillis: Long,
        message: String,
        askedForName: Boolean,
        longedForGesture: Boolean,
    ) {
        // Rechts vom = gelten die alten Werte: greet_count + 1 ist der neue Stand.
        db.writableDatabase.execSQL(
            "UPDATE rating SET last_greeted_at = ?, last_message = ?, " +
                "greet_count = greet_count + 1, " +
                "name_prompt_at = CASE WHEN ? = 1 THEN greet_count + 1 + ? " +
                "ELSE name_prompt_at END, " +
                "last_longing_at = CASE WHEN ? = 1 THEN ? ELSE last_longing_at END, " +
                "name_prompt_due_at = CASE WHEN name_prompt_due_at = 0 THEN ? " +
                "ELSE name_prompt_due_at END, " +
                "last_name_prompt_at = CASE WHEN ? = 1 THEN ? ELSE last_name_prompt_at END " +
                "WHERE animal_id = ?",
            arrayOf<Any>(
                atMillis,
                message,
                if (askedForName) 1 else 0,
                Nickname.PROMPT_INTERVAL,
                if (longedForGesture) 1 else 0,
                atMillis,
                atMillis + Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS,
                if (askedForName) 1 else 0,
                atMillis,
                animalId,
            ),
        )
    }

    override fun setNickname(animalId: String, name: String, atMillis: Long) {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            w.execSQL("INSERT OR IGNORE INTO rating(animal_id) VALUES(?)", arrayOf(animalId))
            w.execSQL(
                "UPDATE rating SET nickname = ?, last_gesture_at = " +
                    "CASE WHEN last_gesture_at = 0 THEN ? ELSE last_gesture_at END " +
                    "WHERE animal_id = ?",
                arrayOf<Any>(name, atMillis, animalId),
            )
            w.setTransactionSuccessful()
        } finally {
            w.endTransaction()
        }
    }

    override fun recordGesture(animalId: String, atMillis: Long) {
        db.writableDatabase.execSQL(
            "UPDATE rating SET last_gesture_at = ? WHERE animal_id = ?",
            arrayOf<Any>(atMillis, animalId),
        )
    }

    override fun muteNamePrompt(animalId: String) {
        db.writableDatabase.execSQL(
            "UPDATE rating SET name_prompt_muted = 1 WHERE animal_id = ?",
            arrayOf(animalId),
        )
    }

    /** Auch beim Lesen prüfen: ungültige Werte werden ignoriert statt angezeigt. */
    private fun validNickname(raw: String?): String? =
        (raw?.let(Nickname::validate) as? Nickname.Result.Valid)?.name
}
