package de.tierbaby.app.data.repository

import android.database.sqlite.SQLiteException
import android.util.Log
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val TAG = "TierbabyData"

/**
 * Führt einen Datenbankzugriff auf [dispatcher] aus. Schlägt er fehl (z. B. Speicher voll),
 * stürzt die App nicht ab: der Fehler wird protokolliert und [fallback] zurückgegeben.
 */
internal suspend fun <T> safeIo(dispatcher: CoroutineDispatcher, fallback: T, block: () -> T): T =
    withContext(dispatcher) {
        try {
            block()
        } catch (e: SQLiteException) {
            Log.w(TAG, "Datenbankzugriff fehlgeschlagen", e)
            fallback
        }
    }
