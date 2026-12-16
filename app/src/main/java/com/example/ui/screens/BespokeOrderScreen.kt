package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.CustomerProfile
import com.example.data.CustomerSummary
import com.example.data.OrderEntity
import com.example.data.ProductEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.ui.AbayaCardDraft
import com.example.ui.BespokeDraftState
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.data.DEFAULT_WORK_TICK_OPTIONS
import com.example.util.AtelierPrintManager
import com.example.util.CanvasStroke
import com.example.util.SketchGuideType
import java.io.File
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BespokeOrderScreen(
    draft: BespokeDraftState,
    isVip: Boolean,
    shop: ShopSettingsEntity,
    matchedCustomer: CustomerSummary?,
    staffList: List<StaffEntity>,
    tailors: List<TailorEntity>,
    products: List<ProductEntity>,
    workTickOptions: List<String> = DEFAULT_WORK_TICK_OPTIONS,
    onAddWorkTickOption: (String) -> Unit = {},
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    searchPastCustomers: (String) -> List<CustomerProfile>,
    onApplyPastCustomer: (CustomerProfile) -> Unit,
    onApplyPastPiece: (BespokeAbayaItem, Boolean) -> Unit,
    onUpdateMeta: (customerName: String?, mobile: String?, staffName: String?, deliveryDate: String?, advancePaid: String?, advancePayMode: String?) -> Unit,
    onUpdateAbaya: (Int, (BespokeAbayaItem) -> BespokeAbayaItem) -> Unit,
    onApplyModel: (Int, ProductEntity) -> Unit,
    onUploadRefPhoto: (Int, Uri) -> Unit,
    onUploadWorkPhoto: (Int, Uri) -> Unit = { _, _ -> },
    onAddModelStroke: (Int, CanvasStroke) -> Unit,
    onUndoModelStroke: (Int) -> Unit,
    onClearModelStrokes: (Int) -> Unit,
    onAddExtraStroke: (Int, CanvasStroke) -> Unit,
    onUndoExtraStroke: (Int) -> Unit,
    onClearExtraStrokes: (Int) -> Unit,
    onAddShawlStroke: (Int, CanvasStroke) -> Unit = { _, _ -> },
    onUndoShawlStroke: (Int) -> Unit = {},
    onClearShawlStrokes: (Int) -> Unit = {},
    onAddAbaya: (copyFromFirst: Boolean) -> Unit,
    onRemoveAbaya: (Int) -> Unit,
    onOpenCopySizes: (Int) -> Unit,
    onResetDraft: () -> Unit,
    onSubmitOrder: () -> Unit
) {
    val kc = LocalKifafColors.current
    var lookupTerm by remember { mutableStateOf("") }
    var phoneLookupMode by remember { mutableStateOf(false) }
    var showCustomerHistoryModal by remember { mutableStateOf(false) }
    val lookupMatches = remember(lookupTerm) { searchPastCustomers(lookupTerm) }

    val grossTotal = kotlin.math.round(draft.abayas.sumOf { it.item.price } * 100.0) / 100.0
    val netTotal = kotlin.math.round((grossTotal / 1.05) * 100.0) / 100.0
    val vatTotal = kotlin.math.round((grossTotal - netTotal) * 100.0) / 100.0
    val advance = draft.advancePaidInput.toDoubleOrNull() ?: 0.0
    val balanceDue = kotlin.math.round((grossTotal - advance).coerceAtLeast(0.0) * 100.0) / 100.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyObsidian,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = "New Bespoke Order",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = BurnishedGold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BurnishedGold)
                        ) {
                            Text(
                                text = "#${draft.invoiceNo}",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isVip) {
                            Surface(shape = RoundedCornerShape(999.dp), color = kc.amberSoft) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = kc.amber, modifier = Modifier.size(12.dp))
                                    Text("Loyal VIP", fontSize = 10.sp, fontWeight = FontWeight.Black, color = kc.amberOnSoft)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onOpenCopySizes(0) },
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Sizes", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onResetDraft,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Form", fontSize = 12.sp)
                    }
                }
            }
        }

        // Client Lookup Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = kc.amberSoft,
            border = BorderStroke(1.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "CLIENT LOOKUP BY MOBILE # OR NAME (AUTO-FILLS 8 UAE SIZES)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = kc.amberOnSoft
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = lookupTerm,
                    onValueChange = { lookupTerm = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter Mobile No., Client Name or Invoice #") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { phoneLookupMode = !phoneLookupMode }) {
                                Icon(
                                    imageVector = if (phoneLookupMode) Icons.Default.Keyboard else Icons.Default.Dialpad,
                                    contentDescription = if (phoneLookupMode) "Switch to text keyboard" else "Switch to phone keypad",
                                    tint = if (phoneLookupMode) kc.goldText else kc.textMuted
                                )
                            }
                            if (lookupTerm.isNotEmpty()) {
                                IconButton(onClick = { lookupTerm = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear lookup")
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (phoneLookupMode) KeyboardType.Phone else KeyboardType.Text
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                if (lookupMatches.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.cardBg,
                        border = BorderStroke(1.dp, kc.slateBorder)
                    ) {
                        Column {
                            lookupMatches.forEach { profile ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onApplyPastCustomer(profile)
                                            lookupTerm = ""
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${profile.name} (${profile.mobile})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary)
                                        Text("Last Inv: #${profile.lastInvoiceNo} • ${AtelierPrintManager.formatMoney(profile.totalSpend)}", fontSize = 10.5.sp, color = kc.textMuted)
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = kc.blueSoft) {
                                        Text(
                                            "Auto-Fill",
                                            color = kc.blue,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = kc.sandBorder)
                            }
                        }
                    }
                }
            }
        }

        // Customer Metadata Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = kc.cardBg,
            border = BorderStroke(1.dp, kc.sandBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draft.customerName,
                        onValueChange = { onUpdateMeta(it, null, null, null, null, null) },
                        label = { Text("Customer Name *") },
                        placeholder = { Text("e.g. Sheikha Mariam") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bespoke_customer_name")
                    )
                    OutlinedTextField(
                        value = draft.mobile,
                        onValueChange = { onUpdateMeta(null, it, null, null, null, null) },
                        label = { Text("WhatsApp / Mobile *") },
                        placeholder = { Text("050 123 4567") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bespoke_customer_phone")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    var staffMenuOpen by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = draft.staffName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Stylist / Staff") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { staffMenuOpen = true }
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { staffMenuOpen = true }
                        )
                        DropdownMenu(expanded = staffMenuOpen, onDismissRequest = { staffMenuOpen = false }) {
                            staffList.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.name) },
                                    onClick = {
                                        onUpdateMeta(null, null, st.name, null, null, null)
                                        staffMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.deliveryDate,
                        onValueChange = { onUpdateMeta(null, null, null, it, null, null) },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (matchedCustomer != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = kc.emeraldSoft,
                border = BorderStroke(1.2.dp, kc.emerald)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomerHistoryModal = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Returning Client: ${matchedCustomer.name} (${matchedCustomer.orders.size} Past Orders)",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp,
                            color = kc.textPrimary
                        )
                        Text(
                            text = "Tap to view all past orders, models, sizes & saved drawings separately",
                            fontSize = 10.5.sp,
                            color = kc.emerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = EmeraldSuccess) {
                        Text(
                            text = "History →",
                            color = PureWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Dynamic Abaya Cards
        draft.abayas.forEachIndexed { idx, cardDraft ->
            BespokeAbayaCard(
                index = idx,
                totalCards = draft.abayas.size,
                cardDraft = cardDraft,
                tailors = tailors,
                products = products,
                workTickOptions = workTickOptions,
                onAddWorkTickOption = onAddWorkTickOption,
                onUpdate = { onUpdateAbaya(idx, it) },
                onApplyModel = { onApplyModel(idx, it) },
                onUploadRefPhoto = { onUploadRefPhoto(idx, it) },
                onUploadWorkPhoto = { onUploadWorkPhoto(idx, it) },
                onAddModelStroke = { onAddModelStroke(idx, it) },
                onUndoModelStroke = { onUndoModelStroke(idx) },
                onClearModelStrokes = { onClearModelStrokes(idx) },
                onAddExtraStroke = { onAddExtraStroke(idx, it) },
                onUndoExtraStroke = { onUndoExtraStroke(idx) },
                onClearExtraStrokes = { onClearExtraStrokes(idx) },
                onAddShawlStroke = { onAddShawlStroke(idx, it) },
                onUndoShawlStroke = { onUndoShawlStroke(idx) },
                onClearShawlStrokes = { onClearShawlStrokes(idx) },
                onCopySizes = { onOpenCopySizes(idx) },
                onRemove = { onRemoveAbaya(idx) }
            )
        }

        // Add Abaya Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onAddAbaya(false) },
                border = BorderStroke(1.dp, kc.goldText),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = kc.goldText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Blank Abaya", color = kc.goldText, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = { onAddAbaya(true) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                ),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy #1 Sizes", fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Order Financial Summary & Confirm
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = kc.cardBg,
            border = BorderStroke(2.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatBox("Total (Incl. VAT)", AtelierPrintManager.formatMoney(grossTotal), kc.blue, Modifier.weight(1f))
                    SummaryStatBox("Less 5% VAT", "-${AtelierPrintManager.formatMoney(vatTotal)}", kc.crimson, Modifier.weight(1f))
                    SummaryStatBox("Taxable Net", AtelierPrintManager.formatMoney(netTotal), kc.textPrimary, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft.advancePaidInput,
                        onValueChange = { onUpdateMeta(null, null, null, null, it, null) },
                        label = { Text("Advance Paid (AED)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatBox(
                        label = "Balance Due",
                        value = AtelierPrintManager.formatMoney(balanceDue),
                        valueColor = if (balanceDue > 0) kc.crimson else kc.emerald,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ADVANCE VIA:",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.textMuted
                    )
                    listOf("Cash", "Card", "Transfer").forEach { mode ->
                        val selected = draft.advancePayMode.equals(mode, ignoreCase = true)
                        val activeBg = when (mode) {
                            "Cash" -> EmeraldSuccess
                            "Card" -> AtelierBlue
                            else -> if (kc.isDark) BurnishedGold else GoldDark
                        }
                        val activeText = if (mode == "Transfer" && kc.isDark) NavyObsidian else PureWhite
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateMeta(null, null, null, null, null, mode) }
                                .testTag("bespoke_adv_mode_${mode.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) activeBg else kc.subtleBg,
                            border = BorderStroke(1.2.dp, if (selected) activeBg else kc.slateBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (selected) activeText else kc.textPrimary
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onSubmitOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("bespoke_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Confirm Order (Notify KOT & Print)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showCustomerHistoryModal && matchedCustomer != null) {
        CustomerDetailsDialog(
            shop = shop,
            customer = matchedCustomer,
            parseAbayas = parseAbayas,
            onDismiss = { showCustomerHistoryModal = false },
            onNewOrderForCustomer = {},
            onApplyPieceToOrder = { _, piece, copyModel ->
                showCustomerHistoryModal = false
                onApplyPastPiece(piece, copyModel)
            },
            onOpenPrint = { _, _ -> },
            onOpenSettlement = {},
            isFromBespokeDraft = true
        )
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = kc.subtleBg,
        border = BorderStroke(1.dp, kc.sandBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = kc.textMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = valueColor)
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BespokeAbayaCard(
    index: Int,
    totalCards: Int,
    cardDraft: AbayaCardDraft,
    tailors: List<TailorEntity>,
    products: List<ProductEntity>,
    workTickOptions: List<String>,
    onAddWorkTickOption: (String) -> Unit,
    onUpdate: ((BespokeAbayaItem) -> BespokeAbayaItem) -> Unit,
    onApplyModel: (ProductEntity) -> Unit,
    onUploadRefPhoto: (Uri) -> Unit,
    onUploadWorkPhoto: (Uri) -> Unit,
    onAddModelStroke: (CanvasStroke) -> Unit,
    onUndoModelStroke: () -> Unit,
    onClearModelStrokes: () -> Unit,
    onAddExtraStroke: (CanvasStroke) -> Unit,
    onUndoExtraStroke: () -> Unit,
    onClearExtraStrokes: () -> Unit,
    onAddShawlStroke: (CanvasStroke) -> Unit,
    onUndoShawlStroke: () -> Unit,
    onClearShawlStrokes: () -> Unit,
    onCopySizes: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val ab = cardDraft.item
    var modelMenuOpen by remember { mutableStateOf(false) }
    var tailorMenuOpen by remember { mutableStateOf(false) }
    var sheilaLenOpen by remember { mutableStateOf(false) }
    var sheilaWidOpen by remember { mutableStateOf(false) }
    var showAddWorkOptionDialog by remember { mutableStateOf(false) }
    var newWorkOptionInput by remember { mutableStateOf("") }

    var pendingRefCamUri by remember { mutableStateOf<Uri?>(null) }
    var pendingWorkCamUri by remember { mutableStateOf<Uri?>(null) }
    var cameraRequestTarget by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUploadRefPhoto(uri)
    }
    val workPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUploadWorkPhoto(uri)
    }

    val refCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingRefCamUri
        if (success && uri != null) onUploadRefPhoto(uri)
    }
    val workCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingWorkCamUri
        if (success && uri != null) onUploadWorkPhoto(uri)
    }

    fun launchCameraNow(target: String) {
        val dir = File(context.filesDir, "atelier_media").apply { mkdirs() }
        val file = File(dir, "cam_${target}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        if (target == "ref") {
            pendingRefCamUri = uri
            refCameraLauncher.launch(uri)
        } else {
            pendingWorkCamUri = uri
            workCameraLauncher.launch(uri)
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = cameraRequestTarget
        cameraRequestTarget = null
        if (granted && target != null) {
            launchCameraNow(target)
        } else if (!granted) {
            Toast.makeText(context, "Camera permission required to take photo", Toast.LENGTH_SHORT).show()
        }
    }

    fun takePhotoWithPermission(target: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraNow(target)
        } else {
            cameraRequestTarget = target
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.5.dp, kc.slateBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = kc.blueSoft) {
                        Text(
                            "Abaya #${index + 1}",
                            color = kc.blue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = kc.amberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                        Text(
                            ab.modelNumber,
                            color = kc.amberOnSoft,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (totalCards > 1) {
                        TextButton(onClick = onCopySizes, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Copy Sizes", fontSize = 11.5.sp)
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Abaya", tint = kc.crimson)
                        }
                    }
                }
            }

            // Model Quick-Load Selector
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.blueSoft,
                border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { modelMenuOpen = true }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AUTO-LOAD MODEL (PHOTO, SKETCH & PRICE)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = kc.blue)
                        Text(
                            ab.selectedModelLabel.ifBlank { "Tap to pick model from catalog..." },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary
                        )
                    }
                    Text("Pick ▾", fontWeight = FontWeight.Bold, color = kc.blue, fontSize = 12.sp)
                }
                val bespokeAbayaModels = remember(products) {
                    products.filter { it.active && it.categoryId == "cat_abayas" }
                }
                DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                    if (bespokeAbayaModels.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No Abaya models in catalog", color = kc.textMuted) },
                            onClick = { modelMenuOpen = false }
                        )
                    } else {
                        bespokeAbayaModels.forEach { prod ->
                            val inclusiveModelRate = kotlin.math.round(prod.sellPrice * 1.05 * 100.0) / 100.0
                            DropdownMenuItem(
                                text = { Text("${prod.modelNumber} — ${prod.name} (${String.format(Locale.US, "%.0f", inclusiveModelRate)} AED Incl. VAT)") },
                                onClick = {
                                    onApplyModel(prod)
                                    modelMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // Basic Fields
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ab.modelNumber,
                    onValueChange = { v -> onUpdate { it.copy(modelNumber = v.uppercase()) } },
                    label = { Text("Model #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ab.fabric,
                    onValueChange = { v -> onUpdate { it.copy(fabric = v) } },
                    label = { Text("Abaya / Fabric") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var priceText by remember(cardDraft.localId, ab.price) {
                    mutableStateOf(if (ab.price == ab.price.toInt().toDouble()) ab.price.toInt().toString() else ab.price.toString())
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { v ->
                        priceText = v
                        onUpdate { it.copy(price = v.toDoubleOrNull() ?: 0.0) }
                    },
                    label = { Text("Stitching Rate (AED • Incl. VAT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Box(modifier = Modifier.weight(1.4f)) {
                    OutlinedTextField(
                        value = ab.assignedTailor,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tailor (${ab.tailorPieceRate.toInt()} AED)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { tailorMenuOpen = true })
                    DropdownMenu(expanded = tailorMenuOpen, onDismissRequest = { tailorMenuOpen = false }) {
                        tailors.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.rate.toInt()} AED)") },
                                onClick = {
                                    onUpdate { it.copy(assignedTailor = t.name, tailorPieceRate = t.rate) }
                                    tailorMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // 9 UAE Measurements Grid (Exact 1-9 Sequence)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.subtleBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "9 MEASUREMENTS (1. Full Length • 2. Sleeve Length • 3. Regal • 4. Sleeve Opening • 5. Chest • 6. Hip • 7. Bottom • 8. Neck • 9. Blank Box)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.blue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeasureField("1. Full Length", ab.m.length, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(length = v)) } }
                        MeasureField("2. Sleeve Length", ab.m.sleeve, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(sleeve = v)) } }
                        MeasureField("3. Regal", ab.m.armhole, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(armhole = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeasureField("4. Sleeve Opening", ab.m.sleeveEnd, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(sleeveEnd = v)) } }
                        MeasureField("5. Chest", ab.m.chest, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(chest = v)) } }
                        MeasureField("6. Hip", ab.m.hip, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(hip = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeasureField("7. Bottom", ab.m.tapClose, Modifier.weight(1f), keyboardType = KeyboardType.Text) { v -> onUpdate { it.copy(m = it.m.copy(tapClose = v)) } }
                        MeasureField("8. Neck", ab.m.neckShoulder, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(neckShoulder = v)) } }
                        MeasureField("9.", ab.m.customBox, Modifier.weight(1f), keyboardType = KeyboardType.Text) { v -> onUpdate { it.copy(m = it.m.copy(customBox = v)) } }
                    }
                }
            }

            // Sheila / Shawl Details + Sada Work / Work Side + Plain Shawl Drawing Canvas
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.subtleBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "SHAWL / SHEILA SPECIFICATIONS & DRAWING",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.goldText
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = ab.sheilaLength,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sheila Length") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { sheilaLenOpen = true })
                            DropdownMenu(expanded = sheilaLenOpen, onDismissRequest = { sheilaLenOpen = false }) {
                                listOf("2.5m", "2.25m", "2.0m").forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt) },
                                        onClick = {
                                            onUpdate { it.copy(sheilaLength = opt) }
                                            sheilaLenOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = ab.sheilaWidth,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sheila Width") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { sheilaWidOpen = true })
                            DropdownMenu(expanded = sheilaWidOpen, onDismissRequest = { sheilaWidOpen = false }) {
                                listOf("24\"", "22\"", "26\"", "28\"", "30\"").forEach { opt ->
                                    DropdownMenuItem(
                                        text = { Text(opt) },
                                        onClick = {
                                            onUpdate { it.copy(sheilaWidth = opt) }
                                            sheilaWidOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = ab.sheilaCustom,
                        onValueChange = { v -> onUpdate { it.copy(sheilaCustom = v) } },
                        label = { Text("Custom Shawl Size / Note") },
                        placeholder = { Text("e.g. 2.5m × 24\" Custom Cut") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("shawl_custom_size_input_${index}")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdate { it.copy(shawlSadaWork = !it.shawlSadaWork) } }
                                .testTag("shawl_sada_work_checkbox_${index}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (ab.shawlSadaWork) kc.emeraldSoft else kc.cardBg,
                            border = BorderStroke(1.2.dp, if (ab.shawlSadaWork) kc.emerald else kc.slateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = ab.shawlSadaWork,
                                    onCheckedChange = { c -> onUpdate { it.copy(shawlSadaWork = c) } }
                                )
                                Text(
                                    "Sada Work",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ab.shawlSadaWork) kc.emerald else kc.textPrimary
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdate { it.copy(shawlWorkSide = !it.shawlWorkSide) } }
                                .testTag("shawl_work_side_checkbox_${index}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (ab.shawlWorkSide) kc.amberSoft else kc.cardBg,
                            border = BorderStroke(1.2.dp, if (ab.shawlWorkSide) BurnishedGold else kc.slateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = ab.shawlWorkSide,
                                    onCheckedChange = { c -> onUpdate { it.copy(shawlWorkSide = c) } }
                                )
                                Text(
                                    "Work Side",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ab.shawlWorkSide) kc.amberOnSoft else kc.textPrimary
                                )
                            }
                        }
                    }

                    InteractiveSketchPad(
                        title = "Shawl Drawing (Plain Image Template)",
                        baseSketchPath = null,
                        strokes = cardDraft.shawlChartStrokes,
                        guideType = SketchGuideType.SHAWL_PLAIN,
                        defaultColorArgb = 0xFF0F172A,
                        onAddStroke = onAddShawlStroke,
                        onUndoStroke = onUndoShawlStroke,
                        onClearStrokes = onClearShawlStrokes,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = ab.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Tailoring Notes") },
                placeholder = { Text("Snap buttons, French cuffs, crystal trim...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 3 Visuals: Reference Photo + Interactive Model PNG Sketch + Extra Drawing Chart
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. Model Photo
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("1. Model Photo", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.textPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PureWhite)
                                    .border(1.dp, kc.slateBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val file = ab.photoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                if (file != null) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = "Model Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = MutedSlate)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { takePhotoWithPermission("ref") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("ref_photo_camera_btn_${index}")
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Camera", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gallery", fontSize = 11.5.sp)
                                    }
                                }
                                if (ab.photoPath.isNotBlank()) {
                                    TextButton(onClick = { onUpdate { it.copy(photoPath = "") } }) {
                                        Text("Clear Photo", color = kc.crimson, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Interactive Model PNG Sketch + 3. Extra Drawing Chart
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 600.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InteractiveSketchPad(
                                title = "2. Model PNG Sketch",
                                baseSketchPath = ab.modelSketchPath,
                                strokes = cardDraft.modelSketchStrokes,
                                guideType = SketchGuideType.NONE,
                                defaultColorArgb = 0xFFDC2626,
                                onAddStroke = onAddModelStroke,
                                onUndoStroke = onUndoModelStroke,
                                onClearStrokes = onClearModelStrokes,
                                modifier = Modifier.weight(1f)
                            )
                            InteractiveSketchPad(
                                title = "3. Extra Drawing Chart",
                                baseSketchPath = null,
                                strokes = cardDraft.extraChartStrokes,
                                guideType = SketchGuideType.ABAYA,
                                defaultColorArgb = 0xFF0F172A,
                                onAddStroke = onAddExtraStroke,
                                onUndoStroke = onUndoExtraStroke,
                                onClearStrokes = onClearExtraStrokes,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InteractiveSketchPad(
                                title = "2. Model PNG Sketch",
                                baseSketchPath = ab.modelSketchPath,
                                strokes = cardDraft.modelSketchStrokes,
                                guideType = SketchGuideType.NONE,
                                defaultColorArgb = 0xFFDC2626,
                                onAddStroke = onAddModelStroke,
                                onUndoStroke = onUndoModelStroke,
                                onClearStrokes = onClearModelStrokes,
                                modifier = Modifier.fillMaxWidth()
                            )
                            InteractiveSketchPad(
                                title = "3. Extra Drawing Chart",
                                baseSketchPath = null,
                                strokes = cardDraft.extraChartStrokes,
                                guideType = SketchGuideType.ABAYA,
                                defaultColorArgb = 0xFF0F172A,
                                onAddStroke = onAddExtraStroke,
                                onUndoStroke = onUndoExtraStroke,
                                onClearStrokes = onClearExtraStrokes,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Work Ticks + Drawing Notes BELOW Drawings
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.subtleBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "WORK TICKS / PLACEMENT (BELOW DRAWING)",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                color = kc.blue
                            )
                            OutlinedButton(
                                onClick = {
                                    newWorkOptionInput = ""
                                    showAddWorkOptionDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                border = BorderStroke(1.dp, kc.blue),
                                modifier = Modifier.height(30.dp).testTag("add_work_tick_option_btn_${index}")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Work Tick", tint = kc.blue, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Add Option", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = kc.blue)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            workTickOptions.forEach { opt ->
                                val isChecked = ab.workTags.any { it.equals(opt, ignoreCase = true) }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            onUpdate { cur ->
                                                val updated = if (cur.workTags.any { it.equals(opt, ignoreCase = true) }) {
                                                    cur.workTags.filterNot { it.equals(opt, ignoreCase = true) }
                                                } else {
                                                    cur.workTags + opt
                                                }
                                                cur.copy(workTags = updated)
                                            }
                                        }
                                        .testTag("work_tick_${index}_${opt.replace(" ", "_")}"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isChecked) EmeraldSuccess else kc.cardBg,
                                    border = BorderStroke(1.dp, if (isChecked) EmeraldSuccess else kc.slateBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isChecked) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(13.dp))
                                        }
                                        Text(
                                            text = opt,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChecked) PureWhite else kc.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = ab.drawingNotes,
                            onValueChange = { v -> onUpdate { it.copy(drawingNotes = v) } },
                            label = { Text("Drawing Notes (Below Drawing)") },
                            placeholder = { Text("Write sketch instructions, bead colors, embroidery areas...") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("drawing_notes_input_${index}")
                        )
                    }
                }

                // 4. Extra Work Photo (Camera / Gallery when not drawing)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.amberSoft,
                    border = BorderStroke(1.2.dp, BurnishedGold)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "4. EXTRA WORK PHOTO (CAMERA / WHEN NOT DRAWING)",
                            fontWeight = FontWeight.Black,
                            fontSize = 10.5.sp,
                            color = kc.amberOnSoft
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PureWhite)
                                    .border(1.dp, kc.slateBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val workFile = ab.workPhotoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                if (workFile != null) {
                                    AsyncImage(
                                        model = workFile,
                                        contentDescription = "Extra Work Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MutedSlate)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { takePhotoWithPermission("work") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("work_photo_camera_btn_${index}")
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Camera", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            workPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("work_photo_gallery_btn_${index}")
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gallery", fontSize = 11.5.sp)
                                    }
                                }
                                if (ab.workPhotoPath.isNotBlank()) {
                                    TextButton(onClick = { onUpdate { it.copy(workPhotoPath = "") } }) {
                                        Text("Clear Work Photo", color = kc.crimson, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddWorkOptionDialog) {
        AlertDialog(
            onDismissRequest = { showAddWorkOptionDialog = false },
            title = { Text("Add Work Tick Option", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newWorkOptionInput,
                    onValueChange = { newWorkOptionInput = it },
                    label = { Text("Work Option Label") },
                    placeholder = { Text("e.g. Sleeve Work, Crystal Borders, Tathrees...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_work_tick_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newWorkOptionInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddWorkTickOption(trimmed)
                            onUpdate { cur ->
                                if (cur.workTags.none { it.equals(trimmed, ignoreCase = true) }) {
                                    cur.copy(workTags = cur.workTags + trimmed)
                                } else cur
                            }
                            showAddWorkOptionDialog = false
                            newWorkOptionInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    modifier = Modifier.testTag("confirm_add_work_tick_btn")
                ) {
                    Text("Add & Select", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddWorkOptionDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MeasureField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
    )
}

@Composable
private fun InteractiveSketchPad(
    title: String,
    baseSketchPath: String?,
    strokes: List<CanvasStroke>,
    guideType: SketchGuideType,
    defaultColorArgb: Long,
    onAddStroke: (CanvasStroke) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kc = LocalKifafColors.current
    var selectedTool by remember { mutableStateOf(if (defaultColorArgb == 0xFFDC2626L) "red" else "black") }
    var penWidth by remember { mutableStateOf(3.5f) }
    var isFullScreen by remember { mutableStateOf(false) }
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    val baseBitmap = remember(baseSketchPath) {
        if (!baseSketchPath.isNullOrBlank() && File(baseSketchPath).exists()) {
            BitmapFactory.decodeFile(baseSketchPath)?.asImageBitmap()
        } else null
    }

    val activeColor = when (selectedTool) {
        "red" -> 0xFFDC2626L
        "gold" -> 0xFFB45309L
        "eraser" -> 0x00000000L
        else -> 0xFF0F172AL
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (guideType != SketchGuideType.NONE) kc.amberSoft else kc.subtleBg,
        border = BorderStroke(1.dp, if (guideType != SketchGuideType.NONE) BurnishedGold else kc.sandBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = kc.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedButton(
                    onClick = { isFullScreen = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, kc.blue),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "Full Screen Drawing",
                        tint = kc.blue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Full Screen", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.blue, maxLines = 1, softWrap = false)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .aspectRatio(1f)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PureWhite)
                    .border(1.dp, kc.slateBorder, RoundedCornerShape(8.dp))
                    .pointerInput(selectedTool, penWidth) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            activePoints.clear()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            activePoints.add((down.position.x / w).coerceIn(0f, 1f) to (down.position.y / h).coerceIn(0f, 1f))
                            drag(down.id) { change ->
                                change.consume()
                                activePoints.add(
                                    (change.position.x / w).coerceIn(0f, 1f) to (change.position.y / h).coerceIn(0f, 1f)
                                )
                            }
                            if (activePoints.isNotEmpty()) {
                                onAddStroke(
                                    CanvasStroke(
                                        points = activePoints.toList(),
                                        colorArgb = activeColor,
                                        strokeWidth = if (selectedTool == "eraser") 16f else penWidth,
                                        isEraser = selectedTool == "eraser"
                                    )
                                )
                                activePoints.clear()
                            }
                        }
                    }
            ) {
                SketchCanvasLayers(
                    guideType = guideType,
                    baseBitmap = baseBitmap,
                    strokes = strokes,
                    activePoints = activePoints,
                    activeColorArgb = activeColor,
                    activeStrokeWidth = if (selectedTool == "eraser") 16f else penWidth,
                    activeIsEraser = selectedTool == "eraser"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolChip("R", Color(0xFFDC2626), selectedTool == "red") { selectedTool = "red" }
                    ToolChip("B", Color(0xFF0F172A), selectedTool == "black") { selectedTool = "black" }
                    ToolChip("G", Color(0xFFB45309), selectedTool == "gold") { selectedTool = "gold" }
                    ToolChip("E", MutedSlate, selectedTool == "eraser") { selectedTool = "eraser" }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = onUndoStroke,
                        enabled = strokes.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Undo", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                    }
                    TextButton(
                        onClick = onClearStrokes,
                        enabled = strokes.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Clear", fontSize = 11.5.sp, color = kc.crimson, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    if (isFullScreen) {
        FullScreenSketchDialog(
            title = title,
            guideType = guideType,
            baseBitmap = baseBitmap,
            strokes = strokes,
            selectedTool = selectedTool,
            penWidth = penWidth,
            onSelectTool = { selectedTool = it },
            onSelectPenWidth = { penWidth = it },
            onAddStroke = onAddStroke,
            onUndoStroke = onUndoStroke,
            onClearStrokes = onClearStrokes,
            onClose = { isFullScreen = false }
        )
    }
}

@Composable
private fun SketchCanvasLayers(
    guideType: SketchGuideType,
    baseBitmap: ImageBitmap?,
    strokes: List<CanvasStroke>,
    activePoints: List<Pair<Float, Float>>,
    activeColorArgb: Long,
    activeStrokeWidth: Float,
    activeIsEraser: Boolean
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1 (Background): Abaya/Shawl chart guide & PNG model sketch — NEVER touched by eraser
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val scale = (w / 320f).coerceAtLeast(0.8f)
            if (guideType == SketchGuideType.ABAYA) {
                val outline = Path().apply {
                    moveTo(w * 0.41f, h * 0.08f)
                    quadraticTo(w * 0.50f, h * 0.14f, w * 0.59f, h * 0.08f)
                    lineTo(w * 0.72f, h * 0.14f)
                    lineTo(w * 0.87f, h * 0.54f)
                    lineTo(w * 0.76f, h * 0.57f)
                    lineTo(w * 0.69f, h * 0.37f)
                    lineTo(w * 0.73f, h * 0.92f)
                    lineTo(w * 0.27f, h * 0.92f)
                    lineTo(w * 0.31f, h * 0.37f)
                    lineTo(w * 0.24f, h * 0.57f)
                    lineTo(w * 0.13f, h * 0.54f)
                    lineTo(w * 0.28f, h * 0.14f)
                    close()
                }
                drawPath(outline, color = Color(0xFF94A3B8), style = Stroke(width = 2.4f * scale))
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = Offset(w * 0.50f, h * 0.12f),
                    end = Offset(w * 0.50f, h * 0.92f),
                    strokeWidth = 1.8f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * scale, 8f * scale))
                )
            } else if (guideType == SketchGuideType.SHAWL_PLAIN) {
                // Plain Shawl / Sheila rectangular flat outline with side border zones & end fringes
                drawRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(w * 0.14f, h * 0.12f),
                    size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.76f),
                    style = Stroke(width = 2.4f * scale)
                )
                // Dashed left & right work border lines
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = Offset(w * 0.23f, h * 0.12f),
                    end = Offset(w * 0.23f, h * 0.88f),
                    strokeWidth = 1.5f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * scale, 6f * scale))
                )
                drawLine(
                    color = Color(0xFFCBD5E1),
                    start = Offset(w * 0.77f, h * 0.12f),
                    end = Offset(w * 0.77f, h * 0.88f),
                    strokeWidth = 1.5f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * scale, 6f * scale))
                )
                // Center fold guide
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(w * 0.14f, h * 0.50f),
                    end = Offset(w * 0.86f, h * 0.50f),
                    strokeWidth = 1.4f * scale,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * scale, 8f * scale))
                )
                // Top and bottom fringe ticks
                for (i in 0..8) {
                    val fx = w * (0.18f + i * 0.08f)
                    drawLine(color = Color(0xFF94A3B8), start = Offset(fx, h * 0.09f), end = Offset(fx, h * 0.12f), strokeWidth = 1.4f * scale)
                    drawLine(color = Color(0xFF94A3B8), start = Offset(fx, h * 0.88f), end = Offset(fx, h * 0.91f), strokeWidth = 1.4f * scale)
                }
            }

            if (baseBitmap != null) {
                val pad = size.width * 0.03f
                val s = min(
                    (size.width - pad * 2f) / baseBitmap.width,
                    (size.height - pad * 2f) / baseBitmap.height
                )
                val dw = (baseBitmap.width * s).roundToInt().coerceAtLeast(1)
                val dh = (baseBitmap.height * s).roundToInt().coerceAtLeast(1)
                val ox = ((size.width - dw) / 2f).roundToInt()
                val oy = ((size.height - dh) / 2f).roundToInt()
                drawImage(
                    image = baseBitmap,
                    dstOffset = IntOffset(ox, oy),
                    dstSize = IntSize(dw, dh)
                )
            }
        }

        // Layer 2 (Foreground): User strokes ONLY — isolated Offscreen layer so BlendMode.Clear only erases drawings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val widthScale = (size.width / 320f).coerceAtLeast(0.8f)

            fun drawStroke(pts: List<Pair<Float, Float>>, colorArgb: Long, widthRef: Float, isEraser: Boolean) {
                if (pts.isEmpty()) return
                val scaledWidth = widthRef * widthScale
                val strokeColor = if (isEraser) Color.Transparent else Color(colorArgb)
                val mode = if (isEraser) BlendMode.Clear else BlendMode.SrcOver
                if (pts.size == 1) {
                    drawCircle(
                        color = strokeColor,
                        radius = scaledWidth / 2f,
                        center = Offset(pts.first().first * size.width, pts.first().second * size.height),
                        blendMode = mode
                    )
                } else {
                    val path = Path().apply {
                        moveTo(pts.first().first * size.width, pts.first().second * size.height)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].first * size.width, pts[i].second * size.height)
                        }
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = scaledWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        blendMode = mode
                    )
                }
            }

            strokes.forEach { s ->
                drawStroke(s.points, s.colorArgb, s.strokeWidth, s.isEraser)
            }
            if (activePoints.isNotEmpty()) {
                drawStroke(activePoints, activeColorArgb, activeStrokeWidth, activeIsEraser)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullScreenSketchDialog(
    title: String,
    guideType: SketchGuideType,
    baseBitmap: ImageBitmap?,
    strokes: List<CanvasStroke>,
    selectedTool: String,
    penWidth: Float,
    onSelectTool: (String) -> Unit,
    onSelectPenWidth: (Float) -> Unit,
    onAddStroke: (CanvasStroke) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onClose: () -> Unit
) {
    val kc = LocalKifafColors.current
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isPanMode by remember { mutableStateOf(false) }
    var sheetPxSize by remember { mutableStateOf(IntSize.Zero) }

    val activeColor = when (selectedTool) {
        "red" -> 0xFFDC2626L
        "gold" -> 0xFFB45309L
        "eraser" -> 0x00000000L
        else -> 0xFF0F172AL
    }
    val effectiveStrokeWidth = if (selectedTool == "eraser") {
        (18f / zoomScale).coerceIn(5f, 18f)
    } else {
        penWidth
    }

    fun updateZoom(targetZoom: Float) {
        val oldZoom = zoomScale
        val newZoom = targetZoom.coerceIn(1f, 5f)
        if (newZoom <= 1.01f) {
            zoomScale = 1f
            panOffset = Offset.Zero
        } else {
            val w = sheetPxSize.width.toFloat().coerceAtLeast(1f)
            val h = sheetPxSize.height.toFloat().coerceAtLeast(1f)
            val ratio = newZoom / oldZoom
            val maxX = ((w * newZoom - w) / 2f).coerceAtLeast(0f)
            val maxY = ((h * newZoom - h) / 2f).coerceAtLeast(0f)
            zoomScale = newZoom
            panOffset = Offset(
                (panOffset.x * ratio).coerceIn(-maxX, maxX),
                (panOffset.y * ratio).coerceIn(-maxY, maxY)
            )
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(kc.pageBg)
                .safeDrawingPadding(),
            color = kc.pageBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Surface(color = NavyObsidian, shadowElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = BurnishedGold,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pinch or + to zoom for fine details • Eraser keeps photo safe",
                                color = GoldLight,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onUndoStroke,
                                enabled = strokes.isNotEmpty()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    tint = if (strokes.isNotEmpty()) PureWhite else MutedSlate
                                )
                            }
                            TextButton(
                                onClick = onClearStrokes,
                                enabled = strokes.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    "Clear",
                                    color = if (strokes.isNotEmpty()) Color(0xFFFCA5A5) else MutedSlate,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = onClose,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Done", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            }
                        }
                    }
                }

                // Zoom & Pan Control Strip
                Surface(
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = { updateZoom(zoomScale - 0.5f) },
                                enabled = zoomScale > 1.05f,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("sketch_zoom_out_button")
                            ) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                            }
                            Surface(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { updateZoom(1f) }
                                    .testTag("sketch_zoom_reset_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (zoomScale > 1.05f) kc.blueSoft else kc.subtleBg,
                                border = BorderStroke(1.dp, if (zoomScale > 1.05f) kc.blue else kc.sandBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${(zoomScale * 100f).roundToInt()}%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (zoomScale > 1.05f) kc.blue else kc.textPrimary
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { updateZoom(zoomScale + 0.5f) },
                                enabled = zoomScale < 4.95f,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("sketch_zoom_in_button")
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { isPanMode = false }
                                    .testTag("sketch_mode_draw_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (!isPanMode) AtelierBlue else kc.subtleBg,
                                border = BorderStroke(1.dp, if (!isPanMode) AtelierBlue else kc.sandBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Draw Mode",
                                        modifier = Modifier.size(15.dp),
                                        tint = if (!isPanMode) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "Draw",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isPanMode) PureWhite else kc.textPrimary
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { isPanMode = true }
                                    .testTag("sketch_mode_pan_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPanMode) GoldDark else kc.subtleBg,
                                border = BorderStroke(1.dp, if (isPanMode) GoldDark else kc.sandBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PanTool,
                                        contentDescription = "Move Canvas",
                                        modifier = Modifier.size(15.dp),
                                        tint = if (isPanMode) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "Move",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPanMode) PureWhite else kc.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Maximum square drawing sheet with clipped zoom/pan transform layer
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val sheetSize = if (maxWidth < maxHeight) maxWidth else maxHeight
                    Surface(
                        modifier = Modifier
                            .size(sheetSize)
                            .onSizeChanged { sheetPxSize = it }
                            .pointerInput(selectedTool, penWidth, isPanMode) {
                                awaitEachGesture {
                                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                                    firstDown.consume()
                                    var didMultitouch = false
                                    var prevPinchDist = 0f
                                    var prevCentroid = firstDown.position
                                    var prevSinglePos = firstDown.position

                                    activePoints.clear()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)

                                    fun toNorm(pos: Offset): Pair<Float, Float> {
                                        val cx = w / 2f
                                        val cy = h / 2f
                                        val lx = cx + (pos.x - cx - panOffset.x) / zoomScale
                                        val ly = cy + (pos.y - cy - panOffset.y) / zoomScale
                                        return (lx / w).coerceIn(0f, 1f) to (ly / h).coerceIn(0f, 1f)
                                    }

                                    if (!isPanMode) {
                                        activePoints.add(toNorm(firstDown.position))
                                    }

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) break

                                        if (pressed.size >= 2) {
                                            if (!didMultitouch) {
                                                didMultitouch = true
                                                activePoints.clear()
                                            }
                                            val p1 = pressed[0].position
                                            val p2 = pressed[1].position
                                            val dist = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(1f)
                                            val centroid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                                            if (prevPinchDist > 0f) {
                                                val factor = (dist / prevPinchDist).coerceIn(0.75f, 1.35f)
                                                val oldZoom = zoomScale
                                                val newZoom = (oldZoom * factor).coerceIn(1f, 5f)
                                                val panDelta = centroid - prevCentroid
                                                val cx = w / 2f
                                                val cy = h / 2f
                                                if (newZoom <= 1.01f) {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                } else {
                                                    val rawPanX = (centroid.x + panDelta.x - cx) - ((centroid.x - cx - panOffset.x) / oldZoom) * newZoom
                                                    val rawPanY = (centroid.y + panDelta.y - cy) - ((centroid.y - cy - panOffset.y) / oldZoom) * newZoom
                                                    val maxX = ((w * newZoom - w) / 2f).coerceAtLeast(0f)
                                                    val maxY = ((h * newZoom - h) / 2f).coerceAtLeast(0f)
                                                    zoomScale = newZoom
                                                    panOffset = Offset(rawPanX.coerceIn(-maxX, maxX), rawPanY.coerceIn(-maxY, maxY))
                                                }
                                            }
                                            prevPinchDist = dist
                                            prevCentroid = centroid
                                            pressed.forEach { it.consume() }
                                        } else {
                                            val ch = pressed.first()
                                            ch.consume()
                                            if (didMultitouch) {
                                                prevSinglePos = ch.position
                                                continue
                                            }
                                            if (isPanMode) {
                                                val delta = ch.position - prevSinglePos
                                                val maxX = ((w * zoomScale - w) / 2f).coerceAtLeast(0f)
                                                val maxY = ((h * zoomScale - h) / 2f).coerceAtLeast(0f)
                                                panOffset = Offset(
                                                    (panOffset.x + delta.x).coerceIn(-maxX, maxX),
                                                    (panOffset.y + delta.y).coerceIn(-maxY, maxY)
                                                )
                                            } else {
                                                activePoints.add(toNorm(ch.position))
                                            }
                                            prevSinglePos = ch.position
                                        }
                                    }

                                    if (!didMultitouch && !isPanMode && activePoints.isNotEmpty()) {
                                        onAddStroke(
                                            CanvasStroke(
                                                points = activePoints.toList(),
                                                colorArgb = activeColor,
                                                strokeWidth = effectiveStrokeWidth,
                                                isEraser = selectedTool == "eraser"
                                            )
                                        )
                                    }
                                    activePoints.clear()
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(2.dp, BurnishedGold),
                        shadowElevation = 6.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                        transformOrigin = TransformOrigin.Center
                                    }
                            ) {
                                SketchCanvasLayers(
                                    guideType = guideType,
                                    baseBitmap = baseBitmap,
                                    strokes = strokes,
                                    activePoints = activePoints,
                                    activeColorArgb = activeColor,
                                    activeStrokeWidth = effectiveStrokeWidth,
                                    activeIsEraser = selectedTool == "eraser"
                                )
                            }
                        }
                    }
                }

                // Bottom Tool & Pen Size Bar
                Surface(
                    color = kc.cardBg,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolChip("Red", Color(0xFFDC2626), selectedTool == "red", widthDp = 46) { isPanMode = false; onSelectTool("red") }
                            ToolChip("Black", Color(0xFF0F172A), selectedTool == "black", widthDp = 50) { isPanMode = false; onSelectTool("black") }
                            ToolChip("Gold", Color(0xFFB45309), selectedTool == "gold", widthDp = 48) { isPanMode = false; onSelectTool("gold") }
                            ToolChip("Eraser", MutedSlate, selectedTool == "eraser", widthDp = 56) { isPanMode = false; onSelectTool("eraser") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PenSizeChip("Fine", penWidth <= 2.2f) { isPanMode = false; onSelectPenWidth(1.5f) }
                            PenSizeChip("Med", penWidth in 2.21f..4.6f) { isPanMode = false; onSelectPenWidth(3.2f) }
                            PenSizeChip("Bold", penWidth > 4.6f) { isPanMode = false; onSelectPenWidth(5.8f) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PenSizeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AtelierBlue else kc.subtleBg,
        border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.sandBorder)
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) PureWhite else kc.textPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ToolChip(label: String, color: Color, selected: Boolean, widthDp: Int = 38, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = widthDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) color else PureWhite,
        border = BorderStroke(1.5.dp, color)
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = if (selected) PureWhite else color,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun CopySizesDialog(
    sourceIdx: Int,
    draft: BespokeDraftState,
    onDismiss: () -> Unit,
    onAddAndCopy: () -> Unit,
    onApplyCopy: (List<Int>) -> Unit
) {
    val kc = LocalKifafColors.current
    val src = draft.abayas.getOrNull(sourceIdx)?.item ?: return
    val targetIndices = remember(draft.abayas.size, sourceIdx) {
        mutableStateListOf<Int>().apply {
            draft.abayas.indices.filter { it != sourceIdx }.forEach { add(it) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Copy UAE Measurements & Sheila", fontWeight = FontWeight.Black, fontSize = 14.5.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary) }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draft.abayas.size < 2) {
                        Text(
                            "You currently have 1 Abaya in this order. Add Abaya #2 and copy all 9 UAE measurements & Sheila sizes from Abaya #1?",
                            fontSize = 13.sp,
                            color = kc.textPrimary
                        )
                    } else {
                        Text(
                            "Copy 9 UAE Measurements (Full Len ${src.m.length}, Sleeve ${src.m.sleeve}, Regal ${src.m.armhole}, Chest ${src.m.chest}) & Sheila (${src.sheilaLength} × ${src.sheilaWidth}) from Abaya #${sourceIdx + 1} to:",
                            fontSize = 12.5.sp,
                            color = kc.textPrimary
                        )
                        draft.abayas.forEachIndexed { idx, card ->
                            if (idx != sourceIdx) {
                                val checked = idx in targetIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(kc.subtleBg)
                                        .clickable {
                                            if (checked) targetIndices.remove(idx) else targetIndices.add(idx)
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if (it) targetIndices.add(idx) else targetIndices.remove(idx)
                                        }
                                    )
                                    Text("Abaya #${idx + 1} (${card.item.modelNumber})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    if (draft.abayas.size < 2) {
                        Button(onClick = onAddAndCopy, colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)) {
                            Text("Add & Copy Sizes")
                        }
                    } else {
                        Button(
                            onClick = { onApplyCopy(targetIndices.toList()) },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                        ) {
                            Text("Copy Sizes Now")
                        }
                    }
                }
            }
        }
    }
}
