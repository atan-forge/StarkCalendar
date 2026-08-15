package com.stark.calendar.ui.day

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.stark.calendar.ui.theme.StarkCalendarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DayScreenComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyDayShowsOneClearAddAction() {
        var clicked = false
        composeRule.setContent {
            StarkCalendarTheme {
                EmptyDayView(onAddClick = { clicked = true })
            }
        }

        composeRule.onNodeWithText("Nothing scheduled.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Add event").assertCountEquals(1)
        composeRule.onNodeWithText("Add event").performClick()
        composeRule.runOnIdle { assertTrue(clicked) }
    }
}
