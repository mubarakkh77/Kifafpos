package com.example.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.util.KotNotificationHelper

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val appCtx = context.applicationContext
            KotNotificationHelper.ensureChannel(appCtx)
            WorkshopSyncWorker.schedulePeriodic(appCtx)
            WorkshopSyncWorker.enqueueImmediate(appCtx)
            if (BackgroundAlertEngine.isMonitorEnabled(appCtx)) {
                WorkshopAlarmScheduler.scheduleNextCheck(appCtx, 15_000L)
            }
        }
    }
}
