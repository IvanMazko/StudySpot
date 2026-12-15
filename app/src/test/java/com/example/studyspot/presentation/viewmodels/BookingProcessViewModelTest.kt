package com.example.studyspot.presentation.viewmodels

import com.example.studyspot.R
import com.example.studyspot.domain.models.AvailabilityStatus
import com.example.studyspot.domain.models.DayAvailability
import com.example.studyspot.domain.models.Seat
import com.example.studyspot.domain.models.SeatPosition
import com.example.studyspot.domain.models.SeatSlot
import com.example.studyspot.domain.models.SeatType
import com.example.studyspot.domain.models.TimeSlot
import com.example.studyspot.domain.repository.BookingConflictException
import com.example.studyspot.domain.repository.BookingRepository
import com.example.studyspot.domain.repository.SeatRepository
import java.time.LocalDate
import java.time.Clock
import java.time.ZoneOffset
import java.time.LocalTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookingProcessViewModelTest {
    private val date = LocalDate.of(2026, 11, 18)
    private val seatRepository = TestSeatRepository()
    private val bookingRepository = TestBookingRepository()
    private lateinit var viewModel: BookingProcessViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val clock = Clock.fixed(date.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        viewModel = BookingProcessViewModel(seatRepository, clock, bookingRepository)
        viewModel.onDateSelected(date.plusDays(1))
        viewModel.onTimeSlotSelected("morning")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun clickingAvailableSeatSelectsIt() {
        viewModel.onSeatClick("seat-1")

        assertEquals("seat-1", viewModel.state.value.seatMap.selectedSeatId)
        assertEquals(AvailabilityStatus.AVAILABLE, viewModel.state.value.seatMap.seatSlots[0].status)
    }

    @Test
    fun clickingSelectedSeatClearsSelection() {
        viewModel.onSeatClick("seat-1")
        viewModel.onSeatClick("seat-1")

        assertNull(viewModel.state.value.seatMap.selectedSeatId)
    }

    @Test
    fun clickingAnotherAvailableSeatReplacesSelection() {
        viewModel.onSeatClick("seat-1")
        viewModel.onSeatClick("seat-3")

        assertEquals("seat-3", viewModel.state.value.seatMap.selectedSeatId)
    }

    @Test
    fun selectingAnotherIntervalClearsSeatSelectionAndReloadsMap() {
        viewModel.onSeatClick("seat-1")

        viewModel.onTimeSlotSelected("evening")

        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertEquals("evening", viewModel.state.value.search.selectedTimeSlot?.id)
        assertEquals(3, viewModel.state.value.seatMap.seatSlots.size)
        assertTrue(viewModel.state.value.seatMap.seatSlots.all {
            it.date == date.plusDays(1) && it.timeSlot.id == "evening"
        })
    }

    @Test
    fun calendarExcludesStartedIntervalsAndHasOneMonthWindow() {
        val days = viewModel.state.value.search.availableDays
        assertEquals(date, days.first().date)
        assertEquals(date.plusMonths(1).minusDays(1), days.last().date)
        assertEquals(listOf("evening"), days.first().availableTimeSlots.map { it.id })
    }

    @Test
    fun selectingAnotherDateClearsTimeSeatAndMap() {
        viewModel.onSeatClick("seat-1")
        viewModel.onDateSelected(date.plusDays(2))
        assertEquals(date.plusDays(2), viewModel.state.value.search.selectedDate)
        assertNull(viewModel.state.value.search.selectedTimeSlot)
        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertTrue(viewModel.state.value.seatMap.seatSlots.isEmpty())
    }

    @Test
    fun selectingSameDatePreservesTimeSeatAndMap() {
        viewModel.onSeatClick("seat-1")
        val before = viewModel.state.value

        viewModel.onDateSelected(date.plusDays(1))

        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun selectingAvailableIntervalLoadsMapAndUnknownIntervalIsIgnored() {
        viewModel.onDateSelected(date.plusDays(1))
        viewModel.onTimeSlotSelected("morning")
        assertEquals("morning", viewModel.state.value.search.selectedTimeSlot?.id)
        assertEquals(3, viewModel.state.value.seatMap.seatSlots.size)
        val before = viewModel.state.value
        viewModel.onTimeSlotSelected("unknown")
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun computerFilterClearsDateTimeSeatAndMapWhenDayBecomesUnavailable() {
        viewModel.onDateSelected(date.plusDays(1))
        viewModel.onTimeSlotSelected("morning")
        viewModel.onSeatClick("seat-1")
        viewModel.onComputerRequiredChange(true)
        // This day has no computer availability at all.
        assertTrue(viewModel.state.value.search.requiresComputer)
        assertNull(viewModel.state.value.search.selectedDate)
        assertNull(viewModel.state.value.search.selectedTimeSlot)
        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertTrue(viewModel.state.value.seatMap.seatSlots.isEmpty())
    }

    @Test
    fun computerFilterPreservesValidDateAndTimeAndReloadsMap() {
        viewModel.onDateSelected(date.plusDays(2))
        viewModel.onTimeSlotSelected("evening")
        viewModel.onSeatClick("seat-1")
        viewModel.onComputerRequiredChange(true)
        assertEquals(date.plusDays(2), viewModel.state.value.search.selectedDate)
        assertEquals("evening", viewModel.state.value.search.selectedTimeSlot?.id)
        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertEquals(3, viewModel.state.value.seatMap.seatSlots.size)
        viewModel.onSeatClick("seat-3")
        assertEquals("seat-3", viewModel.state.value.seatMap.selectedSeatId)
    }

    @Test
    fun computerFilterClearsInvalidTimeWhileKeepingAvailableDate() {
        viewModel.onDateSelected(date.plusDays(2))
        viewModel.onTimeSlotSelected("morning")
        viewModel.onComputerRequiredChange(true)
        assertEquals(date.plusDays(2), viewModel.state.value.search.selectedDate)
        assertNull(viewModel.state.value.search.selectedTimeSlot)
        assertTrue(viewModel.state.value.seatMap.seatSlots.isEmpty())
    }

    @Test
    fun refreshPreservesFilterDateAndTimeButClearsSeatSelection() {
        viewModel.onDateSelected(date.plusDays(2))
        viewModel.onTimeSlotSelected("evening")
        viewModel.onComputerRequiredChange(true)
        viewModel.onSeatClick("seat-3")

        viewModel.refreshAvailability()

        assertTrue(viewModel.state.value.search.requiresComputer)
        assertEquals(date.plusDays(2), viewModel.state.value.search.selectedDate)
        assertEquals("evening", viewModel.state.value.search.selectedTimeSlot?.id)
        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertEquals(3, viewModel.state.value.seatMap.seatSlots.size)
        assertFalse(viewModel.state.value.search.isAvailabilityLoading)
        assertFalse(viewModel.state.value.seatMap.isLoading)
    }

    @Test
    fun resetClearsParametersAndReloadsUnfilteredAvailability() {
        viewModel.onDateSelected(date.plusDays(2))
        viewModel.onTimeSlotSelected("evening")
        viewModel.onComputerRequiredChange(true)
        viewModel.onSeatClick("seat-3")

        viewModel.resetSelection()

        assertFalse(viewModel.state.value.search.requiresComputer)
        assertNull(viewModel.state.value.search.selectedDate)
        assertNull(viewModel.state.value.search.selectedTimeSlot)
        assertNull(viewModel.state.value.seatMap.selectedSeatId)
        assertTrue(viewModel.state.value.seatMap.seatSlots.isEmpty())
        assertTrue(viewModel.state.value.search.availableDays.isNotEmpty())
        assertEquals(listOf("morning", "evening"), viewModel.state.value.search.availableDays[1].availableTimeSlots.map { it.id })
        assertFalse(viewModel.state.value.search.isAvailabilityLoading)
    }

    @Test
    fun dismissingConfirmationKeepsSelectedSeatAndDoesNotBook() {
        viewModel.onSeatClick("seat-1")
        viewModel.showBookingConfirmation()
        assertEquals("seat-1", viewModel.state.value.booking.bookingSeat?.seat?.id)

        viewModel.dismissBookingConfirmation()

        assertNull(viewModel.state.value.booking.bookingSeat)
        assertEquals("seat-1", viewModel.state.value.seatMap.selectedSeatId)
        assertEquals(0, bookingRepository.attempts)
    }

    @Test
    fun confirmingWhileRequestIsPendingDoesNotBookTwice() {
        val finishBooking = CompletableDeferred<Unit>()
        bookingRepository.onCreate = { seatId, bookingDate, timeSlotId ->
            assertEquals("seat-1", seatId)
            assertEquals(date.plusDays(1), bookingDate)
            assertEquals("morning", timeSlotId)
            finishBooking.await()
            seatRepository.bookedSeatId = seatId
        }
        val calendarLoads = seatRepository.calendarLoads
        viewModel.onSeatClick("seat-1")
        viewModel.showBookingConfirmation()

        try {
            viewModel.confirmBooking()
            assertTrue(viewModel.state.value.booking.isBooking)
            viewModel.confirmBooking()
            assertEquals(1, bookingRepository.attempts)
        } finally {
            finishBooking.complete(Unit)
        }

        assertFalse(viewModel.state.value.booking.isBooking)
        assertNull(viewModel.state.value.booking.bookingSeat)
        assertEquals(R.string.booking_success, viewModel.state.value.booking.bookingMessage)
        assertEquals(calendarLoads + 1, seatRepository.calendarLoads)
        assertEquals(AvailabilityStatus.OCCUPIED, viewModel.state.value.seatMap.seatSlots.first().status)
    }

    @Test
    fun conflictClosesConfirmationAndReloadsAvailability() {
        bookingRepository.onCreate = { seatId, _, _ ->
            seatRepository.bookedSeatId = seatId
            throw BookingConflictException()
        }
        val calendarLoads = seatRepository.calendarLoads
        viewModel.onSeatClick("seat-1")
        viewModel.showBookingConfirmation()

        viewModel.confirmBooking()

        assertNull(viewModel.state.value.booking.bookingSeat)
        assertEquals(R.string.booking_conflict, viewModel.state.value.booking.bookingMessage)
        assertEquals(calendarLoads + 1, seatRepository.calendarLoads)
        assertEquals(AvailabilityStatus.OCCUPIED, viewModel.state.value.seatMap.seatSlots.first().status)
    }

    @Test
    fun failedBookingKeepsConfirmationOpenForRetry() {
        bookingRepository.onCreate = { _, _, _ -> error("Could not save booking") }
        viewModel.onSeatClick("seat-1")
        viewModel.showBookingConfirmation()

        viewModel.confirmBooking()
        assertTrue(viewModel.state.value.booking.hasBookingError)
        assertFalse(viewModel.state.value.booking.isBooking)
        assertEquals("seat-1", viewModel.state.value.booking.bookingSeat?.seat?.id)
        assertEquals(R.string.booking_error, viewModel.state.value.booking.bookingMessage)

        viewModel.onBookingMessageShown(R.string.booking_error)
        assertNull(viewModel.state.value.booking.bookingMessage)
        assertTrue(viewModel.state.value.booking.hasBookingError)

        bookingRepository.onCreate = { _, _, _ -> }
        viewModel.confirmBooking()

        assertEquals(2, bookingRepository.attempts)
        assertFalse(viewModel.state.value.booking.hasBookingError)
        assertNull(viewModel.state.value.booking.bookingSeat)
        assertEquals(R.string.booking_success, viewModel.state.value.booking.bookingMessage)
    }

    private class TestBookingRepository : BookingRepository {
        override fun observeMyBookings() = error("Unexpected booking observation")

        var attempts = 0
            private set
        var onCreate: suspend (String, LocalDate, String) -> Unit = { _, _, _ -> }

        override suspend fun createBooking(seatId: String, date: LocalDate, timeSlotId: String) {
            attempts++
            onCreate(seatId, date, timeSlotId)
        }

        override suspend fun cancelBooking(bookingId: Long): Boolean = error("Unexpected cancellation")
    }

    private class TestSeatRepository : SeatRepository {
        var calendarLoads = 0
            private set
        var bookedSeatId: String? = null

        override suspend fun getTimeSlots(): List<TimeSlot> = listOf(
            TimeSlot("morning", LocalTime.of(9, 0), LocalTime.of(12, 0)),
            TimeSlot("evening", LocalTime.of(15, 0), LocalTime.of(18, 0)),
        )
        override suspend fun getAvailability(
            startDate: LocalDate,
            endDateExclusive: LocalDate,
            requiresComputer: Boolean,
        ): List<DayAvailability> {
            calendarLoads++
            val morning = TimeSlot("morning", LocalTime.of(9, 0), LocalTime.of(12, 0))
            val evening = TimeSlot("evening", LocalTime.of(15, 0), LocalTime.of(18, 0))
            val result = mutableListOf<DayAvailability>()
            var day = startDate
            while (day.isBefore(endDateExclusive)) {
                val slots = if (!requiresComputer) {
                    listOf(morning, evening)
                } else if (day == startDate.plusDays(1)) {
                    emptyList()
                } else {
                    listOf(evening)
                }
                result.add(DayAvailability(day, slots))
                day = day.plusDays(1)
            }
            return result
        }

        override suspend fun getSeatSlots(date: LocalDate, timeSlot: TimeSlot): List<SeatSlot> {
            val result = mutableListOf<SeatSlot>()
            for (number in 1..3) {
                val seat = Seat(
                    id = "seat-$number",
                    label = number.toString(),
                    type = if (number == 3) SeatType.COMPUTER else SeatType.REGULAR,
                    position = SeatPosition(row = 0, column = number - 1),
                )
                val status = if (number == 2 || seat.id == bookedSeatId) {
                    AvailabilityStatus.OCCUPIED
                } else {
                    AvailabilityStatus.AVAILABLE
                }
                result.add(SeatSlot(seat, date, timeSlot, status))
            }
            return result
        }
    }
}
