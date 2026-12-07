package de.tierbaby.app.notification

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * Lost die Uhrzeit der täglichen Nachricht aus: jeden Tag anders, immer zwischen
 * 07:00 und 22:00 Uhr Ortszeit. Reine Logik ohne Android, daher direkt testbar.
 */
class GreetingTimePicker(private val random: Random = Random.Default) {

    /**
     * Nächster Zeitpunkt nach [now].
     * [greetedToday] = heute kam schon eine Nachricht (oder wurde bewusst ausgelassen):
     * dann frühestens morgen, sonst wenn möglich noch heute.
     */
    fun nextTime(now: ZonedDateTime, greetedToday: Boolean): ZonedDateTime {
        val today = now.toLocalDate()
        if (!greetedToday) {
            val earliest = now.plusMinutes(LEAD_MINUTES)
            val windowStart = at(today, now, WINDOW_START)
            val from = if (earliest.isAfter(windowStart)) earliest else windowStart
            val until = at(today, now, WINDOW_END)
            if (Duration.between(from, until).toMinutes() >= MIN_WINDOW_MINUTES) {
                return randomBetween(from, until)
            }
        }
        val tomorrow = today.plusDays(1)
        return randomBetween(at(tomorrow, now, WINDOW_START), at(tomorrow, now, WINDOW_END))
    }

    /** true zwischen 07:00 (einschließlich) und 22:00 Uhr (ausschließlich). */
    fun isWithinWindow(now: ZonedDateTime): Boolean {
        val time = now.toLocalTime()
        return !time.isBefore(WINDOW_START) && time.isBefore(WINDOW_END)
    }

    /** ZonedDateTime.of verschiebt Uhrzeiten in einer Zeitumstellungs-Lücke automatisch. */
    private fun at(date: LocalDate, zoneOf: ZonedDateTime, time: LocalTime): ZonedDateTime =
        ZonedDateTime.of(date, time, zoneOf.zone)

    private fun randomBetween(from: ZonedDateTime, until: ZonedDateTime): ZonedDateTime {
        val seconds = Duration.between(from, until).seconds
        return if (seconds <= 0) from else from.plusSeconds(random.nextLong(seconds))
    }

    companion object {
        val WINDOW_START: LocalTime = LocalTime.of(7, 0)
        val WINDOW_END: LocalTime = LocalTime.of(22, 0)

        /** Nicht sofort nach dem Bewerten: mindestens eine halbe Stunde Abstand. */
        private const val LEAD_MINUTES = 30L

        /** Lohnt sich heute noch eine Zufallszeit? Sonst gleich morgen. */
        private const val MIN_WINDOW_MINUTES = 30L
    }
}
