package com.example.studyspot.domain.repository

import java.time.LocalDate

interface BookingRepository {

    /** Throws [BookingConflictException] if the seat is already booked. */
    suspend fun createBooking(
        seatId: String,
        date: LocalDate,
        timeSlotId: String,
    ): Unit

    suspend fun cancelBooking(bookingId: Long): Boolean
}
