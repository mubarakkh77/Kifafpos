package com.example.ui.modals

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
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
import com.example.util.AtelierPrintManager
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

private sealed interface ScannerFeedback {
    data class Added(val product: ProductEntity, val rawCode: String) : ScannerFeedback
    data class NotFound(val rawCode: String) : ScannerFeedback
}

@Composable
fun BarcodeScannerDialog(
    cartItems: List<RetailCartItem>,
    onScanBarcode: (String) -> ProductEntity?,
    onAddModelWithBarcode: ((String) -> Unit)?,
    onProceedToBill: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var multiScanMode by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
    var manualBarcode by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<ScannerFeedback?>(null) }
    var lastCode by remember { mutableStateOf("") }
    var lastScanMillis by remember { mutableLongStateOf(0L) }

    val cartCount = cartItems.sumOf { it.qty }
    val cartGross = cartItems.sumOf { it.price * it.qty } * 1.05

    fun handleDetectedCode(raw: String, fromManualInput: Boolean) {
        val code = raw.trim()
        if (code.isEmpty()) return
        val now = System.currentTimeMillis()
        if (!fromManualInput && code == lastCode && (now - lastScanMillis) < 1500L) {
            return
        }
        lastCode = code
        lastScanMillis = now

        val matched = onScanBarcode(code)
        if (matched != null) {
            feedback = ScannerFeedback.Added(matched, code)
            if (!multiScanMode) {
                onProceedToBill(true)
            }
        } else {
            feedback = ScannerFeedback.NotFound(code)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = BurnishedGold
                        )
                        Column {
                            Text(
                                "Scan Barcode to Bill",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.5.sp,
                                color = PureWhite
                            )
                            Text(
                                "Point camera at garment tag barcode",
                                fontSize = 11.sp,
                                color = GoldLight
                            )
                        }
                    }
                    if (hasCameraPermission) {
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            modifier = Modifier.testTag("scanner_torch_toggle")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                contentDescription = if (torchEnabled) "Turn Flash Off" else "Turn Flash On",
                                tint = if (torchEnabled) BurnishedGold else PureWhite
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Scanner", tint = PureWhite)
                    }
                }

                // Scan Mode Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { multiScanMode = true },
                        modifier = Modifier.weight(1f).height(36.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (multiScanMode) NavyObsidian else kc.cardBg,
                            contentColor = if (multiScanMode) BurnishedGold else kc.textPrimary
                        ),
                        border = BorderStroke(1.dp, if (multiScanMode) BurnishedGold else kc.slateBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Multi-Scan (Cart)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { multiScanMode = false },
                        modifier = Modifier.weight(1f).height(36.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!multiScanMode) NavyObsidian else kc.cardBg,
                            contentColor = if (!multiScanMode) BurnishedGold else kc.textPrimary
                        ),
                        border = BorderStroke(1.dp, if (!multiScanMode) BurnishedGold else kc.slateBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text("Single Scan (Auto-Bill)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Camera Viewfinder or Permission Request Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0B1120)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasCameraPermission) {
                            val cameraController = remember { LifecycleCameraController(context) }
                            val barcodeScanner = remember {
                                val options = BarcodeScannerOptions.Builder()
                                    .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
                                    .build()
                                BarcodeScanning.getClient(options)
                            }
                            val mainExecutor = remember { ContextCompat.getMainExecutor(context) }

                            LaunchedEffect(torchEnabled) {
                                cameraController.enableTorch(torchEnabled)
                            }

                            DisposableEffect(lifecycleOwner) {
                                cameraController.bindToLifecycle(lifecycleOwner)
                                cameraController.setImageAnalysisAnalyzer(
                                    mainExecutor,
                                    MlKitAnalyzer(
                                        listOf(barcodeScanner),
                                        COORDINATE_SYSTEM_VIEW_REFERENCED,
                                        mainExecutor
                                    ) { result: MlKitAnalyzer.Result? ->
                                        val codes = result?.getValue(barcodeScanner)
                                        val raw = codes?.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                        if (!raw.isNullOrBlank()) {
                                            handleDetectedCode(raw, fromManualInput = false)
                                        }
                                    }
                                )
                                onDispose {
                                    cameraController.clearImageAnalysisAnalyzer()
                                    cameraController.unbind()
                                    runCatching { barcodeScanner.close() }
                                }
                            }

                            AndroidView(
                                factory = { ctx ->
                                    PreviewView(ctx).apply {
                                        scaleType = PreviewView.ScaleType.FILL_CENTER
                                        controller = cameraController
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Aiming Reticle Overlay
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxW = size.width * 0.78f
                                val boxH = size.height * 0.48f
                                val left = (size.width - boxW) / 2f
                                val top = (size.height - boxH) / 2f
                                val right = left + boxW
                                val bottom = top + boxH
                                val corner = 24.dp.toPx()
                                val stroke = 3.5.dp.toPx()
                                val cornerColor = Color(0xFFC5A059)

                                // Subtle dimmed frame
                                val mask = Color.Black.copy(alpha = 0.35f)
                                drawRect(mask, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, top))
                                drawRect(mask, Offset(0f, bottom), androidx.compose.ui.geometry.Size(size.width, size.height - bottom))
                                drawRect(mask, Offset(0f, top), androidx.compose.ui.geometry.Size(left, boxH))
                                drawRect(mask, Offset(right, top), androidx.compose.ui.geometry.Size(size.width - right, boxH))

                                // Top-Left corner
                                drawLine(cornerColor, Offset(left, top), Offset(left + corner, top), stroke)
                                drawLine(cornerColor, Offset(left, top), Offset(left, top + corner), stroke)
                                // Top-Right corner
                                drawLine(cornerColor, Offset(right - corner, top), Offset(right, top), stroke)
                                drawLine(cornerColor, Offset(right, top), Offset(right, top + corner), stroke)
                                // Bottom-Left corner
                                drawLine(cornerColor, Offset(left, bottom - corner), Offset(left, bottom), stroke)
                                drawLine(cornerColor, Offset(left, bottom), Offset(left + corner, bottom), stroke)
                                // Bottom-Right corner
                                drawLine(cornerColor, Offset(right, bottom - corner), Offset(right, bottom), stroke)
                                drawLine(cornerColor, Offset(right - corner, bottom), Offset(right, bottom), stroke)

                                // Center laser guide line
                                drawLine(
                                    Color(0xFFEF4444).copy(alpha = 0.85f),
                                    Offset(left + 12f, size.height / 2f),
                                    Offset(right - 12f, size.height / 2f),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    "Camera permission is required to scan barcodes.",
                                    color = PureWhite,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                    )
                                ) {
                                    Text("Allow Camera", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Scan Feedback Pill
                    when (val fb = feedback) {
                        is ScannerFeedback.Added -> {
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = kc.emerald, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Added: [${fb.product.modelNumber}] ${fb.product.name}",
                                            color = kc.emerald,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${AtelierPrintManager.formatMoney(fb.product.sellPrice)} • Barcode: ${fb.rawCode}",
                                            fontSize = 10.5.sp,
                                            color = kc.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                        is ScannerFeedback.NotFound -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = kc.crimsonSoft,
                                border = BorderStroke(1.dp, kc.crimson)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Barcode not in catalog",
                                            color = kc.crimson,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            "Scanned: ${fb.rawCode}",
                                            fontSize = 11.sp,
                                            color = kc.textPrimary
                                        )
                                    }
                                    if (onAddModelWithBarcode != null) {
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onAddModelWithBarcode(fb.rawCode)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                                contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Item", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                        null -> Unit
                    }

                    // Manual Barcode Entry Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = manualBarcode,
                            onValueChange = { manualBarcode = it },
                            placeholder = { Text("Type Barcode or Item # (e.g. 890200101)", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    handleDetectedCode(manualBarcode, fromManualInput = true)
                                    manualBarcode = ""
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scanner_manual_input")
                        )
                        Button(
                            onClick = {
                                handleDetectedCode(manualBarcode, fromManualInput = true)
                                manualBarcode = ""
                            },
                            enabled = manualBarcode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = kc.sandBorder)
                // Bottom Cart Summary & Bill Now
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Cart: $cartCount item${if (cartCount == 1) "" else "s"}",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = kc.textPrimary
                        )
                        Text(
                            AtelierPrintManager.formatMoney(cartGross) + " (Incl. 5% VAT)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.goldText
                        )
                    }
                    Button(
                        onClick = { onProceedToBill(cartCount > 0) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cartCount > 0) EmeraldSuccess else kc.textMuted,
                            contentColor = if (cartCount > 0 || !kc.isDark) PureWhite else NavyObsidian
                        ),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("scanner_bill_now_button")
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (cartCount > 0) "Bill & Pay" else "Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
