package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.cloud.CompanyTenant
import com.example.data.AppAccessRecord
import com.example.data.BespokeAbayaItem
import com.example.data.CategoryEntity
import com.example.data.CloudSyncService
import com.example.data.CustomerCallRecord
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.ui.CloudSyncStatus
import com.example.ui.components.DueDateColumnCard
import com.example.ui.components.DueDateNotificationBanner
import com.example.ui.components.OrderProgressSummaryRow
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.BackupSummary
import com.example.util.DueDateUtils
import com.example.util.PaymentBreakdownSummary
import com.example.util.PaymentChannelAnalytics
import com.example.util.ShiftLiveMetrics
import com.example.util.StaffShiftRecord
import com.example.util.WeeklyPendingOrderInfo
import com.example.util.WeeklyReminderRecord
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DashboardPeriod(val label: String) {
    TODAY("Today"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ALL("All Time")
}

private data class ChartBucket(
    val label: String,
    val bespokeSales: Double,
    val retailSales: Double,
    val orderCount: Int
) {
    val totalSales: Double get() = bespokeSales + retailSales
}

@Composable
fun DashboardScreen(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    retailSales: List<RetailSaleEntity>,
    expenses: List<ExpenseEntity>,
    products: List<ProductEntity>,
    staffList: List<StaffEntity> = emptyList(),
    activeStaff: StaffEntity? = null,
    shiftHistory: List<StaffShiftRecord> = emptyList(),
    activeOpenShift: StaffShiftRecord? = null,
    lastClosedShift: StaffShiftRecord? = null,
    weeklyReminders: Map<String, WeeklyReminderRecord> = emptyMap(),
    callLogs: List<CustomerCallRecord> = emptyList(),
    appAccessLogs: List<AppAccessRecord> = emptyList(),
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    getOrderAdvancePayMode: (String) -> String = { "Cash" },
    computeLiveMetricsForShift: ((StaffShiftRecord?) -> ShiftLiveMetrics)? = null,
    onOpenShiftClosingDialog: () -> Unit = {},
    onUpdateOpeningBalance: (String) -> Unit = {},
    onAddModel: () -> Unit,
    onEditModel: (ProductEntity) -> Unit,
    onBarcodeModel: (String) -> Unit,
    onAddExpense: (title: String, category: String, amountInput: String, includesVat: Boolean, paymentMode: String, notes: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onRecordWeeklyReminder: (String) -> Unit = {},
    onCallCustomer: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenOrder: (OrderEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var selectedPeriod by remember { mutableStateOf(DashboardPeriod.WEEKLY) }
    var selectedSection by remember { mutableStateOf(0) } // 0 = Sales, 1 = VAT & Expenses, 2 = Inventory, 3 = 7+ Days Overdue
    var inventoryFilter by remember { mutableStateOf("all") } // all | readymade | bespoke
    var selectedYearMonth by remember { mutableStateOf(currentYearMonthString()) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    val orderProgressStats = remember(orders) { DueDateUtils.computeOrderProgressStats(orders) }
    val weeklyPendingOrders = remember(orders, weeklyReminders) {
        DueDateUtils.findWeeklyPendingOrders(orders, weeklyReminders)
    }

    val nowCal = remember { Calendar.getInstance() }
    val periodStartMillis = remember(selectedPeriod) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (selectedPeriod) {
            DashboardPeriod.TODAY -> cal.timeInMillis
            DashboardPeriod.WEEKLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            DashboardPeriod.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            DashboardPeriod.ALL -> 0L
        }
    }

    val activeOrders = remember(orders) {
        orders.filter { it.status != OrderStatus.REFUNDED }
    }
    val activeRetail = remember(retailSales) {
        retailSales.filter { !it.status.equals("Refunded", ignoreCase = true) }
    }
    val filteredOrders = remember(activeOrders, periodStartMillis) {
        activeOrders.filter { it.createdAtMillis >= periodStartMillis }
    }
    val filteredRetail = remember(activeRetail, periodStartMillis) {
        activeRetail.filter { it.createdAtMillis >= periodStartMillis }
    }
    val recentOrdersInPeriod = remember(orders, periodStartMillis) {
        orders.filter { it.createdAtMillis >= periodStartMillis }
    }
    val recentRetailInPeriod = remember(retailSales, periodStartMillis) {
        retailSales.filter { it.createdAtMillis >= periodStartMillis }
    }
    val filteredExpenses = remember(expenses, periodStartMillis) {
        expenses.filter { it.createdAtMillis >= periodStartMillis }
    }

    val paymentBreakdown = remember(filteredOrders, filteredRetail, filteredExpenses, getOrderAdvancePayMode) {
        PaymentChannelAnalytics.computePaymentBreakdown(
            orders = filteredOrders,
            retailSales = filteredRetail,
            expenses = filteredExpenses,
            advanceModeLookup = getOrderAdvancePayMode
        )
    }
    val liveShiftMetrics = remember(activeOpenShift, orders, retailSales, expenses, shiftHistory) {
        computeLiveMetricsForShift?.invoke(activeOpenShift)
            ?: PaymentChannelAnalytics.computeShiftMetrics(
                openingBalance = activeOpenShift?.openingBalance ?: 0.0,
                sinceMillis = activeOpenShift?.openedAtMillis ?: 0L,
                orders = orders,
                retailSales = retailSales,
                expenses = expenses,
                advanceModeLookup = getOrderAdvancePayMode
            )
    }

    val bespokeRevenue = filteredOrders.sumOf { it.grossTotal }
    val retailRevenue = filteredRetail.sumOf { it.grossTotal }
    val totalRevenue = bespokeRevenue + retailRevenue
    val collectedAdvance = paymentBreakdown.totalCollected
    val pendingBalance = filteredOrders.sumOf { it.balanceDue }
    val totalVat = filteredOrders.sumOf { it.vat } + filteredRetail.sumOf { it.vat }
    val periodExpensesTotal = filteredExpenses.sumOf { it.amount }
    val periodInputVat = filteredExpenses.sumOf { it.vatAmount }
    val periodNetProfit = (totalRevenue - totalVat) - (periodExpensesTotal - periodInputVat)
    val totalPieces = filteredOrders.sumOf { parseAbayas(it).size.coerceAtLeast(1) } +
        filteredRetail.sumOf { parseSaleItems(it).sumOf { item -> item.qty } }
    val tailorWages = filteredOrders.sumOf { order ->
        parseAbayas(order).sumOf { it.tailorPieceRate }
    }

    // Build Weekly (7-day) or Monthly (Week 1..4 / 6-month) buckets
    val chartBuckets = remember(activeOrders, activeRetail, selectedPeriod) {
        when (selectedPeriod) {
            DashboardPeriod.TODAY, DashboardPeriod.WEEKLY -> {
                val dayFmt = SimpleDateFormat("EEE", Locale.US)
                (6 downTo 0).map { offset ->
                    val startCal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.DAY_OF_YEAR, -offset)
                    }
                    val startMs = startCal.timeInMillis
                    val endMs = startMs + 86_400_000L
                    val dayOrders = activeOrders.filter { it.createdAtMillis in startMs until endMs }
                    val dayRetail = activeRetail.filter { it.createdAtMillis in startMs until endMs }
                    ChartBucket(
                        label = dayFmt.format(Date(startMs)),
                        bespokeSales = dayOrders.sumOf { it.grossTotal },
                        retailSales = dayRetail.sumOf { it.grossTotal },
                        orderCount = dayOrders.size + dayRetail.size
                    )
                }
            }
            DashboardPeriod.MONTHLY -> {
                // 4 Weeks of current month (W1: 1-7, W2: 8-14, W3: 15-21, W4: 22-end)
                val monthCal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val monthStart = monthCal.timeInMillis
                val ranges = listOf(1..7, 8..14, 15..21, 22..31)
                ranges.mapIndexed { idx, dayRange ->
                    val weekOrders = activeOrders.filter { o ->
                        if (o.createdAtMillis < monthStart) return@filter false
                        val c = Calendar.getInstance().apply { timeInMillis = o.createdAtMillis }
                        c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH) &&
                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                            c.get(Calendar.DAY_OF_MONTH) in dayRange
                    }
                    val weekRetail = activeRetail.filter { r ->
                        if (r.createdAtMillis < monthStart) return@filter false
                        val c = Calendar.getInstance().apply { timeInMillis = r.createdAtMillis }
                        c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH) &&
                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                            c.get(Calendar.DAY_OF_MONTH) in dayRange
                    }
                    ChartBucket(
                        label = "Wk ${idx + 1}",
                        bespokeSales = weekOrders.sumOf { it.grossTotal },
                        retailSales = weekRetail.sumOf { it.grossTotal },
                        orderCount = weekOrders.size + weekRetail.size
                    )
                }
            }
            DashboardPeriod.ALL -> {
                // Last 6 Months
                val monthFmt = SimpleDateFormat("MMM", Locale.US)
                (5 downTo 0).map { offset ->
                    val mCal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.MONTH, -offset)
                    }
                    val targetMonth = mCal.get(Calendar.MONTH)
                    val targetYear = mCal.get(Calendar.YEAR)
                    val mOrders = activeOrders.filter { o ->
                        val c = Calendar.getInstance().apply { timeInMillis = o.createdAtMillis }
                        c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
                    }
                    val mRetail = activeRetail.filter { r ->
                        val c = Calendar.getInstance().apply { timeInMillis = r.createdAtMillis }
                        c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
                    }
                    ChartBucket(
                        label = monthFmt.format(mCal.time),
                        bespokeSales = mOrders.sumOf { it.grossTotal },
                        retailSales = mRetail.sumOf { it.grossTotal },
                        orderCount = mOrders.size + mRetail.size
                    )
                }
            }
        }
    }

    val topModels = remember(filteredOrders, filteredRetail) {
        val counts = mutableMapOf<String, Pair<Int, Double>>()
        filteredOrders.forEach { order ->
            parseAbayas(order).forEach { ab ->
                val key = ab.modelNumber.ifBlank { "CUSTOM" }
                val prev = counts[key] ?: (0 to 0.0)
                counts[key] = (prev.first + 1) to (prev.second + ab.price)
            }
        }
        filteredRetail.forEach { sale ->
            val sItems = parseSaleItems(sale)
            val rawSum = sItems.sumOf { it.price * it.qty }
            val mult = if (rawSum > 0.0 && kotlin.math.abs(sale.grossTotal - rawSum) <= 0.1) 1.0 else 1.05
            sItems.forEach { item ->
                val key = item.modelNumber.ifBlank { item.name }
                val prev = counts[key] ?: (0 to 0.0)
                counts[key] = (prev.first + item.qty) to (prev.second + item.price * item.qty * mult)
            }
        }
        counts.entries
            .sortedByDescending { it.value.second }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header + Sub-Section Switcher
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Analytics, contentDescription = null, tint = BurnishedGold)
                            Column {
                                Text(
                                    "Sales & Orders Dashboard",
                                    color = BurnishedGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp
                                )
                                Text(
                                    "Daily • Weekly • Monthly Atelier Performance",
                                    color = GoldLight,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedSection = 0 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 0) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 0) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("dash_tab_analytics")
                        ) {
                            Text("Sales", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 1 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 1) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 1) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("dash_tab_vat_expenses")
                        ) {
                            Text("VAT & Expenses", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 3 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 3) CrimsonError else Color.Transparent,
                                contentColor = if (selectedSection == 3) PureWhite else Color(0xFFFCA5A5)
                            ),
                            border = BorderStroke(1.dp, if (selectedSection == 3) CrimsonError else Color(0xFFF87171)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("dash_tab_weekly_overdue")
                        ) {
                            Text("7+ Days (${weeklyPendingOrders.size})", fontWeight = FontWeight.Black, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 2 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 2) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 2) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("dash_tab_inventory")
                        ) {
                            Text("Stock (${products.size})", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (selectedSection == 0) {
            // Period Filter Row (Today / Weekly / Monthly / All Time)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardPeriod.entries.forEach { period ->
                        val active = period == selectedPeriod
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedPeriod = period }
                                .testTag("dash_period_${period.name.lowercase()}"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) AtelierBlue else kc.cardBg,
                            border = BorderStroke(1.dp, if (active) AtelierBlue else kc.slateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (active) PureWhite else kc.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = period.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) PureWhite else kc.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Active Staff Account Shift & Cash Drawer Card
            item {
                AccountShiftDashboardCard(
                    activeStaff = activeStaff,
                    openShift = activeOpenShift,
                    lastClosedShift = lastClosedShift,
                    shiftHistory = shiftHistory,
                    liveMetrics = liveShiftMetrics,
                    onOpenShiftClosingDialog = onOpenShiftClosingDialog
                )
            }

            // KPI Grid (Separate Cash vs. Card)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "${selectedPeriod.label} Revenue",
                            value = AtelierPrintManager.formatMoney(totalRevenue),
                            sub = "Bespoke ${String.format(Locale.US, "%.0f", bespokeRevenue)} • POS ${String.format(Locale.US, "%.0f", retailRevenue)}",
                            valueColor = kc.goldText,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Orders & Sales",
                            value = "${filteredOrders.size + filteredRetail.size}",
                            sub = "${filteredOrders.size} Bespoke • ${filteredRetail.size} POS ($totalPieces pcs)",
                            valueColor = kc.blue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Cash Collected (${selectedPeriod.label})",
                            value = AtelierPrintManager.formatMoney(paymentBreakdown.totalCashCollected),
                            sub = "POS ${String.format(Locale.US, "%.0f", paymentBreakdown.posCash)} • Besp ${String.format(Locale.US, "%.0f", paymentBreakdown.bespokeCash)}",
                            valueColor = kc.emerald,
                            modifier = Modifier.weight(1f).testTag("dash_kpi_cash")
                        )
                        KpiCard(
                            label = "Card Collected (${selectedPeriod.label})",
                            value = AtelierPrintManager.formatMoney(paymentBreakdown.totalCardCollected),
                            sub = "POS ${String.format(Locale.US, "%.0f", paymentBreakdown.posCard)} • Besp ${String.format(Locale.US, "%.0f", paymentBreakdown.bespokeCard)}",
                            valueColor = kc.blue,
                            modifier = Modifier.weight(1f).testTag("dash_kpi_card")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Pending Balance",
                            value = AtelierPrintManager.formatMoney(pendingBalance),
                            sub = "5% Output VAT: ${AtelierPrintManager.formatMoney(totalVat)}",
                            valueColor = kc.crimson,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Net Profit (Excl. VAT)",
                            value = AtelierPrintManager.formatMoney(periodNetProfit),
                            sub = "Exp ${AtelierPrintManager.formatMoney(periodExpensesTotal)} • Wages ${AtelierPrintManager.formatMoney(tailorWages)}",
                            valueColor = if (periodNetProfit >= 0) kc.emerald else kc.crimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddExpenseDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                contentColor = if (kc.isDark) NavyObsidian else PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Expense", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 1 },
                            border = BorderStroke(1.dp, kc.blue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Monthly Report (PDF / Print)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.blue, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Detailed Cash vs Card Payment Breakdown Card
            item {
                CashVsCardBreakdownCard(
                    periodLabel = selectedPeriod.label,
                    breakdown = paymentBreakdown
                )
            }

            // Order Progress (Total / Completed / Pending) + 2-Day Due Alert + 7+ Days Overdue Callout
            item {
                OrderProgressSummaryRow(stats = orderProgressStats)
            }

            if (weeklyPendingOrders.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedSection = 3 },
                        shape = RoundedCornerShape(12.dp),
                        color = kc.crimsonSoft,
                        border = BorderStroke(1.5.dp, kc.crimson)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = kc.crimson)
                                Column {
                                    Text(
                                        "${weeklyPendingOrders.size} Uncollected / Overdue 7+ Days",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = kc.crimson
                                    )
                                    Text(
                                        "Tap to view 1+ week report, print & send weekly WhatsApp reminders",
                                        fontSize = 11.sp,
                                        color = kc.textPrimary
                                    )
                                }
                            }
                            Text("Open →", fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = kc.crimson)
                        }
                    }
                }
            }

            if (orderProgressStats.urgentTwoDayOrders.isNotEmpty()) {
                item {
                    DueDateNotificationBanner(
                        urgentTwoDayOrders = orderProgressStats.urgentTwoDayOrders,
                        onOrderClick = onOpenOrder
                    )
                }
            }

            item {
                DueDateColumnCard(
                    stats = orderProgressStats,
                    onOrderClick = onOpenOrder
                )
            }

            // Who Last Opened App (Synced Across All Devices)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.5.dp, BurnishedGold),
                    modifier = Modifier.testTag("admin_last_opened_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = kc.goldText)
                                Text(
                                    "Who Last Opened App (All Devices)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = kc.textPrimary
                                )
                            }
                            Text(
                                "${appAccessLogs.size} logs",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.textMuted
                            )
                        }
                        if (appAccessLogs.isEmpty()) {
                            Text(
                                "Unlock PIN logs from phones & PC will sync here automatically.",
                                fontSize = 12.sp,
                                color = kc.textMuted
                            )
                        } else {
                            val latestOpen = appAccessLogs.first()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = kc.amberSoft,
                                border = BorderStroke(1.dp, BurnishedGold)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Latest: ${latestOpen.staffName} (${latestOpen.roleLabel})",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = kc.amberOnSoft
                                        )
                                        Text(
                                            "${latestOpen.dateTimeDisplay} • ${latestOpen.deviceName}",
                                            fontSize = 11.sp,
                                            color = kc.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            appAccessLogs.drop(1).take(4).forEach { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${rec.staffName} (${rec.roleLabel})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = kc.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${rec.dateTimeDisplay} • ${rec.deviceName}",
                                        fontSize = 10.5.sp,
                                        color = kc.textMuted
                                    )
                                }
                                HorizontalDivider(color = kc.sandBorder)
                            }
                        }
                    }
                }
            }

            // Global Customer Call History (Synced Across All Devices)
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.5.dp, kc.emerald),
                    modifier = Modifier.testTag("admin_global_call_history_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.History, contentDescription = null, tint = kc.emerald)
                                Column {
                                    Text(
                                        "All Devices Customer Call History",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        "Every call made from any phone or web links here",
                                        fontSize = 10.5.sp,
                                        color = kc.textMuted
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = kc.emeraldSoft) {
                                Text(
                                    "${callLogs.size} calls",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = kc.emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (callLogs.isEmpty()) {
                            Text(
                                "No customer calls logged yet across devices.",
                                fontSize = 12.sp,
                                color = kc.textMuted,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            callLogs.take(15).forEachIndexed { idx, log ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${log.customerName.ifBlank { "Customer" }} (${log.mobile})" +
                                                if (log.invoiceNo.isNotBlank()) " • #${log.invoiceNo}" else "",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = kc.textPrimary
                                        )
                                        Text(
                                            text = "Called by ${log.calledBy} • ${log.dateTimeDisplay}",
                                            fontSize = 10.5.sp,
                                            color = kc.emerald,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (log.mobile.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                dialAndLogCustomerCall(
                                                    context = context,
                                                    customerName = log.customerName,
                                                    mobile = log.mobile,
                                                    invoiceNo = log.invoiceNo,
                                                    onCallCustomer = onCallCustomer
                                                )
                                            },
                                            border = BorderStroke(1.dp, kc.emerald),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = "Call ${log.customerName}", tint = kc.emerald, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.emerald)
                                        }
                                    }
                                }
                                if (idx < callLogs.take(15).lastIndex) HorizontalDivider(color = kc.sandBorder)
                            }
                        }
                    }
                }
            }

            // Weekly / Monthly Sales & Orders Bar Chart
            item {
                val chartTitle = when (selectedPeriod) {
                    DashboardPeriod.TODAY, DashboardPeriod.WEEKLY -> "Weekly Sales & Orders (Last 7 Days)"
                    DashboardPeriod.MONTHLY -> "Monthly Breakdown (Week 1 – Week 4)"
                    DashboardPeriod.ALL -> "Monthly Sales Trend (Last 6 Months)"
                }
                SalesTrendChartCard(
                    title = chartTitle,
                    buckets = chartBuckets
                )
            }

            // Order Status Pipeline Breakdown
            item {
                val totalOrd = filteredOrders.size.coerceAtLeast(1)
                val statusList = listOf(
                    Triple(OrderStatus.IN_CUTTING, filteredOrders.count { it.status == OrderStatus.IN_CUTTING }, kc.blue),
                    Triple(OrderStatus.IN_STITCHING, filteredOrders.count { it.status == OrderStatus.IN_STITCHING }, kc.amber),
                    Triple(OrderStatus.READY_FOR_DISPATCH, filteredOrders.count { it.status == OrderStatus.READY_FOR_DISPATCH }, kc.emerald),
                    Triple(OrderStatus.DELIVERED, filteredOrders.count { it.status == OrderStatus.DELIVERED }, kc.goldText)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Order Status Breakdown (${filteredOrders.size} Bespoke)",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = kc.textPrimary
                        )
                        statusList.forEach { (label, count, color) ->
                            val ratio = count.toFloat() / totalOrd.toFloat()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                    Text("$count order${if (count == 1) "" else "s"}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = color,
                                    trackColor = kc.chipNeutralBg
                                )
                            }
                        }
                    }
                }
            }

            // Top Models Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Top Abaya Models (${selectedPeriod.label})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = kc.textPrimary
                        )
                        if (topModels.isEmpty()) {
                            Text(
                                "No orders or retail sales recorded in this period yet.",
                                fontSize = 12.sp,
                                color = kc.textMuted,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            topModels.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(shape = CircleShape, color = kc.amberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                                            Text(
                                                "${idx + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                color = kc.goldText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(entry.key, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = kc.textPrimary)
                                        Text("(${entry.value.first} pcs)", fontSize = 11.sp, color = kc.textMuted)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(entry.value.second),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = kc.goldText
                                    )
                                }
                                if (idx < topModels.lastIndex) HorizontalDivider(color = kc.sandBorder)
                            }
                        }
                    }
                }
            }

            // Recent Transactions in Period
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Recent Activity (${selectedPeriod.label})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = kc.textPrimary
                        )
                        val combinedCount = recentOrdersInPeriod.size + recentRetailInPeriod.size
                        if (combinedCount == 0) {
                            Text(
                                "Create a POS sale or Bespoke order to populate live sales reports.",
                                fontSize = 12.sp,
                                color = kc.textMuted
                            )
                        } else {
                            recentOrdersInPeriod.take(5).forEach { o ->
                                val isRefunded = o.status == OrderStatus.REFUNDED
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("#${o.invoiceNo} • ${o.customerName}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary)
                                            if (isRefunded) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = kc.crimsonSoft) {
                                                    Text(
                                                        "REFUNDED",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = kc.crimson,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text("Bespoke • ${o.status} • ${AtelierPrintManager.formatDateTime(o.dateIso)}", fontSize = 10.5.sp, color = kc.textMuted)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(o.grossTotal),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = if (isRefunded) kc.crimson else kc.goldText
                                    )
                                }
                                HorizontalDivider(color = kc.sandBorder)
                            }
                            recentRetailInPeriod.take(5).forEach { r ->
                                val isRefunded = r.status.equals("Refunded", ignoreCase = true)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${r.receiptNo} • POS (${r.paymentMode})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary)
                                            if (isRefunded) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = kc.crimsonSoft) {
                                                    Text(
                                                        "REFUNDED",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = kc.crimson,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text("Cashier: ${r.staff} • ${AtelierPrintManager.formatDateTime(r.dateIso)}", fontSize = 10.5.sp, color = kc.textMuted)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(r.grossTotal),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = if (isRefunded) kc.crimson else kc.blue
                                    )
                                }
                                HorizontalDivider(color = kc.sandBorder)
                            }
                        }
                    }
                }
            }
        } else if (selectedSection == 1) {
            vatAndExpensesItems(
                shop = shop,
                orders = orders,
                retailSales = retailSales,
                expenses = expenses,
                selectedYearMonth = selectedYearMonth,
                onChangeYearMonth = { selectedYearMonth = it },
                onOpenAddExpense = { showAddExpenseDialog = true },
                onDeleteExpense = onDeleteExpense,
                onToast = onToast
            )
        } else if (selectedSection == 3) {
            item {
                val totalOverdueBal = weeklyPendingOrders.sumOf { it.order.balanceDue.coerceAtLeast(0.0) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.crimsonSoft,
                    border = BorderStroke(1.5.dp, kc.crimson)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Uncollected & Overdue Report (7+ Days)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = kc.crimson
                                )
                                Text(
                                    "${weeklyPendingOrders.size} Order(s) 1+ Week • Balance Due: ${AtelierPrintManager.formatMoney(totalOverdueBal)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textPrimary
                                )
                            }
                            Button(
                                onClick = {
                                    AtelierPrintManager.printWeeklyPendingReport(context, shop, weeklyPendingOrders)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Print Report", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (weeklyPendingOrders.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.emeraldSoft,
                        border = BorderStroke(1.dp, kc.emerald)
                    ) {
                        Text(
                            "No uncollected or overdue orders older than 7 days.",
                            color = kc.emerald,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                weeklyPendingOrders.forEach { info ->
                    item(key = "dash_wk_${info.order.invoiceNo}") {
                        val o = info.order
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = kc.cardBg,
                            border = BorderStroke(1.2.dp, if (info.isWeeklyReminderDue) kc.crimson else kc.emerald)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${o.invoiceNo} • ${o.customerName}", fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = kc.textPrimary)
                                        Text("${o.mobile} • ${o.status} • Due: ${info.formattedDueDate}", fontSize = 11.sp, color = kc.textMuted)
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = kc.crimsonSoft) {
                                        Text(
                                            "${info.weeksWaiting}W+ (${info.daysWaiting}d)",
                                            color = kc.crimson,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Bal: ${AtelierPrintManager.formatMoney(o.balanceDue.coerceAtLeast(0.0))}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (o.balanceDue > 0) kc.crimson else kc.emerald
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                onRecordWeeklyReminder(o.invoiceNo)
                                                AtelierPrintManager.shareToWhatsApp(
                                                    context = context,
                                                    rawPhone = o.mobile,
                                                    message = AtelierPrintManager.buildWeeklyPendingReminderWhatsAppMessage(shop, info)
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Weekly WA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenOrder(o) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Text("View", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Inventory Section
            item {
                val filteredInvProducts = remember(products, inventoryFilter) {
                    when (inventoryFilter) {
                        "readymade" -> products.filter { it.categoryId != "cat_abayas" }
                        "bespoke" -> products.filter { it.categoryId == "cat_abayas" }
                        else -> products
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Catalog Inventory (${filteredInvProducts.size})",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = kc.textPrimary
                            )
                            Button(
                                onClick = onAddModel,
                                colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Model", fontSize = 12.sp)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "all" to "All (${products.size})",
                                "readymade" to "Ready-Made POS (${products.count { it.categoryId != "cat_abayas" }})",
                                "bespoke" to "Bespoke Models (${products.count { it.categoryId == "cat_abayas" }})"
                            ).forEach { (key, lbl) ->
                                val selected = inventoryFilter == key
                                OutlinedButton(
                                    onClick = { inventoryFilter = key },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) NavyObsidian else kc.subtleBg,
                                        contentColor = if (selected) PureWhite else kc.textPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        filteredInvProducts.chunked(2).forEach { rowProducts ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowProducts.forEach { prod ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = kc.subtleBg,
                                        border = BorderStroke(1.dp, kc.slateBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(PureWhite)
                                                        .border(1.dp, kc.sandBorder, RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val f = prod.imagePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                                    if (f != null) {
                                                        AsyncImage(model = f, contentDescription = prod.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                                    } else {
                                                        Icon(Icons.Default.Checkroom, contentDescription = null, tint = BurnishedGold)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (prod.categoryId == "cat_abayas") kc.amberSoft else kc.emeraldSoft,
                                                        border = BorderStroke(1.dp, if (prod.categoryId == "cat_abayas") BurnishedGold else kc.emerald)
                                                    ) {
                                                        Text(
                                                            "${prod.modelNumber} • ${if (prod.categoryId == "cat_abayas") "Bespoke" else "POS"}",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = if (prod.categoryId == "cat_abayas") kc.goldText else kc.emerald,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = kc.textPrimary)
                                                    val inclVatPrice = kotlin.math.round(prod.sellPrice * 1.05 * 100.0) / 100.0
                                                    Text(
                                                        text = "${AtelierPrintManager.formatMoney(inclVatPrice)} (Incl. VAT)",
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 11.sp,
                                                        color = kc.goldText
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onBarcodeModel(prod.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    modifier = Modifier.weight(1f).height(34.dp)
                                                ) {
                                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Tag", fontSize = 11.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onEditModel(prod) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    modifier = Modifier.weight(1f).height(34.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Edit", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (rowProducts.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSave = onAddExpense
        )
    }
}

@Composable
private fun AccountShiftDashboardCard(
    activeStaff: StaffEntity?,
    openShift: StaffShiftRecord?,
    lastClosedShift: StaffShiftRecord?,
    shiftHistory: List<StaffShiftRecord>,
    liveMetrics: ShiftLiveMetrics,
    onOpenShiftClosingDialog: () -> Unit
) {
    val kc = LocalKifafColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.5.dp, BurnishedGold),
        modifier = Modifier.testTag("dash_shift_drawer_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BurnishedGold)
                    Column {
                        Text(
                            text = "Account Shift & Cash Drawer",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = kc.textPrimary
                        )
                        Text(
                            text = "${activeStaff?.name ?: "Staff"} (${activeStaff?.roleLabel ?: "Atelier"})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.goldText
                        )
                    }
                }
                Button(
                    onClick = onOpenShiftClosingDialog,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("dash_open_shift_dialog_btn")
                ) {
                    Text("Close Shift / Edit", fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = kc.amberSoft,
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("OPENING BALANCE", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.amberOnSoft)
                        Text(
                            AtelierPrintManager.formatMoney(openShift?.openingBalance ?: 0.0),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                        Text(openShift?.openedAtDisplay ?: "Active shift", fontSize = 9.5.sp, color = kc.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.slateBorder)
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("LAST CLOSING BALANCE", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.textMuted)
                        Text(
                            lastClosedShift?.closingBalance?.let { AtelierPrintManager.formatMoney(it) } ?: "AED 0.00",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                        Text(
                            lastClosedShift?.let { "${it.staffName} • ${it.closedAtDisplay ?: ""}" } ?: "No previous close",
                            fontSize = 9.5.sp,
                            color = kc.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = kc.emeraldSoft,
                    border = BorderStroke(1.dp, kc.emerald.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("EXPECTED CASH IN DRAWER", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.emerald)
                        Text(
                            AtelierPrintManager.formatMoney(liveMetrics.expectedCashInDrawer),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = kc.blueSoft,
                    border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Text("SHIFT CARD COLLECTED", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.blue)
                        Text(
                            AtelierPrintManager.formatMoney(liveMetrics.paymentBreakdown.totalCardCollected),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                    }
                }
            }

            val recentShifts = shiftHistory.take(4)
            if (recentShifts.isNotEmpty()) {
                HorizontalDivider(color = kc.sandBorder)
                Text("RECENT STAFF SHIFTS", fontSize = 10.sp, fontWeight = FontWeight.Black, color = kc.textMuted)
                recentShifts.forEach { rec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${rec.staffName} (${rec.roleLabel})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.textPrimary
                            )
                            Text(
                                if (rec.isOpen) "Opened ${rec.openedAtDisplay}" else "Closed ${rec.closedAtDisplay ?: rec.openedAtDisplay}",
                                fontSize = 10.sp,
                                color = kc.textMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Open ${AtelierPrintManager.formatMoney(rec.openingBalance)}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.goldText
                            )
                            Text(
                                rec.closingBalance?.let { "Close ${AtelierPrintManager.formatMoney(it)}" } ?: "SHIFT OPEN",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (rec.isOpen) kc.emerald else kc.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashVsCardBreakdownCard(
    periodLabel: String,
    breakdown: PaymentBreakdownSummary
) {
    val kc = LocalKifafColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.dp, kc.sandBorder),
        modifier = Modifier.testTag("dash_cash_card_breakdown")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Cash vs. Card Separate Breakdown ($periodLabel)",
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = kc.textPrimary
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Cash Column
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.emeraldSoft,
                    border = BorderStroke(1.dp, kc.emerald.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = kc.emerald, modifier = Modifier.size(16.dp))
                            Text("CASH", fontSize = 11.5.sp, fontWeight = FontWeight.Black, color = kc.emerald)
                        }
                        BreakdownLine("POS Cash", breakdown.posCash, kc.textPrimary, kc.textMuted)
                        BreakdownLine("Bespoke Cash", breakdown.bespokeCash, kc.textPrimary, kc.textMuted)
                        BreakdownLine("Expenses Cash", -breakdown.expenseCash, kc.crimson, kc.textMuted)
                        HorizontalDivider(color = kc.emerald.copy(alpha = 0.35f))
                        BreakdownLine("Net Cash", breakdown.netCash, kc.emerald, kc.textPrimary, bold = true)
                    }
                }

                // Card Column
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.blueSoft,
                    border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.CreditCard, contentDescription = null, tint = kc.blue, modifier = Modifier.size(16.dp))
                            Text("CARD", fontSize = 11.5.sp, fontWeight = FontWeight.Black, color = kc.blue)
                        }
                        BreakdownLine("POS Card", breakdown.posCard, kc.textPrimary, kc.textMuted)
                        BreakdownLine("Bespoke Card", breakdown.bespokeCard, kc.textPrimary, kc.textMuted)
                        BreakdownLine("Expenses Card", -breakdown.expenseCard, kc.crimson, kc.textMuted)
                        HorizontalDivider(color = kc.blue.copy(alpha = 0.35f))
                        BreakdownLine("Net Card", breakdown.netCard, kc.blue, kc.textPrimary, bold = true)
                    }
                }
            }

            if (breakdown.totalTransferCollected > 0.0 || breakdown.expenseTransfer > 0.0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Bank Transfer (Collected ${AtelierPrintManager.formatMoney(breakdown.totalTransferCollected)} • Exp -${AtelierPrintManager.formatMoney(breakdown.expenseTransfer)})",
                            fontSize = 11.sp,
                            color = kc.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            AtelierPrintManager.formatMoney(breakdown.netTransfer),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.goldText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownLine(
    label: String,
    amount: Double,
    valueColor: Color,
    labelColor: Color,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 10.5.sp, color = labelColor, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
        Text(
            text = AtelierPrintManager.formatMoney(amount),
            fontSize = if (bold) 11.5.sp else 10.5.sp,
            fontWeight = if (bold) FontWeight.Black else FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = kc.cardBg,
        border = BorderStroke(1.dp, kc.sandBorder)
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = kc.textMuted, maxLines = 1)
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = 10.sp, color = kc.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SalesTrendChartCard(
    title: String,
    buckets: List<ChartBucket>
) {
    val kc = LocalKifafColors.current
    val maxVal = buckets.maxOfOrNull { it.totalSales }?.coerceAtLeast(100.0) ?: 100.0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.dp, kc.sandBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = kc.textPrimary, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot("Bespoke", BurnishedGold)
                    LegendDot("POS", kc.blue)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val slotW = size.width / count.toFloat()
                val barW = (slotW * 0.46f).coerceAtMost(42f)
                val chartH = size.height - 8f

                // Horizontal baseline & mid guide
                drawLine(
                    color = kc.chipNeutralBg,
                    start = Offset(0f, chartH),
                    end = Offset(size.width, chartH),
                    strokeWidth = 2f
                )
                drawLine(
                    color = kc.elevatedSlateBg,
                    start = Offset(0f, chartH * 0.5f),
                    end = Offset(size.width, chartH * 0.5f),
                    strokeWidth = 1.5f
                )

                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slotW + slotW / 2f
                    val left = cx - barW / 2f
                    val totalH = ((bucket.totalSales / maxVal).toFloat() * (chartH - 10f))
                    val bespokeH = ((bucket.bespokeSales / maxVal).toFloat() * (chartH - 10f))
                    val retailH = ((bucket.retailSales / maxVal).toFloat() * (chartH - 10f))

                    if (totalH <= 1f) {
                        // Subtle empty bar base
                        drawRoundRect(
                            color = kc.chipNeutralBg,
                            topLeft = Offset(left, chartH - 6f),
                            size = Size(barW, 6f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    } else {
                        if (bespokeH > 0f) {
                            drawRoundRect(
                                color = BurnishedGold,
                                topLeft = Offset(left, chartH - bespokeH),
                                size = Size(barW, bespokeH),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                        if (retailH > 0f) {
                            drawRoundRect(
                                color = kc.blue,
                                topLeft = Offset(left, chartH - bespokeH - retailH),
                                size = Size(barW, retailH),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                    }
                }
            }

            // Labels row matching bar slots
            Row(modifier = Modifier.fillMaxWidth()) {
                buckets.forEach { bucket ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = bucket.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${bucket.orderCount} ord",
                            fontSize = 9.sp,
                            color = kc.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val kc = LocalKifafColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = kc.textMuted)
    }
}

@Composable
fun SettingsScreen(
    shop: ShopSettingsEntity,
    staffList: List<StaffEntity>,
    categories: List<CategoryEntity> = emptyList(),
    tailors: List<TailorEntity> = emptyList(),
    appAccessLogs: List<AppAccessRecord> = emptyList(),
    cloudSyncStatus: CloudSyncStatus,
    isDarkTheme: Boolean = false,
    bgMonitorEnabled: Boolean = true,
    activeCompany: CompanyTenant? = null,
    userEmail: String = "",
    isSuperAdmin: Boolean = false,
    onSwitchCompany: () -> Unit = {},
    onOpenSuperAdmin: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onToggleTheme: (Boolean) -> Unit = {},
    onToggleBgMonitor: (Boolean) -> Unit = {},
    onTestNotification: () -> Unit = {},
    onSaveShop: (name: String, nameAr: String, trn: String, phone: String, address: String, webhook: String, nextOrderNumber: String) -> Unit,
    onSyncNow: () -> Unit,
    onUploadLogo: (android.net.Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onAddStaff: (name: String, pin: String, role: String) -> Unit,
    onUpdateStaffPin: (StaffEntity, String) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onAddCategory: (String) -> Unit = {},
    onDeleteCategory: (String) -> Unit = {},
    onAddTailor: (String, String) -> Unit = { _, _ -> },
    onDeleteTailor: (String) -> Unit = {},
    onBuildExportHtml: suspend () -> String,
    onBuildFullBackupJson: suspend () -> String,
    onInspectBackupJson: (String) -> Result<BackupSummary>,
    onRestoreBackupJson: suspend (String) -> Result<BackupSummary>
) {
    val kc = LocalKifafColors.current
    var name by remember(shop.name) { mutableStateOf(shop.name) }
    var nameAr by remember(shop.nameAr) { mutableStateOf(shop.nameAr) }
    var trn by remember(shop.trn) { mutableStateOf(shop.trn) }
    var phone by remember(shop.phone) { mutableStateOf(shop.phone) }
    var address by remember(shop.address) { mutableStateOf(shop.address) }
    var webhook by remember(shop.webhookUrl) { mutableStateOf(shop.webhookUrl) }
    var nextOrderNumInput by remember(shop.nextOrderNumber) { mutableStateOf(shop.nextOrderNumber.toString()) }

    var newStaffName by rememberSaveable { mutableStateOf("") }
    var newStaffPin by rememberSaveable { mutableStateOf("") }
    var newStaffRole by rememberSaveable { mutableStateOf("front_desk") }
    var roleMenuOpen by remember { mutableStateOf(false) }

    var newCategoryName by rememberSaveable { mutableStateOf("") }
    var newTailorName by rememberSaveable { mutableStateOf("") }
    var newTailorRate by rememberSaveable { mutableStateOf("45") }

    var staffToDelete by remember { mutableStateOf<StaffEntity?>(null) }
    var isExportingHtml by remember { mutableStateOf(false) }
    var isWorkingBackup by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<String, BackupSummary>?>(null) }
    var showScriptGuideDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onUploadLogo(uri) }

    val backupSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorkingBackup = true
                val ok = runCatching {
                    val json = onBuildFullBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open destination file")
                    }
                }.isSuccess
                isWorkingBackup = false
                Toast.makeText(
                    context,
                    if (ok) "Full backup (.json) saved safely! Keep it before uninstalling." else "Could not save backup file.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val backupRestorePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorkingBackup = true
                val readRes = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Could not read selected file")
                    }
                }
                isWorkingBackup = false
                readRes.onSuccess { rawJson ->
                    onInspectBackupJson(rawJson).onSuccess { summary ->
                        pendingRestore = rawJson to summary
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Invalid backup file", Toast.LENGTH_LONG).show()
                    }
                }.onFailure {
                    Toast.makeText(context, "Could not open selected backup file", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val htmlExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExportingHtml = true
                val ok = runCatching {
                    val html = onBuildExportHtml()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(html.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open destination stream")
                    }
                }.isSuccess
                isExportingHtml = false
                Toast.makeText(
                    context,
                    if (ok) "HTML app & all synced data saved! Open in any browser." else "Could not export HTML website.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeCompany != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cloud License & Account",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = BurnishedGold
                    )
                    Text(
                        text = "${activeCompany.shopName} (${activeCompany.companyCode}) • ${activeCompany.plan.uppercase(Locale.US)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = PureWhite
                    )
                    Text(
                        text = "Account: $userEmail • Expires: ${formatExpiryShort(activeCompany.expiresAtMillis)}",
                        fontSize = 11.5.sp,
                        color = GoldLight
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSuperAdmin) {
                            Button(
                                onClick = onOpenSuperAdmin,
                                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = NavyObsidian),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(42.dp).testTag("settings_super_admin_btn")
                            ) {
                                Text("Super Admin", fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = onSwitchCompany,
                            border = BorderStroke(1.dp, GoldLight),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(42.dp).testTag("settings_switch_company_btn")
                        ) {
                            Text("Switch Company", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, CrimsonError),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.height(42.dp).testTag("settings_sign_out_btn")
                        ) {
                            Text("Sign Out", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFFCA5A5))
                        }
                    }
                }
            }
        }

        // Appearance / Theme Switcher Card (Light / Dark Mode)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = "Theme Mode",
                            tint = if (isDarkTheme) GoldLight else GoldDark
                        )
                        Column {
                            Text(
                                "Appearance Theme",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = kc.textPrimary
                            )
                            Text(
                                if (isDarkTheme) "Dark Mode Active • Soft Obsidian" else "Light Mode Active • Warm Ivory",
                                fontSize = 11.5.sp,
                                color = kc.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleTheme,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NavyObsidian,
                            checkedTrackColor = BurnishedGold,
                            uncheckedThumbColor = PureWhite,
                            uncheckedTrackColor = kc.textMuted
                        ),
                        modifier = Modifier.testTag("settings_theme_toggle")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleTheme(false) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!isDarkTheme) NavyObsidian else kc.subtleBg,
                            contentColor = if (!isDarkTheme) GoldLight else kc.textPrimary
                        ),
                        border = BorderStroke(1.dp, if (!isDarkTheme) BurnishedGold else kc.slateBorder),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_light_mode_btn")
                    ) {
                        Icon(Icons.Default.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Light Mode", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = { onToggleTheme(true) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkTheme) BurnishedGold else kc.subtleBg,
                            contentColor = if (isDarkTheme) NavyObsidian else kc.textPrimary
                        ),
                        border = BorderStroke(1.dp, if (isDarkTheme) BurnishedGold else kc.slateBorder),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_dark_mode_btn")
                    ) {
                        Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dark Mode", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }

        // Lock-Screen & Closed-App Notification Controls
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, if (bgMonitorEnabled) kc.emerald else kc.slateBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Lock-Screen Alerts",
                            tint = if (bgMonitorEnabled) kc.emerald else kc.textMuted
                        )
                        Column {
                            Text(
                                "Lock-Screen & Closed-App Alerts",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.5.sp,
                                color = kc.textPrimary
                            )
                            Text(
                                if (bgMonitorEnabled) {
                                    "Active • Rings for KOT, Intercom & Due Dates even when locked or closed"
                                } else {
                                    "Paused • Turn ON to receive alerts while app is closed or screen locked"
                                },
                                fontSize = 11.sp,
                                color = kc.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = bgMonitorEnabled,
                        onCheckedChange = onToggleBgMonitor,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = kc.emerald
                        ),
                        modifier = Modifier.testTag("settings_bg_monitor_toggle")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestNotification,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_test_lock_notif_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = kc.goldText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Lock Alert", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.goldText)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            } else {
                                Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        border = BorderStroke(1.dp, kc.blue),
                        modifier = Modifier.weight(1f).height(44.dp).testTag("settings_os_notif_btn")
                    ) {
                        Text("Phone Notification Settings", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.blue, maxLines = 1)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shop Profile & Google Sheets Cloud Sync", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Shop Name (AR)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = trn, onValueChange = { trn = it }, label = { Text("UAE VAT TRN") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = nextOrderNumInput,
                    onValueChange = { v -> nextOrderNumInput = v.filter { it.isDigit() }.take(7) },
                    label = { Text("Next Order # (Custom Start Number)") },
                    supportingText = { Text("Sequential invoices: FF-2026-1, FF-2026-2, FF-2026-3... Owner can set starting bill number anytime.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_next_order_number_input")
                )
                val looksLikeSheetLink = webhook.trim().contains("docs.google.com/spreadsheets", ignoreCase = true)
                OutlinedTextField(
                    value = webhook,
                    onValueChange = { webhook = it },
                    label = { Text("Google Sheets Webhook URL") },
                    isError = looksLikeSheetLink,
                    supportingText = {
                        Text(
                            if (looksLikeSheetLink) {
                                "Paste the Apps Script Web App URL (script.google.com/macros/s/.../exec), not the Google Sheet link."
                            } else {
                                "Deploy Apps Script as Web App (Execute as: Me, Who has access: Anyone) ending in /exec."
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_webhook_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (cloudSyncStatus.isError) kc.crimsonSoft else kc.emeraldSoft,
                    border = BorderStroke(
                        1.dp,
                        if (cloudSyncStatus.isError) kc.crimson.copy(alpha = 0.5f) else kc.emerald.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (cloudSyncStatus.isSyncing) "Syncing with Google Sheets..." else "Google Sheets Backup Status",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = if (cloudSyncStatus.isError) kc.crimson else kc.emerald
                                )
                                Text(
                                    text = cloudSyncStatus.lastMessage,
                                    fontSize = 11.sp,
                                    color = kc.textPrimary
                                )
                                if (cloudSyncStatus.lastSyncedAt.isNotBlank()) {
                                    Text(
                                        text = "Last sync: ${cloudSyncStatus.lastSyncedAt}",
                                        fontSize = 10.sp,
                                        color = kc.textMuted
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (webhook.trim() != shop.webhookUrl ||
                                        nextOrderNumInput != shop.nextOrderNumber.toString() ||
                                        name != shop.name ||
                                        nameAr != shop.nameAr ||
                                        trn != shop.trn ||
                                        phone != shop.phone ||
                                        address != shop.address
                                    ) {
                                        onSaveShop(name, nameAr, trn, phone, address, webhook, nextOrderNumInput)
                                    } else {
                                        onSyncNow()
                                    }
                                },
                                enabled = !cloudSyncStatus.isSyncing,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settings_backup_sync_btn")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup & Sync All Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showScriptGuideDialog = true },
                                border = BorderStroke(1.dp, kc.slateBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("settings_apps_script_guide_btn")
                            ) {
                                Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(15.dp), tint = kc.textPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Apps Script (Code.gs)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary, maxLines = 1)
                            }
                            if (webhook.trim() != DEFAULT_WEBHOOK_URL) {
                                OutlinedButton(
                                    onClick = { webhook = DEFAULT_WEBHOOK_URL },
                                    border = BorderStroke(1.dp, BurnishedGold),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp).testTag("settings_reset_webhook_btn")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp), tint = kc.goldText)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset Default URL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.goldText, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val customLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                    ) {
                        if (customLogoFile != null) {
                            AsyncImage(
                                model = customLogoFile,
                                contentDescription = shop.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.kifaf_brand_logo),
                                contentDescription = shop.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Text("Upload Shop Logo", fontSize = 12.sp)
                    }
                    if (shop.logoPath.isNotBlank()) {
                        TextButton(onClick = onRemoveLogo) {
                            Text("Reset Default", color = kc.crimson, fontSize = 12.sp)
                        }
                    }
                }

                Button(
                    onClick = { onSaveShop(name, nameAr, trn, phone, address, webhook, nextOrderNumInput) },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_shop_settings_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Shop Settings", fontWeight = FontWeight.Bold)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Staff & 4-Digit PINs", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newStaffName, onValueChange = { newStaffName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(
                        value = newStaffPin,
                        onValueChange = { v -> newStaffPin = v.filter { it.isDigit() }.take(4) },
                        label = { Text("4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        val label = when (newStaffRole) {
                            "admin" -> "Owner / Admin (Full Access)"
                            "cutting_master" -> "Cutting Master (Orders Only)"
                            "tailor" -> "Tailor (Drawings & 8 Sizes Only)"
                            "delivery" -> "Staff (Delivery / POS)"
                            else -> "Staff (Front Desk / Sales)"
                        }
                        OutlinedTextField(value = label, onValueChange = {}, readOnly = true, label = { Text("Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Box(modifier = Modifier.matchParentSize().clickable { roleMenuOpen = true })
                        DropdownMenu(expanded = roleMenuOpen, onDismissRequest = { roleMenuOpen = false }) {
                            listOf(
                                "front_desk" to "Staff (Front Desk — No Reports)",
                                "cutting_master" to "Master (Orders / KOT Only)",
                                "tailor" to "Tailor (Drawings & 8 Sizes Only)",
                                "delivery" to "Staff (Delivery / POS — No Reports)",
                                "admin" to "Owner / Admin (Full Access)"
                            ).forEach { (r, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { newStaffRole = r; roleMenuOpen = false })
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAddStaff(newStaffName, newStaffPin, newStaffRole)
                            newStaffName = ""
                            newStaffPin = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Staff")
                    }
                }

                HorizontalDivider(color = kc.sandBorder)

                staffList.forEach { st ->
                    var pinEdit by remember(st.id, st.pin) { mutableStateOf(st.pin) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(st.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = kc.textPrimary)
                            Surface(shape = RoundedCornerShape(999.dp), color = kc.blueSoft) {
                                Text(st.roleLabel, fontSize = 10.sp, color = kc.blue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }
                        OutlinedTextField(
                            value = pinEdit,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() }.take(4)
                                pinEdit = clean
                                if (clean.length == 4) onUpdateStaffPin(st, clean)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(86.dp)
                        )
                        if (st.id != "st1") {
                            IconButton(onClick = { staffToDelete = st }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete staff", tint = kc.crimson)
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(999.dp), color = kc.amberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                                Text("Owner", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = kc.goldText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = kc.sandBorder)
                }
            }
        }

        // POS & Catalog Categories Manager
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("POS & Catalog Categories (${categories.size})", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = { Text("New Category Name") },
                        placeholder = { Text("e.g. Perfumes, Tarha, Couture") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_new_category_input")
                    )
                    Button(
                        onClick = {
                            val clean = newCategoryName.trim()
                            if (clean.isNotEmpty()) {
                                onAddCategory(clean)
                                newCategoryName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                        ),
                        modifier = Modifier.testTag("settings_add_category_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                HorizontalDivider(color = kc.sandBorder)
                val coreCatIds = setOf("cat_abayas", "cat_readymade", "cat_sheilas", "cat_bags")
                categories.forEach { cat ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = kc.textPrimary)
                        if (cat.id !in coreCatIds) {
                            IconButton(
                                onClick = { onDeleteCategory(cat.id) },
                                modifier = Modifier.testTag("delete_category_${cat.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ${cat.name}", tint = kc.crimson)
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(999.dp), color = kc.subtleBg, border = BorderStroke(1.dp, kc.slateBorder)) {
                                Text("Default", fontSize = 10.sp, color = kc.textMuted, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = kc.sandBorder)
                }
            }
        }

        // Tailors & Workshop Masters Manager
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tailors & Workshop Masters (${tailors.size})", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                Text(
                    "Tailor staff PIN accounts added above with role 'Tailor' automatically receive only orders assigned to their matching Tailor name.",
                    fontSize = 11.sp,
                    color = kc.textMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTailorName,
                        onValueChange = { newTailorName = it },
                        label = { Text("Tailor Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("settings_new_tailor_name_input")
                    )
                    OutlinedTextField(
                        value = newTailorRate,
                        onValueChange = { v -> newTailorRate = v.filter { it.isDigit() || it == '.' } },
                        label = { Text("Wage AED") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f).testTag("settings_new_tailor_rate_input")
                    )
                    Button(
                        onClick = {
                            val clean = newTailorName.trim()
                            if (clean.isNotEmpty()) {
                                onAddTailor(clean, newTailorRate)
                                newTailorName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                        modifier = Modifier.testTag("settings_add_tailor_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                HorizontalDivider(color = kc.sandBorder)
                tailors.forEach { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = kc.textPrimary)
                            Text("Piece Rate: ${String.format(Locale.US, "%.0f", t.rate)} AED", fontSize = 11.sp, color = kc.textMuted)
                        }
                        if (tailors.size > 1) {
                            IconButton(
                                onClick = { onDeleteTailor(t.id) },
                                modifier = Modifier.testTag("delete_tailor_${t.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete ${t.name}", tint = kc.crimson)
                            }
                        }
                    }
                    HorizontalDivider(color = kc.sandBorder)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Standalone Website (.html)", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                Text(
                    text = "Exports a complete single-file HTML replica pre-loaded with all current Orders, Drawings, Photos, Stock Catalog, Staff PINs, Shop Logo & Google Sheets 2-way Sync.",
                    fontSize = 12.sp,
                    color = kc.textMuted
                )
                if (isExportingHtml) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { htmlExportLauncher.launch("kifaf_couture_atelier.html") },
                        enabled = !isExportingHtml,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("export_html_website_btn")
                    ) {
                        Text(if (isExportingHtml) "Packing Data..." else "Save .html File", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isExportingHtml = true
                                runCatching {
                                    val html = onBuildExportHtml()
                                    val outFile = withContext(Dispatchers.IO) {
                                        val cacheDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                                        File(cacheDir, "kifaf_couture_atelier.html").apply {
                                            writeText(html, Charsets.UTF_8)
                                        }
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/html"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${shop.name} App & Synced Data (HTML)")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Send Website HTML"))
                                }.onFailure {
                                    Toast.makeText(context, "Could not share HTML file", Toast.LENGTH_SHORT).show()
                                }
                                isExportingHtml = false
                            }
                        },
                        enabled = !isExportingHtml,
                        border = BorderStroke(1.dp, kc.blue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("share_html_website_btn")
                    ) {
                        Text("Share / Send HTML", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.blue, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, kc.emerald)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Full Device Backup & Restore (.json)", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                Text(
                    text = "Uninstalling this app erases local product photos, sketches, logo, catalog stock & PINs. Save a complete backup file before deleting, and upload it here after reinstalling.",
                    fontSize = 12.sp,
                    color = kc.textMuted
                )
                if (isWorkingBackup) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            backupSaveLauncher.launch("KIFAF_Couture_Backup_$dateStr.json")
                        },
                        enabled = !isWorkingBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("save_full_backup_btn")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Save Backup", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isWorkingBackup = true
                                runCatching {
                                    val json = onBuildFullBackupJson()
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    val outFile = withContext(Dispatchers.IO) {
                                        val cacheDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                                        File(cacheDir, "KIFAF_Couture_Backup_$dateStr.json").apply {
                                            writeText(json, Charsets.UTF_8)
                                        }
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${shop.name} Full Data Backup (.json)")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Send Backup File"))
                                }.onFailure {
                                    Toast.makeText(context, "Could not share backup file", Toast.LENGTH_SHORT).show()
                                }
                                isWorkingBackup = false
                            }
                        },
                        enabled = !isWorkingBackup,
                        border = BorderStroke(1.dp, kc.emerald),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("share_full_backup_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = kc.emerald, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Send Backup", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.emerald, maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = { backupRestorePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    enabled = !isWorkingBackup,
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_restore_backup_btn")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload / Restore Backup (.json)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (appAccessLogs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent App Opens (All Devices)", fontWeight = FontWeight.Black, fontSize = 14.5.sp, color = kc.textPrimary)
                    appAccessLogs.take(8).forEachIndexed { idx, rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${rec.staffName} (${rec.roleLabel})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary, modifier = Modifier.weight(1f))
                            Text("${rec.dateTimeDisplay} • ${rec.deviceName}", fontSize = 10.5.sp, color = kc.textMuted)
                        }
                        if (idx < appAccessLogs.take(8).lastIndex) HorizontalDivider(color = kc.sandBorder)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    pendingRestore?.let { (rawJson, summary) ->
        AlertDialog(
            onDismissRequest = { if (!isWorkingBackup) pendingRestore = null },
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "Backup: ${summary.shopName}\n" +
                        "Exported: ${summary.exportedAt}\n\n" +
                        "• ${summary.ordersCount} Bespoke Orders (with photos & sketches)\n" +
                        "• ${summary.productsCount} Catalog Items\n" +
                        "• ${summary.retailSalesCount} POS Bills\n" +
                        "• ${summary.expensesCount} Expenses\n" +
                        "• ${summary.staffCount} Staff Accounts & PINs\n\n" +
                        "Restoring will replace current local app data with this backup."
                )
            },
            confirmButton = {
                Button(
                    enabled = !isWorkingBackup,
                    onClick = {
                        scope.launch {
                            isWorkingBackup = true
                            onRestoreBackupJson(rawJson)
                            isWorkingBackup = false
                            pendingRestore = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) { Text("Restore All Data") }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorkingBackup,
                    onClick = { pendingRestore = null }
                ) { Text("Cancel") }
            }
        )
    }

    if (staffToDelete != null) {
        val target = staffToDelete!!
        AlertDialog(
            onDismissRequest = { staffToDelete = null },
            title = { Text("Remove Staff") },
            text = { Text("Remove ${target.name} from staff list?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaff(target.id)
                        staffToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { staffToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showScriptGuideDialog) {
        AlertDialog(
            onDismissRequest = { showScriptGuideDialog = false },
            title = {
                Text(
                    "Google Sheets Apps Script (Code.gs)",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "1. Open your Google Sheet → Extensions → Apps Script.\n" +
                            "2. Replace Code.gs with the script below & Save.\n" +
                            "3. Click Deploy → New deployment → Web app.\n" +
                            "4. Set Execute as: Me, Who has access: Anyone.\n" +
                            "5. Paste the generated /exec URL into Webhook URL.",
                        fontSize = 12.sp,
                        color = kc.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.slateBorder)
                    ) {
                        Text(
                            text = CloudSyncService.GOOGLE_APPS_SCRIPT_TEMPLATE,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = kc.textPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(
                            ClipData.newPlainText("KIFAF Code.gs", CloudSyncService.GOOGLE_APPS_SCRIPT_TEMPLATE)
                        )
                        Toast.makeText(context, "Code.gs copied! Paste into Google Apps Script.", Toast.LENGTH_LONG).show()
                        showScriptGuideDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    modifier = Modifier.testTag("copy_apps_script_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Code.gs", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScriptGuideDialog = false }) { Text("Close") }
            }
        )
    }
}
