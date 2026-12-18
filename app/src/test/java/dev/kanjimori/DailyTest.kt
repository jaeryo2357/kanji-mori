package dev.kanjimori

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyTest {
    @Test fun onlyGradedDaysCountAndTodayIsStillOpen() {
        val dates = mapOf(0L to Score(), 1L to Score(3, 2), 4L to Score(1, 0), 5L to Score(2, 1))
        assertEquals(Days(0, 0, 0, false), studyDays(dates, 0))
        assertEquals(Days(1, 1, 1, true), studyDays(dates, 1))
        assertEquals(Days(5, 2, 3, true), studyDays(dates, 5))
        assertEquals(Days(6, 2, 3, false), studyDays(dates, 6))
        assertEquals(Days(7, 0, 3, false), studyDays(dates, 7))
    }

    @Test fun localReminderHandlesMidnightAndClockChanges() {
        val now = ZonedDateTime.parse("2026-12-31T23:59+09:00[Asia/Seoul]")
        assertEquals(now.plusMinutes(1), nextReminder(now, 0))
        assertEquals(now.plusDays(1), nextReminder(now, 1439))
        val before = ZonedDateTime.parse("2026-03-07T21:00-05:00[America/New_York]")
        assertEquals(before.plusDays(1).withHour(20), nextReminder(before, 1200))
        assertEquals(3, nextReminder(before, 150).hour)
        val changed = now.withZoneSameInstant(java.time.ZoneId.of("Europe/London"))
        assertEquals(changed.withHour(20).withMinute(0), nextReminder(changed, 1200))
    }
}
