package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CartItem
import com.example.domain.model.FavoriteItem
import com.example.domain.model.MenuItem
import com.example.domain.model.MenuOption
import com.example.domain.model.Restaurant
import com.example.domain.model.Review
import com.example.domain.model.SpicyLevel
import com.example.ui.components.DietaryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FoodItemCard
import com.example.ui.components.QuantityStepper
import com.example.ui.components.formatCurrency
import com.example.ui.components.imageResForKey
import com.example.ui.theme.VegGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestaurantDetailScreen(
    restaurant: Restaurant?,
    menuItems: List<MenuItem>,
    reviews: List<Review>,
    cartItems: List<CartItem>,
    favorite: FavoriteItem?,
    activeTableContext: com.example.qr.ActiveTableContext? = null,
    onBack: () -> Unit,
    onToggleFavorite: (Restaurant, FavoriteItem?) -> Unit,
    onBookTable: (String) -> Unit,
    onAddToCart: (MenuItem, MenuOption?, List<MenuOption>, Int, String?) -> Unit,
    onOpenCart: () -> Unit
) {
    if (restaurant == null) {
        EmptyStateView(
            icon = Icons.Rounded.RestaurantMenu,
            title = "Restaurant unavailable",
            subtitle = "Please pick another partner kitchen.",
            actionLabel = "Go Back",
            onAction = onBack
        )
        return
    }

    val categories = remember(menuItems) {
        listOf("All") + menuItems.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf("All") }
    var vegOnly by remember { mutableStateOf(false) }
    var customizingItem by remember { mutableStateOf<MenuItem?>(null) }

    val filteredMenu = remember(menuItems, selectedCategory, vegOnly) {
        menuItems.filter { item ->
            val catOk = selectedCategory == "All" || item.category == selectedCategory
            val vegOk = !vegOnly || item.dietaryTag == "VEG" || item.dietaryTag == "VEGAN"
            catOk && vegOk
        }
    }

    val restaurantReviews = remember(reviews, restaurant.id) {
        reviews.filter { it.restaurantId == restaurant.id }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp)
        ) {
            // Hero Image Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    Image(
                        painter = painterResource(id = imageResForKey(restaurant.imageKey)),
                        contentDescription = restaurant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x99161311), Color.Transparent, Color(0xCC161311))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCCFFFFFF)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("restaurant_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color(0xFF202124)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCCFFFFFF)
                        ) {
                            IconButton(onClick = { onToggleFavorite(restaurant, favorite) }) {
                                Icon(
                                    imageVector = if (favorite != null) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite restaurant",
                                    tint = if (favorite != null) MaterialTheme.colorScheme.primary else Color(0xFF202124)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = restaurant.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = restaurant.cuisines.joinToString(" • "),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFFE8CC)
                        )
                    }
                }
            }

            // Branch Metadata & Book Table CTA
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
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
                            Surface(shape = RoundedCornerShape(8.dp), color = VegGreen) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = String.format("%.1f", restaurant.rating),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text(
                                text = "${restaurant.deliveryTimeMins} mins • ₹${restaurant.priceForTwo} for two",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${restaurant.branchName} — ${restaurant.branchAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccessTime, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Open: ${restaurant.openingHours} • Min order ₹${restaurant.minOrderAmount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activeTableContext != null && activeTableContext.restaurantId == restaurant.id) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TableRestaurant,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Ordering Dine-In for Table ${activeTableContext.tableCode} (${activeTableContext.seatingZone})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        if (restaurant.supportsDineIn) {
                            OutlinedButton(
                                onClick = { onBookTable(restaurant.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("restaurant_reserve_table_button")
                            ) {
                                Icon(Icons.Rounded.EventSeat, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reserve a Table at ${restaurant.branchName}")
                            }
                        }
                    }
                }
            }

            // Menu Category & Veg Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Digital Menu", style = MaterialTheme.typography.titleLarge)
                        FilterChip(
                            selected = vegOnly,
                            onClick = { vegOnly = !vegOnly },
                            label = { Text("Pure Veg") }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            // Menu Items
            if (filteredMenu.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.RestaurantMenu,
                        title = "No dishes in this filter",
                        subtitle = "Try clearing the category or Pure Veg filter."
                    )
                }
            } else {
                items(filteredMenu, key = { it.id }) { item ->
                    val qty = cartItems.filter { it.menuItemId == item.id }.sumOf { it.quantity }
                    FoodItemCard(
                        item = item,
                        quantityInCart = qty,
                        onSelectItem = { customizingItem = item },
                        onQuickAdd = {
                            if (item.variants.size <= 1 && item.modifiers.isEmpty()) {
                                onAddToCart(item, item.variants.firstOrNull(), emptyList(), 1, null)
                            } else {
                                customizingItem = item
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Verified Reviews Section
            if (restaurantReviews.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Verified Guest Reviews", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        restaurantReviews.take(4).forEach { review ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                                        Text("★ ${review.rating}/5", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(review.comment, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Persistent Bottom Cart Bar
        if (cartItems.isNotEmpty()) {
            val totalQty = cartItems.sumOf { it.quantity }
            val totalAmt = cartItems.sumOf { it.lineTotal }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clickable(onClick = onOpenCart)
                    .testTag("floating_view_cart_bar"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$totalQty ${if (totalQty == 1) "item" else "items"} | ${formatCurrency(totalAmt)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "From ${cartItems.first().restaurantName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = "View Cart →",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    // Food Detail Customization Bottom Sheet
    val itemToCustomize = customizingItem
    if (itemToCustomize != null) {
        FoodCustomizationSheet(
            item = itemToCustomize,
            onDismiss = { customizingItem = null },
            onAddToCart = { variant, modifiers, qty, notes ->
                onAddToCart(itemToCustomize, variant, modifiers, qty, notes)
                customizingItem = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodCustomizationSheet(
    item: MenuItem,
    onDismiss: () -> Unit,
    onAddToCart: (MenuOption?, List<MenuOption>, Int, String?) -> Unit
) {
    var selectedVariant by remember(item.id) { mutableStateOf(item.variants.firstOrNull()) }
    var selectedModifiers by remember(item.id) { mutableStateOf(emptySet<MenuOption>()) }
    var quantity by remember(item.id) { mutableIntStateOf(1) }
    var notes by remember(item.id) { mutableStateOf("") }

    val unitTotal = item.basePrice + (selectedVariant?.priceDelta ?: 0.0) + selectedModifiers.sumOf { it.priceDelta }
    val grandTotal = unitTotal * quantity

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = imageResForKey(item.imageKey)),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DietaryBadge(item.dietaryTag)
                        Text(
                            text = SpicyLevel.fromRaw(item.spicyLevel).label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(item.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = formatCurrency(item.basePrice),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (item.variants.isNotEmpty()) {
                HorizontalDivider()
                Text("Select Portion (Required)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                item.variants.forEach { variant ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedVariant = variant }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedVariant == variant,
                                onClick = { selectedVariant = variant }
                            )
                            Text(variant.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = if (variant.priceDelta == 0.0) "Base" else "+${formatCurrency(variant.priceDelta)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (item.modifiers.isNotEmpty()) {
                HorizontalDivider()
                Text("Add-ons & Sides (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                item.modifiers.forEach { mod ->
                    val checked = mod in selectedModifiers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedModifiers = if (checked) selectedModifiers - mod else selectedModifiers + mod
                            }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedModifiers = if (it) selectedModifiers + mod else selectedModifiers - mod
                                }
                            )
                            Text(mod.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("+${formatCurrency(mod.priceDelta)}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 160) notes = it },
                label = { Text("Cooking instructions (optional)") },
                placeholder = { Text("e.g., Less oil, extra crispy, no nuts") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuantityStepper(
                    quantity = quantity,
                    onDecrement = { if (quantity > 1) quantity-- },
                    onIncrement = { if (quantity < 20) quantity++ }
                )
                Button(
                    onClick = {
                        onAddToCart(selectedVariant, selectedModifiers.toList(), quantity, notes.takeIf { it.isNotBlank() })
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("confirm_add_to_cart_button")
                ) {
                    Text(
                        text = "Add • ${formatCurrency(grandTotal)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
