package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.CustomerCallRecord
import com.example.data.CustomerSummary
import com.example.data.CustomerVipTier
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ShopSettingsEntity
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
import com.example.util.CustomerCallLogStore
import com.example.util.DocPrintTab
import java.io.File

enum class CustomerFilterMode(val label: String) {
    ALL("All Clients"),
    READY("Ready Pickup"),
    VIP_ONLY("VIP & Gold"),
    TOP_PAID("Top Paying")
}

fun dialAndLogCustomerCall(
    context: android.content.Context,
    customerName: String,
    mobile: String,
    invoiceNo: String,
    onCallCustomer: (String, String, String) -> Unit
) {
    val clean = mobile.trim()
    if (clean.isEmpty()) return
    onCallCustomer(customerName, clean, invoiceNo)
    val dialNumber = clean.filter { it.isDigit() || it == '+' }.ifBlank { clean }
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun matchingCallLogsForCustomer(
    customer: CustomerSummary,
    callLogs: List<CustomerCallRecord>
): List<CustomerCallRecord> {
    if (callLogs.isEmpty()) return emptyList()
    val normCust = customer.normalizedDigits.ifBlank { CustomerCallLogStore.normalizeDigits(customer.mobile) }
    val invSet = customer.orders.map { it.invoiceNo }.toSet()
    return callLogs.filter { log ->
        val normLog = log.normalizedDigits.ifBlank { CustomerCallLogStore.normalizeDigits(log.mobile) }
        (normCust.isNotEmpty() && normLog == normCust) ||
            (log.invoiceNo.isNotBlank() && log.invoiceNo in invSet) ||
            (customer.mobile.isNotBlank() && log.mobile.trim() == customer.mobile.trim())
    }.sortedByDescending { it.calledAtMillis }
}

fun LazyListScope.customersDirectoryItems(
    allCustomers: List<CustomerSummary>,
    filteredCustomers: List<CustomerSummary>,
    filterMode: CustomerFilterMode,
    callLogs: List<CustomerCallRecord> = emptyList(),
    onCallCustomer: (String, String, String) -> Unit = { _, _, _ -> },
    onChangeFilter: (CustomerFilterMode) -> Unit,
    onSelectCustomer: (CustomerSummary) -> Unit
) {
    item(key = "vip_summary_banner") {
        val goldCount = allCustomers.count { it.vipTier == CustomerVipTier.GOLD_VIP }
        val vipCount = allCustomers.count { it.vipTier == CustomerVipTier.VIP }
        val readyClients = allCustomers.count { it.readyCount > 0 }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyObsidian,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                        Text("VIP & Client Lookup", color = BurnishedGold, fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = BurnishedGold.copy(alpha = 0.2f)) {
                        Text(
                            text = "Gold: $goldCount • VIP: $vipCount • Ready: $readyClients",
                            color = GoldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Auto-VIP: 2+ orders or 1,500+ AED = VIP • 5+ orders or 3,000+ AED = Gold VIP",
                    color = GoldLight.copy(alpha = 0.9f),
                    fontSize = 10.5.sp
                )
            }
        }
    }

    item(key = "customer_filter_row") {
        val kc = LocalKifafColors.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomerFilterMode.entries.forEach { mode ->
                val selected = filterMode == mode
                OutlinedButton(
                    onClick = { onChangeFilter(mode) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) BurnishedGold else kc.cardBg,
                        contentColor = if (selected) NavyObsidian else kc.textPrimary
                    ),
                    border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("cust_filter_${mode.name.lowercase()}")
                ) {
                    Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }

    if (filteredCustomers.isEmpty()) {
        item(key = "no_customers") {
            val kc = LocalKifafColors.current
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Text(
                    text = "No matching clients found. Try searching by mobile digits, name, or invoice #.",
                    color = kc.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(28.dp)
                )
            }
        }
    } else {
        items(filteredCustomers, key = { it.key }) { customer ->
            val kc = LocalKifafColors.current
            val context = LocalContext.current
            val custCalls = remember(customer.key, callLogs) {
                matchingCallLogsForCustomer(customer, callLogs)
            }
            val lastCall = custCalls.firstOrNull()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectCustomer(customer) }
                    .testTag("customer_card_${customer.key}"),
                shape = RoundedCornerShape(12.dp),
                color = kc.cardBg,
                border = BorderStroke(
                    width = if (customer.readyCount > 0 || customer.vipTier == CustomerVipTier.GOLD_VIP) 1.5.dp else 1.dp,
                    color = when {
                        customer.readyCount > 0 -> kc.emerald
                        customer.vipTier == CustomerVipTier.GOLD_VIP -> BurnishedGold
                        else -> kc.sandBorder
                    }
                )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.name,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.5.sp,
                                color = kc.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = customer.mobile.ifBlank { "No mobile recorded" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = kc.blue
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (customer.mobile.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        dialAndLogCustomerCall(
                                            context = context,
                                            customerName = customer.name,
                                            mobile = customer.mobile,
                                            invoiceNo = customer.lastInvoiceNo,
                                            onCallCustomer = onCallCustomer
                                        )
                                    },
                                    border = BorderStroke(1.dp, kc.emerald),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = kc.emeraldSoft,
                                        contentColor = kc.emerald
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("call_customer_dir_${customer.key}")
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Call ${customer.name}", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            VipTierBadge(tier = customer.vipTier)
                        }
                    }

                    if (lastCall != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = kc.blueSoft
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = kc.blue, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Last Call: ${lastCall.dateTimeDisplay}" +
                                        (if (lastCall.calledBy.isNotBlank()) " (${lastCall.calledBy})" else "") +
                                        " • ${custCalls.size}x",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = kc.blue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Status strip: Instantly answers "Is my abaya ready?"
                    val (statusText, statusBg, statusFg) = when {
                        customer.readyCount > 0 -> Triple(
                            "${customer.readyCount} Abaya Ready for Pickup!",
                            kc.emeraldSoft,
                            kc.emerald
                        )
                        customer.inProgressCount > 0 -> Triple(
                            "${customer.inProgressCount} In Stitching / Cutting (Inv #${customer.lastInvoiceNo})",
                            kc.blueSoft,
                            kc.blue
                        )
                        else -> Triple(
                            "All ${customer.deliveredCount} Order(s) Delivered",
                            kc.subtleBg,
                            kc.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(statusText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = statusFg)
                            Text("All Orders & Drawings →", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = statusFg)
                        }
                    }

                    // Financial breakdown: Paid / Balance / Orders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomerStatPill(
                            label = "Paid",
                            value = AtelierPrintManager.formatMoney(customer.totalPaid),
                            color = kc.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        CustomerStatPill(
                            label = "Balance Due",
                            value = AtelierPrintManager.formatMoney(customer.totalBalanceDue),
                            color = if (customer.totalBalanceDue > 0.0) kc.crimson else kc.emerald,
                            modifier = Modifier.weight(1f)
                        )
                        CustomerStatPill(
                            label = "${customer.orderCount} Orders",
                            value = AtelierPrintManager.formatMoney(customer.totalSpend),
                            color = kc.goldText,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (customer.vipTier == CustomerVipTier.REGULAR) {
                        val toVip = (1500.0 - customer.totalSpend).coerceAtLeast(0.0)
                        Text(
                            text = if (toVip > 0) "Spend ${AtelierPrintManager.formatMoney(toVip)} or 1 more order to reach VIP"
                            else "1 more order to reach VIP",
                            fontSize = 10.sp,
                            color = kc.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VipTierBadge(tier: CustomerVipTier) {
    val kc = LocalKifafColors.current
    val (bg, fg, border) = when (tier) {
        CustomerVipTier.GOLD_VIP -> Triple(NavyObsidian, BurnishedGold, BurnishedGold)
        CustomerVipTier.VIP -> Triple(kc.amberSoft, kc.amberOnSoft, BurnishedGold)
        CustomerVipTier.REGULAR -> Triple(kc.subtleBg, kc.textMuted, kc.slateBorder)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (tier != CustomerVipTier.REGULAR) {
                Icon(
                    imageVector = if (tier == CustomerVipTier.GOLD_VIP) Icons.Default.WorkspacePremium else Icons.Default.Star,
                    contentDescription = null,
                    tint = if (tier == CustomerVipTier.GOLD_VIP) BurnishedGold else kc.amber,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = tier.label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                color = fg
            )
        }
    }
}

@Composable
private fun CustomerStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = kc.subtleBg,
        border = BorderStroke(1.dp, kc.sandBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, fontSize = 9.5.sp, color = kc.textMuted, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, fontSize = 11.5.sp, color = color, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerDetailsDialog(
    shop: ShopSettingsEntity,
    customer: CustomerSummary,
    callLogs: List<CustomerCallRecord> = emptyList(),
    onCallCustomer: (String, String, String) -> Unit = { _, _, _ -> },
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onDismiss: () -> Unit,
    onNewOrderForCustomer: (CustomerSummary) -> Unit,
    onApplyPieceToOrder: ((CustomerSummary, BespokeAbayaItem, Boolean) -> Unit)? = null,
    onOpenPrint: (OrderEntity, DocPrintTab) -> Unit,
    onShareOrderPdf: (OrderEntity, DocPrintTab) -> Unit = { _, _ -> },
    onOpenSettlement: (OrderEntity) -> Unit,
    isFromBespokeDraft: Boolean = false
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var zoomedImagePath by remember { mutableStateOf<String?>(null) }
    val custCalls = remember(customer.key, callLogs) {
        matchingCallLogsForCustomer(customer, callLogs)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = customer.name,
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VipTierBadge(tier = customer.vipTier)
                        }
                        Text(
                            text = "${customer.mobile} • ${customer.orders.size} Total Separate Order(s)",
                            color = GoldLight,
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Totals Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CustomerStatPill("Total Paid", AtelierPrintManager.formatMoney(customer.totalPaid), kc.emerald, Modifier.weight(1f))
                        CustomerStatPill("Balance Due", AtelierPrintManager.formatMoney(customer.totalBalanceDue), if (customer.totalBalanceDue > 0) kc.crimson else kc.emerald, Modifier.weight(1f))
                        CustomerStatPill("${customer.orderCount} Active", AtelierPrintManager.formatMoney(customer.totalSpend), kc.goldText, Modifier.weight(1f))
                    }

                    // Quick Customer Actions
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (customer.mobile.isNotBlank()) {
                            Button(
                                onClick = {
                                    dialAndLogCustomerCall(
                                        context = context,
                                        customerName = customer.name,
                                        mobile = customer.mobile,
                                        invoiceNo = customer.lastInvoiceNo,
                                        onCallCustomer = onCallCustomer
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                modifier = Modifier.testTag("customer_details_call_btn")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Call Customer", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Call Client", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                AtelierPrintManager.shareToWhatsApp(
                                    context,
                                    customer.mobile,
                                    "✨ *${shop.name}* ✨\nDear *${customer.name}*, warm greetings from *${shop.name}*!\n──────────\nعزيزتنا *${customer.name}*، تحية طيبة من *${shop.nameAr.ifBlank { shop.name }}* ✨🤍"
                                )
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("WhatsApp", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        if (!isFromBespokeDraft) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onNewOrderForCustomer(customer)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                ),
                                modifier = Modifier.testTag("customer_new_order_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Clean Order", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    // Call History Card (Date & Time Log)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, if (custCalls.isNotEmpty()) kc.blue.copy(alpha = 0.45f) else kc.sandBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = kc.blue, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Customer Call Log (${custCalls.size})",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = kc.textPrimary
                                )
                            }
                            if (custCalls.isEmpty()) {
                                Text(
                                    text = "No calls logged yet. Tap 'Call Client' above to dial and save call date & time.",
                                    fontSize = 10.5.sp,
                                    color = kc.textMuted
                                )
                            } else {
                                custCalls.take(8).forEach { c ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• ${c.dateTimeDisplay}" +
                                                (if (c.invoiceNo.isNotBlank()) " (#${c.invoiceNo})" else ""),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = kc.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (c.calledBy.isNotBlank()) {
                                            Text(
                                                text = c.calledBy,
                                                fontSize = 10.sp,
                                                color = kc.blue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "All Separate Orders (${customer.orders.size}) — Models, Sizes & Drawings",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = kc.textPrimary
                    )

                    customer.orders.forEachIndexed { orderIdx, o ->
                        val isDelivered = o.status == OrderStatus.DELIVERED
                        val isReady = o.status == OrderStatus.READY_FOR_DISPATCH
                        val isRefunded = o.status == OrderStatus.REFUNDED
                        val pieces = remember(o.invoiceNo, o.abayasJson) { parseAbayas(o) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = kc.cardBg,
                            border = BorderStroke(
                                width = if (isReady || isRefunded) 1.5.dp else 1.2.dp,
                                color = when {
                                    isRefunded -> kc.crimson.copy(alpha = 0.6f)
                                    isReady -> kc.emerald
                                    isDelivered -> kc.sandBorder
                                    else -> kc.slateBorder
                                }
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
                                            text = "Order ${orderIdx + 1}: #${o.invoiceNo}",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = kc.textPrimary
                                        )
                                        Text(
                                            text = "Ordered: ${AtelierPrintManager.formatDateTime(o.dateIso)} • Due: ${o.deliveryDate.ifBlank { "-" }}",
                                            fontSize = 10.5.sp,
                                            color = kc.textMuted
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = when {
                                            isRefunded -> kc.crimsonSoft
                                            isReady || isDelivered -> kc.emeraldSoft
                                            else -> kc.amberSoft
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                isRefunded -> "REFUNDED"
                                                isReady -> "READY PICKUP"
                                                else -> o.status
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = when {
                                                isRefunded -> kc.crimson
                                                isReady || isDelivered -> kc.emerald
                                                else -> kc.amberOnSoft
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isRefunded) {
                                        "Refunded: ${AtelierPrintManager.formatMoney(o.refundAmount)}" +
                                            (o.refundReason?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: "")
                                    } else {
                                        "Total: ${AtelierPrintManager.formatMoney(o.grossTotal)} • Paid: ${AtelierPrintManager.formatMoney(o.advancePaid)} • Balance: ${AtelierPrintManager.formatMoney(o.balanceDue)}"
                                    },
                                    fontSize = 11.sp,
                                    color = if (isRefunded || o.balanceDue > 0) kc.crimson else kc.emerald,
                                    fontWeight = FontWeight.SemiBold
                                )

                                pieces.forEachIndexed { pieceIdx, ab ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = kc.subtleBg,
                                        border = BorderStroke(1.dp, kc.sandBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Piece #${pieceIdx + 1} • Model ${ab.modelNumber} (${ab.fabric})",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.5.sp,
                                                    color = kc.blue,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = AtelierPrintManager.formatMoney(ab.price),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = kc.textPrimary
                                                )
                                            }
                                            Text(
                                                text = "Tailor: ${ab.assignedTailor}",
                                                fontSize = 10.5.sp,
                                                color = kc.textMuted
                                            )
                                            Text(
                                                text = "Sizes: 1. Full Len ${ab.m.length} | 2. Slv Len ${ab.m.sleeve} | 3. Regal ${ab.m.armhole} | 4. Slv Open ${ab.m.sleeveEnd} | 5. Chest ${ab.m.chest} | 6. Hip ${ab.m.hip} | 7. Bottom ${ab.m.tapClose.ifBlank { "-" }} | 8. Neck ${ab.m.neckShoulder}" +
                                                    if (ab.m.customBox.isNotBlank()) " | 9. ${ab.m.customBox}" else "",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = kc.textPrimary
                                            )
                                            val shawlFlags = listOfNotNull(
                                                if (ab.shawlSadaWork) "Sada Work" else null,
                                                if (ab.shawlWorkSide) "Work Side" else null
                                            ).joinToString(" • ")
                                            Text(
                                                text = "Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                                    (if (shawlFlags.isNotBlank()) " ($shawlFlags)" else "") +
                                                    (if (ab.workTags.isNotEmpty()) " | Work: ${ab.workTags.joinToString(", ")}" else "") +
                                                    (if (ab.drawingNotes.isNotBlank()) " | Draw Notes: ${ab.drawingNotes}" else "") +
                                                    (if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else ""),
                                                fontSize = 10.5.sp,
                                                color = kc.textMuted
                                            )

                                            val pieceVisuals = listOf(
                                                "Photo" to ab.photoPath,
                                                "Model Sketch" to ab.modelSketchPath,
                                                "Extra Drawing" to ab.extraChartPath,
                                                "Shawl" to ab.shawlSketchPath
                                            ).filter { (_, p) -> p.isNotBlank() && File(p).exists() }

                                            if (pieceVisuals.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    pieceVisuals.forEach { (lbl, path) ->
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            AsyncImage(
                                                                model = File(path),
                                                                contentDescription = "$lbl (tap to zoom)",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier
                                                                    .size(72.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(PureWhite)
                                                                    .border(1.dp, kc.slateBorder, RoundedCornerShape(8.dp))
                                                                    .clickable { zoomedImagePath = path }
                                                            )
                                                            Text(lbl, fontSize = 9.sp, color = kc.textMuted, fontWeight = FontWeight.SemiBold)
                                                        }
                                                    }
                                                }
                                            }

                                            if (onApplyPieceToOrder != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onApplyPieceToOrder(customer, ab, false)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.weight(1f).height(32.dp)
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text("Sizes Only", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                    Button(
                                                        onClick = {
                                                            onDismiss()
                                                            onApplyPieceToOrder(customer, ab, true)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.weight(1f).height(32.dp)
                                                    ) {
                                                        Text("Reorder Model", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isFromBespokeDraft) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onOpenPrint(o, DocPrintTab.ALL) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Print", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { onShareOrderPdf(o, DocPrintTab.CUSTOMER) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669), contentColor = PureWhite),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Customer PDF", fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onShareOrderPdf(o, DocPrintTab.KOT) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Master PDF", fontSize = 11.sp)
                                        }
                                        if (!isDelivered && !isRefunded) {
                                            OutlinedButton(
                                                onClick = {
                                                    AtelierPrintManager.shareToWhatsApp(
                                                        context = context,
                                                        rawPhone = o.mobile,
                                                        message = AtelierPrintManager.buildDueReminderWhatsAppMessage(shop, o)
                                                    )
                                                },
                                                border = BorderStroke(1.dp, if (kc.isDark) BurnishedGold else GoldDark),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = kc.amberSoft,
                                                    contentColor = kc.goldText
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("WA Reminder", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onOpenSettlement(o)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8), contentColor = PureWhite),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Settle & Deliver", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedImagePath?.let { path ->
        Dialog(onDismissRequest = { zoomedImagePath = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                shape = RoundedCornerShape(16.dp),
                color = kc.cardBg
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer Saved Drawing / Photo", fontWeight = FontWeight.Black, fontSize = 14.sp, color = kc.textPrimary)
                        IconButton(onClick = { zoomedImagePath = null }) {
                            Icon(Icons.Default.Clear, contentDescription = "Close preview", tint = kc.textPrimary)
                        }
                    }
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Zoomed saved drawing",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PureWhite)
                            .border(1.dp, kc.slateBorder, RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerDirectoryPopupDialog(
    customers: List<CustomerSummary>,
    callLogs: List<CustomerCallRecord> = emptyList(),
    onCallCustomer: (String, String, String) -> Unit = { _, _, _ -> },
    onSelectCustomer: (CustomerSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val kc = LocalKifafColors.current
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(CustomerFilterMode.ALL) }
    var phoneKeypadMode by remember { mutableStateOf(false) }

    val filtered = remember(customers, search, filterMode) {
        val q = search.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        val base = customers.filter { c ->
            val matchQ = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.mobile.lowercase().contains(q) ||
                (qDigits.length >= 2 && c.normalizedDigits.contains(qDigits)) ||
                c.orders.any { it.invoiceNo.lowercase().contains(q) }
            val matchMode = when (filterMode) {
                CustomerFilterMode.ALL -> true
                CustomerFilterMode.READY -> c.readyCount > 0
                CustomerFilterMode.VIP_ONLY -> c.vipTier != CustomerVipTier.REGULAR
                CustomerFilterMode.TOP_PAID -> c.totalPaid > 0.0
            }
            matchQ && matchMode
        }
        if (filterMode == CustomerFilterMode.TOP_PAID) base.sortedByDescending { it.totalPaid } else base
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 700.dp)
                .testTag("customer_directory_popup"),
            shape = RoundedCornerShape(16.dp),
            color = kc.pageBg,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = BurnishedGold)
                        Column {
                            Text(
                                "Customer Details & Lookup (${customers.size})",
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                            Text(
                                "Tap any customer to view all separate orders, measurements & drawings",
                                color = GoldLight,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Customer Lookup", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = {
                            Text(
                                if (phoneKeypadMode) "Type phone digits (e.g. 050...)"
                                else "Search name, mobile #, or FF invoice #..."
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = kc.textMuted) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { phoneKeypadMode = !phoneKeypadMode }) {
                                    Icon(
                                        imageVector = if (phoneKeypadMode) Icons.Default.Keyboard else Icons.Default.Dialpad,
                                        contentDescription = "Toggle Phone Keypad",
                                        tint = kc.blue
                                    )
                                }
                                if (search.isNotEmpty()) {
                                    IconButton(onClick = { search = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (phoneKeypadMode) KeyboardType.Phone else KeyboardType.Text
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_directory_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 500.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        customersDirectoryItems(
                            allCustomers = customers,
                            filteredCustomers = filtered,
                            filterMode = filterMode,
                            callLogs = callLogs,
                            onCallCustomer = onCallCustomer,
                            onChangeFilter = { filterMode = it },
                            onSelectCustomer = { selected ->
                                onSelectCustomer(selected)
                            }
                        )
                    }
                }
            }
        }
    }
}
