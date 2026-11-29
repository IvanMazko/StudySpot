package com.example.studyspot.presentation.state

import com.example.studyspot.domain.models.SeatSlot

data class BookingUiData(
    val bookingSeat: SeatSlot? = null,
    val isBooking: Boolean = false,
    val hasBookingError: Boolean = false,
    val bookingMessage: Int? = null,
)
