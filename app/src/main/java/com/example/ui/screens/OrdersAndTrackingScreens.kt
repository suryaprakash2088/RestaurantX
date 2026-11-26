package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FulfillmentType
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.Review
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.OrderTimeline
import com.example.ui.components.PostOrderFeedbackCard
import com.example.ui.components.PostOrderFeedbackDialog
import com.example.ui.components.formatCurrency
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer

@Composable
fun OrdersScreen(
    ordersState: UiState<List<Order>>,
    onOpenTracking: (String) -> Unit,
    onOpenOrderHistory: () -> Unit = {},
    onReorder: (Order) -> Unit,
    onCancelOrder: (Order, String) -> Unit,
    onSubmitReview: (Order, Int, String) -> Unit,
    onExploreMenus: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var cancelTarget by remember { mutableStateOf<Order?>(null) }
    var reviewTarget by remember { mutableStateOf<Order?>(null) }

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
                text = "Orders & Receipts",
                style = MaterialTheme.typography.headlineLarge
            )
            TextButton(
                onClick = onOpenOrderHistory,
                modifier = Modifier.testTag("orders_open_history_button")
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Full History")
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Active Orders") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Order History") }
            )
        }

        when (ordersState) {
            is UiState.Loading -> LoadingSkeletonList(count = 3, modifier = Modifier.padding(top = 16.dp))
            is UiState.Error -> ErrorStateView(message = ordersState.message)
            is UiState.Success -> {
                val filtered = ordersState.data.filter { order ->
                    val status = OrderStatus.fromRaw(order.status)
                    if (selectedTab == 0) !status.terminal else status.terminal
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ReceiptLong,
                        title = if (selectedTab == 0) "No active orders" else "No past orders yet",
                        subtitle = if (selectedTab == 0) "Your live kitchen orders will appear here." else "Completed or cancelled orders appear here for easy reordering.",
                        actionLabel = "Order Food",
                        onAction = onExploreMenus
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            OrderSummaryCard(
                                order = order,
                                onTrack = { onOpenTracking(order.id) },
                                onReorder = { onReorder(order) },
                                onCancel = { cancelTarget = order },
                                onReview = { reviewTarget = order }
                            )
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { target ->
        var reason by remember { mutableStateOf("Changed my plans") }
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text("Cancel ${target.orderNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("If paid online, an automatic refund will be initiated.")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCancelOrder(target, reason)
                    cancelTarget = null
                }) { Text("Confirm Cancel") }
            },
            dismissButton = {
                TextButton(onClick = { cancelTarget = null }) { Text("Keep Order") }
            }
        )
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
private fun OrderSummaryCard(
    order: Order,
    onTrack: () -> Unit,
    onReorder: () -> Unit,
    onCancel: () -> Unit,
    onReview: () -> Unit
) {
    val status = OrderStatus.fromRaw(order.status)
    val pillBg = when (status) {
        OrderStatus.DELIVERED, OrderStatus.PICKED_UP, OrderStatus.SERVED, OrderStatus.COMPLETED -> SuccessContainer
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
        else -> WarningContainer
    }
    val pillFg = when (status) {
        OrderStatus.DELIVERED, OrderStatus.PICKED_UP, OrderStatus.SERVED, OrderStatus.COMPLETED -> SuccessGreen
        OrderStatus.CANCELLED, OrderStatus.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
        else -> Color(0xFF92400E)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTrack)
            .testTag("order_card_${order.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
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
                Column {
                    Text(order.restaurantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${order.orderNumber} • ${FulfillmentType.fromRaw(order.fulfillmentType).label}",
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
                Text(
                    text = "${formatCurrency(order.grandTotal)} • ${order.paymentMethod}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!status.terminal) {
                        if (status == OrderStatus.PLACED || status == OrderStatus.CONFIRMED || status == OrderStatus.ACCEPTED) {
                            OutlinedButton(onClick = onCancel) { Text("Cancel") }
                        }
                        Button(onClick = onTrack) { Text("Track") }
                    } else {
                        val isCompletedOrder = status in setOf(
                            OrderStatus.DELIVERED,
                            OrderStatus.PICKED_UP,
                            OrderStatus.SERVED,
                            OrderStatus.COMPLETED
                        )
                        if (isCompletedOrder && !order.reviewed) {
                            OutlinedButton(
                                onClick = onReview,
                                modifier = Modifier.testTag("order_card_rate_button_${order.id}")
                            ) { Text("Rate & Review") }
                        } else if (isCompletedOrder && order.reviewed) {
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    orderState: UiState<Order?>,
    reviews: List<Review> = emptyList(),
    isSubmittingReview: Boolean = false,
    onSubmitReview: (Order, Int, String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    onReorder: (Order) -> Unit
) {
    var showSupportDialog by remember { mutableStateOf(false) }
    val order = (orderState as? UiState.Success)?.data

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(order?.orderNumber ?: "Live Order Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSupportDialog = true }) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = "Order support")
                    }
                }
            )
        }
    ) { padding ->
        when (orderState) {
            is UiState.Loading -> {
                LoadingSkeletonList(
                    count = 3,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(top = 16.dp)
                )
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorStateView(message = orderState.message)
                }
            }

            is UiState.Success -> {
                if (order == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateView(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Order not found",
                            subtitle = "Select an order from your history to view live updates.",
                            actionLabel = "Back",
                            onAction = onBack
                        )
                    }
                } else {
                    val status = OrderStatus.fromRaw(order.status)
                    val fulfillment = FulfillmentType.fromRaw(order.fulfillmentType)
                    val normalized = if (status == OrderStatus.ACCEPTED) OrderStatus.CONFIRMED else status
                    val progressFraction = when (normalized) {
                        OrderStatus.PLACED -> 0.16f
                        OrderStatus.CONFIRMED -> 0.34f
                        OrderStatus.PREPARING -> 0.56f
                        OrderStatus.READY -> 0.74f
                        OrderStatus.OUT_FOR_DELIVERY -> 0.88f
                        OrderStatus.DELIVERED, OrderStatus.PICKED_UP, OrderStatus.SERVED, OrderStatus.COMPLETED -> 1.0f
                        OrderStatus.CANCELLED, OrderStatus.REJECTED -> 0f
                        else -> 0.2f
                    }
                    val pulseAlpha = if (!status.terminal) {
                        val transition = rememberInfiniteTransition(label = "live_pulse")
                        val alpha by transition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_alpha"
                        )
                        alpha
                    } else 1f

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .widthIn(max = 720.dp)
                            .testTag("order_tracking_screen"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .alpha(pulseAlpha)
                                                        .clip(CircleShape)
                                                        .background(if (status.terminal) SuccessGreen else MaterialTheme.colorScheme.primary)
                                                )
                                                Text(
                                                    text = if (status.terminal) "FINAL STATUS" else "LIVE FIRESTORE UPDATES",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (status.terminal) SuccessGreen else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(order.restaurantName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${fulfillment.label} • ${status.label}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (!status.terminal) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("${order.etaMinutes} min", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                }
                                            }
                                        }
                                    }
                                    if (progressFraction > 0f) {
                                        LinearProgressIndicator(
                                            progress = { progressFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50)),
                                            color = if (status.terminal) SuccessGreen else MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Live Progress Stages", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OrderTimeline(currentStatus = status, fulfillmentType = fulfillment)
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Order Receipt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    order.items.forEach { line ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${line.quantity}× ${line.name} (${line.variantName})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            Text(formatCurrency(line.lineTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    HorizontalDivider()
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Grand Total (${order.paymentMethod})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(formatCurrency(order.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("Payment Status: ${order.paymentStatus} • Ref: ${order.paymentReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!order.deliveryAddress.isNullOrBlank()) {
                                        Text("Address: ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        val isCompletedForFeedback = status in setOf(
                            OrderStatus.DELIVERED,
                            OrderStatus.PICKED_UP,
                            OrderStatus.SERVED,
                            OrderStatus.COMPLETED
                        )
                        if (isCompletedForFeedback) {
                            val matchingReview = reviews.firstOrNull { it.orderId == order.id }
                            item {
                                PostOrderFeedbackCard(
                                    order = order,
                                    existingReview = matchingReview,
                                    isSubmitting = isSubmittingReview,
                                    onSubmitFeedback = onSubmitReview
                                )
                            }
                        }

                        item {
                            Button(
                                onClick = { onReorder(order) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Replay, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reorder These Dishes")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSupportDialog && order != null) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Order Help — ${order.orderNumber}") },
            text = {
                Text("Need assistance with ${order.restaurantName}? Our dining concierge monitors all active orders and processes eligible refunds automatically.")
            },
            confirmButton = {
                Button(onClick = { showSupportDialog = false }) { Text("Got it") }
            }
        )
    }
}
