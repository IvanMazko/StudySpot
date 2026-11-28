package com.example.studyspot.domain.models

import java.time.LocalDate

class Booking(
    val id: Long,
    val seatId: String,
    val date: LocalDate,
    val timeSlotId: String,
    val userId: String = DEMO_USER_ID,
) {
    companion object {
        const val DEMO_USER_ID = "demo-user"
    }
}
