package com.example.ui.modals

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BespokeAbayaItem
import com.example.data.CategoryEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.ShopSettingsEntity
import com.example.ui.BarcodePrinterState
import com.example.ui.ProductEditorState
import com.example.ui.components.DueDateStatusPill
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.Code39Barcode
import com.example.util.Code39BarcodeView
import com.example.util.DocPrintTab
import com.example.util.DueDateUtils
import java.io.File
import java.util.Locale

@Composable
fun DocPrintCenterDialog(
    shop: ShopSettingsEntity,
    order: OrderEntity,
    abayas: List<BespokeAbayaItem>,
    activeTab: DocPrintTab,
    onSwitchTab: (DocPrintTab) -> Unit,
    onDismiss: () -> Unit,
    canViewPrices: Boolean = true
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val isPaid = order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED
    val visibleTabs = if (canViewPrices) DocPrintTab.entries else listOf(DocPrintTab.KOT)
    val effectiveTab = if (canViewPrices) activeTab else DocPrintTab.KOT

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (canViewPrices) "3-in-1 Print Center (Customer • KOT • Delivery)" else "Cutting Master Gate Pass",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = kc.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Print Center", tint = kc.textPrimary)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.chipNeutralBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleTabs.forEach { tab ->
                        val selected = tab == effectiveTab
                        OutlinedButton(
                            onClick = { onSwitchTab(tab) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) AtelierBlue else kc.cardBg,
                                contentColor = if (selected) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(tab.title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(kc.elevatedSlateBg)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.CUSTOMER) {
                        PrintPreviewCard(
                            tag = "Page 1 • Customer Copy (5% UAE VAT)",
                            showPaidSeal = isPaid,
                            stampDate = order.deliveredDateIso ?: order.dateIso
                        ) {
                            val previewLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewLogoFile != null) {
                                    AsyncImage(
                                        model = previewLogoFile,
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.kifaf_brand_logo),
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                            }
                            Text(
                                "${shop.name} — ${shop.nameAr}",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "${shop.address} | TRN: ${shop.trn}",
                                fontSize = 10.sp,
                                color = MutedSlate,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Customer: ${order.customerName} (${order.mobile}) • Invoice #${order.invoiceNo}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            abayas.forEachIndexed { idx, ab ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "[${ab.modelNumber}] Abaya #${idx + 1} — ${ab.fabric}",
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        AtelierPrintManager.formatMoney(ab.price),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Text(
                                "Order Total (Incl. 5% VAT): ${AtelierPrintManager.formatMoney(order.grossTotal)}",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                            Text(
                                "Less Included 5% UAE VAT: -${AtelierPrintManager.formatMoney(order.vat)}  |  Taxable Net: ${AtelierPrintManager.formatMoney(order.netTotal)}",
                                fontSize = 11.sp
                            )
                            Text(
                                "Balance Due: ${if (isPaid) "0.00 AED (FULLY PAID)" else AtelierPrintManager.formatMoney(order.balanceDue)}",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = if (isPaid) EmeraldSuccess else CrimsonError
                            )
                        }
                    }

                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.KOT) {
                        PrintPreviewCard(
                            tag = "Page 2 • Cutting Master Gate Pass (Zero Prices)",
                            showPaidSeal = false,
                            stampDate = ""
                        ) {
                            Text("${shop.name} — CUTTING MASTER GATE PASS", fontWeight = FontWeight.Black, fontSize = 14.sp)
                            Text(
                                "Invoice #${order.invoiceNo} • Due Date: ${DueDateUtils.formatShortDate(order.deliveryDate)} • Customer: ${order.customerName}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            DueDateStatusPill(order = order)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (abayas.isEmpty()) {
                                Text(
                                    "No piece details available on this legacy cloud entry.",
                                    fontSize = 11.5.sp,
                                    color = MutedSlate
                                )
                            }
                            abayas.forEachIndexed { idx, ab ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = IvoryPaper,
                                    contentColor = NavyObsidian,
                                    border = BorderStroke(1.dp, SlateBorder),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}) • ${ab.assignedTailor} (${ab.tailorPieceRate.toInt()} AED)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        )
                                        Text(
                                            "1. Full Len ${ab.m.length} | 2. Sleeve Len ${ab.m.sleeve} | 3. Regal ${ab.m.armhole} | 4. Slv Open ${ab.m.sleeveEnd}\n" +
                                                "5. Chest ${ab.m.chest} | 6. Hip ${ab.m.hip} | 7. Bottom ${ab.m.tapClose.ifBlank { "-" }} | 8. Neck ${ab.m.neckShoulder}" +
                                                if (ab.m.customBox.isNotBlank()) " | 9. ${ab.m.customBox}" else "",
                                            fontSize = 10.8.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val shawlFlags = buildList {
                                            if (ab.shawlSadaWork) add("✓ Sada Work")
                                            if (ab.shawlWorkSide) add("✓ Work Side")
                                        }.joinToString(" • ")
                                        Text(
                                            "Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                                (if (ab.sheilaCustom.isNotBlank()) " • Custom: ${ab.sheilaCustom}" else "") +
                                                (if (shawlFlags.isNotBlank()) " ($shawlFlags)" else "") +
                                                if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else "",
                                            fontSize = 11.sp,
                                            color = MutedSlate
                                        )
                                        if (ab.workTags.isNotEmpty()) {
                                            Text(
                                                "Work Marks: ${ab.workTags.joinToString(", ")}",
                                                fontSize = 10.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1D4ED8)
                                            )
                                        }
                                        if (ab.drawingNotes.isNotBlank()) {
                                            Text(
                                                "Drawing Notes: ${ab.drawingNotes}",
                                                fontSize = 10.8.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = NavyObsidian
                                            )
                                        }
                                        val imgs = listOf(
                                            "Photo" to ab.photoPath,
                                            "Sketch" to ab.modelSketchPath,
                                            "Chart" to ab.extraChartPath,
                                            "Shawl" to ab.shawlSketchPath,
                                            "Work Photo" to ab.workPhotoPath
                                        ).filter { (_, p) -> p.isNotBlank() && File(p).exists() }
                                        if (imgs.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                imgs.forEach { (lbl, path) ->
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        AsyncImage(
                                                            model = File(path),
                                                            contentDescription = lbl,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier
                                                                .size(76.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(PureWhite)
                                                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                                        )
                                                        Text(lbl, fontSize = 9.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.DELIVERY) {
                        PrintPreviewCard(
                            tag = "Page 3 • Delivery Time Slip",
                            showPaidSeal = isPaid,
                            stampDate = order.deliveredDateIso ?: order.dateIso
                        ) {
                            Text(
                                "${shop.name} — DELIVERY TIME SLIP",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Invoice #${order.invoiceNo} • ${order.customerName} (${order.mobile})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Due Date: ${order.deliveryDate} • Status: ${order.status}", fontSize = 11.5.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPaid) EmeraldSoft else CrimsonSoft,
                                border = BorderStroke(1.5.dp, if (isPaid) EmeraldSuccess else CrimsonError)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Text("Gross Total: ${AtelierPrintManager.formatMoney(order.grossTotal)}", fontSize = 11.5.sp)
                                    Text("Advance Collected: ${AtelierPrintManager.formatMoney(order.advancePaid)}", fontSize = 11.5.sp)
                                    Text(
                                        "BALANCE TO COLLECT: ${if (isPaid) "0.00 AED (PAID)" else AtelierPrintManager.formatMoney(order.balanceDue)}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.5.sp,
                                        color = if (isPaid) EmeraldSuccess else CrimsonError
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = kc.sandBorder)
                val waPdfLabel = when (effectiveTab) {
                    DocPrintTab.KOT -> "KOT PDF"
                    DocPrintTab.CUSTOMER -> "Customer PDF"
                    DocPrintTab.DELIVERY -> "Delivery PDF"
                    DocPrintTab.ALL -> "WhatsApp PDF"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                AtelierPrintManager.printBespokeDocuments(context, shop, order, abayas, effectiveTab)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("doc_print_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print", fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                AtelierPrintManager.shareBespokePdfToWhatsApp(
                                    context = context,
                                    shop = shop,
                                    order = order,
                                    abayas = abayas,
                                    tab = effectiveTab
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("doc_whatsapp_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(waPdfLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, kc.slateBorder),
                            modifier = Modifier
                                .weight(if (DocPrintTab.CUSTOMER in visibleTabs) 0.75f else 1f)
                                .height(42.dp)
                                .testTag("doc_close_button")
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                        if (DocPrintTab.CUSTOMER in visibleTabs) {
                            OutlinedButton(
                                onClick = {
                                    AtelierPrintManager.shareToWhatsApp(
                                        context = context,
                                        rawPhone = order.mobile,
                                        message = AtelierPrintManager.buildOrderStatusWhatsAppMessage(shop, order)
                                    )
                                },
                                border = BorderStroke(1.2.dp, if (kc.isDark) BurnishedGold else GoldDark),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = kc.amberSoft,
                                    contentColor = kc.amberOnSoft
                                ),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(42.dp)
                                    .testTag("doc_whatsapp_status_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (order.status == OrderStatus.READY_FOR_DISPATCH) "WA Ready" else "WA Msg",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrintPreviewCard(
    tag: String,
    showPaidSeal: Boolean,
    stampDate: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PureWhite,
        contentColor = NavyObsidian,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFE2E8F0)) {
                    Text(
                        tag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                content()
            }

            if (showPaidSeal) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .rotate(-14f),
                    shape = RoundedCornerShape(10.dp),
                    color = CrimsonSoft.copy(alpha = 0.92f),
                    border = BorderStroke(3.dp, CrimsonError)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("PAID", color = CrimsonError, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 2.sp)
                        Text("مدفوع بالكامل", color = CrimsonError, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(AtelierPrintManager.formatDateTime(stampDate), color = Color(0xFF991B1B), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductEditorDialog(
    state: ProductEditorState,
    categories: List<CategoryEntity>,
    nextModelNumber: () -> String,
    nextBarcodeNumber: () -> String,
    onUpdateState: ((ProductEditorState) -> ProductEditorState) -> Unit,
    onAddCategory: (String) -> Unit = {},
    onPickPhoto: (Uri) -> Unit,
    onPickCustomPng: (Uri) -> Unit,
    onSliderChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val kc = LocalKifafColors.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }
    val pngPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomPng(uri)
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var showAddCatDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val visibleCategories = remember(categories, state.readyMadeOnly) {
        if (state.readyMadeOnly) categories.filter { it.id != "cat_abayas" } else categories
    }
    val isAbayaCategory = !state.readyMadeOnly && state.categoryId == "cat_abayas"
    val previewPhotoBmp = remember(state.photoBitmap, state.photoPath) {
        state.photoBitmap ?: state.photoPath.takeIf { it.isNotBlank() && File(it).exists() }?.let {
            BitmapFactory.decodeFile(it)
        }
    }
    val previewSketchBmp = remember(state.sketchBitmap, state.sketchPath, isAbayaCategory) {
        if (!isAbayaCategory) null
        else state.sketchBitmap ?: state.sketchPath.takeIf { it.isNotBlank() && File(it).exists() }?.let {
            BitmapFactory.decodeFile(it)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 660.dp),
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
                    Text(
                        when {
                            state.editId != null -> "Edit ${state.modelNumber}"
                            state.readyMadeOnly -> "Add Ready-Made Item"
                            isAbayaCategory -> "Add Abaya Model"
                            else -> "Add Ready-Made / Product"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = kc.textPrimary
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary) }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Prominent Category Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleCategories.forEach { cat ->
                                val selected = cat.id == state.categoryId
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onUpdateState { it.copy(categoryId = cat.id) } }
                                        .testTag("product_cat_${cat.id}"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) NavyObsidian else kc.subtleBg,
                                    border = BorderStroke(1.5.dp, if (selected) BurnishedGold else kc.slateBorder)
                                ) {
                                    Text(
                                        text = cat.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else kc.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        newCategoryName = ""
                                        showAddCatDialog = true
                                    }
                                    .testTag("product_editor_add_category_btn"),
                                shape = RoundedCornerShape(999.dp),
                                color = kc.blueSoft,
                                border = BorderStroke(1.5.dp, kc.blue)
                            ) {
                                Text(
                                    text = "+ New Category",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.blue,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isAbayaCategory) "1. Abaya Photo" else "Product Photo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(kc.subtleBg)
                                    .border(1.5.dp, kc.slateBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewPhotoBmp != null) {
                                    Image(
                                        bitmap = previewPhotoBmp.asImageBitmap(),
                                        contentDescription = "Product Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = kc.textMuted)
                                        Text(
                                            if (isAbayaCategory) "Upload Abaya Photo" else "Upload Item Photo",
                                            fontSize = 11.sp,
                                            color = kc.textMuted
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pick Photo", fontSize = 11.5.sp)
                            }
                        }

                        if (isAbayaCategory) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("2. PNG Line-Art Sketch", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PureWhite)
                                        .border(1.5.dp, kc.slateBorder, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (previewSketchBmp != null) {
                                        Image(
                                            bitmap = previewSketchBmp.asImageBitmap(),
                                            contentDescription = "PNG Sketch",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGold)
                                            Text("Auto-converts", fontSize = 11.sp, color = MutedSlate)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pngPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Custom PNG", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }

                    if (isAbayaCategory) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.blueSoft,
                            border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sketch Darkness / Detail Slider", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.blue)
                                    Text("${state.detailLevel}%", fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = kc.blue)
                                }
                                Slider(
                                    value = state.detailLevel.toFloat(),
                                    onValueChange = { onSliderChange(it.toInt()) },
                                    valueRange = 15f..85f,
                                    colors = SliderDefaults.colors(thumbColor = AtelierBlue, activeTrackColor = AtelierBlue)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.modelNumber,
                            onValueChange = { v -> onUpdateState { it.copy(modelNumber = v) } },
                            label = { Text("Model # *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { onUpdateState { it.copy(modelNumber = nextModelNumber()) } }) {
                                    Icon(Icons.Default.Bolt, contentDescription = "Auto Model #")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.barcode,
                            onValueChange = { v -> onUpdateState { it.copy(barcode = v) } },
                            label = { Text("Barcode *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { onUpdateState { it.copy(barcode = nextBarcodeNumber()) } }) {
                                    Icon(Icons.Default.QrCode2, contentDescription = "Auto Barcode")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = state.name,
                        onValueChange = { v -> onUpdateState { it.copy(name = v) } },
                        label = { Text(if (isAbayaCategory) "Abaya Model Name *" else "Item / Product Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )

                    // Price VAT Mode Selector (Without VAT vs With 5% VAT)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Price VAT Mode * (With or Without 5% UAE VAT)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val exclSelected = !state.sellPriceIncludesVat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateState { it.copy(sellPriceIncludesVat = false) } }
                                    .testTag("prod_price_excl_vat"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (exclSelected) NavyObsidian else kc.subtleBg,
                                border = BorderStroke(1.5.dp, if (exclSelected) BurnishedGold else kc.slateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Without VAT (Excl.)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (exclSelected) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "+5% VAT added at bill",
                                        fontSize = 10.sp,
                                        color = if (exclSelected) Color(0xFFCBD5E1) else kc.textMuted
                                    )
                                }
                            }
                            val inclSelected = state.sellPriceIncludesVat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateState { it.copy(sellPriceIncludesVat = true) } }
                                    .testTag("prod_price_incl_vat"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (inclSelected) EmeraldSuccess else kc.subtleBg,
                                border = BorderStroke(1.5.dp, if (inclSelected) EmeraldSuccess else kc.slateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "With 5% VAT (Incl.)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (inclSelected) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "5% VAT already inside",
                                        fontSize = 10.sp,
                                        color = if (inclSelected) Color(0xFFDCFCE7) else kc.textMuted
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            val catName = visibleCategories.firstOrNull { it.id == state.categoryId }?.name
                                ?: visibleCategories.firstOrNull()?.name
                                ?: "Ready-Made"
                            OutlinedTextField(value = catName, onValueChange = {}, readOnly = true, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Box(modifier = Modifier.matchParentSize().clickable { catMenuOpen = true })
                            DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                                visibleCategories.forEach { cat ->
                                    DropdownMenuItem(text = { Text(cat.name) }, onClick = {
                                        onUpdateState { it.copy(categoryId = cat.id) }
                                        catMenuOpen = false
                                    })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = state.sellPrice,
                            onValueChange = { v -> onUpdateState { it.copy(sellPrice = v) } },
                            label = {
                                Text(
                                    if (state.sellPriceIncludesVat) "Sell Price (AED • Incl. 5% VAT)"
                                    else "Sell Price (AED • Excl. VAT)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_sell_price_input")
                        )
                    }

                    val rawSellVal = state.sellPrice.toDoubleOrNull() ?: 0.0
                    if (rawSellVal > 0.0) {
                        val netPreview = if (state.sellPriceIncludesVat) rawSellVal / 1.05 else rawSellVal
                        val vatPreview = if (state.sellPriceIncludesVat) rawSellVal - netPreview else rawSellVal * 0.05
                        val grossPreview = if (state.sellPriceIncludesVat) rawSellVal else rawSellVal + vatPreview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (state.sellPriceIncludesVat) kc.emeraldSoft else kc.subtleBg,
                            border = BorderStroke(1.dp, if (state.sellPriceIncludesVat) kc.emerald else kc.sandBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Base Net (Excl. VAT)", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", netPreview),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = kc.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("5% UAE VAT", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", vatPreview),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = kc.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Final Bill Total", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", grossPreview),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (state.sellPriceIncludesVat) kc.emerald else kc.blue
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.buyCost,
                            onValueChange = { v -> onUpdateState { it.copy(buyCost = v) } },
                            label = {
                                Text(
                                    if (state.buyCostIncludesVat) "Buy Cost (AED • Incl. 5% VAT)"
                                    else "Buy Cost (AED • Excl. VAT)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_buy_cost_input")
                        )
                        OutlinedTextField(
                            value = state.stock,
                            onValueChange = { v -> onUpdateState { it.copy(stock = v) } },
                            label = { Text("Stock Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateState { it.copy(buyCostIncludesVat = !it.buyCostIncludesVat) } }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.buyCostIncludesVat,
                            onCheckedChange = { checked -> onUpdateState { it.copy(buyCostIncludesVat = checked) } },
                            modifier = Modifier.testTag("product_buy_cost_vat_checkbox")
                        )
                        val rawBuyVal = state.buyCost.toDoubleOrNull() ?: 0.0
                        Text(
                            text = if (state.buyCostIncludesVat && rawBuyVal > 0.0) {
                                String.format(
                                    Locale.US,
                                    "Buy Cost includes 5% VAT (Net Cost saved: AED %.2f)",
                                    rawBuyVal / 1.05
                                )
                            } else {
                                "Buy Cost already includes 5% VAT"
                            },
                            fontSize = 11.5.sp,
                            color = kc.textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = state.fabric,
                        onValueChange = { v -> onUpdateState { it.copy(fabric = v) } },
                        label = { Text(if (isAbayaCategory) "Fabric / Details" else "Details / Material") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    Button(
                        onClick = onSave,
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                        modifier = Modifier.testTag("save_product_model_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAbayaCategory) "Save Model & Sketch" else "Save Product")
                    }
                }
            }
        }
    }

    if (showAddCatDialog) {
        AlertDialog(
            onDismissRequest = { showAddCatDialog = false },
            title = { Text("Add New Category", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Sheila, Bisht, Gift Box...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed)
                            showAddCatDialog = false
                            newCategoryName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    modifier = Modifier.testTag("editor_confirm_add_category_btn")
                ) {
                    Text("Add Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCatDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarcodePrinterDialog(
    shop: ShopSettingsEntity,
    state: BarcodePrinterState,
    products: List<ProductEntity>,
    onUpdate: ((BarcodePrinterState) -> BarcodePrinterState) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val selectedProd = products.firstOrNull { it.id == state.selectedProductId } ?: products.firstOrNull()
    var modelMenuOpen by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .heightIn(max = 640.dp),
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
                    Text("Barcode & Price Tag Printer", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary) }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box {
                        OutlinedTextField(
                            value = selectedProd?.let { "${it.modelNumber} — ${it.name}" } ?: "Select Item / Model",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Item / Model") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { modelMenuOpen = true })
                        DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                            products.forEach { p ->
                                val inclRate = kotlin.math.round(p.sellPrice * 1.05 * 100.0) / 100.0
                                DropdownMenuItem(
                                    text = { Text("${p.modelNumber} — ${p.name} (AED ${String.format(Locale.US, "%.0f", inclRate)} Incl. VAT)") },
                                    onClick = {
                                        onUpdate { it.copy(selectedProductId = p.id) }
                                        modelMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(isThermal50x30 = true) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (state.isThermal50x30) AtelierBlue else kc.cardBg,
                                contentColor = if (state.isThermal50x30) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (state.isThermal50x30) AtelierBlue else kc.slateBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("50×30mm Sticker", fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(isThermal50x30 = false) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!state.isThermal50x30) AtelierBlue else kc.cardBg,
                                contentColor = if (!state.isThermal50x30) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (!state.isThermal50x30) AtelierBlue else kc.slateBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("A4 Multi-Tag", fontSize = 11.5.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        var qtyText by remember(state.copies) { mutableStateOf(state.copies.toString()) }
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { v ->
                                qtyText = v.filter { it.isDigit() }
                                val n = qtyText.toIntOrNull()?.coerceIn(1, 24)
                                if (n != null) onUpdate { it.copy(copies = n) }
                            },
                            label = { Text("Copies (1-24)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(120.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onUpdate { it.copy(inclVat = !it.inclVat) } }
                        ) {
                            Checkbox(checked = state.inclVat, onCheckedChange = { c -> onUpdate { it.copy(inclVat = c) } })
                            Text("Incl. 5% UAE VAT", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                        }
                    }

                    if (selectedProd != null) {
                        val price = if (state.inclVat) selectedProd.sellPrice * 1.05 else selectedProd.sellPrice
                        val code = Code39Barcode.sanitize(selectedProd.barcode.ifBlank { selectedProd.modelNumber })
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.chipNeutralBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(state.copies.coerceIn(1, 24)) {
                                    Surface(
                                        modifier = Modifier.width(178.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        color = PureWhite,
                                        contentColor = NavyObsidian,
                                        border = BorderStroke(1.dp, SlateBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("${shop.name} / ${shop.nameAr}", fontSize = 8.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(color = Color.Black, shape = RoundedCornerShape(3.dp)) {
                                                    Text(selectedProd.modelNumber, color = PureWhite, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                }
                                                Text(selectedProd.name, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Code39BarcodeView(code = code, modifier = Modifier.fillMaxWidth().height(30.dp))
                                            Text(code, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                            Text(
                                                "AED ${String.format(Locale.US, "%.2f", price)} ${if (state.inclVat) "(Incl. VAT)" else "(Net)"}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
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
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Button(
                        onClick = {
                            if (selectedProd != null) {
                                AtelierPrintManager.printBarcodeTags(
                                    context = context,
                                    shop = shop,
                                    product = selectedProd,
                                    copies = state.copies,
                                    isThermal50x30 = state.isThermal50x30,
                                    inclVat = state.inclVat
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print Barcode Tag(s)")
                    }
                }
            }
        }
    }
}
