package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DietaryTag(val label: String) {
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    VEGAN("Vegan");

    companion object {
        fun fromRaw(raw: String?): DietaryTag =
            entries.firstOrNull { it.name == raw } ?: VEG
    }
}

enum class SpicyLevel(val label: String) {
    MILD("Mild"),
    MEDIUM("Medium"),
    HOT("Spicy");

    companion object {
        fun fromRaw(raw: String?): SpicyLevel =
            entries.firstOrNull { it.name == raw } ?: MILD
    }
}

enum class FulfillmentType(val label: String) {
    DELIVERY("Delivery"),
    TAKEAWAY("Takeaway"),
    DINE_IN("Dine-In");

    companion object {
        fun fromRaw(raw: String?): FulfillmentType =
            entries.firstOrNull { it.name == raw } ?: DELIVERY
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    UPI("UPI Instant Pay", "GPay, PhonePe, Paytm or any UPI ID"),
    CARD("Credit / Debit Card", "Visa, Mastercard, RuPay (Tokenized)"),
    WALLET("Digital Wallets", "Amazon Pay, Paytm Wallet, Mobikwik"),
    CASH("Pay on Delivery / Venue", "Cash or QR at doorstep or table");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class OrderStatus(val label: String) {
    PLACED("Order Placed"),
    CONFIRMED("Confirmed"),
    ACCEPTED("Confirmed"),
    PREPARING("Preparing"),
    READY("Ready"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    PICKED_UP("Picked Up"),
    SERVED("Served"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    REJECTED("Rejected");

    val terminal: Boolean
        get() = this in setOf(DELIVERED, PICKED_UP, SERVED, COMPLETED, CANCELLED, REJECTED)

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class ReservationStatus(val label: String) {
    CONFIRMED("Confirmed"),
    CHECKED_IN("Checked In"),
    SEATED("Seated"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled"),
    NO_SHOW("No Show");

    companion object {
        fun fromRaw(raw: String?): ReservationStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class SeatingPreference(val label: String) {
    INDOOR("Indoor Dining"),
    ROOFTOP("Rooftop Patio"),
    BOOTH("Cozy Booth"),
    PRIVATE("Private Table");

    companion object {
        fun fromRaw(raw: String?): SeatingPreference =
            entries.firstOrNull { it.name == raw } ?: INDOOR
    }
}

enum class TableAvailabilityStatus(val label: String) {
    AVAILABLE("Available"),
    BOOKED("Booked"),
    OCCUPIED("Occupied");

    companion object {
        fun fromRaw(raw: String?): TableAvailabilityStatus =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: AVAILABLE
    }
}

enum class NotificationCategory(val label: String) {
    ORDER("Order"),
    RESERVATION("Reservation"),
    PROMO("Offer"),
    PAYMENT("Payment");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: ORDER
    }
}

@Keep
@IgnoreExtraProperties
data class MenuOption(
    val name: String = "",
    val priceDelta: Double = 0.0,
    val groupName: String = "",
    val required: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Restaurant(
    @DocumentId val id: String = "",
    val name: String = "",
    val tagline: String = "",
    val cuisines: List<String> = emptyList(),
    val rating: Double = 4.5,
    val reviewCount: Int = 0,
    val deliveryTimeMins: Int = 30,
    val priceForTwo: Int = 900,
    val minOrderAmount: Int = 199,
    val imageKey: String = "hero_feast",
    val branchName: String = "",
    val branchAddress: String = "",
    val openingHours: String = "11:00 AM - 11:00 PM",
    val status: String = "ACTIVE",
    val supportsDelivery: Boolean = true,
    val supportsTakeaway: Boolean = true,
    val supportsDineIn: Boolean = true,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
    @DocumentId val id: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val category: String = "",
    val name: String = "",
    val description: String = "",
    val basePrice: Double = 0.0,
    val dietaryTag: String = "VEG",
    val spicyLevel: String = "MILD",
    val prepMinutes: Int = 20,
    val imageKey: String = "curry_biryani",
    val available: Boolean = true,
    val popular: Boolean = false,
    val variants: List<MenuOption> = emptyList(),
    val modifiers: List<MenuOption> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val menuItemId: String = "",
    val itemName: String = "",
    val imageKey: String = "curry_biryani",
    val dietaryTag: String = "VEG",
    val unitPrice: Double = 0.0,
    val variantName: String = "Regular",
    val modifiersSummary: String = "",
    val modifierDelta: Double = 0.0,
    val quantity: Int = 1,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lineUnitTotal: Double get() = unitPrice + modifierDelta
    val lineTotal: Double get() = lineUnitTotal * quantity
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val minOrder: Double = 0.0,
    val restaurantId: String = "",
    val active: Boolean = true,
    val validUntilLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val menuItemId: String = "",
    val name: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0,
    val variantName: String = "",
    val modifiersSummary: String = "",
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String? = null,
    val restaurantId: String = "",
    val restaurantName: String = "",
    val fulfillmentType: String = "DELIVERY",
    val status: String = "PLACED",
    val paymentMethod: String = "UPI",
    val paymentStatus: String = "SUCCEEDED",
    val paymentReference: String = "",
    val deliveryAddress: String? = null,
    val instructions: String? = null,
    val couponCode: String? = null,
    val subtotal: Double = 0.0,
    val discountTotal: Double = 0.0,
    val taxTotal: Double = 0.0,
    val feeTotal: Double = 0.0,
    val grandTotal: Double = 0.0,
    val etaMinutes: Int = 30,
    val items: List<OrderLineItem> = emptyList(),
    val cancellationReason: String? = null,
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reservation(
    @DocumentId val id: String = "",
    val reservationCode: String = "",
    val userId: String = "",
    val customerName: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val branchAddress: String = "",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val partySize: Int = 2,
    val seatingPreference: String = "INDOOR",
    val tableCode: String = "",
    val specialRequests: String? = null,
    val status: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val orderId: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val promoOptIn: Boolean = true,
    val orderAlertsOptIn: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val addressLine: String = "",
    val city: String = "",
    val postalCode: String = "",
    val instructions: String? = null,
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "RESTAURANT",
    val targetId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val imageKey: String = "hero_feast",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "ORDER",
    val title: String = "",
    val body: String = "",
    val referenceId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PriceQuote(
    val subtotal: Double,
    val discount: Double,
    val tax: Double,
    val deliveryFee: Double,
    val packagingFee: Double,
    val platformFee: Double,
    val grandTotal: Double,
    val appliedCoupon: Coupon?,
    val couponError: String? = null
)

@Keep
@IgnoreExtraProperties
data class DiningTable(
    @DocumentId val id: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val tableCode: String = "",
    val zone: String = "INDOOR",
    val capacity: Int = 4,
    val status: String = "AVAILABLE",
    val gridRow: Int = 0,
    val gridCol: Int = 0,
    val currentReservationCode: String? = null,
    val currentGuestName: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
