package dev.kanjimori

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class QuizUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun find(text: String): SemanticsNodeInteraction {
        try {
            compose.waitUntil(20000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
            }
        } catch (timeout: ComposeTimeoutException) {
            throw AssertionError("Missing [$text] on screen " + compose.onRoot().printToString(), timeout)
        }
        return compose.onNodeWithText(text)
    }

    private fun tap(text: String) {
        find(text).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun answer(reading: String, correct: Boolean = true) {
        compose.onNode(hasSetTextAction()).performTextInput(reading)
        tap("채점하기")
        find(if (correct) "정답이에요!" else "아쉬워요. 다시 확인해 봐요.").assertExists()
    }

    @Test fun recreationResultsAndRetry() {
        find("학습 건너뛰고 퀴즈 풀기").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("1 / 8").assertExists()
        find("쉴 휴").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("정답이에요!").assertExists()
        compose.activityRule.scenario.recreate()
        find("정답이에요!").assertExists()
        find("다음 문제").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("2 / 8").assertExists()
        compose.onNodeWithContentDescription("닫기").performSemanticsAction(SemanticsActions.OnClick)
        find("학습").performSemanticsAction(SemanticsActions.OnClick)
        find("사람과 나무 · 읽기 직접 입력").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("새 퀴즈 시작").performSemanticsAction(SemanticsActions.OnClick)
        find("1 / 5").assertExists()
        answer("やすむ")
        listOf("からだ", "き", "はやし", "もり").forEachIndexed { index, reading ->
            tap("다음 문제")
            find("${index + 2} / 5").assertExists()
            if (index == 1) answer("みず", correct = false) else answer(reading)
        }
        tap("결과 확인하기")
        find("총 5문제 중 4문제 정답").assertExists()
        tap("틀린 문제 1개 다시 풀기")
        find("1 / 1").assertExists()
        find("木").assertExists()
        answer("き")
        tap("결과 확인하기")
        find("모두 맞혔어요!").assertExists()
        compose.activityRule.scenario.recreate()
        find("총 1문제 중 1문제 정답").assertExists()
        tap("한 번 더 도전하기")
        find("1 / 1").assertExists()
        find("채점하기").assertIsNotEnabled()
    }
}
