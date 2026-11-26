package com.example.ui.viewmodel

import com.example.data.firebase.RestaurantXRepository
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.FulfillmentType
import com.example.domain.model.MenuItem
import com.example.domain.model.MenuOption
import com.example.domain.model.Order
import com.example.domain.model.PriceQuote
import com.example.qr.ActiveTableContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.round

/**
 * Manages active order items in local reactive state and persists mutations to Firestore
 * when backed by [RestaurantXRepository] for a signed-in user.
 */
class CartViewModel(
    private val repository: RestaurantXRepository? = null,
    private val userId: String? = null
) : ViewModel() {

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items: StateFlow<List<CartItem>> = _items.asStateFlow()

    private val _coupons = MutableStateFlow<List<Coupon>>(emptyList())
    val coupons: StateFlow<List<Coupon>> = _coupons.asStateFlow()

    private val _fulfillmentType = MutableStateFlow(FulfillmentType.DELIVERY)
    val fulfillmentType: StateFlow<FulfillmentType> = _fulfillmentType.asStateFlow()

    private val _activeTableContext = MutableStateFlow<ActiveTableContext?>(null)
    val activeTableContext: StateFlow<ActiveTableContext?> = _activeTableContext.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _pendingBranchSwitch = MutableStateFlow<PendingBranchAdd?>(null)
    val pendingBranchSwitch: StateFlow<PendingBranchAdd?> = _pendingBranchSwitch.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isValidatingPromo = MutableStateFlow(false)
    val isValidatingPromo: StateFlow<Boolean> = _isValidatingPromo.asStateFlow()

    private val _promoValidationError = MutableStateFlow<String?>(null)
    val promoValidationError: StateFlow<String?> = _promoValidationError.asStateFlow()

    val itemCount: StateFlow<Int> = _items
        .map { list -> list.sumOf { it.quantity } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val subtotal: StateFlow<Double> = _items
        .map { list -> list.sumOf { it.lineTotal } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0
        )

    val priceQuote: StateFlow<PriceQuote> = combine(
        _items,
        _coupons,
        _appliedCouponCode,
        _fulfillmentType
    ) { items, coupons, couponCode, fulfillment ->
        computeQuote(items, coupons, couponCode, fulfillment)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PriceQuote(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, null)
    )

    init {
        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.observeCart(userId)
                    .catch { /* Handled by upstream error pipeline */ }
                    .collect { cloudItems ->
                        _items.value = cloudItems
                    }
            }
            viewModelScope.launch {
                repository.observeCoupons(userId)
                    .catch { /* Handled by upstream error pipeline */ }
                    .collect { cloudCoupons ->
                        _coupons.value = cloudCoupons
                    }
            }
        }
    }

    fun setFulfillmentType(type: FulfillmentType) {
        _fulfillmentType.value = type
        if (type != FulfillmentType.DINE_IN) {
            _activeTableContext.value = null
        }
    }

    fun setTableOrderContext(
        restaurantId: String,
        restaurantName: String,
        tableCode: String,
        seatingZone: String
    ) {
        _activeTableContext.value = ActiveTableContext(
            restaurantId = restaurantId,
            restaurantName = restaurantName,
            tableCode = tableCode,
            seatingZone = seatingZone
        )
        _fulfillmentType.value = FulfillmentType.DINE_IN
        _bannerMessage.value = "Table $tableCode linked for dine-in ordering at $restaurantName"
    }

    fun clearTableOrderContext() {
        _activeTableContext.value = null
    }

    fun applyCoupon(code: String?) {
        _promoValidationError.value = null
        _appliedCouponCode.value = code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    }

    fun validateAndApplyPromoCode(rawCode: String) {
        val cleaned = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (cleaned.isEmpty()) {
            _appliedCouponCode.value = null
            _promoValidationError.value = "Enter a promo code to apply."
            return
        }
        if (repository == null || userId.isNullOrBlank()) {
            _promoValidationError.value = null
            _appliedCouponCode.value = cleaned
            return
        }
        viewModelScope.launch {
            _isValidatingPromo.value = true
            _promoValidationError.value = null
            repository.validatePromoCode(userId, cleaned)
                .onSuccess { matched ->
                    if (matched == null) {
                        _appliedCouponCode.value = null
                        _promoValidationError.value = "Promo '$cleaned' was not found in Promotions."
                    } else if (!matched.active) {
                        _appliedCouponCode.value = null
                        _promoValidationError.value = "Promo '${matched.code}' is no longer active."
                    } else {
                        _coupons.update { current ->
                            val withoutSame = current.filterNot { it.code.equals(matched.code, ignoreCase = true) }
                            withoutSame + matched
                        }
                        _appliedCouponCode.value = matched.code
                        _promoValidationError.value = null
                    }
                }
                .onFailure { err ->
                    _promoValidationError.value = err.localizedMessage ?: "Failed to verify promo code."
                }
            _isValidatingPromo.value = false
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun addItem(
        menuItem: MenuItem,
        variant: MenuOption? = menuItem.variants.firstOrNull(),
        modifiers: List<MenuOption> = emptyList(),
        quantity: Int = 1,
        notes: String? = null
    ) {
        val currentCart = _items.value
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

        val safeQty = quantity.coerceIn(1, 50)
        val localEntry = buildLocalCartItem(menuItem, variant, modifiers, safeQty, notes)
        _items.update { existing -> existing + localEntry }
        _bannerMessage.value = "Added ${menuItem.name} to cart"

        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.addToCart(
                    userId = userId,
                    menuItem = menuItem,
                    variant = variant,
                    selectedModifiers = modifiers,
                    quantity = safeQty,
                    notes = notes,
                    clearExistingBranchCart = false
                ).onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Could not sync item to cart"
                }
            }
        }
    }

    fun confirmBranchSwitchAdd() {
        val pending = _pendingBranchSwitch.value ?: return
        _pendingBranchSwitch.value = null

        val safeQty = pending.quantity.coerceIn(1, 50)
        val replacement = buildLocalCartItem(
            menuItem = pending.menuItem,
            variant = pending.variant,
            modifiers = pending.modifiers,
            quantity = safeQty,
            notes = pending.notes
        )
        _items.value = listOf(replacement)
        _appliedCouponCode.value = null
        _bannerMessage.value = "Cart updated with ${pending.menuItem.name}"

        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.addToCart(
                    userId = userId,
                    menuItem = pending.menuItem,
                    variant = pending.variant,
                    selectedModifiers = pending.modifiers,
                    quantity = safeQty,
                    notes = pending.notes,
                    clearExistingBranchCart = true
                ).onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Failed to switch cart"
                }
            }
        }
    }

    fun dismissBranchSwitch() {
        _pendingBranchSwitch.value = null
    }

    fun updateQuantity(cartItemId: String, newQty: Int) {
        _items.update { list ->
            if (newQty <= 0) {
                list.filterNot { it.id == cartItemId }
            } else {
                list.map { item ->
                    if (item.id == cartItemId) item.copy(quantity = newQty.coerceIn(1, 50)) else item
                }
            }
        }

        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.updateCartQuantity(userId, cartItemId, newQty)
                    .onFailure { err ->
                        _bannerMessage.value = err.localizedMessage ?: "Failed to update quantity"
                    }
            }
        }
    }

    fun removeItem(cartItemId: String) {
        updateQuantity(cartItemId, 0)
    }

    fun clearCart() {
        _items.value = emptyList()
        _appliedCouponCode.value = null
        _activeTableContext.value = null

        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.clearCart(userId)
                    .onFailure { err ->
                        _bannerMessage.value = err.localizedMessage ?: "Failed to clear cart"
                    }
            }
        }
    }

    fun repeatOrder(
        order: Order,
        menuItems: List<MenuItem> = emptyList(),
        onComplete: () -> Unit = {}
    ) {
        if (order.items.isEmpty()) {
            _bannerMessage.value = "Previous order has no items to repeat"
            return
        }
        val menuById = menuItems.associateBy { it.id }
        val repeatedCartItems = order.items.take(50).mapIndexed { index, line ->
            val matchedDish = menuById[line.menuItemId]
            CartItem(
                id = "repeat_${order.id}_${index}_${System.nanoTime()}",
                userId = userId ?: "local",
                restaurantId = order.restaurantId,
                restaurantName = order.restaurantName,
                menuItemId = line.menuItemId,
                itemName = line.name,
                imageKey = matchedDish?.imageKey ?: "curry_biryani",
                dietaryTag = matchedDish?.dietaryTag ?: "VEG",
                unitPrice = line.unitPrice,
                variantName = line.variantName.ifBlank { "Regular" },
                modifiersSummary = line.modifiersSummary,
                modifierDelta = 0.0,
                quantity = line.quantity.coerceIn(1, 50),
                notes = line.notes.takeIf { it.isNotBlank() }
            )
        }
        _items.value = repeatedCartItems
        _appliedCouponCode.value = null
        _fulfillmentType.value = FulfillmentType.fromRaw(order.fulfillmentType)
        val totalQty = repeatedCartItems.sumOf { it.quantity }
        _bannerMessage.value = "Repeated order ${order.orderNumber} ($totalQty items added to cart)"
        onComplete()

        if (repository != null && !userId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.reorderItems(userId, order)
                    .onFailure { err ->
                        _bannerMessage.value = err.localizedMessage ?: "Could not sync repeated order to cloud cart"
                    }
            }
        }
    }

    fun setLocalCoupons(coupons: List<Coupon>) {
        _coupons.value = coupons
    }

    private fun buildLocalCartItem(
        menuItem: MenuItem,
        variant: MenuOption?,
        modifiers: List<MenuOption>,
        quantity: Int,
        notes: String?
    ): CartItem {
        val variantName = (variant?.name ?: "Regular").take(60)
        val variantDelta = variant?.priceDelta ?: 0.0
        val modSummary = modifiers.joinToString(", ") { it.name }.take(200)
        val modDelta = modifiers.sumOf { it.priceDelta }
        return CartItem(
            id = "local_${menuItem.id}_${System.nanoTime()}",
            userId = userId ?: "local",
            restaurantId = menuItem.restaurantId,
            restaurantName = menuItem.restaurantName,
            menuItemId = menuItem.id,
            itemName = menuItem.name,
            imageKey = menuItem.imageKey,
            dietaryTag = menuItem.dietaryTag,
            unitPrice = menuItem.basePrice + variantDelta,
            variantName = variantName,
            modifiersSummary = modSummary,
            modifierDelta = modDelta,
            quantity = quantity,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() }
        )
    }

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
            val found = coupons.firstOrNull {
                it.code.equals(couponCode.trim(), ignoreCase = true) && it.active
            }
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
}
