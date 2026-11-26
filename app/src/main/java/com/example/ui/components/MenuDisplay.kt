package com.example.ui.components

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CartItem
import com.example.domain.model.MenuItem
import com.example.domain.model.UiState

private const val FAVORITES_FILTER = "My Favorites"

/**
 * Showcases food items from Firestore in an adaptive LazyVerticalGrid with
 * a top search bar (filtering by name or category), category & My Favorites chips,
 * favorite heart toggles on every food card, images, prices, and tap-to-inspect details.
 */
@Composable
fun MenuDisplay(
    menuItemsState: UiState<List<MenuItem>>,
    cartItems: List<CartItem> = emptyList(),
    favoriteDishIds: Set<String> = emptySet(),
    dietaryFilter: String = "ALL",
    onSelectItem: (MenuItem) -> Unit = {},
    onToggleFavorite: (MenuItem) -> Unit = {},
    onQuickAdd: (MenuItem) -> Unit = {},
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    topContent: (@Composable () -> Unit)? = null
) {
    val allItems = (menuItemsState as? UiState.Success)?.data ?: emptyList()
    val favoriteItems = remember(allItems, favoriteDishIds) {
        allItems.filter { it.id in favoriteDishIds }
    }
    val categories = remember(allItems) {
        listOf("All", FAVORITES_FILTER) + allItems.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    val filteredItems = remember(allItems, selectedCategory, searchQuery, dietaryFilter, favoriteDishIds) {
        val q = searchQuery.trim()
        allItems.filter { item ->
            val catOk = when (selectedCategory) {
                "All" -> true
                FAVORITES_FILTER -> item.id in favoriteDishIds
                else -> item.category == selectedCategory
            }
            val queryOk = q.isEmpty() ||
                item.name.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true)
            val dietOk = when (dietaryFilter) {
                "VEG" -> item.dietaryTag == "VEG" || item.dietaryTag == "VEGAN"
                "NON_VEG" -> item.dietaryTag == "NON_VEG"
                else -> true
            }
            catOk && queryOk && dietOk
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Search Bar at the top of MenuDisplay
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search menu items by name or category...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear menu search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("menu_display_search_bar")
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("menu_display_grid"),
            contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (topContent != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    topContent()
                }
            }

            if (categories.size > 2) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { category ->
                            val isFavChip = category == FAVORITES_FILTER
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                leadingIcon = if (isFavChip) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = if (selectedCategory == FAVORITES_FILTER) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        if (isFavChip && favoriteItems.isNotEmpty()) {
                                            "$FAVORITES_FILTER (${favoriteItems.size})"
                                        } else {
                                            category
                                        }
                                    )
                                },
                                modifier = if (isFavChip) Modifier.testTag("menu_filter_my_favorites") else Modifier
                            )
                        }
                    }
                }
            }

            if (favoriteItems.isNotEmpty() && selectedCategory == "All" && searchQuery.isBlank()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("menu_display_my_favorites_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "My Favorites",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${favoriteItems.size} saved",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(favoriteItems, key = { "fav_${it.id}" }) { favItem ->
                                FavoriteQuickCard(
                                    item = favItem,
                                    onSelect = { onSelectItem(favItem) },
                                    onToggleFavorite = { onToggleFavorite(favItem) }
                                )
                            }
                        }
                    }
                }
            }

            when (menuItemsState) {
                is UiState.Loading -> {
                    items(4) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(230.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {}
                    }
                }

                is UiState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorStateView(
                            message = menuItemsState.message,
                            onRetry = onRetry
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val isFavEmpty = selectedCategory == FAVORITES_FILTER && searchQuery.isBlank()
                            EmptyStateView(
                                icon = if (isFavEmpty) Icons.Rounded.FavoriteBorder else Icons.Rounded.RestaurantMenu,
                                title = if (isFavEmpty) "No favorite dishes yet" else "No matching dishes",
                                subtitle = if (isFavEmpty) {
                                    "Tap the heart icon on any dish card to save it to My Favorites."
                                } else {
                                    "Try another dish name, category, or clear your search filter."
                                },
                                actionLabel = if (selectedCategory != "All" || searchQuery.isNotBlank()) "Show All Dishes" else null,
                                onAction = if (selectedCategory != "All" || searchQuery.isNotBlank()) {
                                    {
                                        selectedCategory = "All"
                                        searchQuery = ""
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { item ->
                            val qtyInCart = cartItems
                                .filter { it.menuItemId == item.id }
                                .sumOf { it.quantity }
                            val isFav = item.id in favoriteDishIds
                            MenuGridCard(
                                item = item,
                                quantityInCart = qtyInCart,
                                isFavorite = isFav,
                                onSelect = { onSelectItem(item) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                onQuickAdd = { onQuickAdd(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteQuickCard(
    item: MenuItem,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(190.dp)
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = imageResForKey(item.imageKey)),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatCurrency(item.basePrice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Remove ${item.name} from favorites",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun MenuGridCard(
    item: MenuItem,
    quantityInCart: Int,
    isFavorite: Boolean = false,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("menu_grid_card_${item.id}")
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.available) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                Image(
                    painter = painterResource(id = imageResForKey(item.imageKey)),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0x66161311))
                            )
                        )
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xEBFFFFFF)
                ) {
                    DietaryBadge(
                        dietaryTag = item.dietaryTag,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                // Favorite heart toggle icon in top-end corner
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = CircleShape,
                    color = Color(0xEBFFFFFF)
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("grid_favorite_item_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) {
                                "Remove ${item.name} from favorites"
                            } else {
                                "Save ${item.name} to favorites"
                            },
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color(0xFF423A36),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (!item.available) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = "Sold Out",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                } else if (item.popular) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = "Popular",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.category.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.restaurantName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCurrency(item.basePrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.available) {
                        OutlinedButton(
                            onClick = onQuickAdd,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .testTag("grid_add_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add ${item.name}",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (quantityInCart > 0) "$quantityInCart" else "Add",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
