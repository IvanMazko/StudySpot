package com.example.studyspot.presentation.screens.mybookings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyspot.presentation.viewmodels.MyBookingsViewModel

@Composable
fun MyBookingsRoute(
    modifier: Modifier = Modifier,
    viewModel: MyBookingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MyBookingsScreen(state = state, modifier = modifier)
}
