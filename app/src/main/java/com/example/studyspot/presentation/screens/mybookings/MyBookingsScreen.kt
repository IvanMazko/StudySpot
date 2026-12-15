package com.example.studyspot.presentation.screens.mybookings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.studyspot.R
import com.example.studyspot.presentation.state.MyBookingsUiData
import com.example.studyspot.presentation.state.MyBookingsUiState
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.delay

@Composable
fun MyBookingsScreen(
    state: MyBookingsUiState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.my_bookings),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
        )

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.hasError -> Text(
                text = stringResource(R.string.my_bookings_error),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            state.bookings.isEmpty() -> Text(
                text = stringResource(R.string.my_bookings_empty),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            else -> {
                val now by produceState(initialValue = LocalDateTime.now()) {
                    while (true) {
                        delay(1_000)
                        value = LocalDateTime.now()
                    }
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.bookings, key = { it.id }) { booking ->
                        BookingListItem(booking, now)
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingListItem(booking: MyBookingsUiData, now: LocalDateTime) {
    val date = booking.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    val timeFormatter = DateTimeFormatter.ofPattern("H:mm")
    val timeRange = stringResource(
        R.string.time_slot_range,
        booking.startTime.format(timeFormatter),
        booking.endTime.format(timeFormatter),
    )
    val start = booking.date.atTime(booking.startTime)
    val end = booking.date.atTime(booking.endTime)
    val status = when {
        now < start -> R.string.booking_status_active
        now < end -> R.string.booking_status_in_progress
        else -> R.string.booking_status_completed
    }

    ListItem(
        supportingContent = {
            Column {
                Text(stringResource(R.string.selected_date, date))
                Text(stringResource(R.string.booking_time, timeRange))
            }
        },
        trailingContent = {
            Text(
                text = stringResource(status),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
            )
        },
    ) {
        Text(stringResource(R.string.booking_seat, booking.seatLabel))
    }
}
