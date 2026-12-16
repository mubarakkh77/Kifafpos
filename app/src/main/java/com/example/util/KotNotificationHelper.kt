package com.example.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.OrderEntity
import com.example.sync.WorkshopMonitorService

object KotNotificationHelper {
    private const val CHANNEL_KOT_ID = "kifaf_kot_orders_channel_v2"
    private const val CHANNEL_KOT_NAME = "Workshop Cutting Orders (KOT)"

    private const val CHANNEL_INTERCOM_ID = "kifaf_intercom_calls_channel_v2"
    private const val CHANNEL_INTERCOM_NAME = "Atelier Intercom Calls"

    const val CHANNEL_MONITOR_ID = "kifaf_bg_monitor_channel_v1"
    private const val CHANNEL_MONITOR_NAME = "Background Workshop Alert Monitor"
    const val MONITOR_NOTIFICATION_ID = 7701

    @Volatile
    private var cachedLogoBitmap: Bitmap? = null

    private fun brandLogoBitmap(context: Context): Bitmap? {
        cachedLogoBitmap?.let { return it }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.kifaf_brand_logo)
        }.getOrNull()?.also { cachedLogoBitmap = it }
    }

    fun hasPostNotifPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun postSafely(context: Context, notificationId: Int, notification: Notification): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = runCatching {
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        }.getOrNull() ?: return

        runCatching {
            if (mgr.getNotificationChannel(CHANNEL_KOT_ID) == null) {
                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val notifUri = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()
                val channel = NotificationChannel(
                    CHANNEL_KOT_ID,
                    CHANNEL_KOT_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Lock-screen & sound alerts when bespoke orders or due reminders arrive"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 350L, 150L, 350L)
                    enableLights(true)
                    setShowBadge(true)
                    if (notifUri != null) {
                        setSound(notifUri, audioAttrs)
                    }
                }
                mgr.createNotificationChannel(channel)
            }
        }

        runCatching {
            if (mgr.getNotificationChannel(CHANNEL_INTERCOM_ID) == null) {
                val ringAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val ringUri = runCatching {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }.getOrNull()
                val channel = NotificationChannel(
                    CHANNEL_INTERCOM_ID,
                    CHANNEL_INTERCOM_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Instant lock-screen calls between Salesman and Cutting Master"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 450L, 180L, 450L, 180L, 450L)
                    enableLights(true)
                    setShowBadge(true)
                    if (ringUri != null) {
                        setSound(ringUri, ringAttrs)
                    }
                }
                mgr.createNotificationChannel(channel)
            }
        }

        runCatching {
            if (mgr.getNotificationChannel(CHANNEL_MONITOR_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_MONITOR_ID,
                    CHANNEL_MONITOR_NAME,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps KIFAF lock-screen & closed-app KOT/Intercom alerts active"
                    lockscreenVisibility = Notification.VISIBILITY_SECRET
                    setShowBadge(false)
                    setSound(null, null)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun buildMonitorNotification(context: Context): Notification {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            MONITOR_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, WorkshopMonitorService::class.java).apply {
            action = WorkshopMonitorService.ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            context,
            MONITOR_NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_MONITOR_ID)
            .setSmallIcon(R.drawable.ic_stat_kifaf)
            .setContentTitle("KIFAF Alerts Active (Lock Screen Ready)")
            .setContentText("Listening for new KOT orders, due alerts & intercom calls")
            .setColor(0xFFC59B27.toInt())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(R.drawable.ic_stat_kifaf, "Pause Alerts", stopPending)
            .build()
    }

    fun showNewOrderNotification(context: Context, order: OrderEntity, piecesCount: Int) {
        if (!hasPostNotifPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("KOT_${order.invoiceNo}").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "New Cutting Order #${order.invoiceNo}"
        val body = "${order.customerName} • $piecesCount piece(s) • Due ${order.deliveryDate.ifBlank { "-" }}"

        val notification = NotificationCompat.Builder(context, CHANNEL_KOT_ID)
            .setSmallIcon(R.drawable.ic_stat_kifaf)
            .setLargeIcon(brandLogoBitmap(context))
            .setColor(0xFFC59B27.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\nStylist: ${order.staff}"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(
            context = context,
            notificationId = ("KOT_${order.invoiceNo}").hashCode(),
            notification = notification
        )
    }

    fun showDueDateNotification(context: Context, dueInfo: OrderDueInfo) {
        if (!hasPostNotifPermission(context)) return
        ensureChannel(context)

        val order = dueInfo.order
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("DUE_${order.invoiceNo}").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dayLabel = when {
            dueInfo.daysRemaining < 0 -> "OVERDUE (${dueInfo.formattedDueDate})"
            dueInfo.daysRemaining == 0 -> "DUE TODAY (${dueInfo.formattedDueDate})"
            dueInfo.daysRemaining == 1 -> "Due Tomorrow (${dueInfo.formattedDueDate})"
            else -> "Due in ${dueInfo.daysRemaining} Days (${dueInfo.formattedDueDate})"
        }
        val title = "Due Date Alert! #${order.invoiceNo} • $dayLabel"
        val body = "${order.customerName} (${order.status}) — Delivery Date Reached / Near Due"

        val notification = NotificationCompat.Builder(context, CHANNEL_KOT_ID)
            .setSmallIcon(R.drawable.ic_stat_kifaf)
            .setLargeIcon(brandLogoBitmap(context))
            .setColor(0xFFC59B27.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$body\nMobile: ${order.mobile} • Stylist: ${order.staff}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(
            context = context,
            notificationId = ("DUE_${order.invoiceNo}").hashCode(),
            notification = notification
        )
    }

    fun showIntercomNotification(
        context: Context,
        callId: String,
        senderName: String,
        targetName: String,
        message: String,
        orderRef: String
    ) {
        if (!hasPostNotifPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("IC_$callId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "Intercom Call: $senderName → $targetName"
        val body = buildString {
            append(message)
            if (orderRef.isNotBlank()) append(" (Order #$orderRef)")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_INTERCOM_ID)
            .setSmallIcon(R.drawable.ic_stat_kifaf)
            .setLargeIcon(brandLogoBitmap(context))
            .setColor(0xFFC59B27.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(
            context = context,
            notificationId = ("IC_$callId").hashCode(),
            notification = notification
        )
    }

    fun showTestLockScreenNotification(context: Context): Boolean {
        if (!hasPostNotifPermission(context)) return false
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9091,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_KOT_ID)
            .setSmallIcon(R.drawable.ic_stat_kifaf)
            .setLargeIcon(brandLogoBitmap(context))
            .setColor(0xFFC59B27.toInt())
            .setContentTitle("KIFAF Lock-Screen Bell Active")
            .setContentText("New KOT orders, due reminders & intercom calls will ring even when locked or closed.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        return postSafely(
            context = context,
            notificationId = 9091,
            notification = notification
        )
    }
}
