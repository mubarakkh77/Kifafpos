package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.data.AppAccessRecord
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.OpeningBalanceSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PinLoginScreen(
    shop: ShopSettingsEntity,
    staffList: List<StaffEntity>,
    selectedStaffId: String,
    pinBuffer: String,
    pinError: String?,
    keepUnlocked: Boolean,
    lastOpenedRecord: AppAccessRecord? = null,
    openingBalanceInput: String = "0",
    balanceSuggestion: OpeningBalanceSuggestion? = null,
    onOpeningBalanceChange: (String) -> Unit = {},
    onSelectStaff: (String) -> Unit,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    onToggleKeepUnlocked: (Boolean) -> Unit
) {
    val kc = LocalKifafColors.current
    val selectedStaff = staffList.firstOrNull { it.id == selectedStaffId } ?: staffList.firstOrNull()
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(pinError) {
        if (pinError != null) {
            listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(NavySlate, Color(0xFF090D16))
                )
            )
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            shape = RoundedCornerShape(22.dp),
            color = kc.subtleBg,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(NavyObsidian)
                                .border(1.5.dp, BurnishedGold, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val logoFile by produceState<File?>(initialValue = null, key1 = shop.logoPath) {
                                value = withContext(Dispatchers.IO) {
                                    shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                }
                            }
                            val fallbackPainter = painterResource(id = R.drawable.kifaf_brand_logo)
                            if (logoFile != null) {
                                AsyncImage(
                                    model = logoFile,
                                    contentDescription = shop.name,
                                    placeholder = fallbackPainter,
                                    error = fallbackPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = fallbackPainter,
                                    contentDescription = shop.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column {
                            Text(
                                text = shop.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = kc.textPrimary,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${shop.nameAr} • Staff PIN Login",
                                style = MaterialTheme.typography.bodySmall,
                                color = kc.goldText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (lastOpenedRecord != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_last_opened_banner"),
                        shape = RoundedCornerShape(10.dp),
                        color = kc.blueSoft,
                        border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Last opened by ${lastOpenedRecord.staffName} (${lastOpenedRecord.roleLabel}) • ${lastOpenedRecord.dateTimeDisplay} • ${lastOpenedRecord.deviceName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.blue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2-Column Staff Picker Grid
                val rows = staffList.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { staff ->
                                val isActive = staff.id == selectedStaff?.id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectStaff(staff.id) }
                                        .testTag("pin_staff_${staff.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) kc.amberSoft else kc.cardBg,
                                    border = BorderStroke(
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) BurnishedGold else kc.sandBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (isActive) BurnishedGold else NavyObsidian)
                                                .border(1.5.dp, BurnishedGold, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = staff.avatar,
                                                color = if (isActive) PureWhite else GoldLight,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 13.sp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = staff.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = kc.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = staff.roleLabel,
                                                fontSize = 10.sp,
                                                color = kc.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Per-Account Opening & Last Closing Balance Card
                val lastCloseAmt = balanceSuggestion?.lastClosingBalance ?: 0.0
                val openShiftNow = balanceSuggestion?.activeOpenShift
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_balance_card"),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LAST CLOSING BALANCE",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = kc.goldText
                                )
                                Text(
                                    text = AtelierPrintManager.formatMoney(lastCloseAmt),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = kc.textPrimary
                                )
                                val subLabel = balanceSuggestion?.lastClosedByLabel ?: "No closed shift yet"
                                Text(
                                    text = subLabel,
                                    fontSize = 10.sp,
                                    color = kc.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (openShiftNow != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = kc.emeraldSoft,
                                    border = BorderStroke(1.dp, kc.emerald)
                                ) {
                                    Text(
                                        text = "Shift Open",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = kc.emerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = openingBalanceInput,
                            onValueChange = onOpeningBalanceChange,
                            label = {
                                Text(
                                    if (openShiftNow != null) "Current Opening Balance (AED)"
                                    else "Today's Opening Balance (AED)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = kc.subtleBg,
                                unfocusedContainerColor = kc.subtleBg,
                                focusedBorderColor = BurnishedGold,
                                unfocusedBorderColor = kc.slateBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_opening_balance_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val quickPresets = buildList {
                                if (balanceSuggestion?.lastClosingBalance != null) {
                                    val v = balanceSuggestion.lastClosingBalance
                                    val fmt = if (v == v.toLong().toDouble()) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)
                                    add("Last: $fmt" to fmt)
                                }
                                add("0" to "0")
                                add("200" to "200")
                                add("500" to "500")
                            }
                            quickPresets.forEach { (label, valStr) ->
                                val selected = openingBalanceInput.trim() == valStr
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpeningBalanceChange(valStr) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) kc.amberSoft else kc.elevatedSlateBg,
                                    border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) kc.amberOnSoft else kc.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Enter 4-Digit PIN for ${selectedStaff?.name ?: "Staff"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = kc.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                val scopeHint = when (selectedStaff?.role) {
                    "admin" -> "Owner: Full Access (POS • Orders • VAT & Monthly Reports • Settings)"
                    "cutting_master" -> "Master: Orders & Cutting Tickets Only"
                    "tailor" -> "Tailor: Assigned Drawings & Measurements Only (Zero Prices / Numbers)"
                    else -> "Staff: POS • Bespoke • Orders (No Monthly Reports / Settings)"
                }
                Text(
                    text = scopeHint,
                    fontSize = 10.5.sp,
                    color = kc.goldText,
                    fontWeight = FontWeight.SemiBold
                )

                // 4 PIN Boxes
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val filled = idx < pinBuffer.length
                        val hasError = pinError != null
                        Surface(
                            modifier = Modifier.size(width = 50.dp, height = 52.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                hasError -> kc.crimsonSoft
                                filled -> kc.amberSoft
                                else -> kc.cardBg
                            },
                            border = BorderStroke(
                                width = 2.dp,
                                color = when {
                                    hasError -> kc.crimson
                                    filled -> BurnishedGold
                                    else -> kc.slateBorder
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (filled) "•" else "",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (hasError) kc.crimson else kc.textPrimary
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = pinError != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = kc.crimsonSoft,
                        border = BorderStroke(1.dp, kc.crimson.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = pinError.orEmpty(),
                            color = kc.crimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // 3x4 Keypad
                Spacer(modifier = Modifier.height(14.dp))
                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLEAR", "0", "BACK")
                )
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "CLEAR" -> Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onClear() }
                                            .testTag("pin_clear_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = kc.elevatedSlateBg,
                                        border = BorderStroke(1.dp, kc.sandBorder)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("Clear", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = kc.textPrimary)
                                        }
                                    }
                                    "BACK" -> Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onBackspace() }
                                            .testTag("pin_backspace_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = kc.crimsonSoft,
                                        border = BorderStroke(1.dp, kc.crimson.copy(alpha = 0.45f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Backspace",
                                                tint = kc.crimson,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    else -> Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onDigit(key.first()) }
                                            .testTag("pin_key_$key"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = kc.cardBg,
                                        border = BorderStroke(1.5.dp, kc.sandBorder)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = kc.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pin_submit_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Atelier POS", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleKeepUnlocked(!keepUnlocked) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = keepUnlocked,
                        onCheckedChange = onToggleKeepUnlocked,
                        colors = CheckboxDefaults.colors(
                            checkedColor = if (kc.isDark) BurnishedGold else GoldDark,
                            checkmarkColor = if (kc.isDark) NavyObsidian else PureWhite
                        )
                    )
                    Text(
                        text = "Keep unlocked on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = kc.textMuted
                    )
                }
            }
        }
    }
}
