package de.tierbaby.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import de.tierbaby.app.data.model.Animal
import de.tierbaby.app.data.model.Nickname

/**
 * SQLite-Schema der App. Wird beim ersten Öffnen aus dem Katalog befüllt.
 *
 * Version 1: Sprüche (`sentence`) und Zähler (`stat`).
 * Version 2: Bewertungen (`rating`) und Push-Nachrichten (`message`).
 * Version 3: Namen und Namensfrage (`rating.nickname`, `greet_count`, `name_prompt_at`,
 * `name_prompt_muted`).
 * Version 4: Sehnsucht nach Gesten (`last_gesture_at`, `last_longing_at`).
 * Version 5: Frist für die erste Namensfrage (`name_prompt_due_at`, `last_name_prompt_at`).
 *
 * [name] = null erzeugt eine reine Speicher-Datenbank (für Tests).
 */
class TierDb(
    context: Context,
    private val seedAnimals: List<Animal>,
    private val seedGenericLines: List<String>,
    private val seedGreetings: Map<String, List<String>>,
    name: String? = NAME,
) : SQLiteOpenHelper(context.applicationContext, name, null, VERSION) {

    init {
        // WAL: Schreibzugriffe blockieren keine Lesezugriffe und sind günstiger für den Akku.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createVersion1(db)
        createVersion2(db)
        createVersion3(db)
        createVersion4(db)
        createVersion5(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createVersion2(db)
        if (oldVersion < 3) createVersion3(db)
        if (oldVersion < 4) createVersion4(db)
        if (oldVersion < 5) createVersion5(db)
    }

    private fun createVersion5(db: SQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN name_prompt_due_at INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(name_prompt_due_at >= 0)",
        )
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN last_name_prompt_at INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(last_name_prompt_at >= 0)",
        )
        // Tierbabys, die sich schon gemeldet haben, bekommen die Frist ab ihrer letzten
        // Nachricht. Sonst müssten sie nach dem Update wieder ganz von vorn warten.
        db.execSQL(
            "UPDATE rating SET name_prompt_due_at = last_greeted_at + " +
                "${Nickname.FIRST_PROMPT_MAX_WAIT_MILLIS} WHERE greet_count > 0",
        )
        // Wer schon einmal gefragt hat (name_prompt_at wurde weitergezählt), hat seine erste
        // Frage hinter sich. Der Zeitpunkt ist unbekannt: 1 = „früher“.
        db.execSQL(
            "UPDATE rating SET last_name_prompt_at = 1 " +
                "WHERE name_prompt_at > ${Nickname.FIRST_PROMPT_AFTER}",
        )
    }

    private fun createVersion4(db: SQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN last_gesture_at INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(last_gesture_at >= 0)",
        )
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN last_longing_at INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(last_longing_at >= 0)",
        )
        // Schon benannte Tierbabys starten mit „jetzt“, statt sofort Sehnsucht zu haben.
        db.execSQL(
            "UPDATE rating SET last_gesture_at = CAST(strftime('%s', 'now') AS INTEGER) * 1000 " +
                "WHERE nickname IS NOT NULL",
        )
    }

    /** Nur Spalten ergänzen: bestehende Bewertungen bleiben erhalten. */
    private fun createVersion3(db: SQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN greet_count INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(greet_count >= 0)",
        )
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN nickname TEXT CHECK(nickname IS NULL OR " +
                "length(trim(nickname)) BETWEEN 1 AND ${Nickname.MAX_LENGTH})",
        )
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN name_prompt_at INTEGER NOT NULL " +
                "DEFAULT ${Nickname.FIRST_PROMPT_AFTER} CHECK(name_prompt_at >= 0)",
        )
        db.execSQL(
            "ALTER TABLE rating ADD COLUMN name_prompt_muted INTEGER NOT NULL DEFAULT 0 " +
                "CHECK(name_prompt_muted IN (0, 1))",
        )
    }

    private fun createVersion1(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sentence(
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id TEXT,
                text TEXT NOT NULL CHECK(length(trim(text)) BETWEEN 1 AND ${Validation.MAX_LINE}),
                UNIQUE(animal_id, text)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX sentence_animal ON sentence(animal_id)")
        db.execSQL(
            """
            CREATE TABLE stat(
                key TEXT PRIMARY KEY NOT NULL,
                value INTEGER NOT NULL DEFAULT 0 CHECK(value >= 0)
            )
            """.trimIndent()
        )
        db.execSQL("INSERT INTO stat(key, value) VALUES('$KEY_SEEN', 0)")

        val insert =
            db.compileStatement("INSERT OR IGNORE INTO sentence(animal_id, text) VALUES(?, ?)")
        fun put(animalId: String?, raw: String) {
            val text = Validation.line(raw) ?: return
            insert.clearBindings()
            if (animalId == null) insert.bindNull(1) else insert.bindString(1, animalId)
            insert.bindString(2, text)
            insert.executeInsert()
        }
        seedAnimals.forEach { a -> a.lines.forEach { put(a.id, it) } }
        seedGenericLines.forEach { put(null, it) }
        insert.close()
    }

    private fun createVersion2(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE rating(
                animal_id TEXT PRIMARY KEY NOT NULL,
                cute INTEGER NOT NULL DEFAULT 0 CHECK(cute IN (0, 1)),
                heart INTEGER NOT NULL DEFAULT 0 CHECK(heart IN (0, 1)),
                last_greeted_at INTEGER NOT NULL DEFAULT 0 CHECK(last_greeted_at >= 0),
                last_message TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE message(
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                animal_id TEXT NOT NULL,
                text TEXT NOT NULL
                    CHECK(length(trim(text)) BETWEEN 1 AND ${Validation.MAX_MESSAGE}),
                UNIQUE(animal_id, text)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX message_animal ON message(animal_id)")

        val known = seedAnimals.mapTo(HashSet()) { it.id }
        val insert =
            db.compileStatement("INSERT OR IGNORE INTO message(animal_id, text) VALUES(?, ?)")
        seedGreetings.forEach { (animalId, messages) ->
            if (!Validation.isKnownAnimal(animalId, known)) return@forEach
            messages.forEach { raw ->
                val text = Validation.message(raw) ?: return@forEach
                insert.clearBindings()
                insert.bindString(1, animalId)
                insert.bindString(2, text)
                insert.executeInsert()
            }
        }
        insert.close()
    }

    companion object {
        const val NAME = "tierbaby.db"
        private const val VERSION = 5
        const val KEY_SEEN = "seen"
    }
}
