package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.net.Uri
import kotlinx.coroutines.launch
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

fun currentYearMonthString(): String {
    return SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
}

fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = fmt.parse(yearMonth) ?: cal.time
        cal.add(Calendar.MONTH, deltaMonths)
        fmt.format(cal.time)
    }.getOrDefault(yearMonth)
}

fun LazyListScope.vatAndExpensesItems(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    retailSales: List<RetailSaleEntity>,
    expenses: List<ExpenseEntity>,
    selectedYearMonth: String,
    onChangeYearMonth: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onDeleteExpense: (String) -> Unit,
    onToast: (String) -> Unit
) {
    item(key = "vat_report_card") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var savedPdfUri by remember { mutableStateOf<Uri?>(null) }

        val monthOrders = remember(orders, selectedYearMonth) {
            orders.filter {
                it.status != OrderStatus.REFUNDED &&
                    AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth)
            }
        }
        val monthSales = remember(retailSales, selectedYearMonth) {
            retailSales.filter {
                !it.status.equals("Refunded", ignoreCase = true) &&
                    AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth)
            }
        }
        val refundedCount = remember(orders, retailSales, selectedYearMonth) {
            val oRef = orders.count {
                it.status == OrderStatus.REFUNDED &&
                    AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth)
            }
            val sRef = retailSales.count {
                it.status.equals("Refunded", ignoreCase = true) &&
                    AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth)
            }
            oRef + sRef
        }
        val monthExpenses = remember(expenses, selectedYearMonth) {
            expenses.filter { AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth) }
        }

        val csvLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->
            if (uri != null) {
                val csvText = AtelierPrintManager.buildMonthlyVatCsv(
                    shop = shop,
                    yearMonth = selectedYearMonth,
                    monthOrders = monthOrders,
                    monthSales = monthSales,
                    monthExpenses = monthExpenses
                )
                val ok = AtelierPrintManager.writeTextToUri(context, uri, csvText)
                onToast(
                    if (ok) "VAT Report CSV saved (${AtelierPrintManager.formatMonthLabel(selectedYearMonth)})"
                    else "Could not save CSV file"
                )
            }
        }

        val pdfLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/pdf")
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val res = AtelierPrintManager.exportMonthlyVatPdfToUri(
                        context = context,
                        shop = shop,
                        yearMonth = selectedYearMonth,
                        monthOrders = monthOrders,
                        monthSales = monthSales,
                        monthExpenses = monthExpenses,
                        outputUri = uri
                    )
                    if (res.isSuccess) {
                        savedPdfUri = uri
                        onToast("Monthly Report PDF saved! Tap Open PDF or Print Report.")
                    } else {
                        onToast("Could not save PDF: ${res.exceptionOrNull()?.message ?: "Error"}")
                    }
                }
            }
        }

        val bespokeNet = monthOrders.sumOf { it.netTotal }
        val bespokeVat = monthOrders.sumOf { it.vat }
        val posNet = monthSales.sumOf { it.subtotal }
        val posVat = monthSales.sumOf { it.vat }

        val totalSalesNet = bespokeNet + posNet
        val totalOutputVat = bespokeVat + posVat
        val totalSalesGross = totalSalesNet + totalOutputVat

        val totalExpenses = monthExpenses.sumOf { it.amount }
        val totalInputVat = monthExpenses.sumOf { it.vatAmount }
        val expensesNet = totalExpenses - totalInputVat
        val netVatPayable = totalOutputVat - totalInputVat
        val estimatedNetProfit = totalSalesNet - expensesNet

        val kc = LocalKifafColors.current
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Monthly UAE 5% VAT Return Report",
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = kc.textPrimary
                )

                // Month Switcher
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onChangeYearMonth(shiftYearMonth(selectedYearMonth, -1)) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("vat_prev_month_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month", tint = kc.textPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = AtelierPrintManager.formatMonthLabel(selectedYearMonth),
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = kc.textPrimary
                            )
                            Text(
                                text = "TRN: ${shop.trn} • $selectedYearMonth",
                                fontSize = 10.5.sp,
                                color = kc.textMuted
                            )
                        }
                        IconButton(
                            onClick = { onChangeYearMonth(shiftYearMonth(selectedYearMonth, 1)) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("vat_next_month_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month", tint = kc.textPrimary)
                        }
                    }
                }

                // VAT Summary Breakdown
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VatSummaryRow("Bespoke Sales (${monthOrders.size})", "Net ${AtelierPrintManager.formatMoney(bespokeNet)}", "VAT ${AtelierPrintManager.formatMoney(bespokeVat)}", kc.textPrimary)
                        VatSummaryRow("POS Retail Sales (${monthSales.size})", "Net ${AtelierPrintManager.formatMoney(posNet)}", "VAT ${AtelierPrintManager.formatMoney(posVat)}", kc.textPrimary)
                        HorizontalDivider(color = kc.sandBorder)
                        VatSummaryRow("Total Output VAT (Sales)", AtelierPrintManager.formatMoney(totalSalesGross), "+ ${AtelierPrintManager.formatMoney(totalOutputVat)}", kc.emerald)
                        VatSummaryRow("Expenses Input VAT (${monthExpenses.size})", AtelierPrintManager.formatMoney(totalExpenses), "- ${AtelierPrintManager.formatMoney(totalInputVat)}", kc.crimson)
                        HorizontalDivider(color = BurnishedGold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Net VAT Payable", fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = kc.textPrimary)
                            Text(
                                text = AtelierPrintManager.formatMoney(netVatPayable),
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = if (netVatPayable >= 0) kc.goldText else kc.emerald
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monthly Net Profit (Excl. VAT)", fontSize = 11.5.sp, color = kc.textMuted, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = AtelierPrintManager.formatMoney(estimatedNetProfit),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (estimatedNetProfit >= 0) kc.emerald else kc.crimson
                            )
                        }
                        if (refundedCount > 0) {
                            Text(
                                text = "$refundedCount refunded bill(s) in this month excluded from Output VAT & sales.",
                                fontSize = 10.5.sp,
                                color = kc.textMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Download Buttons (PDF + CSV + Direct Print)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                pdfLauncher.launch("KIFAF_Monthly_Report_${selectedYearMonth}.pdf")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                contentColor = if (kc.isDark) NavyObsidian else PureWhite
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("download_vat_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download PDF", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }

                        Button(
                            onClick = {
                                AtelierPrintManager.printMonthlyVatReport(
                                    context = context,
                                    shop = shop,
                                    yearMonth = selectedYearMonth,
                                    monthOrders = monthOrders,
                                    monthSales = monthSales,
                                    monthExpenses = monthExpenses
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("print_vat_report_btn")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print Report", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            csvLauncher.launch("KIFAF_VAT_Report_${selectedYearMonth}.csv")
                        },
                        border = BorderStroke(1.dp, kc.emerald),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.emerald),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("download_vat_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download Excel / CSV (${AtelierPrintManager.formatMonthLabel(selectedYearMonth)})", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }

                    savedPdfUri?.let { uri ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.emeraldSoft,
                            border = BorderStroke(1.dp, kc.emerald)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "PDF Downloaded!",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = kc.emerald
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { AtelierPrintManager.openSavedPdfUri(context, uri) }) {
                                        Text("Open PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                    }
                                    Button(
                                        onClick = {
                                            AtelierPrintManager.printMonthlyVatReport(
                                                context = context,
                                                shop = shop,
                                                yearMonth = selectedYearMonth,
                                                monthOrders = monthOrders,
                                                monthSales = monthSales,
                                                monthExpenses = monthExpenses
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Print Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    item(key = "expenses_list_card") {
        val kc = LocalKifafColors.current
        val monthExpenses = remember(expenses, selectedYearMonth) {
            expenses.filter { AtelierPrintManager.matchesYearMonth(it.dateIso, it.createdAtMillis, selectedYearMonth) }
        }
        val monthTotal = monthExpenses.sumOf { it.amount }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Atelier Expenses (${monthExpenses.size})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            color = kc.textPrimary
                        )
                        Text(
                            text = "${AtelierPrintManager.formatMonthLabel(selectedYearMonth)} Total: ${AtelierPrintManager.formatMoney(monthTotal)}",
                            fontSize = 11.5.sp,
                            color = kc.crimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onOpenAddExpense,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("add_expense_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Expense", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }

                if (monthExpenses.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, tint = kc.textMuted)
                            Text(
                                text = "No expenses recorded for ${AtelierPrintManager.formatMonthLabel(selectedYearMonth)}. Tap \"Add Expense\" to log fabric, rent, wages, or bills.",
                                fontSize = 12.sp,
                                color = kc.textMuted
                            )
                        }
                    }
                } else {
                    monthExpenses.forEachIndexed { idx, exp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = exp.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = kc.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(shape = RoundedCornerShape(999.dp), color = kc.amberSoft) {
                                        Text(
                                            text = exp.category,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = kc.goldText,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("${exp.paymentMode} • ${AtelierPrintManager.formatDateTime(exp.dateIso)}")
                                        if (exp.vatAmount > 0.0) {
                                            append(" • Input VAT ${AtelierPrintManager.formatMoney(exp.vatAmount)}")
                                        }
                                        if (exp.notes.isNotBlank()) {
                                            append(" • ${exp.notes}")
                                        }
                                    },
                                    fontSize = 10.5.sp,
                                    color = kc.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "-${AtelierPrintManager.formatMoney(exp.amount)}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.5.sp,
                                    color = kc.crimson
                                )
                                IconButton(
                                    onClick = { onDeleteExpense(exp.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = kc.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (idx < monthExpenses.lastIndex) HorizontalDivider(color = kc.sandBorder)
                    }
                }
            }
        }
    }
}

@Composable
private fun VatSummaryRow(
    title: String,
    midText: String,
    rightText: String,
    rightColor: Color
) {
    val kc = LocalKifafColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
            Text(midText, fontSize = 10.5.sp, color = kc.textMuted)
        }
        Text(rightText, fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = rightColor)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amountInput: String, includesVat: Boolean, paymentMode: String, notes: String) -> Unit
) {
    val categories = listOf(
        "Fabric & Lace",
        "Tailor Wages",
        "Rent & Utilities",
        "Packaging",
        "Staff Salary",
        "Marketing",
        "Other"
    )
    val payModes = listOf("Cash", "Card", "Bank Transfer")

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.first()) }
    var amount by remember { mutableStateOf("") }
    var includesVat by remember { mutableStateOf(true) }
    var paymentMode by remember { mutableStateOf("Cash") }
    var notes by remember { mutableStateOf("") }

    val kc = LocalKifafColors.current
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0
    val previewVat = if (includesVat && parsedAmount > 0.0) parsedAmount * (5.0 / 105.0) else 0.0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Add Atelier Expense", fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Expense Title *") },
                        placeholder = { Text("e.g. Japanese Nada Fabric Roll") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                    )

                    Text("Category", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = cat == category
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { category = cat },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) AtelierBlue else kc.subtleBg,
                                border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PureWhite else kc.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount (AED) *") },
                        placeholder = { Text("0.00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { includesVat = !includesVat }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = includesVat,
                            onCheckedChange = { includesVat = it },
                            colors = CheckboxDefaults.colors(checkedColor = if (kc.isDark) BurnishedGold else GoldDark)
                        )
                        Column {
                            Text("Includes 5% UAE Input VAT", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
                            if (previewVat > 0.0) {
                                Text(
                                    text = "Reclaimable Input VAT: ${AtelierPrintManager.formatMoney(previewVat)}",
                                    fontSize = 10.5.sp,
                                    color = kc.emerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text("Payment Mode", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.textPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        payModes.forEach { mode ->
                            val selected = mode == paymentMode
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { paymentMode = mode },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) kc.amberSoft else kc.subtleBg,
                                border = BorderStroke(1.5.dp, if (selected) BurnishedGold else kc.slateBorder)
                            ) {
                                Text(
                                    text = mode,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) kc.goldText else kc.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Supplier / Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(title, category, amount, includesVat, paymentMode, notes)
                            onDismiss()
                        },
                        enabled = title.trim().isNotEmpty() && parsedAmount > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                        modifier = Modifier.testTag("save_expense_btn")
                    ) {
                        Text("Save Expense", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
