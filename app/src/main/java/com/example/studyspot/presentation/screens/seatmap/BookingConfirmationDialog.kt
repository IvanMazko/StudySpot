package com.example.studyspot.presentation.screens.seatmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.studyspot.R
import com.example.studyspot.domain.models.SeatSlot
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun BookingConfirmationDialog(
    seatSlot: SeatSlot,
    isBooking: Boolean,
    hasError: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val date = seatSlot.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    val timeFormatter = DateTimeFormatter.ofPattern("H:mm")
    val timeRange = stringResource(
        R.string.time_slot_range,
        seatSlot.timeSlot.startTime.format(timeFormatter),
        seatSlot.timeSlot.endTime.format(timeFormatter),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.booking_confirmation_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.booking_seat, seatSlot.seat.label))
                Text(stringResource(R.string.selected_date, date))
                Text(stringResource(R.string.booking_time, timeRange))
                if (hasError) {
                    Text(
                        text = stringResource(R.string.booking_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBooking) {
                Text(stringResource(R.string.booking_back))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isBooking) {
                val label = when {
                    isBooking -> R.string.booking_submitting
                    hasError -> R.string.retry
                    else -> R.string.booking_confirm
                }
                Text(stringResource(label))
            }
        },
    )
}
