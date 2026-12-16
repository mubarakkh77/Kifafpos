package com.example.sync

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WorkshopAlarmScheduler {
    private const val REQUEST_CODE = 8841
    const val DEFAULT_INTERVAL_MS = 45_000L

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context.applicationContext, WorkshopAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context.applicationContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleNextCheck(context: Context, delayMs: Long = DEFAULT_INTERVAL_MS) {
        if (!BackgroundAlertEngine.isMonitorEnabled(context)) return
        val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + delayMs.coerceAtLeast(10_000L)
        val pi = buildPendingIntent(context)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                mgr.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    fun cancel(context: Context) {
        val mgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { mgr.cancel(buildPendingIntent(context)) }
    }
}

class WorkshopAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        if (!BackgroundAlertEngine.isMonitorEnabled(appContext)) return

        val pendingResult = goAsync()
        val powerMgr = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            powerMgr?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kifaf:WorkshopSyncWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(20_000L)
            }
        }.getOrNull()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                BackgroundAlertEngine.runBackgroundSyncAndAlert(
                    context = appContext,
                    includeBackupPush = false,
                    playInProcessAudio = true
                )
            } catch (_: Throwable) {
            } finally {
                WorkshopAlarmScheduler.scheduleNextCheck(appContext, WorkshopAlarmScheduler.DEFAULT_INTERVAL_MS)
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
                runCatching { pendingResult.finish() }
            }
        }
    }
}
