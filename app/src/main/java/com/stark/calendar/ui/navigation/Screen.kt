package com.stark.calendar.ui.navigation

sealed class Screen(val route: String) {
    object Month : Screen("month")
    object Day : Screen("day/{date}") {
        fun createRoute(date: String) = "day/$date"
    }
    object EventDetail : Screen("event/{eventId}/{date}") {
        fun createRoute(eventId: Long, date: String) = "event/$eventId/$date"
    }
    object Settings : Screen("settings")
}
