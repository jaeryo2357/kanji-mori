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
        var review = Review()
        for (gap in listOf(1, 3, 7, 14, 30, 60, 60)) {
            val today = review.due
            review = review.grade(today, true)
            assertEquals(today + gap, review.due)
            assertEquals(review, review.grade(today, true))
        }
        assertEquals(Review(0, 1, true), review.grade(1, false))
    }
}
