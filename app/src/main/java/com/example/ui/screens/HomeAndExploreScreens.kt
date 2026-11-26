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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Coupon
import com.example.domain.model.FavoriteItem
import com.example.domain.model.MenuItem
import com.example.domain.model.Restaurant
import com.example.domain.model.UiState
import com.example.domain.model.UserAddress
import com.example.ui.components.DietaryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.RestaurantCard
import com.example.ui.components.formatCurrency
import com.example.ui.components.imageResForKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedCity: String,
    addresses: List<UserAddress>,
    restaurantsState: UiState<List<Restaurant>>,
    menuItemsState: UiState<List<MenuItem>>,
    couponsState: UiState<List<Coupon>>,
    favorites: List<FavoriteItem>,
    unreadNotificationCount: Int,
    onSelectCity: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOffers: () -> Unit,
    onOpenReservations: (String?) -> Unit,
    onOpenQrScanner: () -> Unit = {},
    onOpenRestaurant: (String) -> Unit,
    onOpenFoodItem: (String) -> Unit = {},
    onToggleFavorite: (Restaurant, FavoriteItem?) -> Unit,
    onQuickAddDish: (MenuItem) -> Unit
) {
    var showLocationSheet by remember { mutableStateOf(false) }
    var selectedCuisine by remember { mutableStateOf("All") }
    val cuisineFilters = listOf("All", "North Indian", "Italian", "South Indian", "Desserts", "Veg Only")

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Location & Notification Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showLocationSheet = true }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("location_selector_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "Delivery area",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "DELIVERING TO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedCity,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onOpenQrScanner,
                            modifier = Modifier.testTag("home_qr_scanner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Scan table QR code",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onOpenOffers,
                            modifier = Modifier.testTag("home_offers_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalOffer,
                                contentDescription = "Offers and coupons",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge {
                                            Text(unreadNotificationCount.coerceAtMost(9).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = "Notifications"
                                )
                            }
                        }
                    }
                }
            }

            // Search Bar Trigger
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Search dishes, cuisines, or scan table...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = onOpenQrScanner) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Scan table QR",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Editorial Hero Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(186.dp),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = imageResForKey("hero_feast")),
                            contentDescription = "Chef curated dining experience",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xD91A1412), Color(0x551A1412))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = "USE CODE FEAST20 • 20% OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Crafted Kitchens.\nEffortless Tables.",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { onOpenReservations(null) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("hero_book_table_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EventSeat,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reserve a Table", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Offers Carousel
            val coupons = (couponsState as? UiState.Success)?.data?.filter { it.active } ?: emptyList()
            if (coupons.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Exclusive Offers",
                                style = MaterialTheme.typography.titleLarge
                            )
                            TextButton(onClick = onOpenOffers) {
                                Text("See all")
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(coupons, key = { it.id }) { coupon ->
                                Surface(
                                    modifier = Modifier
                                        .width(230.dp)
                                        .clickable(onClick = onOpenOffers),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = coupon.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = coupon.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Min order ₹${coupon.minOrder.toInt()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // My Favorites Strip (Liked Dishes)
            val favoriteDishes = favorites.filter { it.targetType == "DISH" }
            if (favoriteDishes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "My Favorites",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(favoriteDishes, key = { "home_fav_${it.id}" }) { fav ->
                                Card(
                                    modifier = Modifier
                                        .width(170.dp)
                                        .clickable { onOpenFoodItem(fav.targetId) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                ) {
                                    Column {
                                        Image(
                                            painter = painterResource(id = imageResForKey(fav.imageKey)),
                                            contentDescription = fav.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(92.dp)
                                        )
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = fav.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = fav.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Popular Dishes Strip
            val popularItems = ((menuItemsState as? UiState.Success)?.data ?: emptyList())
                .filter { it.popular && it.available }
            if (popularItems.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Chef's Popular Picks",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(popularItems, key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier
                                        .width(176.dp)
                                        .clickable { onOpenFoodItem(item.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column {
                                        Image(
                                            painter = painterResource(id = imageResForKey(item.imageKey)),
                                            contentDescription = item.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(104.dp)
                                        )
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            DietaryBadge(item.dietaryTag)
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.restaurantName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatCurrency(item.basePrice),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.clickable { onQuickAddDish(item) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Add ${item.name}",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(6.dp).size(18.dp)
                                                    )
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

            // Cuisine Filter Chips + Featured Restaurants
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Explore Kitchens",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cuisineFilters.forEach { filter ->
                            FilterChip(
                                selected = selectedCuisine == filter,
                                onClick = { selectedCuisine = filter },
                                label = { Text(filter) }
                            )
                        }
                    }
                }
            }

            when (restaurantsState) {
                is UiState.Loading -> item { LoadingSkeletonList(count = 3) }
                is UiState.Error -> item { ErrorStateView(message = restaurantsState.message) }
                is UiState.Success -> {
                    val allMenu = (menuItemsState as? UiState.Success)?.data ?: emptyList()
                    val filtered = restaurantsState.data.filter { restaurant ->
                        when (selectedCuisine) {
                            "All" -> true
                            "Veg Only" -> allMenu.any { it.restaurantId == restaurant.id && it.dietaryTag != "NON_VEG" }
                            else -> restaurant.cuisines.any { it.contains(selectedCuisine, ignoreCase = true) }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.Restaurant,
                                title = "No matching kitchens",
                                subtitle = "Try switching cuisine filters to discover more restaurants.",
                                actionLabel = "Show All",
                                onAction = { selectedCuisine = "All" }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { restaurant ->
                            val fav = favorites.firstOrNull { it.targetType == "RESTAURANT" && it.targetId == restaurant.id }
                            RestaurantCard(
                                restaurant = restaurant,
                                isFavorite = fav != null,
                                onToggleFavorite = { onToggleFavorite(restaurant, fav) },
                                onClick = { onOpenRestaurant(restaurant.id) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        ModalBottomSheet(onDismissRequest = { showLocationSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose Dining & Delivery Area",
                    style = MaterialTheme.typography.titleLarge
                )
                val presets = listOf(
                    "Indiranagar, Bengaluru",
                    "Koramangala 4th Block, Bengaluru",
                    "Jayanagar, Bengaluru",
                    "Lavelle Road, Bengaluru"
                )
                presets.forEach { area ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCity(area)
                                showLocationSheet = false
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedCity == area) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(area, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                if (addresses.isNotEmpty()) {
                    Text(
                        text = "Saved Addresses",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    addresses.forEach { addr ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectCity("${addr.label}: ${addr.city}")
                                    showLocationSheet = false
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(addr.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${addr.addressLine}, ${addr.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ExploreScreen(
    restaurantsState: UiState<List<Restaurant>>,
    menuItemsState: UiState<List<MenuItem>>,
    favorites: List<FavoriteItem>,
    cartItems: List<com.example.domain.model.CartItem> = emptyList(),
    onOpenRestaurant: (String) -> Unit,
    onOpenFoodItem: (String) -> Unit = {},
    onToggleFavorite: (Restaurant, FavoriteItem?) -> Unit,
    onToggleFavoriteDish: (MenuItem, FavoriteItem?) -> Unit = { _, _ -> },
    onQuickAddDish: (MenuItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var dietaryFilter by remember { mutableStateOf("ALL") }
    var sortBy by remember { mutableStateOf("RATING") }
    var exploreMode by remember { mutableStateOf("MENU_GRID") }

    val restaurants = (restaurantsState as? UiState.Success)?.data ?: emptyList()
    val favoriteDishIds = remember(favorites) {
        favorites.filter { it.targetType == "DISH" }.map { it.targetId }.toSet()
    }

    val matchingRestaurants = remember(restaurants, query, sortBy) {
        val q = query.trim()
        restaurants.filter { r ->
            q.isEmpty() || r.name.contains(q, true) || r.cuisines.any { it.contains(q, true) } || r.branchName.contains(q, true)
        }.let { list ->
            when (sortBy) {
                "FAST" -> list.sortedBy { it.deliveryTimeMins }
                "PRICE" -> list.sortedBy { it.priceForTwo }
                else -> list.sortedByDescending { it.rating }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Discover Menus & Kitchens",
                style = MaterialTheme.typography.headlineLarge
            )
            if (exploreMode == "RESTAURANTS") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search kitchens, cuisines, or branches...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = exploreMode == "MENU_GRID",
                    onClick = { exploreMode = "MENU_GRID" },
                    label = { Text("Menu Grid") },
                    modifier = Modifier.testTag("explore_mode_menu_grid")
                )
                FilterChip(
                    selected = exploreMode == "RESTAURANTS",
                    onClick = { exploreMode = "RESTAURANTS" },
                    label = { Text("Kitchens (${matchingRestaurants.size})") },
                    modifier = Modifier.testTag("explore_mode_restaurants")
                )
                FilterChip(
                    selected = dietaryFilter == "ALL",
                    onClick = { dietaryFilter = "ALL" },
                    label = { Text("All Dietary") }
                )
                FilterChip(
                    selected = dietaryFilter == "VEG",
                    onClick = { dietaryFilter = "VEG" },
                    label = { Text("Veg / Vegan") }
                )
                FilterChip(
                    selected = dietaryFilter == "NON_VEG",
                    onClick = { dietaryFilter = "NON_VEG" },
                    label = { Text("Non-Veg") }
                )
                if (exploreMode == "RESTAURANTS") {
                    FilterChip(
                        selected = sortBy == "RATING",
                        onClick = { sortBy = "RATING" },
                        leadingIcon = { Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Top Rated") }
                    )
                    FilterChip(
                        selected = sortBy == "FAST",
                        onClick = { sortBy = "FAST" },
                        label = { Text("Fastest") }
                    )
                    FilterChip(
                        selected = sortBy == "PRICE",
                        onClick = { sortBy = "PRICE" },
                        label = { Text("Budget") }
                    )
                }
            }
        }

        if (exploreMode == "MENU_GRID") {
            com.example.ui.components.MenuDisplay(
                menuItemsState = menuItemsState,
                cartItems = cartItems,
                favoriteDishIds = favoriteDishIds,
                dietaryFilter = dietaryFilter,
                onSelectItem = { dish -> onOpenFoodItem(dish.id) },
                onToggleFavorite = { dish ->
                    val existing = favorites.firstOrNull { it.targetType == "DISH" && it.targetId == dish.id }
                    onToggleFavoriteDish(dish, existing)
                },
                onQuickAdd = onQuickAddDish,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (restaurantsState is UiState.Loading) {
                    item { LoadingSkeletonList(count = 3) }
                } else if (matchingRestaurants.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = "No restaurants found",
                            subtitle = "Try clearing your search or switching filters."
                        )
                    }
                } else {
                    items(matchingRestaurants, key = { it.id }) { r ->
                        val fav = favorites.firstOrNull { it.targetType == "RESTAURANT" && it.targetId == r.id }
                        RestaurantCard(
                            restaurant = r,
                            isFavorite = fav != null,
                            onToggleFavorite = { onToggleFavorite(r, fav) },
                            onClick = { onOpenRestaurant(r.id) }
                        )
                    }
                }
            }
        }
    }
}

