package com.stark.calendar.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.ui.theme.StarkCalendarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HolidayImportConfirmationDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun newYearUsesImportCopyAndCanBeCancelled() {
        var cancelled = false
        showDialog(replacesExistingData = false, onDismiss = { cancelled = true })

        composeRule.onNodeWithText("Import holiday data for 2027?").assertIsDisplayed()
        composeRule.onNodeWithText("Import").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.runOnIdle { assertTrue(cancelled) }
    }

    @Test
    fun existingYearExplainsReplacementAndConfirms() {
        var confirmed = false
        showDialog(replacesExistingData = true, onConfirm = { confirmed = true })

        composeRule.onNodeWithText("Replace holiday data for 2027?").assertIsDisplayed()
        composeRule.onNodeWithText("Existing holiday data for this year will be replaced.").assertIsDisplayed()
        composeRule.onNodeWithText("Replace").performClick()
        composeRule.runOnIdle { assertTrue(confirmed) }
    }

    private fun showDialog(
        replacesExistingData: Boolean,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {}
    ) {
        composeRule.setContent {
            StarkCalendarTheme {
                HolidayImportConfirmationDialog(
                    preview = HolidayImportPreview(
                        year = 2027,
                        holidays = listOf(HolidayEntity("2027-01-01", "Holiday", true)),
                        recordCount = 1,
                        replacesExistingData = replacesExistingData
                    ),
                    busy = false,
                    onConfirm = onConfirm,
                    onDismiss = onDismiss
                )
            }
        }
    }
}
