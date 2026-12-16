package com.example.sync

import android.content.Context
import com.example.cloud.DEFAULT_KIFAF_COMPANY_ID
import com.example.data.AppDatabase
import com.example.data.AtelierRepository
import com.example.data.CloudSyncService
import com.example.data.OrderEntity
import com.example.util.DueDateUtils
import com.example.util.IntercomCallDto
import com.example.util.IntercomManager
import com.example.util.KotNotificationHelper
import com.example.util.SoundAlertHelper
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackgroundCheckOutcome(
    val syncedOrders: Int = 0,
    val newKotCount: Int = 0,
    val newIntercomCount: Int = 0,
    val dueAlertCount: Int = 0
)

object BackgroundAlertEngine {
    private const val PREFS_NAME = "kifaf_bg_alert_prefs"
    private const val KEY_MONITOR_ENABLED = "bg_monitor_enabled"
    private const val KEY_SEEDED_BG = "bg_initial_seeded"
    private const val KEY_NOTIFIED_KOT = "notified_kot_invoices"
    private const val KEY_SEEN_INTERCOM = "seen_intercom_ids"
    private const val KEY_NOTIFIED_DUE = "notified_due_keys"
    private const val KEY_LAST_CHECK_MILLIS = "last_bg_check_millis"

    private val syncMutex = Mutex()
    private val prefsLock = Any()

    private fun scopeSuffix(companyId: String): String {
        val clean = companyId.trim().ifBlank { "default" }
        return clean.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    private fun scopedKey(base: String, companyId: String): String =
        "${base}_${scopeSuffix(companyId)}"

    private fun allowLegacyFallback(companyId: String): Boolean =
        companyId.trim() == DEFAULT_KIFAF_COMPANY_ID

    fun isMonitorEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_MONITOR_ENABLED, true)

    fun setMonitorEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MONITOR_ENABLED, enabled)
            .apply()
    }

    fun getLastCheckMillis(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK_MILLIS, 0L)

    fun isKotNotified(
        context: Context,
        invoiceNo: String,
        companyId: String = "default"
    ): Boolean {
        val norm = invoiceNo.trim().uppercase()
        if (norm.isEmpty()) return true
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(scopedKey(KEY_NOTIFIED_KOT, companyId), null)
                ?: (if (allowLegacyFallback(companyId)) prefs.getStringSet(KEY_NOTIFIED_KOT, emptySet()) else emptySet())
                ?: emptySet()
            return norm in set
        }
    }

    fun markKotNotified(
        context: Context,
        invoiceNos: Collection<String>,
        companyId: String = "default"
    ): List<String> {
        if (invoiceNos.isEmpty()) return emptyList()
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val k = scopedKey(KEY_NOTIFIED_KOT, companyId)
            val current = (prefs.getStringSet(k, null)
                ?: (if (allowLegacyFallback(companyId)) prefs.getStringSet(KEY_NOTIFIED_KOT, emptySet()) else emptySet())
                ?: emptySet()).toMutableList()
            val added = mutableListOf<String>()
            invoiceNos.forEach { raw ->
                val norm = raw.trim().uppercase()
                if (norm.isNotEmpty() && norm !in current) {
                    current.add(norm)
                    added.add(norm)
                }
            }
            if (added.isNotEmpty()) {
                val trimmed = if (current.size > 300) current.takeLast(300) else current
                prefs.edit().putStringSet(k, trimmed.toSet()).apply()
            }
            return added
        }
    }

    fun isIntercomSeen(
        context: Context,
        id: String,
        companyId: String = "default"
    ): Boolean {
        val clean = id.trim()
        if (clean.isEmpty()) return true
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val set = prefs.getStringSet(scopedKey(KEY_SEEN_INTERCOM, companyId), null)
                ?: (if (allowLegacyFallback(companyId)) prefs.getStringSet(KEY_SEEN_INTERCOM, emptySet()) else emptySet())
                ?: emptySet()
            return clean in set
        }
    }

    fun markIntercomSeen(
        context: Context,
        ids: Collection<String>,
        companyId: String = "default"
    ): List<String> {
        if (ids.isEmpty()) return emptyList()
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val k = scopedKey(KEY_SEEN_INTERCOM, companyId)
            val current = (prefs.getStringSet(k, null)
                ?: (if (allowLegacyFallback(companyId)) prefs.getStringSet(KEY_SEEN_INTERCOM, emptySet()) else emptySet())
                ?: emptySet()).toMutableList()
            val added = mutableListOf<String>()
            ids.forEach { raw ->
                val clean = raw.trim()
                if (clean.isNotEmpty() && clean !in current) {
                    current.add(clean)
                    added.add(clean)
                }
            }
            if (added.isNotEmpty()) {
                val trimmed = if (current.size > 250) current.takeLast(250) else current
                prefs.edit().putStringSet(k, trimmed.toSet()).apply()
            }
            return added
        }
    }

    fun markDueNotifiedToday(
        context: Context,
        invoiceNo: String,
        daysRemaining: Int,
        companyId: String = "default"
    ): Boolean {
        val dayStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val key = "${invoiceNo.trim().uppercase()}_${daysRemaining}_$dayStamp"
        synchronized(prefsLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val k = scopedKey(KEY_NOTIFIED_DUE, companyId)
            val current = (prefs.getStringSet(k, emptySet()) ?: emptySet())
                .filter { it.endsWith("_$dayStamp") }
                .toMutableSet()
            val isNew = current.add(key)
            if (isNew) {
                prefs.edit().putStringSet(k, current).apply()
            }
            return isNew
        }
    }

    fun matchesStaffTarget(call: IntercomCallDto, role: String, name: String): Boolean {
        if (call.targetRole == "all") return true
        if (role.isBlank() && name.isBlank()) return true
        return call.targetRole == role ||
            (call.targetRole == "front_desk" && role == "admin") ||
            (name.isNotBlank() && call.targetName.equals(name, ignoreCase = true))
    }

    suspend fun runBackgroundSyncAndAlert(
        context: Context,
        includeBackupPush: Boolean = false,
        playInProcessAudio: Boolean = true
    ): BackgroundCheckOutcome = syncMutex.withLock {
        val appContext = context.applicationContext
        val boundCompanyId = appContext.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE)
            .getString("bound_company_id", "").orEmpty().trim()
        if (boundCompanyId.isEmpty()) {
            return@withLock BackgroundCheckOutcome()
        }

        KotNotificationHelper.ensureChannel(appContext)

        val db = AppDatabase.getInstance(appContext)
        val dao = db.atelierDao()
        val repo = AtelierRepository(appContext, dao, CloudSyncService())
        val isDefaultKifaf = boundCompanyId == DEFAULT_KIFAF_COMPANY_ID
        if (isDefaultKifaf) {
            repo.ensureSeeded(isDefaultKifaf = true)
        }

        val shop = dao.getShopSettings()
        val staffList = dao.getStaffOnce()
        val activeStaff = staffList.firstOrNull { it.id == shop?.activeStaffId } ?: staffList.firstOrNull()
        val myRole = activeStaff?.role.orEmpty()
        val myName = activeStaff?.name.orEmpty()

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seededKey = scopedKey(KEY_SEEDED_BG, boundCompanyId)
        val alreadySeeded = if (prefs.contains(seededKey)) {
            prefs.getBoolean(seededKey, false)
        } else if (isDefaultKifaf) {
            prefs.getBoolean(KEY_SEEDED_BG, false)
        } else {
            false
        }
        val now = System.currentTimeMillis()

        var kotAlerts = 0
        var intercomAlerts = 0
        var syncedTotal = 0

        val webhookUrl = shop?.webhookUrl.orEmpty().trim()
        if (webhookUrl.isNotBlank()) {
            val res = repo.syncCloudOrders(
                webhookUrl = webhookUrl,
                pushLocalBackup = includeBackupPush,
                companyId = boundCompanyId
            )
            res.onSuccess { outcome ->
                syncedTotal = outcome.totalOrders

                val candidateKots = outcome.newActiveOrders.filter { order ->
                    !isKotNotified(appContext, order.invoiceNo, boundCompanyId) &&
                        (alreadySeeded || now - order.createdAtMillis <= 12L * 3600_000L)
                }
                if (candidateKots.isNotEmpty()) {
                    markKotNotified(appContext, candidateKots.map { it.invoiceNo }, boundCompanyId)
                    val latest = candidateKots.first()
                    val pieces = repo.parseAbayas(latest.abayasJson).size.coerceAtLeast(1)
                    KotNotificationHelper.showNewOrderNotification(appContext, latest, pieces)
                    if (playInProcessAudio) SoundAlertHelper.playKotBell()
                    kotAlerts = candidateKots.size
                }

                if (outcome.intercomCalls.isNotEmpty()) {
                    val existingStored = IntercomManager.loadCalls(appContext, boundCompanyId)
                    val merged = (existingStored + outcome.intercomCalls)
                        .distinctBy { it.id }
                        .sortedByDescending { it.createdAtMillis }
                        .take(40)
                    IntercomManager.saveCalls(appContext, merged, boundCompanyId)

                    val freshIds = markIntercomSeen(appContext, outcome.intercomCalls.map { it.id }, boundCompanyId).toSet()
                    val freshCalls = outcome.intercomCalls.filter { call ->
                        call.id in freshIds &&
                            (alreadySeeded || now - call.createdAtMillis <= 600_000L) &&
                            matchesStaffTarget(call, myRole, myName)
                    }
                    if (freshCalls.isNotEmpty()) {
                        val newest = freshCalls.maxByOrNull { it.createdAtMillis }!!
                        KotNotificationHelper.showIntercomNotification(
                            context = appContext,
                            callId = newest.id,
                            senderName = newest.senderName,
                            targetName = newest.targetName,
                            message = newest.message,
                            orderRef = newest.orderRef
                        )
                        if (playInProcessAudio) SoundAlertHelper.playIntercomRing()
                        intercomAlerts = freshCalls.size
                    }
                }
            }
        }

        // Offline + Online local due date check (<= 2 days or overdue)
        val allOrders: List<OrderEntity> = dao.getOrdersOnce()
        val urgentDue = DueDateUtils.computeOrderProgressStats(allOrders).urgentTwoDayOrders
        var dueAlerts = 0
        urgentDue.forEach { info ->
            if (markDueNotifiedToday(appContext, info.order.invoiceNo, info.daysRemaining, boundCompanyId)) {
                KotNotificationHelper.showDueDateNotification(appContext, info)
                dueAlerts++
            }
        }

        prefs.edit()
            .putBoolean(seededKey, true)
            .putLong(KEY_LAST_CHECK_MILLIS, now)
            .apply()

        BackgroundCheckOutcome(
            syncedOrders = syncedTotal,
            newKotCount = kotAlerts,
            newIntercomCount = intercomAlerts,
            dueAlertCount = dueAlerts
        )
    }
}
