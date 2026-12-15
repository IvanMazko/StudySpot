package com.example.studyspot.domain.models

import java.time.LocalDate
import java.time.LocalTime

data class BookingDetails(
    val id: Long,
    val seatLabel: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
)
