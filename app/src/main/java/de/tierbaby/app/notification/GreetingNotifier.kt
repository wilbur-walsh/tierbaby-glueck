package de.tierbaby.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.tierbaby.app.LaunchRequest
import de.tierbaby.app.MainActivity
import de.tierbaby.app.R
import de.tierbaby.app.data.model.ANIMALS
import de.tierbaby.app.data.model.Greeting
import de.tierbaby.app.ui.components.renderAnimalBitmap

/** Zeigt die tägliche Nachricht an. */
interface GreetingNotifier {
    fun canPost(): Boolean
    fun post(greeting: Greeting)

    /** Entfernt eine angezeigte Nachricht. */
    fun cancelShown()
}

class AndroidGreetingNotifier(private val context: Context) : GreetingNotifier {

    private val manager = NotificationManagerCompat.from(context)

    override fun canPost(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission") // wird in canPost() geprüft
    override fun post(greeting: Greeting) {
        if (!canPost()) return
        createChannel()

        val density = context.resources.displayMetrics.density
        fun render(sizeDp: Int) = renderAnimalBitmap(
            animal = greeting.animal,
            sizePx = (sizeDp * density).toInt(),
            hasHeart = greeting.hasHeart,
            density = density,
        )
        val icon = render(LARGE_ICON_DP)
        val picture = render(PICTURE_DP)

        // Tippen öffnet die App bei genau diesem Tierbaby, mit seiner Nachricht zum
        // Nachlesen; bei der Namensfrage öffnet sich zusätzlich der Namensdialog.
        val request = if (greeting.asksForName) {
            LaunchRequest.NamePrompt(greeting.animal.id, greeting.message)
        } else {
            LaunchRequest.ShowAnimal(greeting.animal.id, greeting.message)
        }
        val openApp = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            MainActivity.intent(context, request),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = if (greeting.longsForGesture) {
            R.string.greeting_title_longing
        } else {
            R.string.greeting_title
        }
        val text = if (greeting.asksForName) {
            greeting.message + "\n\n" + context.getString(R.string.name_prompt_question)
        } else {
            greeting.message
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_heart)
            .setColor(ContextCompat.getColor(context, R.color.accent))
            .setContentTitle(context.getString(title, greeting.displayName))
            .setContentText(text)
            .setLargeIcon(icon)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(picture)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(text),
            )
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            // Kein setOnlyAlertOnce: ersetzt die neue Nachricht eine ungelesene von gestern,
            // soll sie trotzdem klingeln. Gepostet wird ohnehin nur einmal am Tag.
            .setContentIntent(openApp)
            .setAutoCancel(true)
        if (greeting.asksForName) {
            builder.addAction(
                R.drawable.ic_stat_heart,
                context.getString(R.string.name_action),
                openApp,
            )
        }
        if (greeting.longsForGesture) {
            builder.addAction(
                R.drawable.ic_stat_heart,
                context.getString(R.string.longing_action),
                openApp,
            )
        }
        builder.addAction(stopAction(greeting))
        val notification = builder.build()

        // Feste ID: die neue Nachricht ersetzt die von gestern, statt sich zu stapeln.
        manager.notify(NOTIFICATION_ID, notification)
    }

    override fun cancelShown() {
        manager.cancel(NOTIFICATION_ID)
    }

    /** Knopf „Nicht mehr melden“: meldet genau dieses Tierbaby ab, ohne die App zu öffnen. */
    private fun stopAction(greeting: Greeting): NotificationCompat.Action {
        val intent = Intent(context, StopGreetingsReceiver::class.java)
            .putExtra(StopGreetingsReceiver.EXTRA_ANIMAL_ID, greeting.animal.id)
        val pending = PendingIntent.getBroadcast(
            context,
            // eigener Request-Code pro Tier (Platz im Katalog, kollisionsfrei), damit Android
            // die Extras nicht vermischt
            STOP_REQUEST_BASE + ANIMALS.indexOfFirst { it.id == greeting.animal.id }
                .coerceAtLeast(0),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_stat_heart,
            context.getString(R.string.action_stop_greetings),
            pending,
        ).build()
    }

    private fun createChannel() {
        val importance = NotificationManagerCompat.IMPORTANCE_DEFAULT
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, importance)
            .setName(context.getString(R.string.channel_greetings_name))
            .setDescription(context.getString(R.string.channel_greetings_description))
            .build()
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "daily_greetings"
        const val NOTIFICATION_ID = 1
        const val REQUEST_OPEN_APP = 0
        const val STOP_REQUEST_BASE = 1000
        const val LARGE_ICON_DP = 64
        const val PICTURE_DP = 240
    }
}
