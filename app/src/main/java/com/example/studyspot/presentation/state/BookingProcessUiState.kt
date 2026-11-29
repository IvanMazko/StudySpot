package com.example.studyspot.presentation.state

data class BookingProcessUiState(
    val seatMap: SeatMapUiData = SeatMapUiData(),
    val search: SeatSearchUiData = SeatSearchUiData(),
    val booking: BookingUiData = BookingUiData(),
)
