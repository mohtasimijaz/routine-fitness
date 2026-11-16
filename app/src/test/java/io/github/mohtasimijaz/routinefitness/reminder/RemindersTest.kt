package io.github.mohtasimijaz.routinefitness.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class RemindersTest {

    private fun at(millis: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())

    @Test
    fun `reminder is later today when the time is still ahead`() {
        val now = LocalDateTime.of(2026, 11, 16, 6, 30)
        assertEquals(LocalDateTime.of(2026, 11, 16, 7, 0), at(Reminders.nextTrigger(LocalTime.of(7, 0), now)))
    }

    @Test
    fun `reminder moves to tomorrow once the time has passed`() {
        val now = LocalDateTime.of(2026, 11, 16, 7, 0)
        assertEquals(LocalDateTime.of(2026, 11, 17, 7, 0), at(Reminders.nextTrigger(LocalTime.of(7, 0), now)))
        val evening = LocalDateTime.of(2026, 11, 16, 21, 0)
        assertEquals(LocalDateTime.of(2026, 11, 17, 18, 30), at(Reminders.nextTrigger(LocalTime.of(18, 30), evening)))
    }
}
