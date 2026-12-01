package com.example.metroosmotr.presentation.home

data class HomeUiState(
    val isLoading: Boolean = false,
    val unsyncedCount: Int = 0,
    val criticalCount: Int = 0,
    val currentShift: String = "Смена не открыта",
    val shiftTime: String = "--:--",
    val shiftTeam: Int = 0,
    val error: String? = null
)