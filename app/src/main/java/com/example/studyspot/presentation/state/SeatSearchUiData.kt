package com.example.studyspot.presentation.state

import com.example.studyspot.domain.models.DayAvailability
import com.example.studyspot.domain.models.TimeSlot
import java.time.LocalDate

data class SeatSearchUiData(
    val requiresComputer: Boolean = false,
    val timeSlots: List<TimeSlot> = emptyList(),
    val selectedDate: LocalDate? = null,
    val selectedTimeSlot: TimeSlot? = null,
    val availableDays: List<DayAvailability> = emptyList(),
    val isAvailabilityLoading: Boolean = false,
    val availabilityErrorMessage: String? = null,
)
