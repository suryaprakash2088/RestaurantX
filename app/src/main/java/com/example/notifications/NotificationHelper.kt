package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.OrderStatus

object NotificationHelper {
    const val CHANNEL_ORDER_UPDATES = "order_status_updates"
    const val CHANNEL_PROMOTIONS = "promotions_alerts"
    const val EXTRA_ORDER_ID = "extra_order_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val orderChannel = NotificationChannel(
            CHANNEL_ORDER_UPDATES,
            "Live Order Status Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Real-time notifications when your order status changes"
            enableVibration(true)
        }

        val promoChannel = NotificationChannel(
            CHANNEL_PROMOTIONS,
            "Offers & Dining Promotions",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Curated dining offers and promotional discounts"
        }

        manager.createNotificationChannel(orderChannel)
        manager.createNotificationChannel(promoChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showOrderStatusNotification(
        context: Context,
        orderId: String?,
        orderNumber: String?,
        title: String,
        body: String,
        channelId: String = CHANNEL_ORDER_UPDATES
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!orderId.isNullOrBlank()) {
                putExtra(EXTRA_ORDER_ID, orderId)
            }
        }
        val requestCode = (orderId ?: orderNumber ?: title).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_dining)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        } catch (_: SecurityException) {
            // Ignored gracefully if permission was revoked concurrently
        }
    }

    fun statusHeadlineAndMessage(
        orderNumber: String,
        restaurantName: String,
        status: OrderStatus,
        etaMinutes: Int
    ): Pair<String, String> {
        val title = "Order $orderNumber: ${status.label}"
        val body = when (status) {
            OrderStatus.CONFIRMED, OrderStatus.ACCEPTED ->
                "$restaurantName confirmed your order. Est. $etaMinutes mins."
            OrderStatus.PREPARING ->
                "Chef has started preparing your dishes at $restaurantName."
            OrderStatus.READY ->
                "Your order from $restaurantName is packed and ready!"
            OrderStatus.OUT_FOR_DELIVERY ->
                "Your order is out for delivery and arriving soon."
            OrderStatus.DELIVERED, OrderStatus.PICKED_UP, OrderStatus.SERVED, OrderStatus.COMPLETED ->
                "Your order is ${status.label.lowercase()}! Tap to rate your meal."
            OrderStatus.CANCELLED, OrderStatus.REJECTED ->
                "Your order at $restaurantName was ${status.label.lowercase()}."
            OrderStatus.PLACED ->
                "$restaurantName received your order ($orderNumber)."
        }
        return title to body
    }
}
