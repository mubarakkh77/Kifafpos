package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StaffEntity
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.ShiftLiveMetrics
import com.example.util.StaffShiftRecord
import java.util.Locale
import kotlin.math.abs

@Composable
fun ShiftBalanceDialog(
    activeStaff: StaffEntity?,
    openShift: StaffShiftRecord?,
    lastClosedShift: StaffShiftRecord?,
    liveMetrics: ShiftLiveMetrics,
    onUpdateOpeningBalance: (String) -> Unit,
    onConfirmCloseShift: (closingInput: String, notes: String, lockAfterClose: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val kc = LocalKifafColors.current

    fun fmtInput(v: Double): String = if (v == v.toLong().toDouble()) {
        v.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", v)
    }

    var openingInput by remember(openShift?.id, openShift?.openingBalance) {
        mutableStateOf(
            fmtInput(openShift?.openingBalance ?: lastClosedShift?.closingBalance ?: 0.0)
        )
    }
    var closingInput by remember(liveMetrics.expectedCashInDrawer) {
        mutableStateOf(fmtInput(liveMetrics.expectedCashInDrawer.coerceAtLeast(0.0)))
    }
    var shiftNotes by remember { mutableStateOf("") }

    val breakdown = liveMetrics.paymentBreakdown
    val enteredClosing = closingInput.toDoubleOrNull()
    val variance = if (enteredClosing != null) enteredClosing - liveMetrics.expectedCashInDrawer else 0.0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(18.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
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
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = BurnishedGold
                        )
                        Column {
                            Text(
                                text = "Account Shift & Cash Drawer",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.5.sp,
                                color = kc.textPrimary
                            )
                            Text(
                                text = "${activeStaff?.name ?: "Staff"} (${activeStaff?.roleLabel ?: "Atelier"})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.goldText
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = kc.textMuted)
                    }
                }

                // Opening & Last Closing Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.amberSoft,
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("OPENING BALANCE", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.amberOnSoft)
                            Text(
                                AtelierPrintManager.formatMoney(openShift?.openingBalance ?: 0.0),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = kc.textPrimary
                            )
                            Text(
                                openShift?.openedAtDisplay ?: "Not opened yet",
                                fontSize = 10.sp,
                                color = kc.textMuted
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.slateBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("LAST CLOSING BALANCE", fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = kc.textMuted)
                            Text(
                                AtelierPrintManager.formatMoney(lastClosedShift?.closingBalance ?: 0.0),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = kc.textPrimary
                            )
                            Text(
                                lastClosedShift?.let { "${it.staffName} • ${it.closedAtDisplay ?: ""}" }
                                    ?: "No previous close",
                                fontSize = 10.sp,
                                color = kc.textMuted
                            )
                        }
                    }
                }

                // Edit Opening Balance
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = openingInput,
                            onValueChange = { openingInput = it },
                            label = { Text("Edit Opening Balance (AED)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dialog_opening_balance_input")
                        )
                        Button(
                            onClick = { onUpdateOpeningBalance(openingInput) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                contentColor = if (kc.isDark) NavyObsidian else PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("dialog_save_opening_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // Live Shift Cash vs Card Collection Breakdown
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "CURRENT SHIFT CASH vs. CARD SUMMARY",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.goldText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = kc.emeraldSoft,
                                border = BorderStroke(1.dp, kc.emerald.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(9.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Payments, contentDescription = null, tint = kc.emerald, modifier = Modifier.size(14.dp))
                                        Text("Cash Collected", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = kc.emerald)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(breakdown.totalCashCollected),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        "POS ${fmtInput(breakdown.posCash)} • Besp ${fmtInput(breakdown.bespokeCash)}",
                                        fontSize = 9.5.sp,
                                        color = kc.textMuted
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = kc.blueSoft,
                                border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(9.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = kc.blue, modifier = Modifier.size(14.dp))
                                        Text("Card Collected", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = kc.blue)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(breakdown.totalCardCollected),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        "POS ${fmtInput(breakdown.posCard)} • Besp ${fmtInput(breakdown.bespokeCard)}",
                                        fontSize = 9.5.sp,
                                        color = kc.textMuted
                                    )
                                }
                            }
                        }

                        if (breakdown.totalTransferCollected > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Bank Transfer Collected", fontSize = 11.5.sp, color = kc.textMuted)
                                Text(AtelierPrintManager.formatMoney(breakdown.totalTransferCollected), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cash Expenses Paid Out", fontSize = 11.5.sp, color = kc.crimson)
                            Text("-${AtelierPrintManager.formatMoney(breakdown.expenseCash)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.crimson)
                        }
                        HorizontalDivider(color = kc.sandBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Expected Cash in Drawer", fontSize = 12.5.sp, fontWeight = FontWeight.Black, color = kc.textPrimary)
                            Text(
                                AtelierPrintManager.formatMoney(liveMetrics.expectedCashInDrawer),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                color = kc.emerald
                            )
                        }
                    }
                }

                // Close Shift Inputs
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "CLOSE SHIFT & RECORD CLOSING BALANCE",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                        TextButton(onClick = { closingInput = fmtInput(liveMetrics.expectedCashInDrawer.coerceAtLeast(0.0)) }) {
                            Text("Match Expected", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.goldText)
                        }
                    }

                    OutlinedTextField(
                        value = closingInput,
                        onValueChange = { closingInput = it },
                        label = { Text("Actual Closing Balance (AED)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_closing_balance_input")
                    )

                    if (enteredClosing != null) {
                        val varianceColor = when {
                            abs(variance) < 0.01 -> kc.emerald
                            variance > 0 -> kc.blue
                            else -> kc.crimson
                        }
                        val varianceText = when {
                            abs(variance) < 0.01 -> "Exact match with expected drawer cash"
                            variance > 0 -> "Over by +${AtelierPrintManager.formatMoney(variance)}"
                            else -> "Short by -${AtelierPrintManager.formatMoney(abs(variance))}"
                        }
                        Text(varianceText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = varianceColor)
                    }

                    OutlinedTextField(
                        value = shiftNotes,
                        onValueChange = { shiftNotes = it },
                        label = { Text("Shift Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onConfirmCloseShift(closingInput, shiftNotes, false) },
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_close_shift_btn")
                    ) {
                        Text("Close Shift", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.emerald)
                    }
                    Button(
                        onClick = { onConfirmCloseShift(closingInput, shiftNotes, true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else NavyObsidian,
                            contentColor = if (kc.isDark) NavyObsidian else GoldLight
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_close_and_lock_btn")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Close & Lock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
