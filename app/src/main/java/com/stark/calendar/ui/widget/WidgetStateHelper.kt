package com.stark.calendar.ui.widget

internal object WidgetStateHelper {
    fun nextRevision(current: Int?): Int = when (current) {
        null -> 1
        Int.MAX_VALUE -> 0
        else -> current + 1
    }
}
