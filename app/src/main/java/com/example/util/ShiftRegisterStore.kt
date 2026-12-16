package com.example.util

import android.content.Context
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailSaleEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

enum class PaymentChannel {
    CASH,
    CARD,
    TRANSFER
}

data class StaffShiftRecord(
    val id: String,
    val companyId: String,
    val staffId: String,
    val staffName: String,
    val roleLabel: String,
    val openedAtMillis: Long,
    val openedAtDisplay: String,
    val openingBalance: Double,
    val closedAtMillis: Long? = null,
    val closedAtDisplay: String? = null,
    val closingBalance: Double? = null,
    val expectedCashAtClose: Double = 0.0,
    val cashCollectedAtClose: Double = 0.0,
    val cardCollectedAtClose: Double = 0.0,
    val transferCollectedAtClose: Double = 0.0,
    val cashExpensesAtClose: Double = 0.0,
    val cashVariance: Double = 0.0,
    val notes: String = "",
    val isOpen: Boolean = true
)

data class OpeningBalanceSuggestion(
    val suggestedOpening: Double,
    val lastClosingBalance: Double?,
    val lastClosedByLabel: String?,
    val activeOpenShift: StaffShiftRecord?
)

data class PaymentBreakdownSummary(
    val posCash: Double = 0.0,
    val posCard: Double = 0.0,
    val posTransfer: Double = 0.0,
    val bespokeCash: Double = 0.0,
    val bespokeCard: Double = 0.0,
    val bespokeTransfer: Double = 0.0,
    val expenseCash: Double = 0.0,
    val expenseCard: Double = 0.0,
    val expenseTransfer: Double = 0.0
) {
    val totalCashCollected: Double get() = round2(posCash + bespokeCash)
    val totalCardCollected: Double get() = round2(posCard + bespokeCard)
    val totalTransferCollected: Double get() = round2(posTransfer + bespokeTransfer)
    val totalCollected: Double get() = round2(totalCashCollected + totalCardCollected + totalTransferCollected)
    val netCashAfterExpenses: Double get() = round2(totalCashCollected - expenseCash)
    val netCardAfterExpenses: Double get() = round2(totalCardCollected - expenseCard)
    val netCash: Double get() = netCashAfterExpenses
    val netCard: Double get() = netCardAfterExpenses
    val netTransfer: Double get() = round2(totalTransferCollected - expenseTransfer)
}

data class ShiftLiveMetrics(
    val openingBalance: Double,
    val paymentBreakdown: PaymentBreakdownSummary,
    val expectedCashInDrawer: Double
)

private fun round2(v: Double): Double = round(v * 100.0) / 100.0

object PaymentChannelAnalytics {
    fun classifyPaymentMode(raw: String?): PaymentChannel {
        val text = raw.orEmpty().trim().lowercase(Locale.US)
        return when {
            text.contains("card") || text.contains("visa") || text.contains("master") || text.contains("بطاقة") ->
                PaymentChannel.CARD
            text.contains("transfer") || text.contains("bank") || text.contains("iban") || text.contains("تحويل") ->
                PaymentChannel.TRANSFER
            else -> PaymentChannel.CASH
        }
    }

    fun computePaymentBreakdown(
        orders: List<OrderEntity>,
        retailSales: List<RetailSaleEntity>,
        expenses: List<ExpenseEntity>,
        advanceModeLookup: (String) -> String
    ): PaymentBreakdownSummary {
        var posCash = 0.0
        var posCard = 0.0
        var posTransfer = 0.0

        retailSales
            .filter { !it.status.equals("Refunded", ignoreCase = true) }
            .forEach { sale ->
                when (classifyPaymentMode(sale.paymentMode)) {
                    PaymentChannel.CASH -> posCash += sale.grossTotal
                    PaymentChannel.CARD -> posCard += sale.grossTotal
                    PaymentChannel.TRANSFER -> posTransfer += sale.grossTotal
                }
            }

        var bespokeCash = 0.0
        var bespokeCard = 0.0
        var bespokeTransfer = 0.0

        orders
            .filter { it.status != OrderStatus.REFUNDED }
            .forEach { order ->
                val totalPaid = order.advancePaid.coerceAtLeast(0.0)
                if (totalPaid > 0.0) {
                    val settlementPortion = order.finalSettlementPaid.coerceIn(0.0, totalPaid)
                    val initialAdvancePortion = (totalPaid - settlementPortion).coerceAtLeast(0.0)

                    if (initialAdvancePortion > 0.0) {
                        when (classifyPaymentMode(advanceModeLookup(order.invoiceNo))) {
                            PaymentChannel.CASH -> bespokeCash += initialAdvancePortion
                            PaymentChannel.CARD -> bespokeCard += initialAdvancePortion
                            PaymentChannel.TRANSFER -> bespokeTransfer += initialAdvancePortion
                        }
                    }

                    if (settlementPortion > 0.0) {
                        val settleMode = order.deliveredPaymentMethod
                            ?.takeIf { it.isNotBlank() && !it.equals("Pre-settled", ignoreCase = true) }
                            ?: advanceModeLookup(order.invoiceNo)
                        when (classifyPaymentMode(settleMode)) {
                            PaymentChannel.CASH -> bespokeCash += settlementPortion
                            PaymentChannel.CARD -> bespokeCard += settlementPortion
                            PaymentChannel.TRANSFER -> bespokeTransfer += settlementPortion
                        }
                    }
                }
            }

        var expenseCash = 0.0
        var expenseCard = 0.0
        var expenseTransfer = 0.0

        expenses.forEach { exp ->
            when (classifyPaymentMode(exp.paymentMode)) {
                PaymentChannel.CASH -> expenseCash += exp.amount
                PaymentChannel.CARD -> expenseCard += exp.amount
                PaymentChannel.TRANSFER -> expenseTransfer += exp.amount
            }
        }

        return PaymentBreakdownSummary(
            posCash = round2(posCash),
            posCard = round2(posCard),
            posTransfer = round2(posTransfer),
            bespokeCash = round2(bespokeCash),
            bespokeCard = round2(bespokeCard),
            bespokeTransfer = round2(bespokeTransfer),
            expenseCash = round2(expenseCash),
            expenseCard = round2(expenseCard),
            expenseTransfer = round2(expenseTransfer)
        )
    }

    fun computeShiftMetrics(
        openingBalance: Double,
        sinceMillis: Long,
        orders: List<OrderEntity>,
        retailSales: List<RetailSaleEntity>,
        expenses: List<ExpenseEntity>,
        advanceModeLookup: (String) -> String
    ): ShiftLiveMetrics {
        val shiftOrders = orders.filter { it.createdAtMillis >= sinceMillis }
        val shiftRetail = retailSales.filter { it.createdAtMillis >= sinceMillis }
        val shiftExpenses = expenses.filter { it.createdAtMillis >= sinceMillis }

        val breakdown = computePaymentBreakdown(
            orders = shiftOrders,
            retailSales = shiftRetail,
            expenses = shiftExpenses,
            advanceModeLookup = advanceModeLookup
        )
        val expectedCash = round2(openingBalance + breakdown.totalCashCollected - breakdown.expenseCash)
        return ShiftLiveMetrics(
            openingBalance = round2(openingBalance),
            paymentBreakdown = breakdown,
            expectedCashInDrawer = expectedCash
        )
    }
}

object OrderAdvancePayModeStore {
    private const val PREFS_NAME = "kifaf_order_adv_pay_modes"

    private fun keyForCompany(companyId: String): String {
        return "modes_${companyId.ifBlank { "default" }}"
    }

    private fun readMap(context: Context, companyId: String): MutableMap<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(keyForCompany(companyId), "{}").orEmpty()
        val out = mutableMapOf<String, String>()
        runCatching {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) out[k] = v
            }
        }
        return out
    }

    private fun writeMap(context: Context, companyId: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(keyForCompany(companyId), obj.toString())
            .apply()
    }

    fun getMode(context: Context, companyId: String, invoiceNo: String): String {
        val clean = invoiceNo.removePrefix("#").trim().uppercase(Locale.US)
        if (clean.isBlank()) return "Cash"
        val map = readMap(context, companyId)
        return map[clean] ?: map[invoiceNo] ?: "Cash"
    }

    fun setMode(context: Context, companyId: String, invoiceNo: String, mode: String) {
        val clean = invoiceNo.removePrefix("#").trim().uppercase(Locale.US)
        if (clean.isBlank()) return
        val normalized = when (PaymentChannelAnalytics.classifyPaymentMode(mode)) {
            PaymentChannel.CARD -> "Card"
            PaymentChannel.TRANSFER -> "Transfer"
            PaymentChannel.CASH -> "Cash"
        }
        val map = readMap(context, companyId)
        map[clean] = normalized
        writeMap(context, companyId, map)
    }

    fun clearCompanyModes(context: Context, companyId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(keyForCompany(companyId))
            .apply()
    }

    fun exportJsonObject(context: Context, companyId: String): JSONObject {
        val obj = JSONObject()
        readMap(context, companyId).forEach { (k, v) -> obj.put(k, v) }
        return obj
    }

    fun importJsonObject(context: Context, companyId: String, obj: JSONObject?) {
        if (obj == null) return
        val map = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) map[k] = v
        }
        writeMap(context, companyId, map)
    }
}

object ShiftRegisterStore {
    private const val PREFS_NAME = "kifaf_shift_register"
    private const val MAX_SHIFTS_STORED = 120

    private fun keyForCompany(companyId: String): String {
        return "shifts_${companyId.ifBlank { "default" }}"
    }

    private fun formatDisplay(millis: Long): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(millis))
    }

    fun getAllShifts(context: Context, companyId: String): List<StaffShiftRecord> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(keyForCompany(companyId), "[]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val staffId = o.optString("staffId")
                    if (id.isBlank() || staffId.isBlank()) continue
                    val isOpen = o.optBoolean("isOpen", true)
                    val closedMillis = if (o.has("closedAtMillis") && !o.isNull("closedAtMillis")) {
                        o.optLong("closedAtMillis")
                    } else null
                    val closingBal = if (o.has("closingBalance") && !o.isNull("closingBalance")) {
                        o.optDouble("closingBalance")
                    } else null

                    add(
                        StaffShiftRecord(
                            id = id,
                            companyId = o.optString("companyId").ifBlank { companyId },
                            staffId = staffId,
                            staffName = o.optString("staffName").ifBlank { "Staff" },
                            roleLabel = o.optString("roleLabel").ifBlank { "Staff" },
                            openedAtMillis = o.optLong("openedAtMillis", 0L),
                            openedAtDisplay = o.optString("openedAtDisplay"),
                            openingBalance = o.optDouble("openingBalance", 0.0),
                            closedAtMillis = closedMillis,
                            closedAtDisplay = o.optString("closedAtDisplay").takeIf { it.isNotBlank() },
                            closingBalance = closingBal,
                            expectedCashAtClose = o.optDouble("expectedCashAtClose", 0.0),
                            cashCollectedAtClose = o.optDouble("cashCollectedAtClose", 0.0),
                            cardCollectedAtClose = o.optDouble("cardCollectedAtClose", 0.0),
                            transferCollectedAtClose = o.optDouble("transferCollectedAtClose", 0.0),
                            cashExpensesAtClose = o.optDouble("cashExpensesAtClose", 0.0),
                            cashVariance = o.optDouble("cashVariance", 0.0),
                            notes = o.optString("notes"),
                            isOpen = isOpen
                        )
                    )
                }
            }.sortedByDescending { it.openedAtMillis }
        }.getOrDefault(emptyList())
    }

    private fun saveShifts(context: Context, companyId: String, shifts: List<StaffShiftRecord>) {
        val trimmed = shifts.sortedByDescending { it.openedAtMillis }.take(MAX_SHIFTS_STORED)
        val arr = JSONArray()
        trimmed.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("companyId", s.companyId)
                    put("staffId", s.staffId)
                    put("staffName", s.staffName)
                    put("roleLabel", s.roleLabel)
                    put("openedAtMillis", s.openedAtMillis)
                    put("openedAtDisplay", s.openedAtDisplay)
                    put("openingBalance", s.openingBalance)
                    if (s.closedAtMillis != null) put("closedAtMillis", s.closedAtMillis)
                    if (!s.closedAtDisplay.isNullOrBlank()) put("closedAtDisplay", s.closedAtDisplay)
                    if (s.closingBalance != null) put("closingBalance", s.closingBalance)
                    put("expectedCashAtClose", s.expectedCashAtClose)
                    put("cashCollectedAtClose", s.cashCollectedAtClose)
                    put("cardCollectedAtClose", s.cardCollectedAtClose)
                    put("transferCollectedAtClose", s.transferCollectedAtClose)
                    put("cashExpensesAtClose", s.cashExpensesAtClose)
                    put("cashVariance", s.cashVariance)
                    put("notes", s.notes)
                    put("isOpen", s.isOpen)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(keyForCompany(companyId), arr.toString())
            .apply()
    }

    fun getActiveOpenShift(context: Context, companyId: String, staffId: String): StaffShiftRecord? {
        return getAllShifts(context, companyId)
            .firstOrNull { it.staffId == staffId && it.isOpen }
    }

    fun getLastClosedShift(context: Context, companyId: String, staffId: String): StaffShiftRecord? {
        return getAllShifts(context, companyId)
            .filter { it.staffId == staffId && !it.isOpen && it.closingBalance != null }
            .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }
    }

    fun getLastShopClosedShift(context: Context, companyId: String): StaffShiftRecord? {
        return getAllShifts(context, companyId)
            .filter { !it.isOpen && it.closingBalance != null }
            .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }
    }

    fun computeSuggestedOpeningBalance(
        shifts: List<StaffShiftRecord>,
        staffId: String
    ): OpeningBalanceSuggestion {
        val openShift = shifts.firstOrNull { it.staffId == staffId && it.isOpen }
        val staffLastClosed = shifts
            .filter { it.staffId == staffId && !it.isOpen && it.closingBalance != null }
            .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }
        val shopLastClosed = shifts
            .filter { !it.isOpen && it.closingBalance != null }
            .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }

        val suggested = when {
            openShift != null -> openShift.openingBalance
            staffLastClosed?.closingBalance != null -> staffLastClosed.closingBalance
            shopLastClosed?.closingBalance != null -> shopLastClosed.closingBalance
            else -> 0.0
        }
        val lastClosing = staffLastClosed?.closingBalance ?: shopLastClosed?.closingBalance
        val lastClosedLabel = when {
            staffLastClosed != null -> "${staffLastClosed.staffName} • ${staffLastClosed.closedAtDisplay.orEmpty()}"
            shopLastClosed != null -> "Last drawer (${shopLastClosed.staffName}) • ${shopLastClosed.closedAtDisplay.orEmpty()}"
            else -> null
        }

        return OpeningBalanceSuggestion(
            suggestedOpening = round2(suggested),
            lastClosingBalance = lastClosing?.let { round2(it) },
            lastClosedByLabel = lastClosedLabel,
            activeOpenShift = openShift
        )
    }

    fun getSuggestedOpeningBalance(
        context: Context,
        companyId: String,
        staffId: String
    ): OpeningBalanceSuggestion =
        computeSuggestedOpeningBalance(getAllShifts(context, companyId), staffId)

    fun openOrResumeShift(
        context: Context,
        companyId: String,
        staffId: String,
        staffName: String,
        roleLabel: String,
        openingBalance: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): List<StaffShiftRecord> {
        val cleanOpening = round2(openingBalance.coerceAtLeast(0.0))
        val existing = getAllShifts(context, companyId).toMutableList()
        val openIdx = existing.indexOfFirst { it.staffId == staffId && it.isOpen }
        if (openIdx >= 0) {
            existing[openIdx] = existing[openIdx].copy(
                staffName = staffName,
                roleLabel = roleLabel,
                openingBalance = cleanOpening
            )
        } else {
            val newShift = StaffShiftRecord(
                id = "shift_${nowMillis}_${staffId}",
                companyId = companyId,
                staffId = staffId,
                staffName = staffName,
                roleLabel = roleLabel,
                openedAtMillis = nowMillis,
                openedAtDisplay = formatDisplay(nowMillis),
                openingBalance = cleanOpening,
                isOpen = true
            )
            existing.add(0, newShift)
        }
        saveShifts(context, companyId, existing)
        return getAllShifts(context, companyId)
    }

    fun updateOpenShiftOpeningBalance(
        context: Context,
        companyId: String,
        staffId: String,
        staffName: String,
        roleLabel: String,
        newOpeningBalance: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): List<StaffShiftRecord> {
        return openOrResumeShift(
            context = context,
            companyId = companyId,
            staffId = staffId,
            staffName = staffName,
            roleLabel = roleLabel,
            openingBalance = newOpeningBalance,
            nowMillis = nowMillis
        )
    }

    fun closeShift(
        context: Context,
        companyId: String,
        staffId: String,
        staffName: String,
        roleLabel: String,
        closingBalance: Double,
        expectedCash: Double,
        cashCollected: Double,
        cardCollected: Double,
        transferCollected: Double,
        cashExpenses: Double,
        notes: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<StaffShiftRecord> {
        val cleanClosing = round2(closingBalance.coerceAtLeast(0.0))
        val cleanExpected = round2(expectedCash)
        val variance = round2(cleanClosing - cleanExpected)
        val existing = getAllShifts(context, companyId).toMutableList()
        val openIdx = existing.indexOfFirst { it.staffId == staffId && it.isOpen }
        val closedDisplay = formatDisplay(nowMillis)
        if (openIdx >= 0) {
            val current = existing[openIdx]
            existing[openIdx] = current.copy(
                staffName = staffName,
                roleLabel = roleLabel,
                closedAtMillis = nowMillis,
                closedAtDisplay = closedDisplay,
                closingBalance = cleanClosing,
                expectedCashAtClose = cleanExpected,
                cashCollectedAtClose = round2(cashCollected),
                cardCollectedAtClose = round2(cardCollected),
                transferCollectedAtClose = round2(transferCollected),
                cashExpensesAtClose = round2(cashExpenses),
                cashVariance = variance,
                notes = notes.trim(),
                isOpen = false
            )
        } else {
            val lastOpenBal = getLastClosedShift(context, companyId, staffId)?.closingBalance ?: 0.0
            existing.add(
                0,
                StaffShiftRecord(
                    id = "shift_${nowMillis}_${staffId}",
                    companyId = companyId,
                    staffId = staffId,
                    staffName = staffName,
                    roleLabel = roleLabel,
                    openedAtMillis = nowMillis,
                    openedAtDisplay = closedDisplay,
                    openingBalance = round2(lastOpenBal),
                    closedAtMillis = nowMillis,
                    closedAtDisplay = closedDisplay,
                    closingBalance = cleanClosing,
                    expectedCashAtClose = cleanExpected,
                    cashCollectedAtClose = round2(cashCollected),
                    cardCollectedAtClose = round2(cardCollected),
                    transferCollectedAtClose = round2(transferCollected),
                    cashExpensesAtClose = round2(cashExpenses),
                    cashVariance = variance,
                    notes = notes.trim(),
                    isOpen = false
                )
            )
        }
        saveShifts(context, companyId, existing)
        return getAllShifts(context, companyId)
    }

    fun clearCompanyShifts(context: Context, companyId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(keyForCompany(companyId))
            .apply()
    }

    fun exportJsonArray(context: Context, companyId: String): JSONArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(keyForCompany(companyId), "[]").orEmpty()
        return runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    }

    fun importJsonArray(context: Context, companyId: String, arr: JSONArray?) {
        if (arr == null) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(keyForCompany(companyId), arr.toString())
            .apply()
    }
}
