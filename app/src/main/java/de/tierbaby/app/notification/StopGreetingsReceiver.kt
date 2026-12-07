package de.tierbaby.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.tierbaby.app.TierbabyApplication
import kotlinx.coroutines.launch

/** Empfängt den Knopf „Nicht mehr melden“ aus der Push-Nachricht. Nicht exportiert. */
class StopGreetingsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val animalId = intent.getStringExtra(EXTRA_ANIMAL_ID) ?: return
        val container = (context.applicationContext as TierbabyApplication).container
        // goAsync: kurze Datenbankarbeit darf den Main-Thread nicht blockieren
        val pending = goAsync()
        container.applicationScope.launch {
            try {
                container.stopGreetings(animalId)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ANIMAL_ID = "de.tierbaby.app.extra.ANIMAL_ID"
    }
}
