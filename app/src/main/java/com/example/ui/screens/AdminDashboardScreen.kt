package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DiningTable
import com.example.domain.model.MenuItem
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Reservation
import com.example.domain.model.ReservationStatus
import com.example.domain.model.Restaurant
import com.example.domain.model.TableAvailabilityStatus
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.formatCurrency
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    restaurants: List<Restaurant>,
    menuItems: List<MenuItem>,
    ordersState: UiState<List<Order>>,
    reservationsState: UiState<List<Reservation>>,
    diningTablesState: UiState<List<DiningTable>>,
    customersState: UiState<List<UserProfile>>,
    onBack: () -> Unit,
    onSyncCatalog: () -> Unit,
    onUpdateOrderStatus: (Order, String, Int, String?) -> Unit,
    onToggleMenuAvailability: (MenuItem, Boolean) -> Unit,
    onAddMenuItem: (Restaurant, String, String, String, Double, String, String, String) -> Unit,
    onUpdateReservationStatus: (Reservation, String) -> Unit,
    onUpdateTableStatus: (DiningTable, String, String?, String?) -> Unit,
    onCreatePromoAndBroadcast: (String, String, String, String, Double, Double) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Orders", "Menus", "Tables", "Users & Offers")

    var showAddDishDialog by remember { mutableStateOf(false) }
    var showCreatePromoDialog by remember { mutableStateOf(false) }

    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val reservations = (reservationsState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Operations Console") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onSyncCatalog) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = "Sync starter catalog to Firestore")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 960.dp)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    orders = orders,
                    reservations = reservations,
                    tables = (diningTablesState as? UiState.Success)?.data ?: emptyList(),
                    menuCount = menuItems.size,
                    customersCount = customers.size,
                    onSyncCatalog = onSyncCatalog,
                    onJumpToTab = { selectedTab = it }
                )

                1 -> AdminOrdersTab(
                    ordersState = ordersState,
                    onUpdateOrderStatus = onUpdateOrderStatus
                )

                2 -> AdminMenuTab(
                    restaurants = restaurants,
                    menuItems = menuItems,
                    onToggleAvailability = onToggleMenuAvailability,
                    onOpenAddDish = { showAddDishDialog = true }
                )

                3 -> AdminReservationsTab(
                    restaurants = restaurants,
                    diningTablesState = diningTablesState,
                    reservationsState = reservationsState,
                    onUpdateTableStatus = onUpdateTableStatus,
                    onUpdateStatus = onUpdateReservationStatus
                )

                4 -> AdminCustomersAndPromosTab(
                    customersState = customersState,
                    onOpenCreatePromo = { showCreatePromoDialog = true }
                )
            }
        }
    }

    if (showAddDishDialog && restaurants.isNotEmpty()) {
        AdminAddDishDialog(
            restaurants = restaurants,
            onDismiss = { showAddDishDialog = false },
            onAdd = { rest, name, cat, desc, price, diet, spicy, img ->
                onAddMenuItem(rest, name, cat, desc, price, diet, spicy, img)
                showAddDishDialog = false
            }
        )
    }

    if (showCreatePromoDialog) {
        AdminCreatePromoDialog(
            onDismiss = { showCreatePromoDialog = false },
            onPublish = { code, title, desc, type, value, minOrder ->
                onCreatePromoAndBroadcast(code, title, desc, type, value, minOrder)
                showCreatePromoDialog = false
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    orders: List<Order>,
    reservations: List<Reservation>,
    tables: List<DiningTable>,
    menuCount: Int,
    customersCount: Int,
    onSyncCatalog: () -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val revenue = orders.filter { it.status !in setOf("CANCELLED", "REJECTED") }.sumOf { it.grandTotal }
    val pendingOrders = orders.count { it.status == "PLACED" }
    val availableTables = tables.count { TableAvailabilityStatus.fromRaw(it.status) == TableAvailabilityStatus.AVAILABLE }
    val occupiedTables = tables.count { TableAvailabilityStatus.fromRaw(it.status) == TableAvailabilityStatus.OCCUPIED }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Gross Revenue", formatCurrency(revenue), Modifier.weight(1f))
                AdminMetricCard("Pending Orders", pendingOrders.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminMetricCard("Tables Free / Busy", "$availableTables / $occupiedTables", Modifier.weight(1f))
                AdminMetricCard("Diners / Dishes", "$customersCount / $menuCount", Modifier.weight(1f))
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick Operations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onJumpToTab(1) }, modifier = Modifier.weight(1f)) { Text("Order Queue") }
                        Button(onClick = { onJumpToTab(2) }, modifier = Modifier.weight(1f)) { Text("Edit Menus") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onJumpToTab(3) }, modifier = Modifier.weight(1f)) { Text("Table Map") }
                        OutlinedButton(onClick = onSyncCatalog, modifier = Modifier.weight(1f)) { Text("Sync Catalog") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    onUpdateOrderStatus: (Order, String, Int, String?) -> Unit
) {
    when (ordersState) {
        is UiState.Loading -> LoadingSkeletonList(count = 3, modifier = Modifier.padding(top = 16.dp))
        is UiState.Error -> ErrorStateView(message = ordersState.message)
        is UiState.Success -> {
            if (ordersState.data.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No incoming orders",
                    subtitle = "New customer orders will appear here in real time."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ordersState.data, key = { it.id }) { order ->
                        val status = OrderStatus.fromRaw(order.status)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${order.restaurantName} (${order.fulfillmentType})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = SuccessContainer) {
                                        Text(status.label, style = MaterialTheme.typography.labelSmall, color = SuccessGreen, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                                Text(order.items.joinToString(", ") { "${it.quantity}× ${it.name}" }, style = MaterialTheme.typography.bodySmall)
                                Text("Total: ${formatCurrency(order.grandTotal)} • ${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.labelLarge)

                                if (!status.terminal) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (status == OrderStatus.PLACED) {
                                            Button(onClick = { onUpdateOrderStatus(order, "CONFIRMED", 25, null) }) { Text("Confirm") }
                                            OutlinedButton(onClick = { onUpdateOrderStatus(order, "REJECTED", 0, "Kitchen at capacity") }) { Text("Reject") }
                                        } else {
                                            val nextStatus = when (status) {
                                                OrderStatus.CONFIRMED, OrderStatus.ACCEPTED -> "PREPARING"
                                                OrderStatus.PREPARING -> "READY"
                                                OrderStatus.READY -> if (order.fulfillmentType == "DELIVERY") "OUT_FOR_DELIVERY" else "COMPLETED"
                                                OrderStatus.OUT_FOR_DELIVERY -> "DELIVERED"
                                                else -> "COMPLETED"
                                            }
                                            Button(onClick = { onUpdateOrderStatus(order, nextStatus, (order.etaMinutes - 5).coerceAtLeast(5), null) }) {
                                                Text("Mark ${nextStatus.replace("_", " ")}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMenuTab(
    restaurants: List<Restaurant>,
    menuItems: List<MenuItem>,
    onToggleAvailability: (MenuItem, Boolean) -> Unit,
    onOpenAddDish: () -> Unit
) {
    var selectedRestId by remember { mutableStateOf("ALL") }
    val filtered = remember(menuItems, selectedRestId) {
        if (selectedRestId == "ALL") menuItems else menuItems.filter { it.restaurantId == selectedRestId }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Menu Availability & Catalog", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = onOpenAddDish, modifier = Modifier.testTag("admin_add_dish_button")) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Dish")
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedRestId == "ALL", onClick = { selectedRestId = "ALL" }, label = { Text("All Branches") })
                restaurants.forEach { r ->
                    FilterChip(selected = selectedRestId == r.id, onClick = { selectedRestId = r.id }, label = { Text(r.name) })
                }
            }
        }
        items(filtered, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${item.restaurantName} • ${formatCurrency(item.basePrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (item.available) "In Stock" else "Sold Out", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = item.available,
                            onCheckedChange = { onToggleAvailability(item, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReservationsTab(
    restaurants: List<Restaurant>,
    diningTablesState: UiState<List<DiningTable>>,
    reservationsState: UiState<List<Reservation>>,
    onUpdateTableStatus: (DiningTable, String, String?, String?) -> Unit,
    onUpdateStatus: (Reservation, String) -> Unit
) {
    val reservations = (reservationsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminTableFloorMap(
                restaurants = restaurants,
                tablesState = diningTablesState,
                reservations = reservations,
                onUpdateTableStatus = onUpdateTableStatus
            )
        }

        item {
            Text(
                text = "Reservation Bookings (${reservations.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        when (reservationsState) {
            is UiState.Loading -> item { LoadingSkeletonList(count = 2) }
            is UiState.Error -> item { ErrorStateView(message = reservationsState.message) }
            is UiState.Success -> {
                if (reservationsState.data.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.EventSeat,
                            title = "No table bookings yet",
                            subtitle = "Customer reservations will populate here automatically."
                        )
                    }
                } else {
                    items(reservationsState.data, key = { it.id }) { res ->
                        val status = ReservationStatus.fromRaw(res.status)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${res.reservationCode} • ${res.customerName} (${res.partySize} guests)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${res.restaurantName} • ${res.dateLabel} ${res.timeSlot} • Table ${res.tableCode}", style = MaterialTheme.typography.bodySmall)
                                Text("Status: ${status.label}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (status == ReservationStatus.CONFIRMED) {
                                        Button(onClick = { onUpdateStatus(res, "CHECKED_IN") }) { Text("Check In") }
                                        OutlinedButton(onClick = { onUpdateStatus(res, "NO_SHOW") }) { Text("No Show") }
                                    } else if (status == ReservationStatus.CHECKED_IN) {
                                        Button(onClick = { onUpdateStatus(res, "SEATED") }) { Text("Seat Table") }
                                    } else if (status == ReservationStatus.SEATED) {
                                        Button(onClick = { onUpdateStatus(res, "COMPLETED") }) { Text("Complete") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCustomersAndPromosTab(
    customersState: UiState<List<UserProfile>>,
    onOpenCreatePromo: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Promotional Campaigns", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Create a coupon code and push an offer alert to opted-in diners.", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = onOpenCreatePromo, modifier = Modifier.testTag("admin_create_promo_button")) {
                        Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Offer")
                    }
                }
            }
        }
        when (customersState) {
            is UiState.Loading -> item { LoadingSkeletonList(count = 2) }
            is UiState.Error -> item { ErrorStateView(message = customersState.message) }
            is UiState.Success -> {
                item {
                    Text("Registered Diners (${customersState.data.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                if (customersState.data.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.People,
                            title = "No diners registered yet",
                            subtitle = "Signed-in customers appear here."
                        )
                    }
                } else {
                    items(customersState.data, key = { it.id.ifBlank { it.userId } }) { user ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(user.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(user.email ?: "No email", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = if (user.promoOptIn) "Promo Opt-In" else "Transactional Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAddDishDialog(
    restaurants: List<Restaurant>,
    onDismiss: () -> Unit,
    onAdd: (Restaurant, String, String, String, Double, String, String, String) -> Unit
) {
    var selectedRest by remember { mutableStateOf(restaurants.first()) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Chef Specials") }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("395") }
    var dietaryTag by remember { mutableStateOf("VEG") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Menu Dish") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    restaurants.forEach { r ->
                        FilterChip(selected = selectedRest.id == r.id, onClick = { selectedRest = r }, label = { Text(r.name) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dish Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { ch -> ch.isDigit() } }, label = { Text("Price (₹)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("VEG", "NON_VEG", "VEGAN").forEach { tag ->
                        FilterChip(selected = dietaryTag == tag, onClick = { dietaryTag = tag }, label = { Text(tag) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val price = priceText.toDoubleOrNull() ?: 350.0
                if (name.isNotBlank()) {
                    onAdd(selectedRest, name, category, description.ifBlank { "Freshly crafted by our chef." }, price, dietaryTag, "MEDIUM", selectedRest.imageKey)
                }
            }) { Text("Save Dish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminCreatePromoDialog(
    onDismiss: () -> Unit,
    onPublish: (String, String, String, String, Double, Double) -> Unit
) {
    var code by remember { mutableStateOf("DINER25") }
    var title by remember { mutableStateOf("25% Off Tonight's Feast") }
    var description by remember { mutableStateOf("Save 25% up to ₹250 on orders above ₹599.") }
    var discountType by remember { mutableStateOf("PERCENT") }
    var valueText by remember { mutableStateOf("25") }
    var minOrderText by remember { mutableStateOf("599") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Offer & Notify Diners") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Coupon Code") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Headline") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = discountType == "PERCENT", onClick = { discountType = "PERCENT" }, label = { Text("Percent %") })
                    FilterChip(selected = discountType == "FLAT", onClick = { discountType = "FLAT" }, label = { Text("Flat ₹") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = valueText, onValueChange = { valueText = it.filter { c -> c.isDigit() } }, label = { Text("Discount") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = minOrderText, onValueChange = { minOrderText = it.filter { c -> c.isDigit() } }, label = { Text("Min Order") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val valNum = valueText.toDoubleOrNull() ?: 20.0
                val minNum = minOrderText.toDoubleOrNull() ?: 499.0
                if (code.trim().length >= 3 && title.isNotBlank()) {
                    onPublish(code, title, description, discountType, valNum, minNum)
                }
            }) { Text("Publish & Notify") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
