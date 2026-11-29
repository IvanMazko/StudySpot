package com.example.studyspot.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyspot.R
import com.example.studyspot.di.qualifiers.OfflineRepository
import com.example.studyspot.domain.models.AvailabilityStatus
import com.example.studyspot.domain.models.DayAvailability
import com.example.studyspot.domain.models.SeatType
import com.example.studyspot.domain.models.TimeSlot
import com.example.studyspot.domain.repository.BookingConflictException
import com.example.studyspot.domain.repository.BookingRepository
import com.example.studyspot.domain.repository.SeatRepository
import com.example.studyspot.presentation.state.BookingProcessUiState
import com.example.studyspot.presentation.state.SeatMapUiData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class BookingProcessViewModel @Inject constructor(
    @param:OfflineRepository private val repository: SeatRepository,
    private val clock: Clock,
    private val bookingRepository: BookingRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BookingProcessUiState())
    val state: StateFlow<BookingProcessUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var availabilityJob: Job? = null

    init {
        refreshAvailability()
    }

    fun refreshAvailability() {
        availabilityJob?.cancel()
        loadJob?.cancel()
        val current = _state.value
        val requiresComputer = current.search.requiresComputer
        _state.value = current.copy(
            search = current.search.copy(
                isAvailabilityLoading = true,
                availabilityErrorMessage = null,
            ),
            seatMap = SeatMapUiData(),
        )
        availabilityJob = viewModelScope.launch {
            try {
                val today = LocalDate.now(clock)
                val timeSlots = repository.getTimeSlots()
                val days = repository.getAvailability(today, today.plusMonths(1), requiresComputer)
                currentCoroutineContext().ensureActive()
                val now = LocalTime.now(clock)
                val availableDays = mutableListOf<DayAvailability>()
                for (day in days) {
                    val intervals = mutableListOf<TimeSlot>()
                    for (slot in day.availableTimeSlots) {
                        if (day.date != today || slot.startTime.isAfter(now)) {
                            intervals.add(slot)
                        }
                    }
                    availableDays.add(day.copy(availableTimeSlots = intervals))
                }




                val previous = _state.value
                val selectedDay = availableDays.firstOrNull {
                    it.date == previous.search.selectedDate && it.availableTimeSlots.isNotEmpty()
                }
                val selectedSlot = selectedDay?.availableTimeSlots?.firstOrNull {
                    it.id == previous.search.selectedTimeSlot?.id
                }
                _state.value = previous.copy(
                    search = previous.search.copy(
                        timeSlots = timeSlots,
                        availableDays = availableDays,
                        isAvailabilityLoading = false,
                        selectedDate = selectedDay?.date,
                        selectedTimeSlot = selectedSlot,
                    ),
                )
                if (selectedDay != null && selectedSlot != null) {
                    loadSeatSlots(selectedDay.date, selectedSlot)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val latest = _state.value
                _state.value = latest.copy(
                    search = latest.search.copy(
                        isAvailabilityLoading = false,
                        availableDays = emptyList(),
                        selectedDate = null,
                        selectedTimeSlot = null,
                        availabilityErrorMessage = "Не удалось загрузить доступные даты. Попробуйте ещё раз.",
                    ),
                )
            }
        }
    }

    fun onComputerRequiredChange(requiresComputer: Boolean) {
        val current = _state.value
        if (current.search.requiresComputer == requiresComputer) return
        _state.value = current.copy(search = current.search.copy(requiresComputer = requiresComputer))
        refreshAvailability()
    }

    fun onDateSelected(date: LocalDate) {
        val current = _state.value
        if (current.search.selectedDate == date) return
        loadJob?.cancel()
        _state.value = current.copy(
            search = current.search.copy(selectedDate = date, selectedTimeSlot = null),
            seatMap = SeatMapUiData(),
        )
    }

    fun onTimeSlotSelected(timeSlotId: String) {
        val search = _state.value.search
        val date = search.selectedDate ?: return
        val day = search.availableDays.firstOrNull { it.date == date } ?: return
        val slot = day.availableTimeSlots.firstOrNull { it.id == timeSlotId } ?: return
        if (date == LocalDate.now(clock) && !slot.startTime.isAfter(LocalTime.now(clock))) {
            refreshAvailability()
            return
        }
        loadSeatSlots(date, slot)
    }

    fun resetSelection() {
        _state.value = BookingProcessUiState()
        refreshAvailability()
    }

    fun loadSeatSlots(date: LocalDate, timeSlot: TimeSlot) {
        // A new selection replaces the previous request.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val current = _state.value
            _state.value = current.copy(
                search = current.search.copy(selectedDate = date, selectedTimeSlot = timeSlot),
                seatMap = SeatMapUiData(isLoading = true),
            )

            try {
                val seatSlots = repository.getSeatSlots(date, timeSlot)
                currentCoroutineContext().ensureActive()
                val latest = _state.value
                _state.value = latest.copy(
                    seatMap = latest.seatMap.copy(seatSlots = seatSlots, isLoading = false),
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val latest = _state.value
                _state.value = latest.copy(
                    seatMap = latest.seatMap.copy(
                        isLoading = false,
                        errorMessage = "Не удалось загрузить места. Попробуйте ещё раз.",
                    ),
                )
            }
        }
    }

    fun onSeatClick(seatId: String) {
        val currentState = _state.value

        val selectedSeatId = if (currentState.seatMap.selectedSeatId == seatId) {
            null
        } else {
            seatId
        }

        _state.value = currentState.copy(
            seatMap = currentState.seatMap.copy(selectedSeatId = selectedSeatId),
        )
    }

    fun showBookingConfirmation() {
        val current = _state.value
        if (current.booking.bookingSeat != null) return
        val seat = current.seatMap.seatSlots.firstOrNull {
            it.seat.id == current.seatMap.selectedSeatId
        } ?: return
        if (seat.status != AvailabilityStatus.AVAILABLE) return
        if (current.search.requiresComputer && seat.seat.type != SeatType.COMPUTER) return

        _state.value = current.copy(
            booking = current.booking.copy(
                bookingSeat = seat,
                hasBookingError = false,
                bookingMessage = null,
            ),
        )
    }

    fun dismissBookingConfirmation() {
        val current = _state.value
        if (current.booking.isBooking) return

        _state.value = current.copy(
            booking = current.booking.copy(bookingSeat = null, hasBookingError = false),
        )
    }

    fun confirmBooking() {
        val current = _state.value
        val seat = current.booking.bookingSeat ?: return
        if (current.booking.isBooking) return

        _state.value = current.copy(
            booking = current.booking.copy(
                isBooking = true,
                hasBookingError = false,
                bookingMessage = null,
            ),
        )
        viewModelScope.launch {
            val message = try {
                bookingRepository.createBooking(seat.seat.id, seat.date, seat.timeSlot.id)
                R.string.booking_success
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: BookingConflictException) {
                R.string.booking_conflict
            } catch (_: Exception) {
                val latest = _state.value
                _state.value = latest.copy(
                    booking = latest.booking.copy(
                        isBooking = false,
                        hasBookingError = true,
                        bookingMessage = R.string.booking_error,
                    ),
                )
                return@launch
            }

            val latest = _state.value
            _state.value = latest.copy(
                booking = latest.booking.copy(
                    bookingSeat = null,
                    isBooking = false,
                    bookingMessage = message,
                ),
            )
            refreshAvailability()
        }
    }

    fun onBookingMessageShown(message: Int) {
        val current = _state.value
        if (current.booking.bookingMessage == message) {
            _state.value = current.copy(booking = current.booking.copy(bookingMessage = null))
        }
    }
}
