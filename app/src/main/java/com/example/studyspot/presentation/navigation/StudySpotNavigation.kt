package com.example.studyspot.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.studyspot.R
import com.example.studyspot.presentation.screens.mybookings.MyBookingsRoute
import com.example.studyspot.presentation.screens.seatmap.SeatMapRoute

private enum class Destination(
    val route: String,
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
) {
    SeatMap("seat_map", R.drawable.ic_seat_map, R.string.hall_map),
    MyBookings("my_bookings", R.drawable.ic_my_bookings, R.string.my_bookings),
}

@Composable
fun StudySpotNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                for (destination in Destination.entries) {
                    val selected = currentRoute == destination.route

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(destination.icon),
                                contentDescription = stringResource(destination.title),
                            )
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.SeatMap.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Destination.SeatMap.route) { SeatMapRoute() }
            composable(Destination.MyBookings.route) { MyBookingsRoute() }
        }
    }
}
