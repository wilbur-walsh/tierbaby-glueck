package de.tierbaby.app.notification

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GreetingTimePickerTest {

    private val berlin = ZoneId.of("Europe/Berlin")
    private val picker = GreetingTimePicker(Random(1))

    private fun at(hour: Int, minute: Int = 0, day: Int = 7, month: Int = 12) =
        ZonedDateTime.of(2026, month, day, hour, minute, 0, 0, berlin)

    private fun assertInWindow(time: ZonedDateTime) {
        val t = time.toLocalTime()
        assertTrue("$t ist vor 7 Uhr", !t.isBefore(LocalTime.of(7, 0)))
        assertTrue("$t ist nach 22 Uhr", t.isBefore(LocalTime.of(22, 0)))
    }

    @Test
    fun alwaysBetween7And22() {
        repeat(2_000) { i ->
            val now = at(hour = i % 24, minute = (i * 7) % 60)
            val next = picker.nextTime(now, greetedToday = i % 2 == 0)
            assertInWindow(next)
            assertTrue(next.isAfter(now))
        }
    }

    @Test
    fun timeVariesFromDayToDay() {
        val times = (1..30).map {
            picker.nextTime(at(hour = 12), greetedToday = true).toLocalTime()
        }
        assertTrue("Uhrzeiten sollen variieren", times.toSet().size > 20)
        val hours = times.map { it.hour }
        assertTrue(hours.any { it < 12 } && hours.any { it >= 15 })
    }

    @Test
    fun afterGreeting_nextIsTomorrow() {
        val now = at(hour = 8)
        val next = picker.nextTime(now, greetedToday = true)
        assertEquals(now.toLocalDate().plusDays(1), next.toLocalDate())
    }

    @Test
    fun firstGreeting_canStillComeToday_atLeast30MinutesLater() {
        val now = at(hour = 10)
        repeat(200) {
            val next = picker.nextTime(now, greetedToday = false)
            assertEquals(now.toLocalDate(), next.toLocalDate())
            assertFalse(next.isBefore(now.plusMinutes(30)))
        }
    }

    @Test
    fun earlyMorning_waitsUntil7() {
        val next = picker.nextTime(at(hour = 5), greetedToday = false)
        assertEquals(at(hour = 5).toLocalDate(), next.toLocalDate())
        assertInWindow(next)
    }

    @Test
    fun lateEvening_movesToTomorrow() {
        val now = at(hour = 21, minute = 45)
        val next = picker.nextTime(now, greetedToday = false)
        assertEquals(now.toLocalDate().plusDays(1), next.toLocalDate())
    }

    @Test
    fun window_includes7_excludes22() {
        assertTrue(picker.isWithinWindow(at(hour = 7)))
        assertTrue(picker.isWithinWindow(at(hour = 21, minute = 59)))
        assertFalse(picker.isWithinWindow(at(hour = 22)))
        assertFalse(picker.isWithinWindow(at(hour = 6, minute = 59)))
    }

    @Test
    fun daylightSavingDays_stayInWindow() {
        // Umstellung Ende März und Ende Oktober 2026
        listOf(at(hour = 12, day = 28, month = 3), at(hour = 12, day = 24, month = 10)).forEach {
            repeat(200) { _ -> assertInWindow(picker.nextTime(it, greetedToday = true)) }
        }
    }
}
