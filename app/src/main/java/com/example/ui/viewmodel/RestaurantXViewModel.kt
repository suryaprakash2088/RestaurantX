package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.RestaurantXRepository
import com.example.domain.model.OrderStatus
import com.example.notifications.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.tasks.await
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.DiningTable
import com.example.domain.model.FavoriteItem
import com.example.domain.model.FulfillmentType
import com.example.domain.model.MenuItem
import com.example.domain.model.MenuOption
import com.example.domain.model.Order
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PriceQuote
import com.example.domain.model.Reservation
import com.example.domain.model.Restaurant
import com.example.domain.model.Review
import com.example.domain.model.SeatingPreference
import com.example.domain.model.UiState
import com.example.domain.model.UserAddress
import com.example.domain.model.UserProfile
import com.example.domain.model.NotificationItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.round

@OptIn(ExperimentalCoroutinesApi::class)
class RestaurantXViewModel(
    private val repository: RestaurantXRepository,
    val currentUserId: String,
    private val appContext: Context? = null
) : ViewModel() {

    private companion object {
        const val TAG = "RestaurantXVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _selectedCity = MutableStateFlow("Indiranagar, Bengaluru")
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _fulfillmentType = MutableStateFlow(FulfillmentType.DELIVERY)
    val fulfillmentType: StateFlow<FulfillmentType> = _fulfillmentType.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _selectedAddressId = MutableStateFlow<String?>(null)
    val selectedAddressId: StateFlow<String?> = _selectedAddressId.asStateFlow()

    private val _pendingBranchSwitch = MutableStateFlow<PendingBranchAdd?>(null)
    val pendingBranchSwitch: StateFlow<PendingBranchAdd?> = _pendingBranchSwitch.asStateFlow()

    private val _lastPlacedOrder = MutableStateFlow<Order?>(null)
    val lastPlacedOrder: StateFlow<Order?> = _lastPlacedOrder.asStateFlow()

    private val _isProcessingPayment = MutableStateFlow(false)
    val isProcessingPayment: StateFlow<Boolean> = _isProcessingPayment.asStateFlow()

    // Reservation hold countdown seconds (300s when holding a slot)
    private val _reservationHoldSeconds = MutableStateFlow(0)
    val reservationHoldSeconds: StateFlow<Int> = _reservationHoldSeconds.asStateFlow()

    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()

    // Track last seen order statuses so real-time transitions dispatch system push notifications
    private val lastObservedOrderStatuses = mutableMapOf<String, String>()
    private var hasSeededOrderStatuses = false

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(currentUserId)
            val admin = repository.checkIsAdmin(currentUserId)
            _isAdmin.value = admin
            if (admin) {
                // Ensure starter catalog exists in Firestore if empty
                repository.syncStarterCatalogToCloud()
            }
            registerFcmTokenAndTopics()
        }
        observeOrderTransitionsForNotifications()
    }

    private suspend fun registerFcmTokenAndTopics() {
        runCatching {
            val token = Firebase.messaging.token.await()
            if (token.isNotBlank()) {
                repository.saveFcmToken(currentUserId, token)
            }
            Firebase.messaging.subscribeToTopic("order_updates").await()
        }.onFailure { error ->
            Log.w(TAG, "FCM token registration skipped/unavailable", error)
        }
    }

    fun syncFcmTopicPreferences(orderAlertsOptIn: Boolean, promoOptIn: Boolean) {
        viewModelScope.launch {
            runCatching {
                if (orderAlertsOptIn) {
                    Firebase.messaging.subscribeToTopic("order_updates").await()
                } else {
                    Firebase.messaging.unsubscribeFromTopic("order_updates").await()
                }
                if (promoOptIn) {
                    Firebase.messaging.subscribeToTopic("promotions").await()
                } else {
                    Firebase.messaging.unsubscribeFromTopic("promotions").await()
                }
            }.onFailure { error ->
                Log.w(TAG, "FCM topic sync skipped", error)
            }
        }
    }

    private fun observeOrderTransitionsForNotifications() {
        val context = appContext ?: return
        viewModelScope.launch {
            customerOrdersState.collect { uiState ->
                if (uiState !is UiState.Success) return@collect
                val orders = uiState.data
                if (!hasSeededOrderStatuses) {
                    orders.forEach { lastObservedOrderStatuses[it.id] = it.status }
                    hasSeededOrderStatuses = true
                    return@collect
                }
                val profile = (userProfileState.value as? UiState.Success)?.data
                val alertsEnabled = profile?.orderAlertsOptIn ?: true
                orders.forEach { order ->
                    val previousRaw = lastObservedOrderStatuses[order.id]
                    if (previousRaw != null && previousRaw != order.status && alertsEnabled) {
                        val newStatus = OrderStatus.fromRaw(order.status)
                        val (title, body) = NotificationHelper.statusHeadlineAndMessage(
                            orderNumber = order.orderNumber,
                            restaurantName = order.restaurantName,
                            status = newStatus,
                            etaMinutes = order.etaMinutes
                        )
                        NotificationHelper.showOrderStatusNotification(
                            context = context,
                            orderId = order.id,
                            orderNumber = order.orderNumber,
                            title = title,
                            body = body
                        )
                    }
                    lastObservedOrderStatuses[order.id] = order.status
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val restaurantsState: StateFlow<UiState<List<Restaurant>>> =
        repository.observeRestaurants(currentUserId).toUiState("restaurants")

    val menuItemsState: StateFlow<UiState<List<MenuItem>>> =
        repository.observeMenuItems(currentUserId).toUiState("menu items")

    val couponsState: StateFlow<UiState<List<Coupon>>> =
        repository.observeCoupons(currentUserId).toUiState("offers")

    val reviewsState: StateFlow<UiState<List<Review>>> =
        repository.observeReviews(currentUserId).toUiState("reviews")

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val addressesState: StateFlow<UiState<List<UserAddress>>> =
        repository.observeAddresses(currentUserId).toUiState("addresses")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId).toUiState("cart")

    val favoritesState: StateFlow<UiState<List<FavoriteItem>>> =
        repository.observeFavorites(currentUserId).toUiState("favorites")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiState("notifications")

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).toUiState("orders")

    fun observeOrder(orderId: String): Flow<UiState<Order?>> =
        repository.observeOrderById(currentUserId, orderId)
            .map<Order?, UiState<Order?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing order $orderId", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to track order"))
            }

    val customerReservationsState: StateFlow<UiState<List<Reservation>>> =
        repository.observeCustomerReservations(currentUserId).toUiState("reservations")

    // Admin Streams (only active when _isAdmin is true)
    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllOrders(currentUserId) else flowOf(emptyList())
        }.toUiState("admin orders")

    val adminReservationsState: StateFlow<UiState<List<Reservation>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllReservations(currentUserId) else flowOf(emptyList())
        }.toUiState("admin reservations")

    val adminCustomersState: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllCustomers(currentUserId) else flowOf(emptyList())
        }.toUiState("admin customers")

    val diningTablesState: StateFlow<UiState<List<DiningTable>>> =
        repository.observeDiningTables(currentUserId).toUiState("dining tables")

    val priceQuote: StateFlow<PriceQuote> = combine(
        cartState,
        couponsState,
        appliedCouponCode,
        fulfillmentType
    ) { cartUi, couponsUi, couponCode, fulfillment ->
        val items = (cartUi as? UiState.Success)?.data ?: emptyList()
        val coupons = (couponsUi as? UiState.Success)?.data ?: emptyList()
        computeQuote(items, coupons, couponCode, fulfillment)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PriceQuote(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, null)
    )

    private fun computeQuote(
        items: List<CartItem>,
        coupons: List<Coupon>,
        couponCode: String?,
        fulfillment: FulfillmentType
    ): PriceQuote {
        if (items.isEmpty()) {
            return PriceQuote(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, null)
        }
        val subtotal = items.sumOf { it.lineTotal }
        val restaurantId = items.first().restaurantId

        var applied: Coupon? = null
        var couponError: String? = null
        var discount = 0.0

        if (!couponCode.isNullOrBlank()) {
            val found = coupons.firstOrNull { it.code.equals(couponCode.trim(), ignoreCase = true) && it.active }
            when {
                found == null -> couponError = "Coupon '$couponCode' is invalid or expired."
                found.restaurantId.isNotBlank() && found.restaurantId != restaurantId ->
                    couponError = "${found.code} is valid only at its partner restaurant."
                subtotal < found.minOrder ->
                    couponError = "Add ₹${(found.minOrder - subtotal).toInt()} more to apply ${found.code}."
                else -> {
                    applied = found
                    discount = if (found.discountType == "PERCENT") {
                        val raw = subtotal * (found.discountValue / 100.0)
                        if (found.maxDiscount > 0) min(raw, found.maxDiscount) else raw
                    } else {
                        min(found.discountValue, subtotal)
                    }
                }
            }
        }

        val discountedSubtotal = (subtotal - discount).coerceAtLeast(0.0)
        val tax = round(discountedSubtotal * 0.05)
        val deliveryFee = if (fulfillment == FulfillmentType.DELIVERY) {
            if (discountedSubtotal >= 699.0) 0.0 else 35.0
        } else 0.0
        val packagingFee = if (fulfillment == FulfillmentType.DINE_IN) 0.0 else 15.0
        val platformFee = 10.0
        val grandTotal = discountedSubtotal + tax + deliveryFee + packagingFee + platformFee

        return PriceQuote(
            subtotal = subtotal,
            discount = discount,
            tax = tax,
            deliveryFee = deliveryFee,
            packagingFee = packagingFee,
            platformFee = platformFee,
            grandTotal = grandTotal,
            appliedCoupon = applied,
            couponError = couponError
        )
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun updateCity(city: String) {
        _selectedCity.value = city
    }

    fun setFulfillmentType(type: FulfillmentType) {
        _fulfillmentType.value = type
    }

    fun selectAddress(addressId: String) {
        _selectedAddressId.value = addressId
    }

    fun applyCoupon(code: String?) {
        _appliedCouponCode.value = code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    }

    // --- Cart Actions ---
    fun addItemToCart(
        menuItem: MenuItem,
        variant: MenuOption?,
        modifiers: List<MenuOption>,
        quantity: Int = 1,
        notes: String? = null
    ) {
        val currentCart = (cartState.value as? UiState.Success)?.data ?: emptyList()
        val existingRestaurantId = currentCart.firstOrNull()?.restaurantId
        if (existingRestaurantId != null && existingRestaurantId != menuItem.restaurantId) {
            _pendingBranchSwitch.value = PendingBranchAdd(
                existingRestaurantName = currentCart.first().restaurantName,
                menuItem = menuItem,
                variant = variant,
                modifiers = modifiers,
                quantity = quantity,
                notes = notes
            )
            return
        }
        viewModelScope.launch {
            repository.addToCart(
                userId = currentUserId,
                menuItem = menuItem,
                variant = variant,
                selectedModifiers = modifiers,
                quantity = quantity,
                notes = notes,
                clearExistingBranchCart = false
            ).onSuccess {
                _bannerMessage.value = "Added ${menuItem.name} to cart"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not add item to cart"
            }
        }
    }

    fun confirmBranchSwitchAdd() {
        val pending = _pendingBranchSwitch.value ?: return
        _pendingBranchSwitch.value = null
        viewModelScope.launch {
            repository.addToCart(
                userId = currentUserId,
                menuItem = pending.menuItem,
                variant = pending.variant,
                selectedModifiers = pending.modifiers,
                quantity = pending.quantity,
                notes = pending.notes,
                clearExistingBranchCart = true
            ).onSuccess {
                _appliedCouponCode.value = null
                _bannerMessage.value = "Cart updated with ${pending.menuItem.name}"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Failed to update cart"
            }
        }
    }

    fun dismissBranchSwitch() {
        _pendingBranchSwitch.value = null
    }

    fun updateCartQuantity(cartItemId: String, newQty: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(currentUserId, cartItemId, newQty)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update quantity" }
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart(currentUserId)
        }
    }

    // --- Checkout & Payment ---
    fun placeOrder(
        paymentMethod: PaymentMethod,
        deliveryAddress: String?,
        instructions: String?,
        fulfillmentOverride: FulfillmentType = _fulfillmentType.value,
        quoteOverride: PriceQuote? = null,
        itemsOverride: List<CartItem>? = null,
        onOrderCreated: (Order) -> Unit
    ) {
        val items = itemsOverride ?: (cartState.value as? UiState.Success)?.data ?: emptyList()
        if (items.isEmpty()) {
            _bannerMessage.value = "Your cart is empty"
            return
        }
        val quote = quoteOverride ?: priceQuote.value
        val profile = (userProfileState.value as? UiState.Success)?.data
        val restaurants = (restaurantsState.value as? UiState.Success)?.data ?: emptyList()
        val restaurant = restaurants.firstOrNull { it.id == items.first().restaurantId }
        val eta = restaurant?.deliveryTimeMins ?: 30

        viewModelScope.launch {
            _isProcessingPayment.value = true
            // Brief realistic provider handoff verification pause
            delay(1100L)
            val result = repository.placeOrder(
                userId = currentUserId,
                customerName = profile?.fullName ?: "Guest Diner",
                customerEmail = profile?.email,
                cartItems = items,
                fulfillmentType = fulfillmentOverride,
                paymentMethod = paymentMethod,
                deliveryAddress = if (fulfillmentOverride == FulfillmentType.DELIVERY) deliveryAddress else null,
                instructions = instructions,
                couponCode = quote.appliedCoupon?.code,
                subtotal = quote.subtotal,
                discountTotal = quote.discount,
                taxTotal = quote.tax,
                feeTotal = quote.deliveryFee + quote.packagingFee + quote.platformFee,
                grandTotal = quote.grandTotal,
                etaMinutes = eta
            )
            _isProcessingPayment.value = false
            result.onSuccess { created ->
                _appliedCouponCode.value = null
                _lastPlacedOrder.value = created
                onOrderCreated(created)
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Payment or order creation failed"
            }
        }
    }

    fun cancelOrder(order: Order, reason: String) {
        viewModelScope.launch {
            repository.cancelOrderByCustomer(currentUserId, order, reason)
                .onSuccess { _bannerMessage.value = "Order ${order.orderNumber} cancelled" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Unable to cancel order" }
        }
    }

    fun reorder(order: Order, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.reorderItems(currentUserId, order)
                .onSuccess {
                    _bannerMessage.value = "Items added back to cart"
                    onSuccess()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not reorder" }
        }
    }

    fun submitReview(order: Order, rating: Int, comment: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isSubmittingReview.value = true
            repository.submitReview(
                userId = currentUserId,
                authorName = profile?.fullName ?: order.customerName,
                order = order,
                rating = rating,
                comment = comment
            ).onSuccess {
                _bannerMessage.value = "Thank you for your feedback!"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not submit review"
            }
            _isSubmittingReview.value = false
        }
    }

    // --- Reservations ---
    fun startReservationHold() {
        if (_reservationHoldSeconds.value > 0) return
        _reservationHoldSeconds.value = 300
        viewModelScope.launch {
            while (_reservationHoldSeconds.value > 0) {
                delay(1000L)
                _reservationHoldSeconds.value = (_reservationHoldSeconds.value - 1).coerceAtLeast(0)
            }
        }
    }

    fun createReservation(
        restaurant: Restaurant,
        dateLabel: String,
        timeSlot: String,
        partySize: Int,
        seatingPreference: SeatingPreference,
        specialRequests: String?,
        onConfirmed: (Reservation) -> Unit
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.createReservation(
                userId = currentUserId,
                customerName = profile?.fullName ?: "Guest Diner",
                restaurant = restaurant,
                dateLabel = dateLabel,
                timeSlot = timeSlot,
                partySize = partySize,
                seatingPreference = seatingPreference,
                specialRequests = specialRequests
            ).onSuccess { created ->
                _reservationHoldSeconds.value = 0
                _bannerMessage.value = "Table ${created.tableCode} confirmed (${created.reservationCode})"
                onConfirmed(created)
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not confirm reservation"
            }
        }
    }

    fun modifyReservation(
        reservation: Reservation,
        newDate: String,
        newSlot: String,
        newPartySize: Int,
        newSeating: SeatingPreference,
        newNotes: String?
    ) {
        viewModelScope.launch {
            repository.modifyReservation(
                userId = currentUserId,
                reservation = reservation,
                newDateLabel = newDate,
                newTimeSlot = newSlot,
                newPartySize = newPartySize,
                newSeating = newSeating,
                newRequests = newNotes
            ).onSuccess { _bannerMessage.value = "Reservation updated" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update reservation" }
        }
    }

    fun cancelReservation(reservation: Reservation) {
        viewModelScope.launch {
            repository.cancelReservation(currentUserId, reservation)
                .onSuccess { _bannerMessage.value = "Reservation cancelled" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not cancel reservation" }
        }
    }

    // --- Profile, Addresses, Favorites, Notifications ---
    fun updateProfile(fullName: String, phone: String?, promoOptIn: Boolean, orderAlertsOptIn: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(currentUserId, fullName, phone, promoOptIn, orderAlertsOptIn)
                .onSuccess {
                    syncFcmTopicPreferences(orderAlertsOptIn = orderAlertsOptIn, promoOptIn = promoOptIn)
                    _bannerMessage.value = "Profile preferences saved"
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    fun saveAddress(
        label: String,
        addressLine: String,
        city: String,
        postalCode: String,
        instructions: String?,
        makeDefault: Boolean
    ) {
        viewModelScope.launch {
            repository.saveAddress(currentUserId, label, addressLine, city, postalCode, instructions, makeDefault)
                .onSuccess { _bannerMessage.value = "Address saved" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save address" }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(currentUserId, addressId)
                .onSuccess { _bannerMessage.value = "Address removed" }
        }
    }

    fun toggleFavoriteRestaurant(restaurant: Restaurant, existingFav: FavoriteItem?) {
        viewModelScope.launch {
            repository.toggleFavorite(
                userId = currentUserId,
                targetType = "RESTAURANT",
                targetId = restaurant.id,
                title = restaurant.name,
                subtitle = restaurant.cuisines.joinToString(" • "),
                imageKey = restaurant.imageKey,
                currentlyFavoriteId = existingFav?.id
            )
        }
    }

    fun toggleFavoriteDish(menuItem: MenuItem, existingFav: FavoriteItem?) {
        viewModelScope.launch {
            repository.toggleFavorite(
                userId = currentUserId,
                targetType = "DISH",
                targetId = menuItem.id,
                title = menuItem.name,
                subtitle = "${menuItem.category} • ${menuItem.restaurantName}",
                imageKey = menuItem.imageKey,
                currentlyFavoriteId = existingFav?.id
            ).onSuccess {
                _bannerMessage.value = if (existingFav == null) {
                    "Saved ${menuItem.name} to My Favorites"
                } else {
                    "Removed ${menuItem.name} from My Favorites"
                }
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not update favorite"
            }
        }
    }

    fun removeFavorite(favorite: FavoriteItem) {
        viewModelScope.launch {
            repository.toggleFavorite(
                userId = currentUserId,
                targetType = favorite.targetType,
                targetId = favorite.targetId,
                title = favorite.title,
                subtitle = favorite.subtitle,
                imageKey = favorite.imageKey,
                currentlyFavoriteId = favorite.id
            ).onSuccess {
                _bannerMessage.value = "Removed ${favorite.title} from My Favorites"
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    // --- Admin Actions ---
    fun adminSyncCatalog() {
        viewModelScope.launch {
            repository.syncStarterCatalogToCloud()
                .onSuccess { _bannerMessage.value = "Catalog synced to Firestore" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Sync failed" }
        }
    }

    fun adminUpdateOrderStatus(order: Order, newStatus: String, newEta: Int = order.etaMinutes, reason: String? = null) {
        viewModelScope.launch {
            repository.adminUpdateOrderStatus(order, newStatus, newEta, reason)
                .onSuccess { _bannerMessage.value = "Order ${order.orderNumber} -> $newStatus" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update order" }
        }
    }

    fun adminToggleMenuAvailability(item: MenuItem, available: Boolean) {
        viewModelScope.launch {
            repository.adminToggleMenuAvailability(item, available)
                .onSuccess { _bannerMessage.value = "${item.name} marked ${if (available) "Available" else "Sold Out"}" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update menu item" }
        }
    }

    fun adminAddMenuItem(
        restaurant: Restaurant,
        name: String,
        category: String,
        description: String,
        basePrice: Double,
        dietaryTag: String,
        spicyLevel: String,
        imageKey: String
    ) {
        viewModelScope.launch {
            repository.adminAddMenuItem(restaurant, name, category, description, basePrice, dietaryTag, spicyLevel, imageKey)
                .onSuccess { _bannerMessage.value = "Added $name to ${restaurant.name}" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to add dish" }
        }
    }

    fun adminUpdateReservationStatus(reservation: Reservation, newStatus: String) {
        viewModelScope.launch {
            repository.adminUpdateReservationStatus(reservation, newStatus)
                .onSuccess { _bannerMessage.value = "Reservation ${reservation.reservationCode} -> $newStatus" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update reservation" }
        }
    }

    fun adminUpdateTableStatus(
        table: DiningTable,
        newStatus: String,
        guestName: String? = null,
        reservationCode: String? = null
    ) {
        viewModelScope.launch {
            repository.adminUpdateTableStatus(table, newStatus, guestName, reservationCode)
                .onSuccess { _bannerMessage.value = "Table ${table.tableCode} -> $newStatus" }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update table status" }
        }
    }

    fun adminCreateCouponAndBroadcast(
        code: String,
        title: String,
        description: String,
        discountType: String,
        discountValue: Double,
        minOrder: Double
    ) {
        val customers = (adminCustomersState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.adminCreateCouponAndBroadcast(
                code = code,
                title = title,
                description = description,
                discountType = discountType,
                discountValue = discountValue,
                minOrder = minOrder,
                customers = customers
            ).onSuccess {
                _bannerMessage.value = "Offer $code published & sent to opted-in diners"
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Failed to publish offer"
            }
        }
    }
}

data class PendingBranchAdd(
    val existingRestaurantName: String,
    val menuItem: MenuItem,
    val variant: MenuOption?,
    val modifiers: List<MenuOption>,
    val quantity: Int,
    val notes: String?
)
