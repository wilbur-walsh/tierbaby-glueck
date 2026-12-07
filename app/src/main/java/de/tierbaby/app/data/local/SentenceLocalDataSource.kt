package de.tierbaby.app.data.local

import de.tierbaby.app.data.model.LineBook

/**
 * Lokale Datenquelle für Sprüche und Zähler. Blockierend: das Repository ruft sie
 * immer auf dem IO-Dispatcher auf.
 */
interface SentenceLocalDataSource {
    fun readLines(): LineBook
    fun readSeenCount(): Long

    /** Erhöht den Zähler atomar und gibt den neuen Stand zurück. */
    fun incrementSeenCount(): Long

    /** Setzt den Zähler auf 0. */
    fun resetSeenCount()
}

/** Umsetzung mit SQLite. */
class SqliteSentenceLocalDataSource(private val db: TierDb) : SentenceLocalDataSource {

    override fun readLines(): LineBook {
        val book = HashMap<String?, MutableList<String>>()
        db.readableDatabase.rawQuery("SELECT animal_id, text FROM sentence", null).use { c ->
            while (c.moveToNext()) {
                val id = if (c.isNull(0)) null else c.getString(0)
                val text = Validation.line(c.getString(1)) ?: continue
                book.getOrPut(id) { ArrayList() }.add(text)
            }
        }
        return book
    }

    override fun readSeenCount(): Long =
        db.readableDatabase.rawQuery(
            "SELECT value FROM stat WHERE key = ?",
            arrayOf(TierDb.KEY_SEEN),
        ).use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        }

    override fun resetSeenCount() {
        db.writableDatabase.execSQL(
            "UPDATE stat SET value = 0 WHERE key = ?",
            arrayOf(TierDb.KEY_SEEN),
        )
    }

    override fun incrementSeenCount(): Long {
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            w.execSQL("UPDATE stat SET value = value + 1 WHERE key = ?", arrayOf(TierDb.KEY_SEEN))
            val v = readSeenCount()
            w.setTransactionSuccessful()
            return v
        } finally {
            w.endTransaction()
        }
    }
}
