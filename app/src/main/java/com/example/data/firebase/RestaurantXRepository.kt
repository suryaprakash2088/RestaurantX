package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.CartItem
import com.example.domain.model.Coupon
import com.example.domain.model.DiningTable
import com.example.domain.model.FavoriteItem
import com.example.domain.model.FulfillmentType
import com.example.domain.model.MenuItem
import com.example.domain.model.MenuOption
import com.example.domain.model.NotificationItem
import com.example.domain.model.Order
import com.example.domain.model.OrderLineItem
import com.example.domain.model.PaymentMethod
import com.example.domain.model.Reservation
import com.example.domain.model.Restaurant
import com.example.domain.model.Review
import com.example.domain.model.SeatingPreference
import com.example.domain.model.UserAddress
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RestaurantXRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "suryaprakash2088@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        op: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- Admin Role Resolution ---
    suspend fun checkIsAdmin(userId: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.uid != userId) return false
        if (currentUser.isEmailVerified && currentUser.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    // --- User Profile Initialization ---
    suspend fun ensureUserInitialized(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val user = auth.currentUser ?: error("Missing user")
            val profileRef = db.collection("users").document(uid)
            val snap = profileRef.get().await()
            if (!snap.exists()) {
                val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80)
                    ?: user.email?.substringBefore("@")?.take(80)
                    ?: "Guest Diner"
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to displayName,
                    "email" to user.email?.take(120),
                    "phone" to user.phoneNumber?.take(20),
                    "promoOptIn" to true,
                    "orderAlertsOptIn" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                profileRef.set(payload).await()

                // Add a welcome notification in user's inbox
                val welcomeNotifId = "welcome_${uid.take(12)}"
                val notifPayload = mapOf(
                    "userId" to uid,
                    "category" to "PROMO",
                    "title" to "Welcome to RestaurantX",
                    "body" to "Use code FEAST20 for 20% off orders above ₹499 across partner kitchens.",
                    "referenceId" to "coupon_feast20",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid)
                    .collection("notifications").document(welcomeNotifId)
                    .set(notifPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Public Catalog Observations (Auth-Gated) ---
    fun observeRestaurants(userId: String): Flow<List<Restaurant>> = flow {
        requireUserId()
        emitAll(
            db.collection("restaurants")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { StarterCatalog.restaurants }
                }
                .logFirestoreErrors(OperationType.LIST, "restaurants", userId)
        )
    }

    fun observeMenuItems(userId: String): Flow<List<MenuItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("menu_items")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { StarterCatalog.menuItems }
                }
                .logFirestoreErrors(OperationType.LIST, "menu_items", userId)
        )
    }

    fun observeCoupons(userId: String): Flow<List<Coupon>> = flow {
        requireUserId()
        emitAll(
            db.collection("Promotions")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { StarterCatalog.coupons }
                }
                .logFirestoreErrors(OperationType.LIST, "Promotions", userId)
        )
    }

    suspend fun validatePromoCode(userId: String, rawCode: String): Result<Coupon?> {
        val path = "Promotions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val normalizedCode = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(24)
            require(normalizedCode.isNotEmpty()) { "Please enter a promo code" }

            val promoSnap = db.collection("Promotions")
                .whereEqualTo("code", normalizedCode)
                .get()
                .await()
            val matchedPromo = promoSnap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
            if (matchedPromo != null) {
                return Result.success(matchedPromo)
            }

            // Check if Promotions collection has already been seeded; if empty, check starter coupons
            val anyPromoSnap = db.collection("Promotions").limit(1).get().await()
            if (anyPromoSnap.isEmpty) {
                val legacySnap = db.collection("coupons")
                    .whereEqualTo("code", normalizedCode)
                    .get()
                    .await()
                val legacyMatch = legacySnap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
                if (legacyMatch != null) {
                    return Result.success(legacyMatch)
                }
                val starterMatch = StarterCatalog.coupons.firstOrNull {
                    it.code.equals(normalizedCode, ignoreCase = true)
                }
                return Result.success(starterMatch)
            }

            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeDiningTables(userId: String): Flow<List<DiningTable>> = flow {
        requireUserId()
        emitAll(
            db.collection("dining_tables")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(DiningTable::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    list.ifEmpty { StarterCatalog.diningTables }
                }
                .logFirestoreErrors(OperationType.LIST, "dining_tables", userId)
        )
    }

    fun observeReviews(userId: String): Flow<List<Review>> = flow {
        requireUserId()
        emitAll(
            db.collection("reviews")
                .snapshots()
                .map { snap -> snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "reviews", userId)
        )
    }

    // --- User Scoped Observations ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, "users/$uid", uid)
        )
    }

    fun observeAddresses(userId: String): Flow<List<UserAddress>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid).collection("addresses")
                .snapshots()
                .map { snap -> snap.toObjects(UserAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/addresses", uid)
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap -> snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/cart", uid)
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap -> snap.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/favorites", uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/notifications", uid)
        )
    }

    fun observeCustomerOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("Orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "Orders", uid)
        )
    }

    fun observeOrderById(userId: String, orderId: String): Flow<Order?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        if (orderId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("Orders").document(orderId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.takeIf { it.userId == uid }
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, "Orders/$orderId", uid)
        )
    }

    fun observeCustomerReservations(userId: String): Flow<List<Reservation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("Reservations")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "Reservations", uid)
        )
    }

    // --- Admin Observations ---
    fun observeAllOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("Orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "Orders", uid)
        )
    }

    fun observeAllReservations(userId: String): Flow<List<Reservation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("Reservations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "Reservations", uid)
        )
    }

    fun observeAllCustomers(userId: String): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }

    // --- Cart Mutations ---
    suspend fun addToCart(
        userId: String,
        menuItem: MenuItem,
        variant: MenuOption?,
        selectedModifiers: List<MenuOption>,
        quantity: Int,
        notes: String?,
        clearExistingBranchCart: Boolean = false
    ): Result<Unit> {
        var path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(quantity in 1..50) { "Quantity must be between 1 and 50" }

            val cartCollection = db.collection("users").document(uid).collection("cart")
            val existingDocs = cartCollection.get().await()
            val existingItems = existingDocs.toObjects(CartItem::class.java)

            if (clearExistingBranchCart && existingItems.isNotEmpty()) {
                val batch = db.batch()
                existingDocs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val variantName = (variant?.name ?: "Regular").take(60)
            val variantDelta = variant?.priceDelta ?: 0.0
            val modSummary = selectedModifiers.joinToString(", ") { it.name }.take(200)
            val modDelta = selectedModifiers.sumOf { it.priceDelta }
            val safeNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(160)

            val docRef = cartCollection.document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "restaurantId" to menuItem.restaurantId,
                "restaurantName" to menuItem.restaurantName.take(100),
                "menuItemId" to menuItem.id,
                "itemName" to menuItem.name.take(100),
                "imageKey" to menuItem.imageKey.take(80),
                "dietaryTag" to menuItem.dietaryTag,
                "unitPrice" to (menuItem.basePrice + variantDelta),
                "variantName" to variantName,
                "modifiersSummary" to modSummary,
                "modifierDelta" to modDelta,
                "quantity" to quantity,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, cartItemId: String, newQuantity: Int): Result<Unit> {
        val path = "users/$userId/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            if (newQuantity <= 0) {
                docRef.delete().await()
            } else {
                require(newQuantity <= 50) { "Max 50 per item" }
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docs = db.collection("users").document(uid).collection("cart").get().await()
            val batch = db.batch()
            docs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Orders & Checkout ---
    suspend fun placeOrder(
        userId: String,
        customerName: String,
        customerEmail: String?,
        cartItems: List<CartItem>,
        fulfillmentType: FulfillmentType,
        paymentMethod: PaymentMethod,
        deliveryAddress: String?,
        instructions: String?,
        couponCode: String?,
        subtotal: Double,
        discountTotal: Double,
        taxTotal: Double,
        feeTotal: Double,
        grandTotal: Double,
        etaMinutes: Int
    ): Result<Order> {
        var path = "Orders"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cartItems.isNotEmpty()) { "Cart is empty" }

            val first = cartItems.first()
            val orderDocRef = db.collection("Orders").document()
            path = orderDocRef.path
            val orderNumber = "RX-${(100000..999999).random()}"
            val paymentRef = "${paymentMethod.name}-${UUID.randomUUID().toString().take(8).uppercase()}"
            val paymentStatus = if (paymentMethod == PaymentMethod.CASH) "PENDING" else "SUCCEEDED"

            val lineMaps = cartItems.take(50).map { item ->
                mapOf(
                    "menuItemId" to item.menuItemId,
                    "name" to item.itemName,
                    "quantity" to item.quantity,
                    "unitPrice" to item.lineUnitTotal,
                    "lineTotal" to item.lineTotal,
                    "variantName" to item.variantName,
                    "modifiersSummary" to item.modifiersSummary,
                    "notes" to (item.notes ?: "")
                )
            }

            val orderPayload = mapOf(
                "orderNumber" to orderNumber,
                "userId" to uid,
                "customerName" to customerName.take(80).ifBlank { "Guest Diner" },
                "customerEmail" to customerEmail?.take(120),
                "restaurantId" to first.restaurantId,
                "restaurantName" to first.restaurantName.take(100),
                "fulfillmentType" to fulfillmentType.name,
                "status" to "PLACED",
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to paymentStatus,
                "paymentReference" to paymentRef,
                "deliveryAddress" to deliveryAddress?.trim()?.takeIf { it.isNotEmpty() }?.take(250),
                "instructions" to instructions?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "couponCode" to couponCode?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
                "subtotal" to subtotal,
                "discountTotal" to discountTotal,
                "taxTotal" to taxTotal,
                "feeTotal" to feeTotal,
                "grandTotal" to grandTotal,
                "etaMinutes" to etaMinutes.coerceIn(5, 180),
                "items" to lineMaps,
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            orderDocRef.set(orderPayload).await()

            // Clear cart
            val cartDocs = db.collection("users").document(uid).collection("cart").get().await()
            val batch = db.batch()
            cartDocs.documents.forEach { batch.delete(it.reference) }

            // Add order confirmation notification
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "category" to "ORDER",
                    "title" to "Order $orderNumber Placed",
                    "body" to "${first.restaurantName} received your ${fulfillmentType.label.lowercase()} order (₹${grandTotal.toInt()}).",
                    "referenceId" to orderDocRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            val createdOrder = Order(
                id = orderDocRef.id,
                orderNumber = orderNumber,
                userId = uid,
                customerName = customerName,
                customerEmail = customerEmail,
                restaurantId = first.restaurantId,
                restaurantName = first.restaurantName,
                fulfillmentType = fulfillmentType.name,
                status = "PLACED",
                paymentMethod = paymentMethod.name,
                paymentStatus = paymentStatus,
                paymentReference = paymentRef,
                deliveryAddress = deliveryAddress,
                instructions = instructions,
                couponCode = couponCode,
                subtotal = subtotal,
                discountTotal = discountTotal,
                taxTotal = taxTotal,
                feeTotal = feeTotal,
                grandTotal = grandTotal,
                etaMinutes = etaMinutes,
                items = cartItems.map {
                    OrderLineItem(
                        menuItemId = it.menuItemId,
                        name = it.itemName,
                        quantity = it.quantity,
                        unitPrice = it.lineUnitTotal,
                        lineTotal = it.lineTotal,
                        variantName = it.variantName,
                        modifiersSummary = it.modifiersSummary,
                        notes = it.notes ?: ""
                    )
                },
                reviewed = false
            )
            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(userId: String, order: Order, reason: String): Result<Unit> {
        val path = "Orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId && order.userId == uid)
            val newPaymentStatus = if (order.paymentStatus == "SUCCEEDED") "REFUNDED" else order.paymentStatus
            db.collection("Orders").document(order.id).update(
                mapOf(
                    "status" to "CANCELLED",
                    "paymentStatus" to newPaymentStatus,
                    "cancellationReason" to reason.take(200).ifBlank { "Cancelled by customer" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendUserNotification(
                targetUserId = uid,
                category = "ORDER",
                title = "Order ${order.orderNumber} Cancelled",
                body = if (newPaymentStatus == "REFUNDED") "Your refund has been initiated to your original payment method." else "Your order was cancelled as requested.",
                referenceId = order.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reorderItems(userId: String, order: Order): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cartCol = db.collection("users").document(uid).collection("cart")
            val existing = cartCol.get().await()
            val batch = db.batch()
            existing.documents.forEach { batch.delete(it.reference) }
            order.items.take(50).forEach { line ->
                val ref = cartCol.document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "restaurantId" to order.restaurantId,
                        "restaurantName" to order.restaurantName.take(100),
                        "menuItemId" to line.menuItemId,
                        "itemName" to line.name.take(100),
                        "imageKey" to "curry_biryani",
                        "dietaryTag" to "VEG",
                        "unitPrice" to line.unitPrice,
                        "variantName" to line.variantName.ifBlank { "Regular" }.take(60),
                        "modifiersSummary" to line.modifiersSummary.take(200),
                        "modifierDelta" to 0.0,
                        "quantity" to line.quantity.coerceIn(1, 50),
                        "notes" to line.notes.takeIf { it.isNotBlank() }?.take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        userId: String,
        authorName: String,
        order: Order,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            check(uid == userId && order.userId == uid)
            require(rating in 1..5) { "Rating must be 1 to 5" }
            val trimmedComment = comment.trim().take(500)
            require(trimmedComment.isNotEmpty()) { "Please enter a short review" }

            val reviewRef = db.collection("reviews").document()
            path = reviewRef.path
            val batch = db.batch()
            batch.set(
                reviewRef,
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.take(80).ifBlank { "Verified Diner" },
                    "restaurantId" to order.restaurantId,
                    "restaurantName" to order.restaurantName.take(100),
                    "orderId" to order.id,
                    "rating" to rating,
                    "comment" to trimmedComment,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("Orders").document(order.id),
                mapOf(
                    "reviewed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Reservations ---
    suspend fun createReservation(
        userId: String,
        customerName: String,
        restaurant: Restaurant,
        dateLabel: String,
        timeSlot: String,
        partySize: Int,
        seatingPreference: SeatingPreference,
        specialRequests: String?
    ): Result<Reservation> {
        var path = "Reservations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanDate = dateLabel.trim().take(30)
            val cleanSlot = timeSlot.trim().take(20)
            require(cleanDate.length >= 4) { "Please select a valid reservation date" }
            require(cleanSlot.length >= 3) { "Please select a valid reservation time" }
            require(partySize in 1..20) { "Party size must be between 1 and 20" }

            val docRef = db.collection("Reservations").document()
            path = docRef.path
            val code = "TBL-${(1000..9999).random()}"
            val tablePrefix = when (seatingPreference) {
                SeatingPreference.ROOFTOP -> "R"
                SeatingPreference.BOOTH -> "B"
                SeatingPreference.PRIVATE -> "P"
                SeatingPreference.INDOOR -> "T"
            }
            val tableCode = "$tablePrefix-${(1..18).random().toString().padStart(2, '0')}"
            val cleanReq = specialRequests?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            val payload = mapOf(
                "reservationCode" to code,
                "userId" to uid,
                "customerName" to customerName.take(80).ifBlank { "Guest Diner" },
                "restaurantId" to restaurant.id,
                "restaurantName" to restaurant.name.take(100),
                "branchAddress" to restaurant.branchAddress.take(200),
                "dateLabel" to cleanDate,
                "timeSlot" to cleanSlot,
                "partySize" to partySize,
                "seatingPreference" to seatingPreference.name,
                "tableCode" to tableCode,
                "specialRequests" to cleanReq,
                "status" to "CONFIRMED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            sendUserNotification(
                targetUserId = uid,
                category = "RESERVATION",
                title = "Table Confirmed at ${restaurant.name}",
                body = "$code for $partySize guests on $dateLabel at $timeSlot ($tableCode).",
                referenceId = docRef.id
            )

            Result.success(
                Reservation(
                    id = docRef.id,
                    reservationCode = code,
                    userId = uid,
                    customerName = customerName,
                    restaurantId = restaurant.id,
                    restaurantName = restaurant.name,
                    branchAddress = restaurant.branchAddress,
                    dateLabel = dateLabel,
                    timeSlot = timeSlot,
                    partySize = partySize,
                    seatingPreference = seatingPreference.name,
                    tableCode = tableCode,
                    specialRequests = cleanReq,
                    status = "CONFIRMED"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun modifyReservation(
        userId: String,
        reservation: Reservation,
        newDateLabel: String,
        newTimeSlot: String,
        newPartySize: Int,
        newSeating: SeatingPreference,
        newRequests: String?
    ): Result<Unit> {
        val path = "Reservations/${reservation.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId && reservation.userId == uid)
            val cleanDate = newDateLabel.trim().take(30)
            val cleanSlot = newTimeSlot.trim().take(20)
            require(cleanDate.length >= 4 && cleanSlot.length >= 3)
            require(newPartySize in 1..20)
            val cleanReq = newRequests?.trim()?.takeIf { it.isNotEmpty() }?.take(200)
            val updates = mutableMapOf<String, Any>(
                "dateLabel" to cleanDate,
                "timeSlot" to cleanSlot,
                "partySize" to newPartySize,
                "seatingPreference" to newSeating.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanReq != null) {
                updates["specialRequests"] = cleanReq
            }
            db.collection("Reservations").document(reservation.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelReservation(userId: String, reservation: Reservation): Result<Unit> {
        val path = "Reservations/${reservation.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId && reservation.userId == uid)
            db.collection("Reservations").document(reservation.id).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendUserNotification(
                targetUserId = uid,
                category = "RESERVATION",
                title = "Reservation ${reservation.reservationCode} Cancelled",
                body = "Your table booking at ${reservation.restaurantName} has been cancelled.",
                referenceId = reservation.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Profile, Addresses, Favorites, Notifications ---
    suspend fun updateProfile(
        userId: String,
        fullName: String,
        phone: String?,
        promoOptIn: Boolean,
        orderAlertsOptIn: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val trimmedName = fullName.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Name cannot be empty" }
            val updates = mutableMapOf<String, Any>(
                "fullName" to trimmedName,
                "promoOptIn" to promoOptIn,
                "orderAlertsOptIn" to orderAlertsOptIn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            phone?.trim()?.take(20)?.takeIf { it.isNotEmpty() }?.let { updates["phone"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAddress(
        userId: String,
        label: String,
        addressLine: String,
        city: String,
        postalCode: String,
        instructions: String?,
        makeDefault: Boolean
    ): Result<Unit> {
        var path = "users/$userId/addresses"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val addrCol = db.collection("users").document(uid).collection("addresses")
            if (makeDefault) {
                val existing = addrCol.get().await()
                val batch = db.batch()
                existing.documents.forEach { doc ->
                    batch.update(doc.reference, mapOf("defaultAddress" to false, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            val docRef = addrCol.document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "label" to label.trim().take(30).ifBlank { "Home" },
                "addressLine" to addressLine.trim().take(200),
                "city" to city.trim().take(60),
                "postalCode" to postalCode.trim().take(16),
                "instructions" to instructions?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "defaultAddress" to makeDefault,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val path = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        userId: String,
        targetType: String,
        targetId: String,
        title: String,
        subtitle: String,
        imageKey: String,
        currentlyFavoriteId: String?
    ): Result<Unit> {
        val favCol = db.collection("users").document(userId).collection("favorites")
        var path = "users/$userId/favorites"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (currentlyFavoriteId != null) {
                path = "users/$uid/favorites/$currentlyFavoriteId"
                favCol.document(currentlyFavoriteId).delete().await()
            } else {
                val docId = "${targetType.lowercase()}_$targetId".replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
                path = "users/$uid/favorites/$docId"
                favCol.document(docId).set(
                    mapOf(
                        "userId" to uid,
                        "targetType" to targetType,
                        "targetId" to targetId,
                        "title" to title.take(100),
                        "subtitle" to subtitle.take(120),
                        "imageKey" to imageKey.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendUserNotification(
        targetUserId: String,
        category: String,
        title: String,
        body: String,
        referenceId: String? = null
    ): Result<Unit> {
        var path = "users/$targetUserId/notifications"
        return try {
            requireUserId()
            val ref = db.collection("users").document(targetUserId).collection("notifications").document()
            path = ref.path
            val payload = mapOf(
                "userId" to targetUserId,
                "category" to category,
                "title" to title.take(100),
                "body" to body.take(300),
                "referenceId" to referenceId?.take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFcmToken(userId: String, token: String): Result<Unit> {
        val cleanToken = token.trim().take(512)
        if (cleanToken.length < 10) return Result.success(Unit)
        val tokenId = "fcm_${cleanToken.hashCode().toUInt()}"
        val path = "users/$userId/fcmTokens/$tokenId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid)
                .collection("fcmTokens").document(tokenId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "token" to cleanToken,
                        "platform" to "ANDROID",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "token" to cleanToken,
                        "platform" to "ANDROID",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin Operations ---
    suspend fun syncStarterCatalogToCloud(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            StarterCatalog.restaurants.forEach { r ->
                batch.set(
                    db.collection("restaurants").document(r.id),
                    mapOf(
                        "name" to r.name,
                        "tagline" to r.tagline,
                        "cuisines" to r.cuisines,
                        "rating" to r.rating,
                        "reviewCount" to r.reviewCount,
                        "deliveryTimeMins" to r.deliveryTimeMins,
                        "priceForTwo" to r.priceForTwo,
                        "minOrderAmount" to r.minOrderAmount,
                        "imageKey" to r.imageKey,
                        "branchName" to r.branchName,
                        "branchAddress" to r.branchAddress,
                        "openingHours" to r.openingHours,
                        "status" to r.status,
                        "supportsDelivery" to r.supportsDelivery,
                        "supportsTakeaway" to r.supportsTakeaway,
                        "supportsDineIn" to r.supportsDineIn,
                        "featured" to r.featured,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            StarterCatalog.menuItems.forEach { m ->
                batch.set(
                    db.collection("menu_items").document(m.id),
                    mapOf(
                        "restaurantId" to m.restaurantId,
                        "restaurantName" to m.restaurantName,
                        "category" to m.category,
                        "name" to m.name,
                        "description" to m.description,
                        "basePrice" to m.basePrice,
                        "dietaryTag" to m.dietaryTag,
                        "spicyLevel" to m.spicyLevel,
                        "prepMinutes" to m.prepMinutes,
                        "imageKey" to m.imageKey,
                        "available" to m.available,
                        "popular" to m.popular,
                        "variants" to m.variants.map { mapOf("name" to it.name, "priceDelta" to it.priceDelta, "groupName" to it.groupName, "required" to it.required) },
                        "modifiers" to m.modifiers.map { mapOf("name" to it.name, "priceDelta" to it.priceDelta, "groupName" to it.groupName, "required" to it.required) },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            StarterCatalog.coupons.forEach { c ->
                val promoMap = mapOf(
                    "code" to c.code,
                    "title" to c.title,
                    "description" to c.description,
                    "discountType" to c.discountType,
                    "discountValue" to c.discountValue,
                    "maxDiscount" to c.maxDiscount,
                    "minOrder" to c.minOrder,
                    "restaurantId" to c.restaurantId,
                    "active" to c.active,
                    "validUntilLabel" to c.validUntilLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("Promotions").document(c.id), promoMap)
                batch.set(db.collection("coupons").document(c.id), promoMap)
            }
            StarterCatalog.diningTables.forEach { t ->
                val tablePayload = mapOf(
                    "restaurantId" to t.restaurantId,
                    "restaurantName" to t.restaurantName,
                    "tableCode" to t.tableCode,
                    "zone" to t.zone,
                    "capacity" to t.capacity,
                    "status" to t.status,
                    "gridRow" to t.gridRow,
                    "gridCol" to t.gridCol,
                    "currentReservationCode" to t.currentReservationCode,
                    "currentGuestName" to t.currentGuestName,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(db.collection("dining_tables").document(t.id), tablePayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "restaurants")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(
        order: Order,
        newStatus: String,
        newEta: Int = order.etaMinutes,
        reason: String? = null
    ): Result<Unit> {
        val path = "Orders/${order.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "etaMinutes" to newEta.coerceIn(0, 240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == "REJECTED" || newStatus == "CANCELLED") {
                if (order.paymentStatus == "SUCCEEDED") {
                    updates["paymentStatus"] = "REFUNDED"
                }
                if (!reason.isNullOrBlank()) {
                    updates["cancellationReason"] = reason.take(200)
                }
            }
            db.collection("Orders").document(order.id).update(updates).await()

            sendUserNotification(
                targetUserId = order.userId,
                category = "ORDER",
                title = "Order ${order.orderNumber}: ${newStatus.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }}",
                body = when (newStatus) {
                    "CONFIRMED", "ACCEPTED" -> "${order.restaurantName} confirmed your order. Est. ${newEta} mins."
                    "PREPARING" -> "Chef has started preparing your dishes at ${order.restaurantName}."
                    "READY" -> "Your order is packed and ready!"
                    "OUT_FOR_DELIVERY" -> "Your order is out for delivery and arriving soon."
                    "DELIVERED", "COMPLETED", "PICKED_UP", "SERVED" -> "Enjoy your meal! Tap to rate your experience."
                    "REJECTED" -> "Order declined by restaurant${if (!reason.isNullOrBlank()) ": $reason" else "."}"
                    else -> "Status updated to $newStatus."
                },
                referenceId = order.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleMenuAvailability(item: MenuItem, available: Boolean): Result<Unit> {
        val path = "menu_items/${item.id}"
        return try {
            requireUserId()
            val docRef = db.collection("menu_items").document(item.id)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                // Materialize starter item into cloud if not yet synced
                syncStarterCatalogToCloud().getOrThrow()
                docRef.update(
                    mapOf(
                        "available" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAddMenuItem(
        restaurant: Restaurant,
        name: String,
        category: String,
        description: String,
        basePrice: Double,
        dietaryTag: String,
        spicyLevel: String,
        imageKey: String
    ): Result<Unit> {
        var path = "menu_items"
        return try {
            requireUserId()
            val docRef = db.collection("menu_items").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "restaurantId" to restaurant.id,
                    "restaurantName" to restaurant.name.take(100),
                    "category" to category.trim().take(50).ifBlank { "Chef Specials" },
                    "name" to name.trim().take(100),
                    "description" to description.trim().take(400),
                    "basePrice" to basePrice.coerceAtLeast(1.0),
                    "dietaryTag" to dietaryTag,
                    "spicyLevel" to spicyLevel,
                    "prepMinutes" to 20,
                    "imageKey" to imageKey,
                    "available" to true,
                    "popular" to true,
                    "variants" to listOf(mapOf("name" to "Regular", "priceDelta" to 0.0, "groupName" to "Portion", "required" to true)),
                    "modifiers" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReservationStatus(reservation: Reservation, newStatus: String): Result<Unit> {
        val path = "Reservations/${reservation.id}"
        return try {
            requireUserId()
            db.collection("Reservations").document(reservation.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Keep matching floor-map dining table in sync if present
            val mappedTableStatus = when (newStatus) {
                "CONFIRMED", "CHECKED_IN" -> "BOOKED"
                "SEATED" -> "OCCUPIED"
                "COMPLETED", "CANCELLED", "NO_SHOW" -> "AVAILABLE"
                else -> null
            }
            if (mappedTableStatus != null && reservation.tableCode.isNotBlank()) {
                val matchingTables = db.collection("dining_tables")
                    .whereEqualTo("restaurantId", reservation.restaurantId)
                    .get()
                    .await()
                    .toObjects(DiningTable::class.java)
                    .filter { it.tableCode.equals(reservation.tableCode, ignoreCase = true) }
                matchingTables.forEach { table ->
                    val tableUpdates = mutableMapOf<String, Any>(
                        "status" to mappedTableStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (mappedTableStatus == "AVAILABLE") {
                        tableUpdates["currentReservationCode"] = ""
                        tableUpdates["currentGuestName"] = ""
                    } else {
                        tableUpdates["currentReservationCode"] = reservation.reservationCode.take(30)
                        tableUpdates["currentGuestName"] = reservation.customerName.take(80)
                    }
                    db.collection("dining_tables").document(table.id).update(tableUpdates).await()
                }
            }

            sendUserNotification(
                targetUserId = reservation.userId,
                category = "RESERVATION",
                title = "Table ${reservation.reservationCode}: ${newStatus.replace("_", " ")}",
                body = "Your reservation at ${reservation.restaurantName} (${reservation.tableCode}) is now $newStatus.",
                referenceId = reservation.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateTableStatus(
        table: DiningTable,
        newStatus: String,
        guestName: String? = null,
        reservationCode: String? = null
    ): Result<Unit> {
        val path = "dining_tables/${table.id}"
        return try {
            requireUserId()
            require(newStatus in listOf("AVAILABLE", "BOOKED", "OCCUPIED")) { "Invalid table status" }
            val docRef = db.collection("dining_tables").document(table.id)
            val snap = docRef.get().await()
            val cleanGuest = if (newStatus == "AVAILABLE") "" else (guestName?.trim()?.take(80) ?: "")
            val cleanRes = if (newStatus == "AVAILABLE") "" else (reservationCode?.trim()?.take(30) ?: "")

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "status" to newStatus,
                        "currentGuestName" to cleanGuest,
                        "currentReservationCode" to cleanRes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "restaurantId" to table.restaurantId,
                        "restaurantName" to table.restaurantName.take(100),
                        "tableCode" to table.tableCode.take(30),
                        "zone" to table.zone,
                        "capacity" to table.capacity,
                        "status" to newStatus,
                        "gridRow" to table.gridRow,
                        "gridCol" to table.gridCol,
                        "currentGuestName" to cleanGuest,
                        "currentReservationCode" to cleanRes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCouponAndBroadcast(
        code: String,
        title: String,
        description: String,
        discountType: String,
        discountValue: Double,
        minOrder: Double,
        customers: List<UserProfile>
    ): Result<Unit> {
        var path = "Promotions"
        return try {
            requireUserId()
            val normalizedCode = code.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(24)
            require(normalizedCode.length >= 3) { "Coupon code must be at least 3 characters" }
            val docId = "coupon_${normalizedCode.lowercase()}"
            val promoRef = db.collection("Promotions").document(docId)
            path = promoRef.path
            val payload = mapOf(
                "code" to normalizedCode,
                "title" to title.trim().take(80),
                "description" to description.trim().take(200),
                "discountType" to discountType,
                "discountValue" to discountValue.coerceAtLeast(1.0),
                "maxDiscount" to if (discountType == "PERCENT") 250.0 else discountValue,
                "minOrder" to minOrder.coerceAtLeast(0.0),
                "restaurantId" to "",
                "active" to true,
                "validUntilLabel" to "Limited Time Offer",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            promoRef.set(payload).await()
            db.collection("coupons").document(docId).set(payload).await()

            // Send promo notification to opted-in customers
            customers.filter { it.promoOptIn && it.userId.isNotBlank() }.forEach { customer ->
                sendUserNotification(
                    targetUserId = customer.userId,
                    category = "PROMO",
                    title = "New Offer: $title",
                    body = "Use code $normalizedCode — $description",
                    referenceId = promoRef.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
