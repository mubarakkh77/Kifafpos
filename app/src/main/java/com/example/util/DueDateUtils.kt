package com.example.util

import android.content.Context
import android.os.Build
import com.example.data.AppAccessRecord
import com.example.data.CustomerCallRecord
import com.example.data.DEFAULT_WORK_TICK_OPTIONS
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DueUrgency {
    OVERDUE,
    DUE_TODAY,
    WITHIN_TWO_DAYS,
    THREE_DAYS,
    UPCOMING
}

data class OrderDueInfo(
    val order: OrderEntity,
    val daysRemaining: Int,
    val urgency: DueUrgency,
    val badgeText: String,
    val formattedDueDate: String
)

data class WeeklyReminderRecord(
    val lastSentMillis: Long,
    val count: Int
)

data class WeeklyPendingOrderInfo(
    val order: OrderEntity,
    val daysWaiting: Int,
    val weeksWaiting: Int,
    val isReadyUncollected: Boolean,
    val lastReminderMillis: Long?,
    val reminderCount: Int,
    val isWeeklyReminderDue: Boolean,
    val formattedDueDate: String
)

data class OrderProgressStats(
    val totalOrders: Int,
    val completedOrders: Int,
    val pendingOrders: Int,
    val inCuttingCount: Int,
    val inStitchingCount: Int,
    val readyCount: Int,
    val urgentTwoDayOrders: List<OrderDueInfo>,
    val nearDueThreeDayOrders: List<OrderDueInfo>,
    val allPendingByDueDate: List<OrderDueInfo>
)

object WeeklyReminderStore {
    private const val PREF_NAME = "kifaf_weekly_reminders"
    private const val KEY_RECORDS = "records_json"

    fun getMap(context: Context): Map<String, WeeklyReminderRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val rec = obj.optJSONObject(key) ?: continue
                    val ts = rec.optLong("lastSentMillis", 0L)
                    val cnt = rec.optInt("count", 0)
                    if (ts > 0L || cnt > 0) {
                        put(key, WeeklyReminderRecord(ts, cnt))
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveMap(context: Context, map: Map<String, WeeklyReminderRecord>) {
        val obj = JSONObject()
        map.forEach { (inv, rec) ->
            obj.put(
                inv,
                JSONObject().apply {
                    put("lastSentMillis", rec.lastSentMillis)
                    put("count", rec.count)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECORDS, obj.toString())
            .apply()
    }

    fun recordReminderSent(
        context: Context,
        invoiceNo: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, WeeklyReminderRecord> {
        val key = invoiceNo.trim()
        if (key.isEmpty()) return getMap(context)
        val current = getMap(context).toMutableMap()
        val prev = current[key]
        current[key] = WeeklyReminderRecord(
            lastSentMillis = nowMillis,
            count = (prev?.count ?: 0) + 1
        )
        saveMap(context, current)
        return current
    }

    fun exportJsonObject(context: Context): JSONObject {
        val obj = JSONObject()
        getMap(context).forEach { (inv, rec) ->
            obj.put(
                inv,
                JSONObject().apply {
                    put("lastSentMillis", rec.lastSentMillis)
                    put("count", rec.count)
                }
            )
        }
        return obj
    }

    fun importJsonObject(context: Context, obj: JSONObject?) {
        if (obj == null) return
        val merged = getMap(context).toMutableMap()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val rec = obj.optJSONObject(key) ?: continue
            val ts = rec.optLong("lastSentMillis", 0L)
            val cnt = rec.optInt("count", 0)
            val existing = merged[key]
            if (existing == null || ts >= existing.lastSentMillis) {
                merged[key] = WeeklyReminderRecord(
                    lastSentMillis = maxOf(ts, existing?.lastSentMillis ?: 0L),
                    count = maxOf(cnt, existing?.count ?: 0)
                )
            }
        }
        saveMap(context, merged)
    }
}

object WorkTickStore {
    private const val PREF_NAME = "kifaf_work_tick_prefs"
    private const val KEY_CUSTOM = "custom_work_ticks"

    fun getCustomOptions(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList<String> {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty() && none { it.equals(v, ignoreCase = true) }) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getAllOptions(context: Context): List<String> {
        val custom = getCustomOptions(context)
        val merged = DEFAULT_WORK_TICK_OPTIONS.toMutableList()
        custom.forEach { c ->
            if (merged.none { it.equals(c, ignoreCase = true) }) merged.add(c)
        }
        return merged
    }

    private fun saveCustomOptions(context: Context, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM, arr.toString())
            .apply()
    }

    fun addOption(context: Context, rawOption: String): List<String> {
        val clean = rawOption.trim()
        if (clean.isEmpty()) return getAllOptions(context)
        val existingAll = getAllOptions(context)
        if (existingAll.any { it.equals(clean, ignoreCase = true) }) return existingAll
        val updated = getCustomOptions(context).toMutableList().apply { add(clean) }
        saveCustomOptions(context, updated)
        return getAllOptions(context)
    }

    fun removeCustomOption(context: Context, option: String): List<String> {
        val updated = getCustomOptions(context).filterNot { it.equals(option.trim(), ignoreCase = true) }
        saveCustomOptions(context, updated)
        return getAllOptions(context)
    }

    fun exportJsonArray(context: Context): JSONArray {
        return JSONArray().apply {
            getCustomOptions(context).forEach { put(it) }
        }
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val current = getCustomOptions(context).toMutableList()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim()
            if (v.isNotEmpty() &&
                DEFAULT_WORK_TICK_OPTIONS.none { it.equals(v, ignoreCase = true) } &&
                current.none { it.equals(v, ignoreCase = true) }
            ) {
                current.add(v)
            }
        }
        saveCustomOptions(context, current)
    }
}

object CustomerCallLogStore {
    private const val PREF_NAME = "kifaf_customer_call_logs"
    private const val KEY_LOGS = "call_logs_json"

    fun normalizeDigits(mobile: String): String {
        val d = mobile.filter { it.isDigit() }
        return if (d.length > 9) d.takeLast(9) else d
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }

    fun getAllCalls(context: Context): List<CustomerCallRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ts = o.optLong("calledAtMillis", 0L)
                    val mob = o.optString("mobile")
                    add(
                        CustomerCallRecord(
                            id = o.optString("id").ifBlank { "call_$ts" },
                            customerName = o.optString("customerName").ifBlank { "Customer" },
                            mobile = mob,
                            normalizedDigits = o.optString("normalizedDigits").ifBlank { normalizeDigits(mob) },
                            invoiceNo = o.optString("invoiceNo"),
                            calledBy = o.optString("calledBy"),
                            calledAtMillis = ts,
                            dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank {
                                if (ts > 0L) formatDateTime(ts) else "-"
                            }
                        )
                    )
                }
            }.sortedByDescending { it.calledAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveCalls(context: Context, list: List<CustomerCallRecord>) {
        val arr = JSONArray()
        list.take(300).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("customerName", c.customerName)
                    put("mobile", c.mobile)
                    put("normalizedDigits", c.normalizedDigits)
                    put("invoiceNo", c.invoiceNo)
                    put("calledBy", c.calledBy)
                    put("calledAtMillis", c.calledAtMillis)
                    put("dateTimeDisplay", c.dateTimeDisplay)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, arr.toString())
            .apply()
    }

    fun recordCall(
        context: Context,
        customerName: String,
        mobile: String,
        invoiceNo: String = "",
        calledBy: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<CustomerCallRecord> =
        recordCallWithEntry(context, customerName, mobile, invoiceNo, calledBy, nowMillis).second

    fun recordCallWithEntry(
        context: Context,
        customerName: String,
        mobile: String,
        invoiceNo: String = "",
        calledBy: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<CustomerCallRecord?, List<CustomerCallRecord>> {
        val cleanMob = mobile.trim()
        if (cleanMob.isEmpty()) return null to getAllCalls(context)
        val entry = CustomerCallRecord(
            id = "call_${nowMillis}_${(100..999).random()}",
            customerName = customerName.trim().ifBlank { "Customer" },
            mobile = cleanMob,
            normalizedDigits = normalizeDigits(cleanMob),
            invoiceNo = invoiceNo.trim(),
            calledBy = calledBy.trim(),
            calledAtMillis = nowMillis,
            dateTimeDisplay = formatDateTime(nowMillis)
        )
        val updated = (listOf(entry) + getAllCalls(context))
            .distinctBy { it.id }
            .sortedByDescending { it.calledAtMillis }
        saveCalls(context, updated)
        return entry to getAllCalls(context)
    }

    fun mergeRemoteCalls(context: Context, remote: List<CustomerCallRecord>): List<CustomerCallRecord> {
        if (remote.isEmpty()) return getAllCalls(context)
        val merged = (getAllCalls(context) + remote)
            .filter { it.mobile.isNotBlank() }
            .distinctBy { it.id }
            .sortedByDescending { it.calledAtMillis }
        saveCalls(context, merged)
        return merged.take(300)
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        getAllCalls(context).forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("customerName", c.customerName)
                    put("mobile", c.mobile)
                    put("normalizedDigits", c.normalizedDigits)
                    put("invoiceNo", c.invoiceNo)
                    put("calledBy", c.calledBy)
                    put("calledAtMillis", c.calledAtMillis)
                    put("dateTimeDisplay", c.dateTimeDisplay)
                }
            )
        }
        return arr
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val merged = getAllCalls(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ts = o.optLong("calledAtMillis", System.currentTimeMillis())
            val id = o.optString("id").ifBlank { "call_${ts}_$i" }
            val mob = o.optString("mobile")
            if (mob.isBlank()) continue
            merged[id] = CustomerCallRecord(
                id = id,
                customerName = o.optString("customerName").ifBlank { "Customer" },
                mobile = mob,
                normalizedDigits = o.optString("normalizedDigits").ifBlank { normalizeDigits(mob) },
                invoiceNo = o.optString("invoiceNo"),
                calledBy = o.optString("calledBy"),
                calledAtMillis = ts,
                dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank { formatDateTime(ts) }
            )
        }
        saveCalls(context, merged.values.sortedByDescending { it.calledAtMillis })
    }
}

object AppAccessLogStore {
    private const val PREF_NAME = "kifaf_app_access_logs"
    private const val KEY_LOGS = "access_logs_json"

    private fun currentDeviceName(): String {
        val brand = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        return when {
            model.isBlank() -> "Android Device"
            brand.isNotBlank() && model.startsWith(brand, ignoreCase = true) -> model
            brand.isNotBlank() -> "$brand $model"
            else -> model
        }
    }

    fun formatDateTime(millis: Long): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(millis))
    }

    fun getAllLogs(context: Context): List<AppAccessRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ts = o.optLong("openedAtMillis", 0L)
                    add(
                        AppAccessRecord(
                            id = o.optString("id").ifBlank { "open_${ts}_$i" },
                            staffName = o.optString("staffName").ifBlank { "Staff" },
                            roleLabel = o.optString("roleLabel").ifBlank { "Staff" },
                            openedAtMillis = ts,
                            dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank {
                                if (ts > 0L) formatDateTime(ts) else "-"
                            },
                            deviceName = o.optString("deviceName").ifBlank { "Device" }
                        )
                    )
                }
            }.sortedByDescending { it.openedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveLogs(context: Context, list: List<AppAccessRecord>) {
        val arr = JSONArray()
        list.take(200).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("staffName", r.staffName)
                    put("roleLabel", r.roleLabel)
                    put("openedAtMillis", r.openedAtMillis)
                    put("dateTimeDisplay", r.dateTimeDisplay)
                    put("deviceName", r.deviceName)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS, arr.toString())
            .apply()
    }

    fun recordOpen(
        context: Context,
        staffName: String,
        roleLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<AppAccessRecord, List<AppAccessRecord>> {
        val rec = AppAccessRecord(
            id = "open_${nowMillis}_${(100..999).random()}",
            staffName = staffName.trim().ifBlank { "Staff" },
            roleLabel = roleLabel.trim().ifBlank { "Staff" },
            openedAtMillis = nowMillis,
            dateTimeDisplay = formatDateTime(nowMillis),
            deviceName = currentDeviceName()
        )
        val updated = (listOf(rec) + getAllLogs(context))
            .distinctBy { it.id }
            .sortedByDescending { it.openedAtMillis }
        saveLogs(context, updated)
        return rec to updated.take(200)
    }

    fun mergeRemoteLogs(context: Context, remote: List<AppAccessRecord>): List<AppAccessRecord> {
        if (remote.isEmpty()) return getAllLogs(context)
        val merged = (getAllLogs(context) + remote)
            .distinctBy { it.id }
            .sortedByDescending { it.openedAtMillis }
        saveLogs(context, merged)
        return merged.take(200)
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        getAllLogs(context).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("staffName", r.staffName)
                    put("roleLabel", r.roleLabel)
                    put("openedAtMillis", r.openedAtMillis)
                    put("dateTimeDisplay", r.dateTimeDisplay)
                    put("deviceName", r.deviceName)
                }
            )
        }
        return arr
    }

    fun importJsonArray(context: Context, arr: JSONArray?) {
        if (arr == null) return
        val merged = getAllLogs(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val ts = o.optLong("openedAtMillis", System.currentTimeMillis())
            val id = o.optString("id").ifBlank { "open_${ts}_$i" }
            merged[id] = AppAccessRecord(
                id = id,
                staffName = o.optString("staffName").ifBlank { "Staff" },
                roleLabel = o.optString("roleLabel").ifBlank { "Staff" },
                openedAtMillis = ts,
                dateTimeDisplay = o.optString("dateTimeDisplay").ifBlank { formatDateTime(ts) },
                deviceName = o.optString("deviceName").ifBlank { "Device" }
            )
        }
        saveLogs(context, merged.values.sortedByDescending { it.openedAtMillis })
    }
}

object DueDateUtils {

    private fun startOfDayMillis(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun startOfTodayMillis(): Long = startOfDayMillis(System.currentTimeMillis())

    fun parseDeliveryDateMillis(raw: String?): Long? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "-") return null

        val datePart = text.substringBefore('T').trim()
        val formats = listOf("yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "MM/dd/yyyy")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(datePart)
            }.getOrNull()
            if (parsed != null) {
                return startOfDayMillis(parsed.time)
            }
        }
        return null
    }

    fun daysUntilDelivery(deliveryDate: String?): Int? {
        val targetMs = parseDeliveryDateMillis(deliveryDate) ?: return null
        val todayMs = startOfTodayMillis()
        val diff = targetMs - todayMs
        return kotlin.math.round(diff.toDouble() / 86_400_000.0).toInt()
    }

    fun formatShortDate(raw: String?): String {
        val ms = parseDeliveryDateMillis(raw) ?: return raw?.ifBlank { "-" } ?: "-"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(ms))
    }

    fun evaluateOrderDue(order: OrderEntity): OrderDueInfo? {
        if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.REFUNDED) {
            return null
        }
        val days = daysUntilDelivery(order.deliveryDate) ?: return null
        val urgency = when {
            days < 0 -> DueUrgency.OVERDUE
            days == 0 -> DueUrgency.DUE_TODAY
            days <= 2 -> DueUrgency.WITHIN_TWO_DAYS
            days == 3 -> DueUrgency.THREE_DAYS
            else -> DueUrgency.UPCOMING
        }
        val badgeText = when {
            days < -1 -> "OVERDUE ${-days}d • Due!"
            days == -1 -> "OVERDUE 1d • Due!"
            days == 0 -> "DUE TODAY • Date Reached!"
            days == 1 -> "1 Day Left • Alert!"
            days == 2 -> "2 Days Left • Alert!"
            days == 3 -> "3 Days Left • Near Due"
            else -> "In $days days"
        }
        return OrderDueInfo(
            order = order,
            daysRemaining = days,
            urgency = urgency,
            badgeText = badgeText,
            formattedDueDate = formatShortDate(order.deliveryDate)
        )
    }

    fun findWeeklyPendingOrders(
        orders: List<OrderEntity>,
        reminderMap: Map<String, WeeklyReminderRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<WeeklyPendingOrderInfo> {
        val todayMs = startOfDayMillis(nowMillis)
        val weekMillis = 7L * 86_400_000L
        return orders
            .asSequence()
            .filter { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.REFUNDED }
            .mapNotNull { order ->
                val dueMs = parseDeliveryDateMillis(order.deliveryDate)
                val daysPastDue = if (dueMs != null) {
                    kotlin.math.round((todayMs - dueMs).toDouble() / 86_400_000.0).toInt()
                } else {
                    0
                }
                val createdDayMs = startOfDayMillis(order.createdAtMillis)
                val daysSinceCreated = kotlin.math.round((todayMs - createdDayMs).toDouble() / 86_400_000.0).toInt()
                val isReadyUncollected = order.status == OrderStatus.READY_FOR_DISPATCH

                val qualifies = daysPastDue >= 7 || (isReadyUncollected && daysSinceCreated >= 7)
                if (!qualifies) return@mapNotNull null

                val daysWaiting = if (daysPastDue >= 7) daysPastDue else daysSinceCreated
                val weeksWaiting = (daysWaiting / 7).coerceAtLeast(1)
                val rec = reminderMap[order.invoiceNo]
                val isWeeklyReminderDue = rec == null || (nowMillis - rec.lastSentMillis) >= weekMillis

                WeeklyPendingOrderInfo(
                    order = order,
                    daysWaiting = daysWaiting,
                    weeksWaiting = weeksWaiting,
                    isReadyUncollected = isReadyUncollected,
                    lastReminderMillis = rec?.lastSentMillis,
                    reminderCount = rec?.count ?: 0,
                    isWeeklyReminderDue = isWeeklyReminderDue,
                    formattedDueDate = formatShortDate(order.deliveryDate)
                )
            }
            .sortedWith(
                compareByDescending<WeeklyPendingOrderInfo> { it.daysWaiting }
                    .thenByDescending { it.isReadyUncollected }
            )
            .toList()
    }

    fun computeOrderProgressStats(orders: List<OrderEntity>): OrderProgressStats {
        val active = orders.filter { it.status != OrderStatus.REFUNDED }
        val completed = active.count { it.status == OrderStatus.DELIVERED }
        val pending = active.count { it.status != OrderStatus.DELIVERED }
        val inCutting = active.count { it.status == OrderStatus.IN_CUTTING }
        val inStitching = active.count { it.status == OrderStatus.IN_STITCHING }
        val ready = active.count { it.status == OrderStatus.READY_FOR_DISPATCH }

        val pendingDueList = active
            .mapNotNull { evaluateOrderDue(it) }
            .sortedBy { it.daysRemaining }

        val urgent2Days = pendingDueList.filter { it.daysRemaining <= 2 }
        val nearDue3Days = pendingDueList.filter { it.daysRemaining <= 3 }

        return OrderProgressStats(
            totalOrders = active.size,
            completedOrders = completed,
            pendingOrders = pending,
            inCuttingCount = inCutting,
            inStitchingCount = inStitching,
            readyCount = ready,
            urgentTwoDayOrders = urgent2Days,
            nearDueThreeDayOrders = nearDue3Days,
            allPendingByDueDate = pendingDueList
        )
    }

    private val ffOrNumericRegex = Regex("^(?:FF-\\d{4}-)?(\\d+)$", RegexOption.IGNORE_CASE)
    private val trailingDigitsRegex = Regex("(\\d+)$")

    fun extractBillSeqNumber(invoiceNo: String?): Int {
        val clean = invoiceNo?.trim().orEmpty()
        if (clean.isEmpty()) return -1
        val m1 = ffOrNumericRegex.find(clean)
        if (m1 != null) {
            return m1.groupValues[1].toIntOrNull() ?: -1
        }
        val m2 = trailingDigitsRegex.find(clean)
        return m2?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
    }

    fun formatFfInvoiceNo(
        seqNum: Int,
        year: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): String {
        val safeSeq = seqNum.coerceAtLeast(1)
        return "FF-$year-$safeSeq"
    }

    val orderNewestFirstComparator: Comparator<OrderEntity> = Comparator { a, b ->
        val tsCmp = b.createdAtMillis.compareTo(a.createdAtMillis)
        if (tsCmp != 0) return@Comparator tsCmp
        val seqCmp = extractBillSeqNumber(b.invoiceNo).compareTo(extractBillSeqNumber(a.invoiceNo))
        if (seqCmp != 0) return@Comparator seqCmp
        b.invoiceNo.compareTo(a.invoiceNo, ignoreCase = true)
    }
}
