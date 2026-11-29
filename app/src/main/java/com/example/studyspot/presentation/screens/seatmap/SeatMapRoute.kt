package com.example.studyspot.presentation.screens.seatmap

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyspot.presentation.viewmodels.BookingProcessViewModel

@Composable
fun SeatMapRoute(
    modifier: Modifier = Modifier,
    viewModel: BookingProcessViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bookingMessage = state.booking.bookingMessage

    LaunchedEffect(bookingMessage) {
        if (bookingMessage != null) {
            Toast.makeText(context, bookingMessage, Toast.LENGTH_SHORT).show()
            viewModel.onBookingMessageShown(bookingMessage)
        }
    }

    SeatMapScreen(
        state = state,
        onSeatClick = viewModel::onSeatClick,
        onComputerRequiredChange = viewModel::onComputerRequiredChange,
        onDateSelected = viewModel::onDateSelected,
        onTimeSlotSelected = viewModel::onTimeSlotSelected,
        onResetClick = viewModel::resetSelection,
        onAvailabilityRetryClick = viewModel::refreshAvailability,
        onBookingNext = viewModel::showBookingConfirmation,
        onBookingBack = viewModel::dismissBookingConfirmation,
        onBookingConfirm = viewModel::confirmBooking,
        onRetryClick = {
            state.search.selectedTimeSlot?.let { viewModel.onTimeSlotSelected(it.id) }
        },
        modifier = modifier,
    )
}
