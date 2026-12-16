package com.example.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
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

    override fun onCreate() {
        super.onCreate()
        promoteToForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            BackgroundAlertEngine.setMonitorEnabled(applicationContext, false)
            WorkshopAlarmScheduler.cancel(applicationContext)
            pollJob?.cancel()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (!BackgroundAlertEngine.isMonitorEnabled(applicationContext)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        promoteToForeground()
        startPollingLoopIfNeeded()
        return START_STICKY
    }

    private fun promoteToForeground() {
        val notification = KotNotificationHelper.buildMonitorNotification(applicationContext)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                KotNotificationHelper.MONITOR_NOTIFICATION_ID,
                notification,
                type
            )
        }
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
        pollJob?.cancel()
        WorkshopAlarmScheduler.scheduleNextCheck(applicationContext, 15_000L)
        WorkshopSyncWorker.enqueueImmediate(applicationContext)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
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
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.sync.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.example.sync.ACTION_STOP_MONITOR"

        fun startIfEnabled(context: Context) {
            val appCtx = context.applicationContext
            WorkshopSyncWorker.schedulePeriodic(appCtx)
            if (!BackgroundAlertEngine.isMonitorEnabled(appCtx)) return
            WorkshopAlarmScheduler.scheduleNextCheck(appCtx)
            runCatching {
                val intent = Intent(appCtx, WorkshopMonitorService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(appCtx, intent)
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
