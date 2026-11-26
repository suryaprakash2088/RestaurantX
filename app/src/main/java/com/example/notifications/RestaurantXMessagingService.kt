package com.example.notifications

import android.util.Log
import com.example.R
import com.example.data.firebase.RestaurantXRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class RestaurantXMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM token received")
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) return

        serviceScope.launch {
            runCatching {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RestaurantXRepository(db).saveFcmToken(uid, token)
            }.onFailure { error ->
                Log.w(TAG, "Unable to persist refreshed FCM token", error)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.ensureChannels(applicationContext)

        val data = message.data
        val orderId = data["orderId"] ?: data["referenceId"]
        val orderNumber = data["orderNumber"]
        val category = data["category"] ?: "ORDER"

        val title = message.notification?.title
            ?: data["title"]
            ?: if (orderNumber != null) "Order $orderNumber Update" else "RestaurantX Order Update"
        val body = message.notification?.body
            ?: data["body"]
            ?: "Your order status has been updated. Tap to view live progress."

        val channelId = if (category == "PROMO") {
            NotificationHelper.CHANNEL_PROMOTIONS
        } else {
            NotificationHelper.CHANNEL_ORDER_UPDATES
        }

        NotificationHelper.showOrderStatusNotification(
            context = applicationContext,
            orderId = orderId,
            orderNumber = orderNumber,
            title = title,
            body = body,
            channelId = channelId
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private companion object {
        const val TAG = "RestaurantXFCM"
    }
}
