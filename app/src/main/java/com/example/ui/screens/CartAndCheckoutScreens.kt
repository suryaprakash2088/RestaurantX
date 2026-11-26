package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notifications.NotificationHelper
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.FulfillmentType
import com.example.domain.model.Order
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PriceQuote
import com.example.domain.model.UiState
import com.example.domain.model.UserAddress
import com.example.qr.ActiveTableContext
import com.example.ui.components.AddressCard
import com.example.ui.components.DietaryBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PriceBreakdownCard
import com.example.ui.components.QuantityStepper
import com.example.ui.components.formatCurrency
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun CartScreen(
    cartViewModel: com.example.ui.viewmodel.CartViewModel,
    onBack: () -> Unit,
    onBrowseMenus: () -> Unit,
    onProceedToCheckout: () -> Unit
) {
    val items by cartViewModel.items.collectAsStateWithLifecycle()
    val coupons by cartViewModel.coupons.collectAsStateWithLifecycle()
    val fulfillmentType by cartViewModel.fulfillmentType.collectAsStateWithLifecycle()
    val activeTableContext by cartViewModel.activeTableContext.collectAsStateWithLifecycle()
    val appliedCouponCode by cartViewModel.appliedCouponCode.collectAsStateWithLifecycle()
    val priceQuote by cartViewModel.priceQuote.collectAsStateWithLifecycle()
    val isValidatingPromo by cartViewModel.isValidatingPromo.collectAsStateWithLifecycle()
    val promoValidationError by cartViewModel.promoValidationError.collectAsStateWithLifecycle()

    CartScreen(
        cartState = UiState.Success(items),
        fulfillmentType = fulfillmentType,
        activeTableContext = activeTableContext,
        coupons = coupons,
        appliedCouponCode = appliedCouponCode,
        priceQuote = priceQuote,
        isValidatingPromo = isValidatingPromo,
        promoValidationError = promoValidationError,
        onBack = onBack,
        onBrowseMenus = onBrowseMenus,
        onSetFulfillment = cartViewModel::setFulfillmentType,
        onClearTableContext = cartViewModel::clearTableOrderContext,
        onUpdateQuantity = cartViewModel::updateQuantity,
        onClearCart = cartViewModel::clearCart,
        onApplyCoupon = { code ->
            if (code.isNullOrBlank()) cartViewModel.applyCoupon(null)
            else cartViewModel.validateAndApplyPromoCode(code)
        },
        onProceedToCheckout = onProceedToCheckout
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartState: UiState<List<CartItem>>,
    fulfillmentType: FulfillmentType,
    activeTableContext: ActiveTableContext? = null,
    coupons: List<Coupon>,
    appliedCouponCode: String?,
    priceQuote: PriceQuote,
    isValidatingPromo: Boolean = false,
    promoValidationError: String? = null,
    onBack: () -> Unit,
    onBrowseMenus: () -> Unit,
    onSetFulfillment: (FulfillmentType) -> Unit,
    onClearTableContext: () -> Unit = {},
    onUpdateQuantity: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onApplyCoupon: (String?) -> Unit,
    onProceedToCheckout: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your Cart") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (cartItems.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear cart")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (cartItems.isNotEmpty()) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Subtotal: ${formatCurrency(priceQuote.subtotal)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("cart_subtotal_text")
                                )
                                Text(
                                    text = "Total: ${formatCurrency(priceQuote.grandTotal)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = onProceedToCheckout,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("proceed_to_checkout_button")
                            ) {
                                Text(
                                    text = "Proceed to Checkout",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingBag,
                    title = "Your cart is empty",
                    subtitle = "Explore curated restaurants and add your favorite dishes to start ordering.",
                    actionLabel = "Browse Restaurants",
                    onAction = onBrowseMenus
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Restaurant Header & Fulfillment Mode
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Ordering from ${cartItems.first().restaurantName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FulfillmentType.entries.forEach { mode ->
                                    val icon = when (mode) {
                                        FulfillmentType.DELIVERY -> Icons.Rounded.DeliveryDining
                                        FulfillmentType.TAKEAWAY -> Icons.Rounded.Storefront
                                        FulfillmentType.DINE_IN -> Icons.Rounded.TableRestaurant
                                    }
                                    FilterChip(
                                        selected = fulfillmentType == mode,
                                        onClick = { onSetFulfillment(mode) },
                                        leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                            if (activeTableContext != null && fulfillmentType == FulfillmentType.DINE_IN) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "QR Table ${activeTableContext.tableCode} (${activeTableContext.seatingZone})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        TextButton(onClick = onClearTableContext) {
                                            Text("Change")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cart Items
                items(cartItems, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                DietaryBadge(item.dietaryTag)
                                Text(item.itemName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                val details = buildString {
                                    append(item.variantName)
                                    if (item.modifiersSummary.isNotBlank()) append(" + ${item.modifiersSummary}")
                                }
                                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!item.notes.isNullOrBlank()) {
                                    Text("Note: ${item.notes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(formatCurrency(item.lineTotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            QuantityStepper(
                                quantity = item.quantity,
                                onDecrement = { onUpdateQuantity(item.id, item.quantity - 1) },
                                onIncrement = { onUpdateQuantity(item.id, item.quantity + 1) }
                            )
                        }
                    }
                }

                // Coupon Apply Card
                item {
                    PromoCodeInput(
                        coupons = coupons,
                        appliedCouponCode = appliedCouponCode,
                        priceQuote = priceQuote,
                        isValidating = isValidatingPromo,
                        validationError = promoValidationError,
                        onApplyPromoCode = { code -> onApplyCoupon(code) },
                        onRemovePromoCode = { onApplyCoupon(null) }
                    )
                }

                // Bill Summary
                item {
                    PriceBreakdownCard(quote = priceQuote)
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear your cart?") },
            text = { Text("This will remove all items from your active cart.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearCart()
                    showClearDialog = false
                }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Keep Items") }
            }
        )
    }
}

@Composable
fun PromoCodeInput(
    coupons: List<Coupon>,
    appliedCouponCode: String?,
    priceQuote: PriceQuote,
    isValidating: Boolean = false,
    validationError: String? = null,
    onApplyPromoCode: (String) -> Unit,
    onRemovePromoCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promoInput by remember(appliedCouponCode) { mutableStateOf(appliedCouponCode ?: "") }
    val activeError = validationError ?: priceQuote.couponError
    val appliedCoupon = priceQuote.appliedCoupon

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("promo_code_input_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Promo Code & Promotions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promoInput,
                    onValueChange = { promoInput = it.uppercase() },
                    placeholder = { Text("Enter promo code (e.g. FEAST20)") },
                    singleLine = true,
                    enabled = !isValidating,
                    trailingIcon = {
                        if (promoInput.isNotEmpty() || appliedCoupon != null) {
                            IconButton(
                                onClick = {
                                    promoInput = ""
                                    onRemovePromoCode()
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear promo code")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("promo_code_input")
                )
                if (appliedCoupon != null && promoInput.equals(appliedCoupon.code, ignoreCase = true)) {
                    OutlinedButton(
                        onClick = {
                            promoInput = ""
                            onRemovePromoCode()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("remove_promo_button")
                    ) {
                        Text("Remove")
                    }
                } else {
                    Button(
                        onClick = { onApplyPromoCode(promoInput) },
                        enabled = !isValidating && promoInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("apply_promo_button")
                    ) {
                        if (isValidating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Apply")
                        }
                    }
                }
            }

            if (activeError != null) {
                Text(
                    text = activeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("promo_code_error")
                )
            } else if (appliedCoupon != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = "${appliedCoupon.code} applied! Saving ${formatCurrency(priceQuote.discount)} on your total.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("promo_code_success")
                    )
                }
            }

            val activePromos = remember(coupons) { coupons.filter { it.active } }
            if (activePromos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activePromos.take(4).forEach { promo ->
                        FilterChip(
                            selected = appliedCoupon?.code == promo.code,
                            onClick = {
                                promoInput = promo.code
                                onApplyPromoCode(promo.code)
                            },
                            label = { Text(promo.code) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutPaymentScreen(
    fulfillmentType: FulfillmentType,
    activeTableContext: ActiveTableContext? = null,
    addresses: List<UserAddress>,
    selectedAddressId: String?,
    priceQuote: PriceQuote,
    coupons: List<Coupon> = emptyList(),
    appliedCouponCode: String? = null,
    isValidatingPromo: Boolean = false,
    promoValidationError: String? = null,
    isProcessingPayment: Boolean,
    onBack: () -> Unit,
    onSelectAddress: (String) -> Unit,
    onAddAddress: (String, String, String, String, String?, Boolean) -> Unit,
    onApplyPromoCode: (String) -> Unit = {},
    onRemovePromoCode: () -> Unit = {},
    onPlaceOrder: (PaymentMethod, String?, String?) -> Unit
) {
    var selectedPayment by remember { mutableStateOf(PaymentMethod.UPI) }
    var upiId by remember { mutableStateOf("diner@okicici") }
    var cardLast4 by remember { mutableStateOf("4242") }
    var selectedWallet by remember { mutableStateOf("Amazon Pay") }
    var instructions by remember(activeTableContext) {
        mutableStateOf(
            if (fulfillmentType == FulfillmentType.DINE_IN && activeTableContext != null) {
                "Table ${activeTableContext.tableCode} (${activeTableContext.seatingZone})"
            } else ""
        )
    }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var pendingOrderSubmit by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        pendingOrderSubmit?.invoke()
        pendingOrderSubmit = null
    }

    val activeAddress = remember(addresses, selectedAddressId) {
        addresses.firstOrNull { it.id == selectedAddressId }
            ?: addresses.firstOrNull { it.defaultAddress }
            ?: addresses.firstOrNull()
    }
    var fallbackAddressText by remember { mutableStateOf("42 Indiranagar 12th Main, Bengaluru 560038") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout & Payment") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isProcessingPayment) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Fulfillment Details
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                            Text(
                                text = when (fulfillmentType) {
                                    FulfillmentType.DELIVERY -> "Delivery Address"
                                    FulfillmentType.TAKEAWAY -> "Takeaway Pickup Details"
                                    FulfillmentType.DINE_IN -> "Dine-In Table Context"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (fulfillmentType == FulfillmentType.DELIVERY) {
                                TextButton(onClick = { showAddAddressDialog = true }) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Address")
                                }
                            }
                        }

                        if (fulfillmentType == FulfillmentType.DELIVERY) {
                            if (addresses.isNotEmpty()) {
                                addresses.forEach { addr ->
                                    AddressCard(
                                        address = addr,
                                        selected = activeAddress?.id == addr.id,
                                        onSelect = { onSelectAddress(addr.id) }
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = fallbackAddressText,
                                    onValueChange = { fallbackAddressText = it },
                                    label = { Text("Delivery Address") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            Text(
                                text = if (fulfillmentType == FulfillmentType.TAKEAWAY) {
                                    "Collect your freshly sealed order from the restaurant pickup counter."
                                } else {
                                    "Your dishes will be served directly to your table upon confirmation."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { if (it.length <= 200) instructions = it },
                            label = { Text("Order / Delivery Instructions (Optional)") },
                            placeholder = { Text("e.g., Leave at security desk, table #4") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Payment Method Selection
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Secure Payment Method",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        PaymentMethod.entries.forEach { method ->
                            val icon = when (method) {
                                PaymentMethod.UPI -> Icons.Rounded.QrCode2
                                PaymentMethod.CARD -> Icons.Rounded.CreditCard
                                PaymentMethod.WALLET -> Icons.Rounded.AccountBalanceWallet
                                PaymentMethod.CASH -> Icons.Rounded.Payments
                            }
                            val selected = selectedPayment == method
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPayment = method }
                                    .testTag("payment_method_${method.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = selected, onClick = { selectedPayment = method })
                                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(method.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (selected && method == PaymentMethod.UPI) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = upiId,
                                            onValueChange = { upiId = it },
                                            label = { Text("UPI ID / VPA") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else if (selected && method == PaymentMethod.CARD) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedTextField(
                                            value = cardLast4,
                                            onValueChange = { if (it.length <= 4) cardLast4 = it.filter { ch -> ch.isDigit() } },
                                            label = { Text("Tokenized Card Last 4 Digits (No PAN/CVV stored)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else if (selected && method == PaymentMethod.WALLET) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("Amazon Pay", "Paytm", "Mobikwik").forEach { wallet ->
                                                FilterChip(
                                                    selected = selectedWallet == wallet,
                                                    onClick = { selectedWallet = wallet },
                                                    label = { Text(wallet) }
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

            item {
                PromoCodeInput(
                    coupons = coupons,
                    appliedCouponCode = appliedCouponCode,
                    priceQuote = priceQuote,
                    isValidating = isValidatingPromo,
                    validationError = promoValidationError,
                    onApplyPromoCode = onApplyPromoCode,
                    onRemovePromoCode = onRemovePromoCode
                )
            }

            item {
                PriceBreakdownCard(quote = priceQuote)
            }

            item {
                Text(
                    text = "Policy: Full instant refund if cancelled before kitchen preparation begins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                val resolvedAddress = if (fulfillmentType == FulfillmentType.DELIVERY) {
                    activeAddress?.let { "${it.label}: ${it.addressLine}, ${it.city} - ${it.postalCode}" }
                        ?: fallbackAddressText
                } else null

                Button(
                    onClick = {
                        val submitAction = {
                            onPlaceOrder(selectedPayment, resolvedAddress, instructions.takeIf { it.isNotBlank() })
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            pendingOrderSubmit = submitAction
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            submitAction()
                        }
                    },
                    enabled = !isProcessingPayment && priceQuote.grandTotal > 0,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("confirm_pay_order_button")
                ) {
                    if (isProcessingPayment) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Verifying Payment...")
                    } else {
                        Text(
                            text = if (selectedPayment == PaymentMethod.CASH) {
                                "Place Order • ${formatCurrency(priceQuote.grandTotal)}"
                            } else {
                                "Pay ${formatCurrency(priceQuote.grandTotal)} Securely"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            onDismiss = { showAddAddressDialog = false },
            onSave = { label, line, city, pin, note ->
                onAddAddress(label, line, city, pin, note, true)
                showAddAddressDialog = false
            }
        )
    }
}

@Composable
fun AddAddressDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?) -> Unit
) {
    var label by remember { mutableStateOf("Home") }
    var addressLine by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var postalCode by remember { mutableStateOf("560038") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Delivery Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Work", "Other").forEach { tag ->
                        FilterChip(
                            selected = label == tag,
                            onClick = { label = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it },
                    label = { Text("House / Street / Landmark") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = postalCode,
                    onValueChange = { postalCode = it },
                    label = { Text("Postal Code") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Delivery Instructions (Optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (addressLine.trim().length >= 3 && city.isNotBlank() && postalCode.trim().length >= 3) {
                        onSave(label, addressLine, city, postalCode, note.takeIf { it.isNotBlank() })
                    }
                }
            ) {
                Text("Save Address")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun OrderConfirmationScreen(
    order: Order?,
    onTrackOrder: (String) -> Unit,
    onBackHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = SuccessContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Order confirmed",
                        tint = SuccessGreen,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Text(
                text = "Order Confirmed!",
                style = MaterialTheme.typography.headlineLarge
            )
            if (order != null) {
                Text(
                    text = "${order.orderNumber} • ${order.restaurantName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Estimated Arrival: ${order.etaMinutes} mins", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Payment: ${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.bodySmall)
                        Text("Ref: ${order.paymentReference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Total Paid: ${formatCurrency(order.grandTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Button(
                    onClick = { onTrackOrder(order.id) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("track_confirmed_order_button")
                ) {
                    Text("Track Live Status")
                }
            }
            OutlinedButton(
                onClick = onBackHome,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Back to Home")
            }
        }
    }
}
