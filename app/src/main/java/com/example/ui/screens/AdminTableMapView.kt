package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.DiningTable
import com.example.domain.model.Reservation
import com.example.domain.model.Restaurant
import com.example.domain.model.SeatingPreference
import com.example.domain.model.TableAvailabilityStatus
import com.example.domain.model.UiState
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AdminTableFloorMap(
    restaurants: List<Restaurant>,
    tablesState: UiState<List<DiningTable>>,
    reservations: List<Reservation>,
    onUpdateTableStatus: (DiningTable, String, String?, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRestaurantId by remember(restaurants) {
        mutableStateOf(restaurants.firstOrNull()?.id ?: "")
    }
    var viewMode by remember { mutableStateOf("MAP") } // MAP or GRID
    var statusFilter by remember { mutableStateOf<TableAvailabilityStatus?>(null) }
    var inspectingTable by remember { mutableStateOf<DiningTable?>(null) }

    when (tablesState) {
        is UiState.Loading -> LoadingSkeletonList(count = 2, modifier = modifier)
        is UiState.Error -> ErrorStateView(message = tablesState.message, modifier = modifier)
        is UiState.Success -> {
            val branchTables = remember(tablesState.data, selectedRestaurantId, reservations) {
                val base = if (selectedRestaurantId.isBlank()) {
                    tablesState.data
                } else {
                    tablesState.data.filter { it.restaurantId == selectedRestaurantId }
                }
                base.map { table ->
                    val matchingRes = reservations.firstOrNull { res ->
                        res.restaurantId == table.restaurantId &&
                            res.tableCode.equals(table.tableCode, ignoreCase = true) &&
                            res.status in setOf("CONFIRMED", "CHECKED_IN", "SEATED")
                    }
                    if (matchingRes != null && table.status == TableAvailabilityStatus.AVAILABLE.name) {
                        val derivedStatus = if (matchingRes.status == "SEATED") {
                            TableAvailabilityStatus.OCCUPIED.name
                        } else {
                            TableAvailabilityStatus.BOOKED.name
                        }
                        table.copy(
                            status = derivedStatus,
                            currentReservationCode = matchingRes.reservationCode,
                            currentGuestName = matchingRes.customerName
                        )
                    } else {
                        table
                    }
                }.sortedWith(compareBy({ it.gridRow }, { it.gridCol }, { it.tableCode }))
            }

            val availableCount = branchTables.count {
                TableAvailabilityStatus.fromRaw(it.status) == TableAvailabilityStatus.AVAILABLE
            }
            val bookedCount = branchTables.count {
                TableAvailabilityStatus.fromRaw(it.status) == TableAvailabilityStatus.BOOKED
            }
            val occupiedCount = branchTables.count {
                TableAvailabilityStatus.fromRaw(it.status) == TableAvailabilityStatus.OCCUPIED
            }
            val visibleTables = remember(branchTables, statusFilter) {
                if (statusFilter == null) branchTables
                else branchTables.filter { TableAvailabilityStatus.fromRaw(it.status) == statusFilter }
            }

            Card(
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("admin_table_floor_map_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Floor Plan & Table Grid",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap any table to update availability in real time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SingleChoiceSegmentedButtonRow {
                            SegmentedButton(
                                selected = viewMode == "MAP",
                                onClick = { viewMode = "MAP" },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                icon = { Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("table_view_mode_map")
                            ) {
                                Text("Map")
                            }
                            SegmentedButton(
                                selected = viewMode == "GRID",
                                onClick = { viewMode = "GRID" },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                icon = { Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("table_view_mode_grid")
                            ) {
                                Text("Grid")
                            }
                        }
                    }

                    // Branch selector
                    if (restaurants.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            restaurants.forEach { rest ->
                                FilterChip(
                                    selected = selectedRestaurantId == rest.id,
                                    onClick = { selectedRestaurantId = rest.id },
                                    label = { Text(rest.name) }
                                )
                            }
                        }
                    }

                    // Real-time Status Legend & Filter Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TableStatusFilterPill(
                            label = "All (${branchTables.size})",
                            dotColor = MaterialTheme.colorScheme.primary,
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            testTag = "table_filter_all"
                        )
                        TableStatusFilterPill(
                            label = "Available ($availableCount)",
                            dotColor = SuccessGreen,
                            selected = statusFilter == TableAvailabilityStatus.AVAILABLE,
                            onClick = {
                                statusFilter = if (statusFilter == TableAvailabilityStatus.AVAILABLE) null
                                else TableAvailabilityStatus.AVAILABLE
                            },
                            testTag = "table_filter_available"
                        )
                        TableStatusFilterPill(
                            label = "Booked ($bookedCount)",
                            dotColor = WarningAmber,
                            selected = statusFilter == TableAvailabilityStatus.BOOKED,
                            onClick = {
                                statusFilter = if (statusFilter == TableAvailabilityStatus.BOOKED) null
                                else TableAvailabilityStatus.BOOKED
                            },
                            testTag = "table_filter_booked"
                        )
                        TableStatusFilterPill(
                            label = "Occupied ($occupiedCount)",
                            dotColor = ErrorRed,
                            selected = statusFilter == TableAvailabilityStatus.OCCUPIED,
                            onClick = {
                                statusFilter = if (statusFilter == TableAvailabilityStatus.OCCUPIED) null
                                else TableAvailabilityStatus.OCCUPIED
                            },
                            testTag = "table_filter_occupied"
                        )
                    }

                    if (viewMode == "MAP") {
                        InteractiveFloorBlueprint(
                            tables = visibleTables,
                            onSelectTable = { inspectingTable = it }
                        )
                    } else {
                        InteractiveTableGrid(
                            tables = visibleTables,
                            onSelectTable = { inspectingTable = it }
                        )
                    }
                }
            }
        }
    }

    inspectingTable?.let { table ->
        TableStatusInspectorDialog(
            table = table,
            onDismiss = { inspectingTable = null },
            onUpdateStatus = { newStatus, guestName ->
                onUpdateTableStatus(table, newStatus, guestName, table.currentReservationCode)
                inspectingTable = null
            }
        )
    }
}

@Composable
private fun TableStatusFilterPill(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = if (selected) dotColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) dotColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun InteractiveFloorBlueprint(
    tables: List<DiningTable>,
    onSelectTable: (DiningTable) -> Unit
) {
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val surfaceTint = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val zoneAccent = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Architectural Top Bar (Kitchen Pass & Host Stand)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "KITCHEN PASS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "HOST DESK",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(surfaceTint)
                .testTag("admin_floor_canvas_container")
        ) {
            val mapWidth = maxWidth
            val mapHeight = maxHeight

            // Native Jetpack Compose Canvas Blueprint Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rowHeight = size.height / 3f
                val colWidth = size.width / 4f
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

                // Floor zone dividers
                for (r in 1..2) {
                    drawLine(
                        color = outlineColor,
                        start = Offset(16f, r * rowHeight),
                        end = Offset(size.width - 16f, r * rowHeight),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }
                for (c in 1..3) {
                    drawLine(
                        color = outlineColor.copy(alpha = 0.28f),
                        start = Offset(c * colWidth, 16f),
                        end = Offset(c * colWidth, size.height - 16f),
                        strokeWidth = 1.5f
                    )
                }

                // Rooftop / Private corner zone frame
                drawRoundRect(
                    color = zoneAccent,
                    topLeft = Offset(8f, 2 * rowHeight + 6f),
                    size = Size(size.width - 16f, rowHeight - 12f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 2.5f)
                )

                // Chair silhouettes around each positioned table slot
                tables.forEach { table ->
                    val r = table.gridRow.coerceIn(0, 2)
                    val c = table.gridCol.coerceIn(0, 3)
                    val cx = (c + 0.5f) * colWidth
                    val cy = (r + 0.5f) * rowHeight
                    val chairColor = when (TableAvailabilityStatus.fromRaw(table.status)) {
                        TableAvailabilityStatus.AVAILABLE -> SuccessGreen.copy(alpha = 0.5f)
                        TableAvailabilityStatus.BOOKED -> WarningAmber.copy(alpha = 0.55f)
                        TableAvailabilityStatus.OCCUPIED -> ErrorRed.copy(alpha = 0.55f)
                    }
                    val radiusX = colWidth * 0.29f
                    val radiusY = rowHeight * 0.30f
                    drawCircle(color = chairColor, radius = 6f, center = Offset(cx - radiusX, cy))
                    drawCircle(color = chairColor, radius = 6f, center = Offset(cx + radiusX, cy))
                    if (table.capacity >= 4) {
                        drawCircle(color = chairColor, radius = 6f, center = Offset(cx, cy - radiusY))
                        drawCircle(color = chairColor, radius = 6f, center = Offset(cx, cy + radiusY))
                    }
                }
            }

            // Zone watermark labels
            Text(
                text = "INDOOR HALL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.padding(start = 10.dp, top = 4.dp)
            )
            Text(
                text = "WINDOW BOOTHS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .padding(start = 10.dp)
                    .offset(y = mapHeight * 0.34f)
            )
            Text(
                text = "ROOFTOP PATIO & PRIVATE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier
                    .padding(start = 10.dp)
                    .offset(y = mapHeight * 0.68f)
            )

            // Interactive Positioned Table Nodes
            val cellW: Dp = mapWidth / 4f
            val cellH: Dp = mapHeight / 3f
            tables.forEach { table ->
                val r = table.gridRow.coerceIn(0, 2)
                val c = table.gridCol.coerceIn(0, 3)
                Box(
                    modifier = Modifier
                        .offset(x = cellW * c, y = cellH * r)
                        .size(width = cellW, height = cellH)
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FloorMapTableNode(
                        table = table,
                        onClick = { onSelectTable(table) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloorMapTableNode(
    table: DiningTable,
    onClick: () -> Unit
) {
    val status = TableAvailabilityStatus.fromRaw(table.status)
    val bgColor by animateColorAsState(
        targetValue = when (status) {
            TableAvailabilityStatus.AVAILABLE -> SuccessContainer
            TableAvailabilityStatus.BOOKED -> WarningContainer
            TableAvailabilityStatus.OCCUPIED -> ErrorContainerLight
        },
        label = "table_node_bg"
    )
    val accentColor = when (status) {
        TableAvailabilityStatus.AVAILABLE -> SuccessGreen
        TableAvailabilityStatus.BOOKED -> WarningAmber
        TableAvailabilityStatus.OCCUPIED -> ErrorRed
    }
    val shape = if (table.zone == "PRIVATE" || table.zone == "BOOTH") {
        RoundedCornerShape(14.dp)
    } else {
        RoundedCornerShape(18.dp)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("admin_table_node_${table.tableCode}"),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.5.dp, accentColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = table.tableCode,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = "${table.capacity} seats",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                maxLines = 1
            )
            if (!table.currentGuestName.isNullOrBlank() && status != TableAvailabilityStatus.AVAILABLE) {
                Text(
                    text = table.currentGuestName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InteractiveTableGrid(
    tables: List<DiningTable>,
    onSelectTable: (DiningTable) -> Unit
) {
    val rows = remember(tables) { tables.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowTables ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTables.forEach { table ->
                    val status = TableAvailabilityStatus.fromRaw(table.status)
                    val bgColor = when (status) {
                        TableAvailabilityStatus.AVAILABLE -> SuccessContainer.copy(alpha = 0.75f)
                        TableAvailabilityStatus.BOOKED -> WarningContainer.copy(alpha = 0.85f)
                        TableAvailabilityStatus.OCCUPIED -> ErrorContainerLight.copy(alpha = 0.85f)
                    }
                    val accentColor = when (status) {
                        TableAvailabilityStatus.AVAILABLE -> SuccessGreen
                        TableAvailabilityStatus.BOOKED -> WarningAmber
                        TableAvailabilityStatus.OCCUPIED -> ErrorRed
                    }
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectTable(table) }
                            .testTag("admin_table_grid_card_${table.tableCode}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = bgColor),
                        border = BorderStroke(1.2.dp, accentColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = table.tableCode,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Chair,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${table.capacity}p • ${SeatingPreference.fromRaw(table.zone).label.substringBefore(" ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                repeat(3 - rowTables.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TableStatusInspectorDialog(
    table: DiningTable,
    onDismiss: () -> Unit,
    onUpdateStatus: (String, String?) -> Unit
) {
    val currentStatus = TableAvailabilityStatus.fromRaw(table.status)
    var guestName by remember(table.id) { mutableStateOf(table.currentGuestName ?: "") }
    val clipboard = LocalClipboardManager.current
    val tableQrUri = remember(table.restaurantId, table.tableCode) {
        com.example.qr.TableQrParser.buildTableQrUri(table.restaurantId, table.tableCode)
    }
    var copiedQr by remember(table.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Table ${table.tableCode} • ${table.restaurantName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${SeatingPreference.fromRaw(table.zone).label} • ${table.capacity} Guests",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Current Status: ${currentStatus.label}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!table.currentReservationCode.isNullOrBlank()) {
                    Text(
                        text = "Reservation: ${table.currentReservationCode}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = tableQrUri,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(tableQrUri))
                            copiedQr = true
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy QR link", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (copiedQr) "Copied" else "Copy", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { if (it.length <= 80) guestName = it },
                    label = { Text("Guest Name (for Booked / Occupied)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Set Live Table Status", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { onUpdateStatus("AVAILABLE", null) },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Free", maxLines = 1)
                    }
                    Button(
                        onClick = { onUpdateStatus("BOOKED", guestName.ifBlank { "Walk-in Hold" }) },
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Book", maxLines = 1)
                    }
                    Button(
                        onClick = { onUpdateStatus("OCCUPIED", guestName.ifBlank { "Seated Party" }) },
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Seat", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
