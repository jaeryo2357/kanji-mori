package dev.kanjimori

import java.time.ZonedDateTime
import dev.kanjimori.data.touchOnly
import dev.kanjimori.data.StudyBackup
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyTest {
    @Test fun portableBackupChecksTheCatalogAndKeepsTheSession() {
        val catalog = Catalog(listOf(Entry(listOf("休") + List(34) { "やすむ" })))
        val p = Progress(session = Session(ids = listOf("休4:2"), tiles = "02"),
            daily = mapOf(20001L to Score(4, 2)), reviews = mapOf("休4" to Review(1, 20002L)),
            visits = mapOf("休" to 20001L), scores = mapOf("休4" to Score(4, 2)), bestStreak = 2)
        fun decode(data: ByteArray) = StudyBackup.read(data.inputStream(), catalog)
        assertEquals(p, decode(StudyBackup.encode(p)))
        val old = p.copy(session = Session(ids = listOf("休6:2")))
        assertEquals(listOf("休4:2"), decode(StudyBackup.encode(old)).session.ids)
        val broken = listOf(Progress(), p.copy(daily = mapOf(4L to Score(1,2))),
            p.copy(session = Session(ids = listOf("休4:7"))), p.copy(session = p.session.copy(tiles = "9")),
            p.copy(variants = mapOf("木4" to 0)))
        for (bad in broken) check(runCatching { decode(StudyBackup.encode(bad)) }.isFailure)
        for (bad in listOf("{", "{}", StudyBackup.encode(p).decodeToString().replace("v1","v3")))
            check(runCatching { decode(bad.encodeToByteArray()) }.isFailure)
    }

    @Test fun oldKeyboardSessionBecomesTilesExactlyOnce() {
        val before = Progress(
            session = Session(ids = listOf("休6:2"), marathon = Marathon(retries = mapOf("休6:2" to 8, "休4:2" to 9))),
            reviews = mapOf("休6" to Review(0, 4, true), "休4" to Review(2, 7)),
            scores = mapOf("休6" to Score(2,1), "休4" to Score(4,3)),
            types = mapOf(6 to Score(2,1), 4 to Score(4,3)),
            variants = mapOf("休6" to 2, "休4" to 1),
            daily = mapOf(4L to Score(6,4)),
            previous = mapOf(0 to listOf("休6", "休4"))
        )
        val after = before.touchOnly()
        assertEquals(listOf("休4:2"), after.session.ids)
        assertEquals(mapOf("休4:2" to 8), after.session.marathon?.retries)
        assertEquals(mapOf("休4" to Score(6,4)), after.scores)
        assertEquals(mapOf(4 to Score(6,4)), after.types)
        assertEquals(mapOf("休4" to Review(0,4,true)), after.reviews)
        assertEquals(mapOf("休4" to 2), after.variants)
        assertEquals(listOf("休4"), after.previous[0])
        assertEquals(before.daily, after.daily)
        assertEquals(after, after.touchOnly())
    }
    @Test fun awardsSurviveAGapAndExcludeFutureScores() {
        val history = mapOf(5L to Score(5, 4), 1L to Score(7, 6), 2L to Score(1, 0), 3L to Score(1, 0), 8L to Score(100, 100))
        assertEquals(0, cabinet(history, 0).earned)
        val reset = cabinet(history, 5)
        assertEquals(1, reset.days.streak)
        assertEquals(3, reset.best)
        assertEquals(10L, reset.correct)
        assertEquals(3, reset.earned)
        assertEquals(7, reset.next)
        assertEquals(3, cabinet(history, 7).earned)
    }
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
