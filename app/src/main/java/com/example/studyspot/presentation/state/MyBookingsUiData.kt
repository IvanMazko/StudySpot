package com.example.studyspot.presentation.state

import java.time.LocalDate
import java.time.LocalTime

data class MyBookingsUiData(
    val id: Long,
    val seatLabel: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
)
