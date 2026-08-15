package com.stark.calendar.ui.month

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.stark.calendar.domain.model.CalendarEvent
import com.stark.calendar.ui.theme.StarkCalendarTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MonthScreenComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pickerAppliesYearAndMonthTogether() {
        var selection: Pair<Int, Month>? = null
        composeRule.setContent {
            StarkCalendarTheme {
                MonthYearPickerBottomSheet(
                    currentYear = 2026,
                    currentMonth = Month.JULY,
                    onMonthYearSelected = { year, month -> selection = year to month },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("2027").performClick()
        composeRule.onNodeWithText("Aug").performClick()
        composeRule.runOnIdle { assertNull(selection) }
        composeRule.onNodeWithText("Apply").performClick()
        composeRule.runOnIdle { assertEquals(2027 to Month.AUGUST, selection) }
    }

    @Test
    fun compactGridKeepsAllSixWeeksVisible() {
        composeRule.setContent {
            StarkCalendarTheme {
                Box(Modifier.width(350.dp).height(360.dp)) {
                    MonthGrid(
                        currentDate = LocalDate(2026, 7, 1),
                        today = LocalDate(2026, 7, 18),
                        events = emptyList(),
                        holidays = emptyList(),
                        onDateClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("month_day_2026-06-29").assertIsDisplayed()
        composeRule.onNodeWithTag("month_day_2026-08-09").assertIsDisplayed()
    }

    @Test
    fun monthCellShowsOneTitleAndHiddenCount() {
        val date = LocalDate(2026, 7, 18)
        val events = listOf(
            event(1, "A very long event title that must remain on one line", date),
            event(2, "Second event", date)
        )
        composeRule.setContent {
            StarkCalendarTheme {
                Box(Modifier.width(350.dp).height(500.dp)) {
                    MonthGrid(
                        currentDate = LocalDate(2026, 7, 1),
                        today = date,
                        events = events,
                        holidays = emptyList(),
                        onDateClick = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText(events.first().title).assertIsDisplayed()
        composeRule.onNodeWithText("+1").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText(events.last().title).fetchSemanticsNodes().isEmpty())
    }

    private fun event(id: Long, title: String, date: LocalDate) = CalendarEvent(
        id = id,
        title = title,
        isAllDay = false,
        startDateTime = LocalDateTime(date, LocalTime(9, 0)),
        endDateTime = LocalDateTime(date, LocalTime(10, 0)),
        colorLabel = "blue",
        createdAt = LocalDateTime(date, LocalTime(8, 0)),
        updatedAt = LocalDateTime(date, LocalTime(8, 0))
    )
}
