package dev.kanjimori

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class QuizUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun find(text: String): SemanticsNodeInteraction {
        compose.waitUntil(15000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithText(text)
    }

    @Test fun firstQuestionSurvivesRecreation() {
        find("학습 건너뛰고 퀴즈 풀기").performScrollTo().performClick()
        find("쉴 휴").performScrollTo().performClick()
        find("정답이에요!").assertExists()
        compose.activityRule.scenario.recreate()
        find("정답이에요!").assertExists()
        find("다음 문제").performScrollTo().performClick()
        find("2 / 8").assertExists()
    }
}
