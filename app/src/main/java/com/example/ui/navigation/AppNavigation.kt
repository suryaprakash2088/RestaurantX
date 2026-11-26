package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.RestaurantXRepository
import com.example.domain.model.OrderStatus
import com.example.domain.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.components.formatCurrency
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutPaymentScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FoodItemDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.OrderConfirmationScreen
import com.example.ui.screens.OrderHistoryScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.RestaurantDetailScreen
import com.example.ui.screens.TableReservationScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.CartViewModel
import com.example.ui.viewmodel.RestaurantXViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val ORDERS = "orders"
    const val RESERVATIONS_BASE = "reservations"
    const val RESERVATIONS = "reservations?restaurantId={restaurantId}&tableCode={tableCode}&seating={seating}"
    const val PROFILE = "profile"
    const val RESTAURANT_DETAIL = "restaurant/{restaurantId}"
    const val FOOD_ITEM_DETAIL = "food_item/{itemId}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDER_CONFIRMATION = "order_confirmation"
    const val ORDER_TRACKING = "order_tracking/{orderId}"
    const val ORDER_HISTORY = "order_history"
    const val OFFERS = "offers"
    const val NOTIFICATIONS = "notifications"
    const val QR_SCANNER = "qr_scanner"
    const val ADMIN_DASHBOARD = "admin_dashboard"

    fun reservations(
        restaurantId: String? = null,
        tableCode: String? = null,
        seating: String? = null
    ): String {
        val params = buildList {
            if (!restaurantId.isNullOrBlank()) add("restaurantId=${Uri.encode(restaurantId)}")
            if (!tableCode.isNullOrBlank()) add("tableCode=${Uri.encode(tableCode)}")
            if (!seating.isNullOrBlank()) add("seating=${Uri.encode(seating)}")
        }
        return if (params.isEmpty()) RESERVATIONS_BASE else "$RESERVATIONS_BASE?${params.joinToString("&")}"
    }

    fun restaurantDetail(restaurantId: String): String = "restaurant/${Uri.encode(restaurantId)}"
    fun foodItemDetail(itemId: String): String = "food_item/${Uri.encode(itemId)}"
    fun orderTracking(orderId: String): String = "order_tracking/${Uri.encode(orderId)}"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val topLevelTabs = listOf(
    TopLevelTab(Routes.HOME, "Home", Icons.Rounded.Home, "nav_home"),
    TopLevelTab(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, "nav_explore"),
    TopLevelTab(Routes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, "nav_orders"),
    TopLevelTab(Routes.RESERVATIONS_BASE, "Reserve", Icons.Rounded.EventSeat, "nav_reserve"),
    TopLevelTab(Routes.PROFILE, "Profile", Icons.Rounded.Person, "nav_profile")
)

@Composable
fun AppNavigation(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    deepLinkOrderId: String? = null,
    onConsumeDeepLinkOrder: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(signedInUser.uid) {
            AuthenticatedAppContent(
                userId = signedInUser.uid,
                themeMode = themeMode,
                onSelectThemeMode = onSelectThemeMode,
                deepLinkOrderId = deepLinkOrderId,
                onConsumeDeepLinkOrder = onConsumeDeepLinkOrder,
                onSignedOut = {
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    userId: String,
    themeMode: AppThemeMode,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    deepLinkOrderId: String?,
    onConsumeDeepLinkOrder: () -> Unit,
    onSignedOut: () -> Unit
) {
    val viewModel: RestaurantXViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RestaurantXViewModel(RestaurantXRepository(db), userId, app.applicationContext)
            }
        }
    )

    val cartViewModel: CartViewModel = viewModel(
        key = "cart_$userId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CartViewModel(RestaurantXRepository(db), userId)
            }
        }
    )

    val restaurantsState by viewModel.restaurantsState.collectAsStateWithLifecycle()
    val menuItemsState by viewModel.menuItemsState.collectAsStateWithLifecycle()
    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val reviewsState by viewModel.reviewsState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val addressesState by viewModel.addressesState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val reservationsState by viewModel.customerReservationsState.collectAsStateWithLifecycle()

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminReservationsState by viewModel.adminReservationsState.collectAsStateWithLifecycle()
    val adminCustomersState by viewModel.adminCustomersState.collectAsStateWithLifecycle()
    val diningTablesState by viewModel.diningTablesState.collectAsStateWithLifecycle()

    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val cartBannerMessage by cartViewModel.bannerMessage.collectAsStateWithLifecycle()
    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val fulfillmentType by cartViewModel.fulfillmentType.collectAsStateWithLifecycle()
    val activeTableContext by cartViewModel.activeTableContext.collectAsStateWithLifecycle()
    val appliedCouponCode by cartViewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val cartCoupons by cartViewModel.coupons.collectAsStateWithLifecycle()
    val isValidatingPromo by cartViewModel.isValidatingPromo.collectAsStateWithLifecycle()
    val promoValidationError by cartViewModel.promoValidationError.collectAsStateWithLifecycle()
    val selectedAddressId by viewModel.selectedAddressId.collectAsStateWithLifecycle()
    val pendingBranchSwitch by cartViewModel.pendingBranchSwitch.collectAsStateWithLifecycle()
    val lastPlacedOrder by viewModel.lastPlacedOrder.collectAsStateWithLifecycle()
    val isProcessingPayment by viewModel.isProcessingPayment.collectAsStateWithLifecycle()
    val isSubmittingReview by viewModel.isSubmittingReview.collectAsStateWithLifecycle()
    val reservationHoldSeconds by viewModel.reservationHoldSeconds.collectAsStateWithLifecycle()
    val priceQuote by cartViewModel.priceQuote.collectAsStateWithLifecycle()

    val restaurants = (restaurantsState as? UiState.Success)?.data ?: emptyList()
    val menuItems = (menuItemsState as? UiState.Success)?.data ?: emptyList()
    val diningTables = (diningTablesState as? UiState.Success)?.data ?: emptyList()
    val reviews = (reviewsState as? UiState.Success)?.data ?: emptyList()
    val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()
    val cartItems by cartViewModel.items.collectAsStateWithLifecycle()
    val favorites = (favoritesState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val reservations = (reservationsState as? UiState.Success)?.data ?: emptyList()

    val unreadNotifications = notifications.count { !it.read }
    val activeOrdersCount = orders.count { !OrderStatus.fromRaw(it.status).terminal }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showTopLevelNav = currentRoute in setOf(
        Routes.HOME,
        Routes.EXPLORE,
        Routes.ORDERS,
        Routes.RESERVATIONS,
        Routes.PROFILE
    )
    val showCartFab = (currentRoute == Routes.HOME || currentRoute == Routes.EXPLORE) && cartItems.isNotEmpty()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage, cartBannerMessage) {
        val msg = bannerMessage ?: cartBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            if (bannerMessage != null) viewModel.clearBanner() else cartViewModel.clearBanner()
        }
    }

    LaunchedEffect(deepLinkOrderId) {
        if (!deepLinkOrderId.isNullOrBlank()) {
            navController.navigate(Routes.orderTracking(deepLinkOrderId)) {
                launchSingleTop = true
            }
            onConsumeDeepLinkOrder()
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showTopLevelNav && useRail) {
                NavigationRail(
                    modifier = Modifier.statusBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    topLevelTabs.forEach { tab ->
                        val selected = currentRoute == tab.route ||
                            (tab.route == Routes.RESERVATIONS_BASE && currentRoute == Routes.RESERVATIONS)
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navigateTopTab(if (tab.route == Routes.RESERVATIONS_BASE) Routes.reservations() else tab.route)
                            },
                            icon = {
                                TabIconWithBadge(
                                    icon = tab.icon,
                                    label = tab.label,
                                    badgeCount = if (tab.route == Routes.ORDERS) activeOrdersCount else 0
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topLevelTabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                    (tab.route == Routes.RESERVATIONS_BASE && currentRoute == Routes.RESERVATIONS)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navigateTopTab(if (tab.route == Routes.RESERVATIONS_BASE) Routes.reservations() else tab.route)
                                    },
                                    icon = {
                                        TabIconWithBadge(
                                            icon = tab.icon,
                                            label = tab.label,
                                            badgeCount = if (tab.route == Routes.ORDERS) activeOrdersCount else 0
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (showCartFab) {
                        val totalQty = cartItems.sumOf { it.quantity }
                        val totalAmt = cartItems.sumOf { it.lineTotal }
                        ExtendedFloatingActionButton(
                            onClick = { navController.navigate(Routes.CART) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("floating_cart_fab")
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = "Open cart")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$totalQty • ${formatCurrency(totalAmt)}")
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Routes.HOME) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            HomeScreen(
                                selectedCity = selectedCity,
                                addresses = addresses,
                                restaurantsState = restaurantsState,
                                menuItemsState = menuItemsState,
                                couponsState = couponsState,
                                favorites = favorites,
                                unreadNotificationCount = unreadNotifications,
                                onSelectCity = viewModel::updateCity,
                                onOpenSearch = { navigateTopTab(Routes.EXPLORE) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenOffers = { navController.navigate(Routes.OFFERS) },
                                onOpenReservations = { restId ->
                                    navController.navigate(Routes.reservations(restId)) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenQrScanner = {
                                    navController.navigate(Routes.QR_SCANNER)
                                },
                                onOpenRestaurant = { restId ->
                                    navController.navigate(Routes.restaurantDetail(restId))
                                },
                                onOpenFoodItem = { itemId ->
                                    navController.navigate(Routes.foodItemDetail(itemId))
                                },
                                onToggleFavorite = viewModel::toggleFavoriteRestaurant,
                                onQuickAddDish = { item ->
                                    cartViewModel.addItem(
                                        menuItem = item,
                                        variant = item.variants.firstOrNull(),
                                        modifiers = emptyList(),
                                        quantity = 1,
                                        notes = null
                                    )
                                }
                            )
                        }
                    }

                    composable(Routes.EXPLORE) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            ExploreScreen(
                                restaurantsState = restaurantsState,
                                menuItemsState = menuItemsState,
                                favorites = favorites,
                                cartItems = cartItems,
                                onOpenRestaurant = { restId ->
                                    navController.navigate(Routes.restaurantDetail(restId))
                                },
                                onOpenFoodItem = { itemId ->
                                    navController.navigate(Routes.foodItemDetail(itemId))
                                },
                                onToggleFavorite = viewModel::toggleFavoriteRestaurant,
                                onToggleFavoriteDish = viewModel::toggleFavoriteDish,
                                onQuickAddDish = { item ->
                                    cartViewModel.addItem(
                                        menuItem = item,
                                        variant = item.variants.firstOrNull(),
                                        modifiers = emptyList(),
                                        quantity = 1,
                                        notes = null
                                    )
                                }
                            )
                        }
                    }

                    composable(Routes.ORDERS) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            OrdersScreen(
                                ordersState = ordersState,
                                onOpenTracking = { orderId ->
                                    navController.navigate(Routes.orderTracking(orderId))
                                },
                                onOpenOrderHistory = { navController.navigate(Routes.ORDER_HISTORY) },
                                onReorder = { order ->
                                    cartViewModel.repeatOrder(order, menuItems) {
                                        navController.navigate(Routes.CART)
                                    }
                                },
                                onCancelOrder = viewModel::cancelOrder,
                                onSubmitReview = viewModel::submitReview,
                                onExploreMenus = { navigateTopTab(Routes.EXPLORE) }
                            )
                        }
                    }

                    composable(
                        route = Routes.RESERVATIONS,
                        arguments = listOf(
                            navArgument("restaurantId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("tableCode") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("seating") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val preselectedRestaurantId = backStackEntry.arguments?.getString("restaurantId")
                        val preselectedTableCode = backStackEntry.arguments?.getString("tableCode")
                        val preselectedSeating = backStackEntry.arguments?.getString("seating")
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            TableReservationScreen(
                                preselectedRestaurantId = preselectedRestaurantId,
                                preselectedTableCode = preselectedTableCode,
                                preselectedSeating = preselectedSeating,
                                restaurants = restaurants,
                                reservationsState = reservationsState,
                                holdSecondsRemaining = reservationHoldSeconds,
                                onStartHold = viewModel::startReservationHold,
                                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                                onCreateReservation = { rest, date, slot, party, seating, notes ->
                                    viewModel.createReservation(rest, date, slot, party, seating, notes) {}
                                },
                                onModifyReservation = viewModel::modifyReservation,
                                onCancelReservation = viewModel::cancelReservation
                            )
                        }
                    }

                    composable(Routes.PROFILE) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            ProfileScreen(
                                userProfileState = userProfileState,
                                addresses = addresses,
                                favorites = favorites,
                                isAdmin = isAdmin,
                                ordersCount = orders.size,
                                reservationsCount = reservations.size,
                                themeMode = themeMode,
                                onSelectThemeMode = onSelectThemeMode,
                                onUpdateProfile = viewModel::updateProfile,
                                onSaveAddress = viewModel::saveAddress,
                                onDeleteAddress = viewModel::deleteAddress,
                                onOpenRestaurant = { restId ->
                                    navController.navigate(Routes.restaurantDetail(restId))
                                },
                                onOpenFoodItem = { itemId ->
                                    navController.navigate(Routes.foodItemDetail(itemId))
                                },
                                onRemoveFavorite = viewModel::removeFavorite,
                                onOpenOffers = { navController.navigate(Routes.OFFERS) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenOrderHistory = { navController.navigate(Routes.ORDER_HISTORY) },
                                onOpenAdminDashboard = { navController.navigate(Routes.ADMIN_DASHBOARD) },
                                onSignedOut = onSignedOut
                            )
                        }
                    }

                    composable(
                        route = Routes.RESTAURANT_DETAIL,
                        arguments = listOf(navArgument("restaurantId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val restId = backStackEntry.arguments?.getString("restaurantId") ?: ""
                        val restaurant = restaurants.firstOrNull { it.id == restId }
                        val restMenu = menuItems.filter { it.restaurantId == restId }
                        val fav = favorites.firstOrNull { it.targetType == "RESTAURANT" && it.targetId == restId }
                        RestaurantDetailScreen(
                            restaurant = restaurant,
                            menuItems = restMenu,
                            reviews = reviews,
                            cartItems = cartItems,
                            favorite = fav,
                            activeTableContext = activeTableContext,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = viewModel::toggleFavoriteRestaurant,
                            onBookTable = { id -> navController.navigate(Routes.reservations(id)) },
                            onAddToCart = cartViewModel::addItem,
                            onOpenCart = { navController.navigate(Routes.CART) }
                        )
                    }

                    composable(
                        route = Routes.FOOD_ITEM_DETAIL,
                        arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val itemId = backStackEntry.arguments?.getString("itemId") ?: ""
                        val item = menuItems.firstOrNull { it.id == itemId }
                        val restaurant = item?.let { dish -> restaurants.firstOrNull { it.id == dish.restaurantId } }
                        val existingFav = item?.let { dish ->
                            favorites.firstOrNull { it.targetType == "DISH" && it.targetId == dish.id }
                        }
                        FoodItemDetailScreen(
                            item = item,
                            restaurant = restaurant,
                            reviews = reviews,
                            isFavorite = existingFav != null,
                            onToggleFavorite = item?.let { dish ->
                                { viewModel.toggleFavoriteDish(dish, existingFav) }
                            },
                            onBack = { navController.popBackStack() },
                            onOpenRestaurant = { restId ->
                                navController.navigate(Routes.restaurantDetail(restId))
                            },
                            onAddToCart = cartViewModel::addItem
                        )
                    }

                    composable(Routes.CART) {
                        CartScreen(
                            cartViewModel = cartViewModel,
                            onBack = { navController.popBackStack() },
                            onBrowseMenus = { navigateTopTab(Routes.EXPLORE) },
                            onProceedToCheckout = { navController.navigate(Routes.CHECKOUT) }
                        )
                    }

                    composable(Routes.CHECKOUT) {
                        CheckoutPaymentScreen(
                            fulfillmentType = fulfillmentType,
                            activeTableContext = activeTableContext,
                            addresses = addresses,
                            selectedAddressId = selectedAddressId,
                            priceQuote = priceQuote,
                            coupons = cartCoupons,
                            appliedCouponCode = appliedCouponCode,
                            isValidatingPromo = isValidatingPromo,
                            promoValidationError = promoValidationError,
                            isProcessingPayment = isProcessingPayment,
                            onBack = { navController.popBackStack() },
                            onSelectAddress = viewModel::selectAddress,
                            onAddAddress = viewModel::saveAddress,
                            onApplyPromoCode = cartViewModel::validateAndApplyPromoCode,
                            onRemovePromoCode = { cartViewModel.applyCoupon(null) },
                            onPlaceOrder = { paymentMethod, address, instructions ->
                                viewModel.placeOrder(
                                    paymentMethod = paymentMethod,
                                    deliveryAddress = address,
                                    instructions = instructions,
                                    fulfillmentOverride = fulfillmentType,
                                    quoteOverride = priceQuote,
                                    itemsOverride = cartItems
                                ) {
                                    cartViewModel.clearCart()
                                    navController.navigate(Routes.ORDER_CONFIRMATION) {
                                        popUpTo(Routes.CART) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(Routes.ORDER_CONFIRMATION) {
                        OrderConfirmationScreen(
                            order = lastPlacedOrder,
                            onTrackOrder = { orderId ->
                                navController.navigate(Routes.orderTracking(orderId)) {
                                    popUpTo(Routes.ORDER_CONFIRMATION) { inclusive = true }
                                }
                            },
                            onBackHome = { navigateTopTab(Routes.HOME) }
                        )
                    }

                    composable(
                        route = Routes.ORDER_TRACKING,
                        arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val orderId = backStackEntry.arguments?.getString("orderId") ?: ""
                        val liveOrderState by remember(orderId, userId) {
                            viewModel.observeOrder(orderId)
                        }.collectAsStateWithLifecycle(initialValue = UiState.Loading)
                        val resolvedOrderState = when (val state = liveOrderState) {
                            is UiState.Loading -> {
                                val cached = orders.firstOrNull { it.id == orderId }
                                    ?: lastPlacedOrder?.takeIf { it.id == orderId }
                                if (cached != null) UiState.Success(cached) else state
                            }
                            is UiState.Success -> {
                                if (state.data != null) state
                                else {
                                    val fallback = orders.firstOrNull { it.id == orderId }
                                        ?: lastPlacedOrder?.takeIf { it.id == orderId }
                                    UiState.Success(fallback)
                                }
                            }
                            is UiState.Error -> state
                        }
                        OrderTrackingScreen(
                            orderState = resolvedOrderState,
                            reviews = reviews,
                            isSubmittingReview = isSubmittingReview,
                            onSubmitReview = viewModel::submitReview,
                            onBack = { navController.popBackStack() },
                            onReorder = { target ->
                                cartViewModel.repeatOrder(target, menuItems) {
                                    navController.navigate(Routes.CART)
                                }
                            }
                        )
                    }

                    composable(Routes.ORDER_HISTORY) {
                        OrderHistoryScreen(
                            ordersState = ordersState,
                            onBack = { navController.popBackStack() },
                            onOpenTracking = { orderId ->
                                navController.navigate(Routes.orderTracking(orderId))
                            },
                            onReorder = { order ->
                                cartViewModel.repeatOrder(order, menuItems) {
                                    navController.navigate(Routes.CART)
                                }
                            },
                            onSubmitReview = viewModel::submitReview,
                            onExploreMenus = { navigateTopTab(Routes.EXPLORE) }
                        )
                    }

                    composable(Routes.OFFERS) {
                        OffersScreen(
                            couponsState = couponsState,
                            appliedCouponCode = appliedCouponCode,
                            onApplyCoupon = { code ->
                                cartViewModel.applyCoupon(code)
                                viewModel.showBanner("Coupon $code selected for your next checkout")
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notificationsState = notificationsState,
                            onMarkRead = viewModel::markNotificationRead,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.QR_SCANNER) {
                        QrScannerScreen(
                            restaurants = restaurants,
                            diningTables = diningTables,
                            onBack = { navController.popBackStack() },
                            onOrderForTable = { resolved ->
                                cartViewModel.setTableOrderContext(
                                    restaurantId = resolved.restaurant.id,
                                    restaurantName = resolved.restaurant.name,
                                    tableCode = resolved.tableCode,
                                    seatingZone = resolved.seatingPreference.label
                                )
                                navController.navigate(Routes.restaurantDetail(resolved.restaurant.id)) {
                                    popUpTo(Routes.QR_SCANNER) { inclusive = true }
                                }
                            },
                            onReserveTable = { resolved ->
                                navController.navigate(
                                    Routes.reservations(
                                        restaurantId = resolved.restaurant.id,
                                        tableCode = resolved.tableCode,
                                        seating = resolved.seatingPreference.name
                                    )
                                ) {
                                    popUpTo(Routes.QR_SCANNER) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.ADMIN_DASHBOARD) {
                        AdminDashboardScreen(
                            restaurants = restaurants,
                            menuItems = menuItems,
                            ordersState = adminOrdersState,
                            reservationsState = adminReservationsState,
                            diningTablesState = diningTablesState,
                            customersState = adminCustomersState,
                            onBack = { navController.popBackStack() },
                            onSyncCatalog = viewModel::adminSyncCatalog,
                            onUpdateOrderStatus = viewModel::adminUpdateOrderStatus,
                            onToggleMenuAvailability = viewModel::adminToggleMenuAvailability,
                            onAddMenuItem = viewModel::adminAddMenuItem,
                            onUpdateReservationStatus = viewModel::adminUpdateReservationStatus,
                            onUpdateTableStatus = viewModel::adminUpdateTableStatus,
                            onCreatePromoAndBroadcast = viewModel::adminCreateCouponAndBroadcast
                        )
                    }
                }
            }
        }
    }

    pendingBranchSwitch?.let { pending ->
        AlertDialog(
            onDismissRequest = cartViewModel::dismissBranchSwitch,
            title = { Text("Start a new restaurant cart?") },
            text = {
                Text(
                    "Your cart currently contains items from ${pending.existingRestaurantName}. Replace it with ${pending.menuItem.name} from ${pending.menuItem.restaurantName}?"
                )
            },
            confirmButton = {
                Button(onClick = cartViewModel::confirmBranchSwitchAdd) {
                    Text("Replace Cart")
                }
            },
            dismissButton = {
                TextButton(onClick = cartViewModel::dismissBranchSwitch) {
                    Text("Keep Current Cart")
                }
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(badgeCount.coerceAtMost(9).toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
