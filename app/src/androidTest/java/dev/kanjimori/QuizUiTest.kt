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

    @Test fun firstQuestionSurvivesRecreation() {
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
        compose.onNode(hasSetTextAction()).performTextInput("やすむ")
        find("채점하기").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        find("정답이에요!").assertExists()
    }
}
