package com.example.studyspot.domain.repository

import com.example.studyspot.domain.models.BookingDetails
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface BookingRepository {

    fun observeMyBookings(): Flow<List<BookingDetails>>

    /** Throws [BookingConflictException] if the seat is already booked. */
    suspend fun createBooking(
        seatId: String,
        date: LocalDate,
        timeSlotId: String,
    )

    suspend fun cancelBooking(bookingId: Long): Boolean
}
