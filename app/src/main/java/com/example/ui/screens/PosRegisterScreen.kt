package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.ui.modals.BarcodeScannerDialog
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosRegisterScreen(
    isExpandedWidth: Boolean,
    shop: ShopSettingsEntity,
    products: List<ProductEntity>,
    categories: List<CategoryEntity>,
    retailSales: List<RetailSaleEntity>,
    searchQuery: String,
    selectedCategoryId: String,
    cartItems: List<RetailCartItem>,
    cartPayMode: String,
    canManageBills: Boolean,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onAddCategory: (String) -> Unit = {},
    onAddToCart: (ProductEntity) -> Unit,
    onChangeCartQty: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onPayModeChange: (String) -> Unit,
    onCheckout: () -> Unit,
    onOpenAddModel: (() -> Unit)?,
    onOpenBarcodeForProduct: (String) -> Unit,
    onScanBarcodeToCart: (String) -> ProductEntity?,
    onAddModelWithBarcode: ((String) -> Unit)? = null,
    onViewSaleReceipt: (RetailSaleEntity) -> Unit,
    onRefundSale: (RetailSaleEntity, String) -> Unit,
    onDeleteSale: (RetailSaleEntity) -> Unit
) {
    val readyMadeCategories = remember(categories) {
        categories.filter { it.id != "cat_abayas" }
    }
    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            if (!p.active || p.categoryId == "cat_abayas") return@filter false
            val matchCat = selectedCategoryId == "all" || p.categoryId == selectedCategoryId
            val matchQ = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.modelNumber.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    val kc = LocalKifafColors.current
    var showCartSheet by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var showBillsDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    val cartCount = cartItems.sumOf { it.qty }
    val cartGross = kotlin.math.round(cartItems.sumOf { it.price * it.qty } * 100.0) / 100.0

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Search Bar + Scan Barcode Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                                    searchQuery.isNotBlank()
                                ) {
                                    if (onScanBarcodeToCart(searchQuery) != null) {
                                        onSearchChange("")
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("pos_search_input"),
                        placeholder = {
                            Text(
                                "Search Ready-Made, Barcode, or Scan...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = kc.textMuted) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (onScanBarcodeToCart(searchQuery) != null) {
                                    onSearchChange("")
                                }
                            }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = kc.cardBg,
                            unfocusedContainerColor = kc.cardBg,
                            focusedBorderColor = if (kc.isDark) BurnishedGold else GoldDark,
                            unfocusedBorderColor = kc.slateBorder
                        )
                    )
                    OutlinedButton(
                        onClick = { showBillsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, kc.slateBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = kc.cardBg,
                            contentColor = kc.textPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("pos_bills_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "POS Bills & Refunds",
                            tint = kc.blue,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bills", fontWeight = FontWeight.Black, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { showScannerDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = if (kc.isDark) BorderStroke(1.dp, BurnishedGold) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyObsidian,
                            contentColor = BurnishedGold
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("pos_scan_barcode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Barcode",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ready-Made Category Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPill(
                        label = "All Ready-Made",
                        dotColor = null,
                        selected = selectedCategoryId == "all",
                        onClick = { onCategorySelect("all") }
                    )
                    readyMadeCategories.forEach { cat ->
                        CategoryPill(
                            label = cat.name,
                            dotColor = Color(cat.colorHex),
                            selected = selectedCategoryId == cat.id,
                            onClick = { onCategorySelect(cat.id) }
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                newCategoryName = ""
                                showAddCategoryDialog = true
                            }
                            .testTag("pos_add_category_btn"),
                        shape = RoundedCornerShape(999.dp),
                        color = kc.blueSoft,
                        border = BorderStroke(1.dp, kc.blue)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Category", tint = kc.blue, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Category",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.blue
                            )
                        }
                    }
                    if (onOpenAddModel != null) {
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenAddModel)
                                .testTag("pos_add_readymade_btn"),
                            shape = RoundedCornerShape(999.dp),
                            color = kc.emeraldSoft,
                            border = BorderStroke(1.dp, kc.emerald)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Ready-Made Item", tint = kc.emerald, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Ready-Made",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.emerald
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredProducts.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = kc.cardBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Checkroom, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Ready-Made items found", fontWeight = FontWeight.Bold, color = kc.textPrimary)
                            Text(
                                "POS sells Ready-Made, Clothing & Accessories items",
                                fontSize = 11.sp,
                                color = kc.textMuted,
                                textAlign = TextAlign.Center
                            )
                            if (onOpenAddModel != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(onClick = onOpenAddModel) {
                                    Text("Add Ready-Made Item")
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = if (isExpandedWidth) 16.dp else 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredProducts, key = { it.id }) { prod ->
                            ProductTileCard(
                                product = prod,
                                onAddToCart = { onAddToCart(prod) },
                                onBarcodeClick = { onOpenBarcodeForProduct(prod.id) }
                            )
                        }
                    }
                }
            }

            if (isExpandedWidth) {
                Surface(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder),
                    shadowElevation = 2.dp
                ) {
                    RetailCartPanel(
                        cartItems = cartItems,
                        cartPayMode = cartPayMode,
                        onChangeQty = onChangeCartQty,
                        onClear = onClearCart,
                        onPayModeChange = onPayModeChange,
                        onCheckout = onCheckout
                    )
                }
            }
        }

        // Compact Floating Cart Summary Bar
        if (!isExpandedWidth) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { showCartSheet = true }
                    .testTag("pos_compact_cart_bar"),
                shape = RoundedCornerShape(14.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = BurnishedGold)
                        Column {
                            Text(
                                text = "Retail POS Cart ($cartCount item${if (cartCount == 1) "" else "s"})",
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Tap to review & pay",
                                color = GoldLight,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = String.format(Locale.US, "%.2f AED", cartGross),
                        color = BurnishedGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showCartSheet && !isExpandedWidth) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            containerColor = kc.cardBg
        ) {
            Box(modifier = Modifier.heightIn(min = 340.dp, max = 560.dp)) {
                RetailCartPanel(
                    cartItems = cartItems,
                    cartPayMode = cartPayMode,
                    onChangeQty = onChangeCartQty,
                    onClear = onClearCart,
                    onPayModeChange = onPayModeChange,
                    onCheckout = {
                        showCartSheet = false
                        onCheckout()
                    }
                )
            }
        }
    }

    if (showScannerDialog) {
        BarcodeScannerDialog(
            cartItems = cartItems,
            onScanBarcode = onScanBarcodeToCart,
            onAddModelWithBarcode = onAddModelWithBarcode,
            onProceedToBill = { shouldOpenCart ->
                showScannerDialog = false
                if (!isExpandedWidth && shouldOpenCart) {
                    showCartSheet = true
                }
            },
            onDismiss = { showScannerDialog = false }
        )
    }

    if (showBillsDialog) {
        PosBillsHistoryDialog(
            shop = shop,
            retailSales = retailSales,
            canManageBills = canManageBills,
            parseSaleItems = parseSaleItems,
            onViewReceipt = { sale ->
                showBillsDialog = false
                onViewSaleReceipt(sale)
            },
            onRefundSale = onRefundSale,
            onDeleteSale = onDeleteSale,
            onDismiss = { showBillsDialog = false }
        )
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add POS Category", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Sheila, Perfume, Tarha...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pos_new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed)
                            showAddCategoryDialog = false
                            newCategoryName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                        contentColor = if (kc.isDark) NavyObsidian else PureWhite
                    ),
                    modifier = Modifier.testTag("pos_confirm_add_category_btn")
                ) {
                    Text("Add Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryPill(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) kc.amberSoft else kc.cardBg,
        border = BorderStroke(1.dp, if (selected) (if (kc.isDark) BurnishedGold else GoldDark) else kc.slateBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) kc.amberOnSoft else kc.textPrimary
            )
        }
    }
}

@Composable
private fun ProductTileCard(
    product: ProductEntity,
    onAddToCart: () -> Unit,
    onBarcodeClick: () -> Unit
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onAddToCart)
            .testTag("product_tile_${product.modelNumber}"),
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.dp, kc.sandBorder),
        shadowElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(kc.subtleBg)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                val imgFile by produceState<File?>(initialValue = null, key1 = product.imagePath) {
                    value = withContext(Dispatchers.IO) {
                        product.imagePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    }
                }
                if (imgFile != null) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = product.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = product.name,
                        tint = BurnishedGold,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopStart),
                    shape = RoundedCornerShape(6.dp),
                    color = NavyObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = product.modelNumber,
                        color = GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBarcodeClick)
                        .testTag("barcode_btn_${product.modelNumber}"),
                    shape = RoundedCornerShape(8.dp),
                    color = kc.cardBg.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, kc.slateBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Print Barcode",
                            tint = kc.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = kc.sandBorder)
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = kc.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "BC: ${product.barcode.ifBlank { product.modelNumber }}",
                    fontSize = 10.5.sp,
                    color = kc.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                val inclUnitPrice = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = String.format(Locale.US, "%.2f AED", inclUnitPrice),
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = kc.goldText
                        )
                        Text(
                            text = "Incl. 5% VAT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kc.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = kc.elevatedSlateBg
                    ) {
                        Text(
                            text = "Stock: ${product.stock}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RetailCartPanel(
    cartItems: List<RetailCartItem>,
    cartPayMode: String,
    onChangeQty: (String, Int) -> Unit,
    onClear: () -> Unit,
    onPayModeChange: (String) -> Unit,
    onCheckout: () -> Unit
) {
    val kc = LocalKifafColors.current
    val gross = kotlin.math.round(cartItems.sumOf { it.price * it.qty } * 100.0) / 100.0
    val subtotal = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
    val vat = kotlin.math.round((gross - subtotal) * 100.0) / 100.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Retail POS Cart", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
            TextButton(onClick = onClear) {
                Text("Clear", color = kc.textMuted, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = kc.sandBorder)
        Spacer(modifier = Modifier.height(8.dp))

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("Tap any item to add to cart", color = kc.textMuted, fontSize = 12.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(cartItems, key = { it.productId }) { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.modelNumber} • ${String.format(Locale.US, "%.2f", item.price)} AED",
                                    fontSize = 10.5.sp,
                                    color = kc.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onChangeQty(item.productId, -1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease qty", tint = kc.textPrimary, modifier = Modifier.size(16.dp))
                                }
                                Text("${item.qty}", fontWeight = FontWeight.Black, fontSize = 13.sp, color = kc.textPrimary)
                                IconButton(
                                    onClick = { onChangeCartQtyCompat(onChangeQty, item.productId, 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase qty", tint = kc.textPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = kc.sandBorder, modifier = Modifier.padding(vertical = 8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total (Incl. 5% VAT)", fontSize = 15.sp, fontWeight = FontWeight.Black, color = kc.textPrimary)
            Text(AtelierPrintManager.formatMoney(gross), fontSize = 15.sp, fontWeight = FontWeight.Black, color = kc.goldText)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Less Included 5% VAT", fontSize = 11.5.sp, color = kc.crimson)
            Text("-${AtelierPrintManager.formatMoney(vat)}", fontSize = 11.5.sp, color = kc.crimson)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Taxable Net (Excl. VAT)", fontSize = 11.5.sp, color = kc.textMuted)
            Text(AtelierPrintManager.formatMoney(subtotal), fontSize = 11.5.sp, color = kc.textMuted)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Cash", "Card", "Transfer").forEach { mode ->
                val selected = mode == cartPayMode
                OutlinedButton(
                    onClick = { onPayModeChange(mode) },
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) AtelierBlue else kc.cardBg,
                        contentColor = if (selected) PureWhite else kc.textPrimary
                    ),
                    border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Text(mode, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pos_checkout_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
        ) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pay & Print 80mm Receipt", fontWeight = FontWeight.Bold)
        }
    }
}

private fun onChangeCartQtyCompat(cb: (String, Int) -> Unit, id: String, delta: Int) = cb(id, delta)

@Composable
fun PosReceiptDialog(
    shop: ShopSettingsEntity,
    sale: RetailSaleEntity,
    items: List<RetailCartItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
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
                    Text("80mm POS Tax Receipt", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close receipt", tint = kc.textPrimary)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                Surface(color = PureWhite, contentColor = NavyObsidian) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val receiptLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        if (receiptLogoFile != null) {
                            AsyncImage(
                                model = receiptLogoFile,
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
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(shop.name, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Text(shop.nameAr, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("${shop.address} | TRN: ${shop.trn}", fontSize = 10.sp, textAlign = TextAlign.Center, color = MutedSlate)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("SIMPLIFIED TAX INVOICE", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Receipt: ${sale.receiptNo}  |  Date: ${AtelierPrintManager.formatDateTime(sale.dateIso)}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("Cashier: ${sale.staff}  |  Pay: ${sale.paymentMode}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    items.forEach { it ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("[${it.modelNumber}] ${it.name}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            Text("x${it.qty}", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            Text(String.format(Locale.US, "%.2f", it.price * it.qty), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Taxable Net (Excl. VAT):", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        Text(AtelierPrintManager.formatMoney(sale.subtotal), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Incl. UAE 5% VAT:", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        Text(AtelierPrintManager.formatMoney(sale.vat), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL (INCL. VAT):", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        Text(AtelierPrintManager.formatMoney(sale.grossTotal), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                    if (sale.status.equals("Refunded", ignoreCase = true)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CrimsonSoft,
                            border = BorderStroke(1.dp, CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    "REFUNDED BILL (${AtelierPrintManager.formatMoney(sale.refundAmount.takeIf { it > 0 } ?: sale.grossTotal)})",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp,
                                    color = CrimsonError
                                )
                                if (!sale.refundReason.isNullOrBlank()) {
                                    Text("Reason: ${sale.refundReason}", fontSize = 10.5.sp, color = CrimsonError)
                                }
                            }
                        }
                    }
                }
                }

                HorizontalDivider(color = kc.sandBorder)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { AtelierPrintManager.printPosReceipt(context, shop, sale, items) },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("pos_print_receipt_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print 80mm", fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                AtelierPrintManager.sharePosReceiptPdfToWhatsApp(
                                    context,
                                    shop,
                                    sale,
                                    items
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("pos_whatsapp_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("WhatsApp PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, kc.slateBorder),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosBillsHistoryDialog(
    shop: ShopSettingsEntity,
    retailSales: List<RetailSaleEntity>,
    canManageBills: Boolean,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    onViewReceipt: (RetailSaleEntity) -> Unit,
    onRefundSale: (RetailSaleEntity, String) -> Unit,
    onDeleteSale: (RetailSaleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var query by remember { mutableStateOf("") }
    var saleToRefund by remember { mutableStateOf<RetailSaleEntity?>(null) }
    var refundReason by remember { mutableStateOf("") }
    var saleToDelete by remember { mutableStateOf<RetailSaleEntity?>(null) }

    val filteredSales = remember(retailSales, query) {
        val q = query.trim().lowercase()
        retailSales.filter { sale ->
            if (q.isEmpty()) return@filter true
            val itemsText = parseSaleItems(sale).joinToString(" ") { "${it.modelNumber} ${it.name}" }.lowercase()
            sale.receiptNo.lowercase().contains(q) ||
                sale.staff.lowercase().contains(q) ||
                sale.paymentMode.lowercase().contains(q) ||
                sale.status.lowercase().contains(q) ||
                itemsText.contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "POS Retail Bills (${retailSales.size})",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.5.sp,
                            color = BurnishedGold
                        )
                        Text(
                            "View receipts, process refunds, or delete bills",
                            fontSize = 11.sp,
                            color = GoldLight
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search Receipt #, Staff, Model...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_bills_search_input")
                    )

                    if (filteredSales.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = kc.subtleBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            Text(
                                "No POS bills recorded yet.",
                                color = kc.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 460.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredSales, key = { it.receiptNo }) { sale ->
                                val isRefunded = sale.status.equals("Refunded", ignoreCase = true)
                                val saleItems = parseSaleItems(sale)
                                val summaryText = saleItems.joinToString(", ") { "${it.modelNumber} x${it.qty}" }
                                    .ifBlank { "Retail items" }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = kc.subtleBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isRefunded) kc.crimson.copy(alpha = 0.6f) else kc.sandBorder
                                    )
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
                                                    "${sale.receiptNo} • ${AtelierPrintManager.formatMoney(sale.grossTotal)}",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 13.5.sp,
                                                    color = kc.textPrimary
                                                )
                                                Text(
                                                    "${AtelierPrintManager.formatDateTime(sale.dateIso)} • ${sale.paymentMode} • ${sale.staff}",
                                                    fontSize = 10.5.sp,
                                                    color = kc.textMuted
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isRefunded) kc.crimsonSoft else kc.emeraldSoft
                                            ) {
                                                Text(
                                                    text = if (isRefunded) "REFUNDED" else "PAID",
                                                    color = if (isRefunded) kc.crimson else kc.emerald,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = summaryText,
                                            fontSize = 11.sp,
                                            color = kc.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isRefunded && !sale.refundReason.isNullOrBlank()) {
                                            Text(
                                                text = "Refund Reason: ${sale.refundReason}",
                                                fontSize = 10.5.sp,
                                                color = kc.crimson,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onViewReceipt(sale) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Receipt", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    AtelierPrintManager.sharePosReceiptPdfToWhatsApp(
                                                        context,
                                                        shop,
                                                        sale,
                                                        saleItems
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("WhatsApp PDF", fontSize = 11.sp)
                                            }
                                            if (canManageBills) {
                                                if (!isRefunded) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            refundReason = ""
                                                            saleToRefund = sale
                                                        },
                                                        border = BorderStroke(1.dp, kc.amber),
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.amber),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(34.dp).testTag("refund_pos_${sale.receiptNo}")
                                                    ) {
                                                        Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Refund", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { saleToDelete = sale },
                                                    border = BorderStroke(1.dp, kc.crimson),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.crimson),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(34.dp).testTag("delete_pos_${sale.receiptNo}")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    }

    saleToRefund?.let { target ->
        AlertDialog(
            onDismissRequest = { saleToRefund = null },
            title = { Text("Refund POS Bill ${target.receiptNo}?", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Refunds ${AtelierPrintManager.formatMoney(target.grossTotal)}, restores item stock quantities, excludes the bill from active sales & VAT totals, and syncs to Google Sheets.",
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Reason (Optional)") },
                        placeholder = { Text("e.g. Returned by customer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_refund_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val r = refundReason.trim()
                        saleToRefund = null
                        onRefundSale(target, r)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.testTag("confirm_refund_pos_btn")
                ) {
                    Text("Confirm Refund", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saleToRefund = null }) { Text("Cancel") }
            }
        )
    }

    saleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { saleToDelete = null },
            title = { Text("Delete POS Bill ${target.receiptNo}?", fontWeight = FontWeight.Black) },
            text = {
                Text("This permanently deletes receipt ${target.receiptNo} (${AtelierPrintManager.formatMoney(target.grossTotal)}) from this phone and Google Sheets sync. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        saleToDelete = null
                        onDeleteSale(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.testTag("confirm_delete_pos_btn")
                ) {
                    Text("Delete Bill", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saleToDelete = null }) { Text("Cancel") }
            }
        )
    }
}
