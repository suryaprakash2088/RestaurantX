package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Reservation
import com.example.domain.model.ReservationStatus
import com.example.domain.model.Restaurant
import com.example.domain.model.SeatingPreference
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.QuantityStepper
import com.example.ui.components.ReservationSlotChip
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TableReservationScreen(
    preselectedRestaurantId: String?,
    preselectedTableCode: String? = null,
    preselectedSeating: String? = null,
    restaurants: List<Restaurant>,
    reservationsState: UiState<List<Reservation>>,
    holdSecondsRemaining: Int,
    onStartHold: () -> Unit,
    onOpenQrScanner: () -> Unit = {},
    onCreateReservation: (Restaurant, String, String, Int, SeatingPreference, String?) -> Unit,
    onModifyReservation: (Reservation, String, String, Int, SeatingPreference, String?) -> Unit,
    onCancelReservation: (Reservation) -> Unit
) {
    val dineInRestaurants = remember(restaurants) { restaurants.filter { it.supportsDineIn } }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Book Table, 1 = My Reservations

    var selectedRestaurant by remember(dineInRestaurants, preselectedRestaurantId) {
        mutableStateOf(
            dineInRestaurants.firstOrNull { it.id == preselectedRestaurantId }
                ?: dineInRestaurants.firstOrNull()
        )
    }

    val todayUtcMillis = remember { todayUtcMidnightMillis() }
    var selectedDateMillis by remember { mutableLongStateOf(todayUtcMillis) }
    var selectedDateLabel by remember { mutableStateOf(formatUtcDateMillis(todayUtcMillis)) }
    var showDatePicker by remember { mutableStateOf(false) }

    var selectedHour by remember { mutableIntStateOf(19) }
    var selectedMinute by remember { mutableIntStateOf(30) }
    var selectedTimeLabel by remember { mutableStateOf(formatTime12Hour(19, 30)) }
    var showTimePicker by remember { mutableStateOf(false) }

    val quickSlots = listOf(
        "12:30 PM" to (12 to 30),
        "1:30 PM" to (13 to 30),
        "7:00 PM" to (19 to 0),
        "7:30 PM" to (19 to 30),
        "8:30 PM" to (20 to 30),
        "9:15 PM" to (21 to 15)
    )

    var partySize by remember { mutableIntStateOf(2) }
    var seatingPreference by remember(preselectedSeating) {
        mutableStateOf(
            if (preselectedSeating.isNullOrBlank()) SeatingPreference.ROOFTOP
            else SeatingPreference.fromRaw(preselectedSeating)
        )
    }
    var specialRequests by remember(preselectedTableCode) {
        mutableStateOf(
            if (!preselectedTableCode.isNullOrBlank()) "QR Table $preselectedTableCode" else ""
        )
    }

    var modifyTarget by remember { mutableStateOf<Reservation?>(null) }
    var cancelTarget by remember { mutableStateOf<Reservation?>(null) }

    LaunchedEffect(preselectedRestaurantId, preselectedTableCode) {
        if (preselectedRestaurantId != null || preselectedTableCode != null) {
            selectedTab = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Table Reservations",
                style = MaterialTheme.typography.headlineLarge
            )
            OutlinedButton(
                onClick = onOpenQrScanner,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("reservations_scan_qr_button")
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan QR")
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Book a Table") },
                modifier = Modifier.testTag("reservations_book_tab")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("My Reservations") },
                modifier = Modifier.testTag("reservations_list_tab")
            )
        }

        if (selectedTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!preselectedTableCode.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Table $preselectedTableCode scanned from QR • ${seatingPreference.label}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                if (holdSecondsRemaining > 0) {
                    item {
                        val mins = holdSecondsRemaining / 60
                        val secs = holdSecondsRemaining % 60
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarningContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Timer, null, tint = Color(0xFF92400E))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Table slot held for %d:%02d — confirm below to lock your table.".format(mins, secs),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }

                // 1. Restaurant Branch Selection
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "1. Choose Restaurant",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (dineInRestaurants.isEmpty()) {
                                Text(
                                    text = "Loading dine-in partner restaurants...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    dineInRestaurants.forEach { restaurant ->
                                        FilterChip(
                                            selected = selectedRestaurant?.id == restaurant.id,
                                            onClick = {
                                                selectedRestaurant = restaurant
                                                onStartHold()
                                            },
                                            label = { Text(restaurant.name) },
                                            modifier = Modifier.testTag("reserve_restaurant_chip_${restaurant.id}")
                                        )
                                    }
                                }
                                selectedRestaurant?.let { restaurant ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = restaurant.branchName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Star,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = String.format(Locale.getDefault(), "%.1f", restaurant.rating),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = restaurant.branchAddress,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Dine-in hours: ${restaurant.openingHours}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Material 3 DatePicker & TimePicker Selection
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "2. Select Date & Time",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PickerSummaryTile(
                                    icon = Icons.Rounded.CalendarMonth,
                                    label = "Reservation Date",
                                    value = selectedDateLabel,
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_date_picker_button")
                                )
                                PickerSummaryTile(
                                    icon = Icons.Rounded.AccessTime,
                                    label = "Dining Time",
                                    value = selectedTimeLabel,
                                    onClick = { showTimePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_time_picker_button")
                                )
                            }

                            Text(
                                text = "Popular Time Slots",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickSlots.forEach { (slotLabel, hourMin) ->
                                    ReservationSlotChip(
                                        slot = slotLabel,
                                        selected = selectedTimeLabel == slotLabel,
                                        available = true,
                                        onClick = {
                                            selectedHour = hourMin.first
                                            selectedMinute = hourMin.second
                                            selectedTimeLabel = slotLabel
                                            onStartHold()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Party Size & Seating Preference
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "3. Guests & Seating Preference",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Party Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("1 to 12 guests", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                QuantityStepper(
                                    quantity = partySize,
                                    onDecrement = { if (partySize > 1) partySize-- },
                                    onIncrement = { if (partySize < 12) partySize++ }
                                )
                            }

                            HorizontalDivider()
                            Text("Seating Zone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SeatingPreference.entries.forEach { seat ->
                                    FilterChip(
                                        selected = seatingPreference == seat,
                                        onClick = { seatingPreference = seat },
                                        label = { Text(seat.label) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = specialRequests,
                                onValueChange = { if (it.length <= 200) specialRequests = it },
                                label = { Text("Special requests (occasion, high chair, etc.)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            selectedRestaurant?.let { restaurant ->
                                onCreateReservation(
                                    restaurant,
                                    selectedDateLabel,
                                    selectedTimeLabel,
                                    partySize,
                                    seatingPreference,
                                    specialRequests.takeIf { it.isNotBlank() }
                                )
                                specialRequests = ""
                                selectedTab = 1
                            }
                        },
                        enabled = selectedRestaurant != null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("confirm_reservation_button")
                    ) {
                        Icon(Icons.Rounded.EventSeat, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Book Table ($partySize Guests • $selectedTimeLabel)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            when (reservationsState) {
                is UiState.Loading -> LoadingSkeletonList(count = 2, modifier = Modifier.padding(top = 16.dp))
                is UiState.Error -> ErrorStateView(message = reservationsState.message)
                is UiState.Success -> {
                    if (reservationsState.data.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.EventSeat,
                            title = "No reservations yet",
                            subtitle = "Choose a restaurant, date, and time to reserve your table in Firestore.",
                            actionLabel = "Book a Table",
                            onAction = { selectedTab = 0 }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(reservationsState.data, key = { it.id }) { res ->
                                TableReservationCard(
                                    reservation = res,
                                    onModify = { modifyTarget = res },
                                    onCancel = { cancelTarget = res }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDateMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis >= todayUtcMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis ?: selectedDateMillis
                        selectedDateMillis = picked
                        selectedDateLabel = formatUtcDateMillis(picked)
                        showDatePicker = false
                        onStartHold()
                    },
                    modifier = Modifier.testTag("confirm_date_picker_button")
                ) {
                    Text("Select Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Choose Dining Time") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        selectedTimeLabel = formatTime12Hour(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                        onStartHold()
                    },
                    modifier = Modifier.testTag("confirm_time_picker_button")
                ) {
                    Text("Select Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    modifyTarget?.let { target ->
        var newDate by remember(target.id) { mutableStateOf(target.dateLabel) }
        var newSlot by remember(target.id) { mutableStateOf(target.timeSlot) }
        var newParty by remember(target.id) { mutableIntStateOf(target.partySize) }
        var newSeating by remember(target.id) { mutableStateOf(SeatingPreference.fromRaw(target.seatingPreference)) }
        var newNotes by remember(target.id) { mutableStateOf(target.specialRequests ?: "") }
        var showModifyDatePicker by remember { mutableStateOf(false) }
        var showModifyTimePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { modifyTarget = null },
            title = { Text("Modify ${target.reservationCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showModifyDatePicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(newDate, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showModifyTimePicker = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.AccessTime, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(newSlot, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Guests", style = MaterialTheme.typography.titleSmall)
                        QuantityStepper(
                            quantity = newParty,
                            onDecrement = { if (newParty > 1) newParty-- },
                            onIncrement = { if (newParty < 12) newParty++ }
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        SeatingPreference.entries.forEach { seat ->
                            FilterChip(
                                selected = newSeating == seat,
                                onClick = { newSeating = seat },
                                label = { Text(seat.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newNotes,
                        onValueChange = { if (it.length <= 200) newNotes = it },
                        label = { Text("Special requests") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onModifyReservation(target, newDate, newSlot, newParty, newSeating, newNotes)
                    modifyTarget = null
                }) { Text("Save Changes") }
            },
            dismissButton = {
                TextButton(onClick = { modifyTarget = null }) { Text("Dismiss") }
            }
        )

        if (showModifyDatePicker) {
            val modifyDateState = rememberDatePickerState(
                initialSelectedDateMillis = todayUtcMillis,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcMillis
                }
            )
            DatePickerDialog(
                onDismissRequest = { showModifyDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        modifyDateState.selectedDateMillis?.let { newDate = formatUtcDateMillis(it) }
                        showModifyDatePicker = false
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = { showModifyDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = modifyDateState)
            }
        }

        if (showModifyTimePicker) {
            val modifyTimeState = rememberTimePickerState(initialHour = 19, initialMinute = 30, is24Hour = false)
            AlertDialog(
                onDismissRequest = { showModifyTimePicker = false },
                title = { Text("Update Dining Time") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimePicker(state = modifyTimeState)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        newSlot = formatTime12Hour(modifyTimeState.hour, modifyTimeState.minute)
                        showModifyTimePicker = false
                    }) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = { showModifyTimePicker = false }) { Text("Cancel") }
                }
            )
        }
    }

    cancelTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel ${target.reservationCode}?") },
            text = { Text("Free up table ${target.tableCode} at ${target.restaurantName} for ${target.dateLabel} at ${target.timeSlot}?") },
            confirmButton = {
                Button(onClick = {
                    onCancelReservation(target)
                    cancelTarget = null
                }) { Text("Cancel Booking") }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep Table") }
            }
        )
    }
}

@Composable
private fun PickerSummaryTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tap to change",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TableReservationCard(
    reservation: Reservation,
    onModify: () -> Unit,
    onCancel: () -> Unit
) {
    val status = ReservationStatus.fromRaw(reservation.status)
    val pillBg = when (status) {
        ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN, ReservationStatus.SEATED, ReservationStatus.COMPLETED -> SuccessContainer
        ReservationStatus.CANCELLED, ReservationStatus.NO_SHOW -> MaterialTheme.colorScheme.errorContainer
    }
    val pillFg = when (status) {
        ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN, ReservationStatus.SEATED, ReservationStatus.COMPLETED -> SuccessGreen
        ReservationStatus.CANCELLED, ReservationStatus.NO_SHOW -> MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(reservation.restaurantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${reservation.reservationCode} • Table ${reservation.tableCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = pillBg) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                text = "${reservation.dateLabel} at ${reservation.timeSlot} • ${reservation.partySize} guests (${SeatingPreference.fromRaw(reservation.seatingPreference).label})",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = reservation.branchAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!reservation.specialRequests.isNullOrBlank()) {
                Text(
                    text = "Note: ${reservation.specialRequests}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (status == ReservationStatus.CONFIRMED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onCancel) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onModify) { Text("Modify") }
                }
            }
        }
    }
}

private fun todayUtcMidnightMillis(): Long {
    val local = Calendar.getInstance()
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    utc.clear()
    utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    return utc.timeInMillis
}

private fun formatUtcDateMillis(utcMillis: Long): String {
    val formatter = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault())
    formatter.timeZone = TimeZone.getTimeZone("UTC")
    return formatter.format(Date(utcMillis))
}

private fun formatTime12Hour(hourOfDay: Int, minute: Int): String {
    val amPm = if (hourOfDay < 12) "AM" else "PM"
    val hour12 = when {
        hourOfDay == 0 -> 12
        hourOfDay > 12 -> hourOfDay - 12
        else -> hourOfDay
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
}
