package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.domain.model.Reservation
import com.example.domain.model.Restaurant
import com.example.domain.model.SeatingPreference
import com.example.domain.model.UiState

@Composable
fun ReservationsScreen(
    preselectedRestaurantId: String?,
    restaurants: List<Restaurant>,
    reservationsState: UiState<List<Reservation>>,
    holdSecondsRemaining: Int,
    onStartHold: () -> Unit,
    onCreateReservation: (Restaurant, String, String, Int, SeatingPreference, String?) -> Unit,
    onModifyReservation: (Reservation, String, String, Int, SeatingPreference, String?) -> Unit,
    onCancelReservation: (Reservation) -> Unit
) {
    TableReservationScreen(
        preselectedRestaurantId = preselectedRestaurantId,
        restaurants = restaurants,
        reservationsState = reservationsState,
        holdSecondsRemaining = holdSecondsRemaining,
        onStartHold = onStartHold,
        onCreateReservation = onCreateReservation,
        onModifyReservation = onModifyReservation,
        onCancelReservation = onCancelReservation
    )
}
