package com.example.studyspot.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyspot.domain.repository.BookingRepository
import com.example.studyspot.presentation.state.MyBookingsUiData
import com.example.studyspot.presentation.state.MyBookingsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyBookingsViewModel @Inject constructor(
    private val bookingRepository: BookingRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MyBookingsUiState(isLoading = true))
    val state: StateFlow<MyBookingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            bookingRepository.observeMyBookings()
                .catch { _state.value = MyBookingsUiState(hasError = true) }
                .collect { bookings ->
                    _state.value = MyBookingsUiState(
                        bookings = bookings.map { booking ->
                            MyBookingsUiData(
                                id = booking.id,
                                seatLabel = booking.seatLabel,
                                date = booking.date,
                                startTime = booking.startTime,
                                endTime = booking.endTime,
                            )
                        },
                    )
                }
        }
    }
}
