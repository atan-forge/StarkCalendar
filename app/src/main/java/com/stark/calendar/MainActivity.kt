package com.stark.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.stark.calendar.ui.day.DayScreen
import com.stark.calendar.ui.day.DayViewModel
import com.stark.calendar.ui.event.EventScreen
import com.stark.calendar.ui.event.EventViewModel
import com.stark.calendar.ui.month.MonthScreen
import com.stark.calendar.ui.month.MonthViewModel
import com.stark.calendar.ui.navigation.Screen
import com.stark.calendar.ui.settings.SettingsScreen
import com.stark.calendar.ui.settings.SettingsViewModel
import com.stark.calendar.ui.theme.StarkCalendarTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.datetime.LocalDate

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val initialRoute = initialRoute(
            intent.getLongExtra("eventId", 0L),
            intent.getStringExtra("date")
        )

        setContent {
            StarkCalendarTheme {
                StarkNavHost(initialRoute)
            }
        }
    }
}

internal fun initialRoute(eventId: Long, date: String?): String? {
    val parsedDate = date
        ?.takeUnless { it == "none" }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    return when {
        eventId > 0L -> Screen.EventDetail.createRoute(eventId, parsedDate?.toString() ?: "none")
        parsedDate != null -> Screen.Day.createRoute(parsedDate.toString())
        else -> null
    }
}

@Composable
fun StarkNavHost(initialRoute: String? = null) {
    val navController = rememberNavController()
    
    LaunchedEffect(initialRoute) {
        if (initialRoute != null) {
            navController.navigate(initialRoute)
        }
    }
    
    NavHost(
        navController = navController,
        startDestination = Screen.Month.route
    ) {
        composable(Screen.Month.route) {
            val viewModel: MonthViewModel = hiltViewModel()
            MonthScreen(
                viewModel = viewModel,
                onDateClick = { date ->
                    navController.navigate(Screen.Day.createRoute(date.toString()))
                },
                onAddEventClick = { date ->
                    navController.navigate(Screen.EventDetail.createRoute(0L, date.toString()))
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        
        composable(Screen.Day.route) {
            val viewModel: DayViewModel = hiltViewModel()
            DayScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onAddEventClick = { date ->
                    navController.navigate(Screen.EventDetail.createRoute(0L, date.toString()))
                },
                onEventClick = { eventId, date ->
                    navController.navigate(Screen.EventDetail.createRoute(eventId, date.toString()))
                }
            )
        }
        
        composable(Screen.EventDetail.route) {
            val viewModel: EventViewModel = hiltViewModel()
            EventScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            val viewModel: SettingsViewModel = hiltViewModel()
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
