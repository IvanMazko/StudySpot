package com.example.studyspot.presentation.screens.seatmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.studyspot.R
import com.example.studyspot.domain.models.AvailabilityStatus
import com.example.studyspot.domain.models.DayAvailability
import com.example.studyspot.domain.models.Seat
import com.example.studyspot.domain.models.SeatPosition
import com.example.studyspot.domain.models.SeatSlot
import com.example.studyspot.domain.models.SeatType
import com.example.studyspot.domain.models.TimeSlot
import com.example.studyspot.presentation.state.BookingProcessUiState
import com.example.studyspot.presentation.state.SeatMapUiData
import com.example.studyspot.presentation.state.SeatSearchUiData
import com.example.studyspot.presentation.theme.StudySpotTheme
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun SeatMapScreen(
    state: BookingProcessUiState,
    onSeatClick: (String) -> Unit,
    onRetryClick: () -> Unit,
    onComputerRequiredChange: (Boolean) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onTimeSlotSelected: (String) -> Unit,
    onResetClick: () -> Unit,
    onAvailabilityRetryClick: () -> Unit,
    onBookingNext: () -> Unit,
    onBookingBack: () -> Unit,
    onBookingConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val search = state.search
    val seatMap = state.seatMap
    val booking = state.booking
    val selectedDay = search.availableDays.firstOrNull { it.date == search.selectedDate }
    val availableSlotIds = selectedDay?.availableTimeSlots?.map { it.id }?.toSet() ?: emptySet()
    val availabilityReady = !search.isAvailabilityLoading && search.availabilityErrorMessage == null

    if (showDatePicker && availabilityReady) {
        SeatDatePickerDialog(
            selectedDate = search.selectedDate,
            availableDays = search.availableDays,
            onDateSelected = onDateSelected,
            onDismiss = { showDatePicker = false },
        )
    }
    booking.bookingSeat?.let { seat ->
        BookingConfirmationDialog(
            seatSlot = seat,
            isBooking = booking.isBooking,
            hasError = booking.hasBookingError,
            onDismiss = onBookingBack,
            onConfirm = onBookingConfirm,
        )
    }
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.hall_map), style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        SeatSearchPanel(
            requiresComputer = search.requiresComputer,
            selectedDate = search.selectedDate,
            timeSlots = search.timeSlots,
            selectedTimeSlotId = search.selectedTimeSlot?.id,
            availableTimeSlotIds = availableSlotIds,
            onComputerRequiredChange = onComputerRequiredChange,
            onDateClick = { showDatePicker = true },
            onTimeSlotClick = onTimeSlotSelected,
            enabled = availabilityReady && search.availableDays.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (search.requiresComputer || search.selectedDate != null) {
            TextButton(onClick = {
                showDatePicker = false
                onResetClick()
            }) { Text(stringResource(R.string.reset_search)) }
        }
        when {
            search.isAvailabilityLoading -> Unit

            search.availabilityErrorMessage != null -> {
                Text(text = search.availabilityErrorMessage)
                Button(onClick = onAvailabilityRetryClick) { Text(stringResource(R.string.retry)) }
            }

            search.availableDays.none { it.availableTimeSlots.isNotEmpty() } -> {
                Text(text = stringResource(R.string.no_matching_dates))
            }

            search.selectedDate == null || search.selectedTimeSlot == null -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(stringResource(
                        if (search.selectedDate == null) R.string.select_date_and_time_hint else R.string.select_time_hint,
                    ))
                }
            }

            seatMap.isLoading -> Unit

            seatMap.errorMessage != null -> {
                Text(text = seatMap.errorMessage)
                Button(onClick = onRetryClick) {
                    Text(text = stringResource(R.string.retry))
                }
            }

            seatMap.seatSlots.isEmpty() -> Text(text = stringResource(R.string.no_seats))

            else -> {
                val selectedSeat = seatMap.seatSlots.firstOrNull { it.seat.id == seatMap.selectedSeatId }

                SeatMapLegend(Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.map_hint),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
                SeatMap(
                    seatSlots = seatMap.seatSlots,
                    selectedSeatId = seatMap.selectedSeatId,
                    requiresComputer = search.requiresComputer,
                    onSeatClick = onSeatClick,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                Button(
                    onClick = onBookingNext,
                    enabled = selectedSeat != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.booking_next))
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Preview(showBackground = true, widthDp = 360, heightDp = 640, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SeatMapScreenPreview() {
    StudySpotTheme {
        var state by remember {
            val slots = previewSeatSlots()
            val timeSlot = slots.first().timeSlot
            val date = slots.first().date
            mutableStateOf(
                BookingProcessUiState(
                    seatMap = SeatMapUiData(seatSlots = slots, selectedSeatId = "seat-1"),
                    search = SeatSearchUiData(
                        selectedDate = date,
                        selectedTimeSlot = timeSlot,
                        timeSlots = listOf(timeSlot),
                        availableDays = listOf(DayAvailability(date, listOf(timeSlot))),
                    ),
                ),
            )
        }
        SeatMapScreen(
            state = state,
            onSeatClick = { id ->
                val selectedSeatId = if (state.seatMap.selectedSeatId == id) null else id
                state = state.copy(seatMap = state.seatMap.copy(selectedSeatId = selectedSeatId))
            },
            onRetryClick = {},
            onComputerRequiredChange = {
                state = state.copy(
                    search = state.search.copy(requiresComputer = it),
                    seatMap = state.seatMap.copy(selectedSeatId = null),
                )
            },
            onDateSelected = {},
            onTimeSlotSelected = {},
            onResetClick = {},
            onAvailabilityRetryClick = {},
            onBookingNext = {
                val seat = state.seatMap.seatSlots.firstOrNull { it.seat.id == state.seatMap.selectedSeatId }
                state = state.copy(booking = state.booking.copy(bookingSeat = seat))
            },
            onBookingBack = { state = state.copy(booking = state.booking.copy(bookingSeat = null)) },
            onBookingConfirm = {},
        )
    }
}

// A larger fixture for checking scrolling without changing the repository's demo hall.
private fun previewSeatSlots(): List<SeatSlot> {
    val result = mutableListOf<SeatSlot>()
    val date = LocalDate.of(2026, 11, 19)
    val timeSlot = TimeSlot("morning", LocalTime.of(9, 0), LocalTime.of(12, 0))
    for (row in 0..9) {
        for (column in 0..7) {
            val number = row * 8 + column + 1
            val seat = Seat(
                id = "seat-$number",
                label = number.toString(),
                type = if (column >= 4) SeatType.COMPUTER else SeatType.REGULAR,
                position = SeatPosition(row, column),
            )
            val status = if (number % 5 == 0) AvailabilityStatus.OCCUPIED else AvailabilityStatus.AVAILABLE
            result.add(SeatSlot(seat, date, timeSlot, status))
        }
    }
    return result
}
