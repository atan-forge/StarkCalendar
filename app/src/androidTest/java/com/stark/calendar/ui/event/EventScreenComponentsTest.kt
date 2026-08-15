package com.stark.calendar.ui.event

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.stark.calendar.ui.theme.StarkCalendarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EventScreenComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun colorPickerExposesSelectionWithoutRelyingOnColor() {
        var selected = "blue"
        composeRule.setContent {
            StarkCalendarTheme {
                ColorPicker(
                    selectedColor = selected,
                    onColorSelect = { selected = it }
                )
            }
        }

        composeRule.onNodeWithContentDescription("blue").assertIsSelected()
        composeRule.onNodeWithContentDescription("green").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("green").performClick()
        composeRule.runOnIdle { assertEquals("green", selected) }
    }
}
