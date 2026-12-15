package com.example.studyspot.data.repository

import androidx.room.withTransaction
import com.example.studyspot.data.local.StudySpotDatabase
import com.example.studyspot.data.local.entity.BookingEntity
import com.example.studyspot.domain.models.Booking
import com.example.studyspot.domain.models.BookingDetails
import com.example.studyspot.domain.repository.BookingConflictException
import com.example.studyspot.domain.repository.BookingRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class OfflineBookingRepository @Inject constructor(
    private val database: StudySpotDatabase,
    private val clock: Clock,
) : BookingRepository {

    private val bookingDao = database.bookingDao()

    override fun observeMyBookings(): Flow<List<BookingDetails>> =
        bookingDao.observeForUser(Booking.DEMO_USER_ID)

    override suspend fun createBooking(
        seatId: String,
        date: LocalDate,
        timeSlotId: String,
    ): Unit {
        database.withTransaction {
            val timeSlot = database.timeSlotDao().getById(timeSlotId)
                ?: error("Интервал не найден: $timeSlotId")

            val bookingStart = date.atTime(timeSlot.startTime)
            require(bookingStart.isAfter(LocalDateTime.now(clock))) {
                "Начало бронирования должно быть в будущем"
            }

            val occupied = bookingDao.getForTimeSlot(date, timeSlotId)
                .any { it.seatId == seatId }
            if (occupied) {
                throw BookingConflictException()
            }

            val entity = BookingEntity(
                seatId = seatId,
                date = date,
                timeSlotId = timeSlotId,
                userId = Booking.DEMO_USER_ID,
            )
            bookingDao.insert(entity)
        }
    }

    override suspend fun cancelBooking(bookingId: Long): Boolean {
        return bookingDao.deleteById(bookingId) > 0
    }
}
