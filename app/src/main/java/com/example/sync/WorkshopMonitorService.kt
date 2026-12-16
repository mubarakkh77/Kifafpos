package com.example.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.util.KotNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WorkshopMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    @Volatile
    private var isForegroundPromoted = false

    override fun onCreate() {
        super.onCreate()
        promoteToForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val promoted = if (isForegroundPromoted) true else promoteToForeground()

        if (intent?.action == ACTION_STOP) {
            BackgroundAlertEngine.setMonitorEnabled(applicationContext, false)
            WorkshopAlarmScheduler.cancel(applicationContext)
            pollJob?.cancel()
            runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            isForegroundPromoted = false
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (!BackgroundAlertEngine.isMonitorEnabled(applicationContext) || !promoted) {
            if (promoted) {
                runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
                isForegroundPromoted = false
            }
            stopSelf(startId)
            return START_NOT_STICKY
        }

        startPollingLoopIfNeeded()
        return START_STICKY
    }

    private fun promoteToForeground(): Boolean {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        val primary = runCatching {
            val notification = KotNotificationHelper.buildMonitorNotification(applicationContext)
            ServiceCompat.startForeground(
                this,
                KotNotificationHelper.MONITOR_NOTIFICATION_ID,
                notification,
                type
            )
            true
        }.getOrDefault(false)
        if (primary) {
            isForegroundPromoted = true
            return true
        }

        val appCtx = applicationContext
        val fallback = runCatching {
            KotNotificationHelper.ensureChannel(appCtx)
            val minimal = NotificationCompat.Builder(appCtx, KotNotificationHelper.CHANNEL_MONITOR_ID)
                .setSmallIcon(R.drawable.ic_stat_kifaf)
                .setContentTitle("KIFAF Alerts")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .build()
            ServiceCompat.startForeground(
                this,
                KotNotificationHelper.MONITOR_NOTIFICATION_ID,
                minimal,
                type
            )
            true
        }.getOrDefault(false)
        isForegroundPromoted = fallback
        return fallback
    }

    private fun startPollingLoopIfNeeded() {
        if (pollJob?.isActive == true) return
        pollJob = serviceScope.launch {
            while (isActive && BackgroundAlertEngine.isMonitorEnabled(applicationContext)) {
                runCatching {
                    BackgroundAlertEngine.runBackgroundSyncAndAlert(
                        context = applicationContext,
                        includeBackupPush = false,
                        playInProcessAudio = true
                    )
                }
                delay(15_000L)
            }
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        lastTimeoutAtMillis = System.currentTimeMillis()
        pollJob?.cancel()
        WorkshopAlarmScheduler.scheduleNextCheck(applicationContext, 15_000L)
        WorkshopSyncWorker.enqueueImmediate(applicationContext)
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        isForegroundPromoted = false
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (BackgroundAlertEngine.isMonitorEnabled(applicationContext)) {
            WorkshopAlarmScheduler.scheduleNextCheck(applicationContext, 10_000L)
            WorkshopSyncWorker.enqueueImmediate(applicationContext)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        if (BackgroundAlertEngine.isMonitorEnabled(applicationContext)) {
            WorkshopAlarmScheduler.scheduleNextCheck(applicationContext, 15_000L)
        }
        pollJob?.cancel()
        serviceScope.cancel()
        isForegroundPromoted = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.sync.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.example.sync.ACTION_STOP_MONITOR"

        @Volatile
        private var lastTimeoutAtMillis: Long = 0L

        fun startIfEnabled(context: Context, allowForegroundService: Boolean = false) {
            val appCtx = context.applicationContext
            runCatching { WorkshopSyncWorker.schedulePeriodic(appCtx) }
            if (!BackgroundAlertEngine.isMonitorEnabled(appCtx)) return
            runCatching { WorkshopAlarmScheduler.scheduleNextCheck(appCtx) }

            // Avoid ForegroundServiceDidNotStartInTimeException or Android 15+ dataSync quota
            // crashes on newer Android ROMs; WorkManager + AlarmManager continue syncing reliably.
            if (!allowForegroundService ||
                !KotNotificationHelper.hasPostNotifPermission(appCtx) ||
                !androidx.core.app.NotificationManagerCompat.from(appCtx).areNotificationsEnabled()
            ) {
                return
            }

            if (Build.VERSION.SDK_INT >= 35 &&
                lastTimeoutAtMillis > 0L &&
                System.currentTimeMillis() - lastTimeoutAtMillis < 60_000L
            ) {
                return
            }

            runCatching {
                val intent = Intent(appCtx, WorkshopMonitorService::class.java).apply {
                    action = ACTION_START
                }
                appCtx.startService(intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            WorkshopAlarmScheduler.cancel(appCtx)
            runCatching {
                appCtx.stopService(Intent(appCtx, WorkshopMonitorService::class.java))
            }
        }
    }
}
