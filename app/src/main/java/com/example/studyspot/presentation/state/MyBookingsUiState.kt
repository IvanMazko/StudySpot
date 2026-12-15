package com.example.studyspot.presentation.state

data class MyBookingsUiState(
    val isLoading: Boolean = false,
    val bookings: List<MyBookingsUiData> = emptyList(),
    val hasError: Boolean = false,
)
