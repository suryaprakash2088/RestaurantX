package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.domain.model.FulfillmentType
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PostOrderFeedbackDialog
import com.example.ui.components.formatCurrency
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(
    ordersState: UiState<List<Order>>,
    onBack: () -> Unit,
    onOpenTracking: (String) -> Unit,
    onReorder: (Order) -> Unit,
    onSubmitReview: (Order, Int, String) -> Unit,
    onExploreMenus: () -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, COMPLETED, CANCELLED
    var reviewTarget by remember { mutableStateOf<Order?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Order History") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("order_history_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (ordersState) {
                is UiState.Loading -> LoadingSkeletonList(
                    count = 3,
                    modifier = Modifier
                        .widthIn(max = 840.dp)
                        .padding(top = 16.dp)
                )

                is UiState.Error -> ErrorStateView(message = ordersState.message)

                is UiState.Success -> {
                    val allOrdersWithItems = remember(ordersState.data) {
                        ordersState.data.filter { it.items.isNotEmpty() }
                    }
                    val pastOrders = remember(ordersState.data) {
                        ordersState.data.filter { OrderStatus.fromRaw(it.status).terminal }
                    }
                    val completedOrders = remember(pastOrders) {
                        pastOrders.filter {
                            OrderStatus.fromRaw(it.status) !in setOf(OrderStatus.CANCELLED, OrderStatus.REJECTED)
                        }
                    }
                    val lastRepeatableOrder = remember(completedOrders, pastOrders, allOrdersWithItems) {
                        completedOrders.firstOrNull { it.items.isNotEmpty() }
                            ?: pastOrders.firstOrNull { it.items.isNotEmpty() }
                            ?: allOrdersWithItems.firstOrNull()
                    }
                    val totalSpent = remember(completedOrders) {
                        completedOrders.sumOf { it.grandTotal }
                    }
                    val filteredOrders = remember(pastOrders, statusFilter) {
                        when (statusFilter) {
                            "COMPLETED" -> pastOrders.filter {
                                OrderStatus.fromRaw(it.status) !in setOf(OrderStatus.CANCELLED, OrderStatus.REJECTED)
                            }
                            "CANCELLED" -> pastOrders.filter {
                                OrderStatus.fromRaw(it.status) in setOf(OrderStatus.CANCELLED, OrderStatus.REJECTED)
                            }
                            else -> pastOrders
                        }
                    }

                    if (pastOrders.isEmpty() && lastRepeatableOrder == null) {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No past orders yet",
                            subtitle = "Your completed and cancelled orders from Firestore will appear here for easy reordering.",
                            actionLabel = "Browse Menus",
                            onAction = onExploreMenus
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                                .testTag("order_history_list"),
                            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 40.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            lastRepeatableOrder?.let { lastOrder ->
                                item(key = "repeat_last_order_banner") {
                                    RepeatLastOrderBanner(
                                        order = lastOrder,
                                        onRepeatLastOrder = { onReorder(lastOrder) }
                                    )
                                }
                            }

                            if (pastOrders.isNotEmpty()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Past Orders",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${pastOrders.size} Orders",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "Completed Spend",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = formatCurrency(totalSpent),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = statusFilter == "ALL",
                                            onClick = { statusFilter = "ALL" },
                                            label = { Text("All (${pastOrders.size})") }
                                        )
                                        FilterChip(
                                            selected = statusFilter == "COMPLETED",
                                            onClick = { statusFilter = "COMPLETED" },
                                            label = { Text("Completed (${completedOrders.size})") }
                                        )
                                        FilterChip(
                                            selected = statusFilter == "CANCELLED",
                                            onClick = { statusFilter = "CANCELLED" },
                                            label = { Text("Cancelled (${pastOrders.size - completedOrders.size})") }
                                        )
                                    }
                                }

                                if (filteredOrders.isEmpty()) {
                                    item {
                                        EmptyStateView(
                                            icon = Icons.Rounded.History,
                                            title = "No matching orders",
                                            subtitle = "Try switching the status filter above.",
                                            actionLabel = "Show All",
                                            onAction = { statusFilter = "ALL" }
                                        )
                                    }
                                } else {
                                    items(filteredOrders, key = { it.id }) { order ->
                                        OrderHistoryItemCard(
                                            order = order,
                                            onOpenDetails = { onOpenTracking(order.id) },
                                            onReorder = { onReorder(order) },
                                            onReview = { reviewTarget = order }
                                        )
                                    }
                                }
                            } else {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Rounded.History,
                                        title = "No completed orders yet",
                                        subtitle = "Your recent order is available above for quick repeat while it finishes.",
                                        actionLabel = "Browse Menus",
                                        onAction = onExploreMenus
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { target ->
        PostOrderFeedbackDialog(
            order = target,
            onDismiss = { reviewTarget = null },
            onSubmitFeedback = onSubmitReview
        )
    }
}

@Composable
private fun RepeatLastOrderBanner(
    order: Order,
    onRepeatLastOrder: () -> Unit
) {
    val itemCount = remember(order.items) { order.items.sumOf { it.quantity } }
    val dateText = remember(order.createdAt) {
        order.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(it)
        } ?: "Most recent order"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("repeat_last_order_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "REPEAT LAST ORDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = formatCurrency(order.grandTotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = order.restaurantName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${order.orderNumber} • $dateText • $itemCount items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onRepeatLastOrder,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("repeat_last_order_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Repeat Last Order",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrderHistoryItemCard(
    order: Order,
    onOpenDetails: () -> Unit,
    onReorder: () -> Unit,
    onReview: () -> Unit
) {
    val status = OrderStatus.fromRaw(order.status)
    val isCancelled = status == OrderStatus.CANCELLED || status == OrderStatus.REJECTED
    val pillBg = if (isCancelled) MaterialTheme.colorScheme.errorContainer else SuccessContainer
    val pillFg = if (isCancelled) MaterialTheme.colorScheme.onErrorContainer else SuccessGreen
    val dateText = remember(order.createdAt) {
        order.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(it)
        } ?: "Recent order"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetails)
            .testTag("history_order_card_${order.id}"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.restaurantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${order.orderNumber} • $dateText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = order.items.joinToString(", ") { "${it.quantity}× ${it.name}" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatCurrency(order.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${FulfillmentType.fromRaw(order.fulfillmentType).label} • ${order.paymentMethod}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!order.reviewed && !isCancelled) {
                        OutlinedButton(
                            onClick = onReview,
                            modifier = Modifier.testTag("history_rate_button_${order.id}")
                        ) { Text("Rate & Review") }
                    } else if (order.reviewed && !isCancelled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessContainer
                        ) {
                            Text(
                                text = "Reviewed ★",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Button(onClick = onReorder) {
                        Icon(Icons.Rounded.Replay, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reorder")
                    }
                }
            }
        }
    }
}
