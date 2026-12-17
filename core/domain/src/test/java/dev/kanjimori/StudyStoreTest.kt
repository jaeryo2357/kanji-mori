package dev.kanjimori

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class StudyStoreTest {
    private val entry = Entry(listOf("休", "쉴 휴") + List(17) { "" })
    private val question = Item(entry, Kind.Meaning)
    private val initial = StudyState(Catalog(listOf(entry)), Progress())

    @Test fun gradingIsDurableAndIdempotent() = runTest {
        val repo = FakeStudyRepository(initial)
        val store = StudyStore(repo)
        store.state.test {
            assertNull(awaitItem())
            store.load()
            assertEquals(initial, awaitItem())
            store.dispatch(Intent.Begin(listOf(question), 0, 42), 10)
            assertEquals(listOf("休0"), awaitItem()!!.session.ids)
            val wrong = Intent.Submit(question, "나무 목", 0)
            store.dispatch(wrong, 10)
            val failed = awaitItem()!!
            assertEquals(listOf(question), failed.misses)
            assertEquals(listOf(question), failed.due(10))
            assertEquals(1, failed.rounds(0))
            store.dispatch(wrong, 10)
            expectNoEvents()
            assertEquals(2, repo.writes)
            val second = StudyStore(repo)
            second.load()
            assertEquals(failed, second.state.value)
            second.dispatch(Intent.Begin(failed.misses), 10)
            second.dispatch(Intent.Submit(question, question.answer, 0), 10)
            val next = repo.saved
            assertTrue(next.misses.isEmpty())
            assertTrue(next.due(10).isEmpty())
            assertEquals(listOf(question), next.due(11))
            assertEquals(Score(2, 1), next.progress.daily[10L])
            assertEquals(next.progress, Json.decodeFromString<Progress>(Json.encodeToString(next.progress)))
        }
    }

    @Test fun intervalsAndSameDayPractice() {
        val first = Review().grade(10, true)
        assertEquals(14L, first.due)
        assertEquals(first, first.grade(10, true))
        assertEquals(first, first.grade(13, true))
        val remembered = first.grade(14, true)
        assertTrue(remembered.stability > first.stability)
        val forgotten = first.grade(14, false)
        assertEquals(14L, forgotten.due)
        assertTrue(forgotten.difficulty > first.difficulty)
        assertEquals(15L, forgotten.grade(14, true).due)
        val old = Json.decodeFromString<Review>("""{"level":2,"due":17}""")
        assertEquals(old, old.grade(16, true))
        assertTrue(old.grade(17, true).due > 17)
    }

    @Test fun directInputAndMastery() {
        val e = Entry(entry.f.toMutableList().apply { this[9] = "やすむ" })
        val q = Item(e, Kind.Recall)
        val begin = Intent.Begin(listOf(q))
        val start = StudyState(Catalog(listOf(e)), Progress()).reduce(begin, 10)
        assertEquals(start, start.reduce(Intent.Submit(q, " ", 0), 10))
        val submit = Intent.Submit(q, " ﾔｽﾑ ", 0)
        val first = start.reduce(submit, 10)
        assertEquals(listOf("やすむ"), first.answers)
        assertEquals(0, first.mastered(e))
        val second = first.reduce(begin, 14).reduce(submit, 14)
        assertEquals(1, second.mastered(e))
        assertEquals(0, second.reduce(begin, 15).reduce(Intent.Submit(q, "やすみ", 0), 15).mastered(e))
    }
}
