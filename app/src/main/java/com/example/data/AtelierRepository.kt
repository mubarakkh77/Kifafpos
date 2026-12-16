package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.example.cloud.CompanyTenant
import com.example.cloud.DEFAULT_KIFAF_COMPANY_CODE
import com.example.cloud.DEFAULT_KIFAF_COMPANY_ID
import com.example.util.AppAccessLogStore
import com.example.util.AtelierPrintManager
import com.example.util.BackupSummary
import com.example.util.CustomerCallLogStore
import com.example.util.FullBackupManager
import com.example.util.HtmlReplicaExporter
import com.example.util.IntercomCallDto
import com.example.util.SketchAndImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

data class CloudMutationResult<T>(
    val entity: T,
    val cloudResult: Result<Unit>
)

data class CloudSyncOutcome(
    val totalOrders: Int = 0,
    val pushedCount: Int = 0,
    val pulledNewCount: Int = 0,
    val pushFailures: Int = 0,
    val lastPushError: String? = null,
    val newActiveOrders: List<OrderEntity> = emptyList(),
    val intercomCalls: List<IntercomCallDto> = emptyList(),
    val mergedCallLogs: List<CustomerCallRecord> = emptyList(),
    val mergedAppAccessLogs: List<AppAccessRecord> = emptyList()
)

class AtelierRepository(
    private val context: Context,
    private val dao: AtelierDao,
    private val cloudSyncService: CloudSyncService
) {

    val shopSettings: Flow<ShopSettingsEntity?> = dao.observeShopSettings()
    val staffList: Flow<List<StaffEntity>> = dao.observeStaff()
    val tailors: Flow<List<TailorEntity>> = dao.observeTailors()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val retailSales: Flow<List<RetailSaleEntity>> = dao.observeRetailSales()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()

    suspend fun ensureSeeded(isDefaultKifaf: Boolean = true) = withContext(Dispatchers.IO) {
        val currentShop = dao.getShopSettings()
        if (currentShop == null && isDefaultKifaf) {
            dao.upsertShopSettings(ShopSettingsEntity())
        }

        if (isDefaultKifaf) {
            if (dao.getStaffOnce().isEmpty()) {
                dao.upsertAllStaff(
                    listOf(
                        StaffEntity("st1", "Mubarak", "admin", "Owner / Admin", "9988", "M"),
                        StaffEntity("st2", "Fatima", "front_desk", "Front Desk / Sales", "1234", "F"),
                        StaffEntity("st3", "Master Raheem", "cutting_master", "Cutting Master", "4455", "R"),
                        StaffEntity("st4", "Ahmed", "delivery", "Tailor / POS", "7788", "A")
                    )
                )
            }

            if (dao.getTailorsOnce().isEmpty()) {
                dao.upsertAllTailors(
                    listOf(
                        TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0),
                        TailorEntity("t2", "Master Bilal (معلم بلال)", 45.0),
                        TailorEntity("t3", "Master Ismail (معلم إسماعيل)", 50.0),
                        TailorEntity("t4", "Master Tariq (معلم طارق)", 45.0)
                    )
                )
            }
        }

        val existingCats = dao.getCategoriesOnce()
        if (existingCats.isEmpty()) {
            dao.upsertAllCategories(
                listOf(
                    CategoryEntity("cat_abayas", "Abayas", 0xFF0F172AL),
                    CategoryEntity("cat_readymade", "Ready-Made", 0xFF0F766EL),
                    CategoryEntity("cat_clothing", "Clothing", 0xFFB45309L),
                    CategoryEntity("cat_accessories", "Accessories", 0xFFBE123CL)
                )
            )
        } else {
            val readyCat = existingCats.firstOrNull { it.id == "cat_readymade" }
            if (readyCat == null) {
                dao.upsertCategory(CategoryEntity("cat_readymade", "Ready-Made", 0xFF0F766EL))
            } else if (readyCat.name == "Sada / Ready-Made") {
                dao.upsertCategory(readyCat.copy(name = "Ready-Made"))
            }
        }

        if (isDefaultKifaf) {
            val existingProducts = dao.getProductsOnce()
            if (existingProducts.isEmpty()) {
                val (p1Img, p1Sk) = SketchAndImageUtils.generateSampleAbayaAssets(context, "bisht", "KFF-101")
                val (p2Img, p2Sk) = SketchAndImageUtils.generateSampleAbayaAssets(context, "pearl", "KFF-102")
                val (p3Img, p3Sk) = SketchAndImageUtils.generateSampleAbayaAssets(context, "linen", "KFF-103")
                val (p4Img, p4Sk) = SketchAndImageUtils.generateSampleAbayaAssets(context, "velvet", "KFF-104")
                val rm1Img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "dress", "RM-101")
                val rm2Img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "coord", "RM-102")
                val rm3Img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "scarf", "RM-103")

                dao.upsertAllProducts(
                    listOf(
                        ProductEntity("p1", "KFF-101", "890100101", "Royal Nada Bisht", "Japanese Royal Nada", "cat_abayas", 750.0, 340.0, 5.0, 12, true, p1Img, p1Sk),
                        ProductEntity("p2", "KFF-102", "890100102", "Pearl Cuff Classic", "Korean Zoom Crepe", "cat_abayas", 680.0, 290.0, 5.0, 10, true, p2Img, p2Sk),
                        ProductEntity("p3", "KFF-103", "890100103", "Dubai Linen Open", "Premium Emirati Linen", "cat_abayas", 590.0, 245.0, 5.0, 8, true, p3Img, p3Sk),
                        ProductEntity("p4", "KFF-104", "890100104", "Velvet Trim Formal", "Silk Velvet & Crepe", "cat_abayas", 820.0, 390.0, 5.0, 6, true, p4Img, p4Sk),
                        ProductEntity("rm1", "RM-101", "890200101", "Ready-Made Maxi Dress", "Breathable Soft Crepe", "cat_readymade", 280.0, 120.0, 5.0, 15, true, rm1Img, ""),
                        ProductEntity("rm2", "RM-102", "890200102", "Ready-Made Linen Co-ord Set", "Emirati Linen Blend", "cat_clothing", 320.0, 140.0, 5.0, 12, true, rm2Img, ""),
                        ProductEntity("rm3", "RM-103", "890200103", "Silk Chiffon Sheila & Pin Set", "Premium Silk Chiffon", "cat_accessories", 120.0, 45.0, 5.0, 20, true, rm3Img, "")
                    )
                )
            } else {
                val legacyReadyDefaults = mapOf(
                    "rm1" to "Classic Plain Sada Abaya",
                    "rm2" to "Everyday Closed Ready Abaya",
                    "rm3" to "Sada Umrah / Daily Set"
                )
                val updates = mutableListOf<ProductEntity>()
                existingProducts.firstOrNull { it.id == "rm1" && it.name == legacyReadyDefaults["rm1"] }?.let { old ->
                    val img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "dress", "RM-101")
                    updates += old.copy(name = "Ready-Made Maxi Dress", fabric = "Breathable Soft Crepe", categoryId = "cat_readymade", imagePath = img, sketchPath = "")
                }
                existingProducts.firstOrNull { it.id == "rm2" && it.name == legacyReadyDefaults["rm2"] }?.let { old ->
                    val img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "coord", "RM-102")
                    updates += old.copy(name = "Ready-Made Linen Co-ord Set", fabric = "Emirati Linen Blend", categoryId = "cat_clothing", imagePath = img, sketchPath = "")
                }
                existingProducts.firstOrNull { it.id == "rm3" && it.name == legacyReadyDefaults["rm3"] }?.let { old ->
                    val img = SketchAndImageUtils.generateSampleReadyMadeAsset(context, "scarf", "RM-103")
                    updates += old.copy(name = "Silk Chiffon Sheila & Pin Set", fabric = "Premium Silk Chiffon", categoryId = "cat_accessories", sellPrice = 120.0, buyCost = 45.0, imagePath = img, sketchPath = "")
                }
                if (updates.isNotEmpty()) {
                    dao.upsertAllProducts(updates)
                }
            }
        }
    }

    // ==================== JSON SERIALIZATION ====================
    fun parseAbayas(json: String): List<BespokeAbayaItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val mObj = o.optJSONObject("m") ?: o
                    val measurements = UaeMeasurements(
                        length = mObj.optString("length").ifBlank { o.optString("length").ifBlank { "56" } },
                        sleeve = mObj.optString("sleeve").ifBlank { o.optString("sleeve").ifBlank { "28" } },
                        armhole = mObj.optString("armhole").ifBlank { o.optString("armhole").ifBlank { "9.5" } },
                        sleeveEnd = mObj.optString("sleeveEnd").ifBlank { o.optString("sleeveEnd").ifBlank { "10" } },
                        chest = mObj.optString("chest").ifBlank { o.optString("chest").ifBlank { "22" } },
                        hip = mObj.optString("hip").ifBlank { o.optString("hip").ifBlank { "24" } },
                        tapClose = mObj.optString("tapClose").ifBlank { o.optString("tapClose") },
                        neckShoulder = mObj.optString("neckShoulder").ifBlank { o.optString("neckShoulder").ifBlank { "15.5" } },
                        customBox = mObj.optString("customBox").ifBlank { mObj.optString("blankBox").ifBlank { o.optString("customBox") } },
                        waist = mObj.optString("waist").ifBlank { o.optString("waist").ifBlank { "20" } }
                    )
                    val tagsArr = o.optJSONArray("workTags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (t in 0 until tagsArr.length()) {
                                val v = tagsArr.optString(t).trim()
                                if (v.isNotEmpty()) add(v)
                            }
                        }
                    }
                    val price = o.optDouble("price", 0.0).let { if (it.isNaN()) 0.0 else it }
                    val rate = o.optDouble("tailorPieceRate", 45.0).let { if (it.isNaN()) 45.0 else it }
                    add(
                        BespokeAbayaItem(
                            modelNumber = o.optString("modelNumber").ifBlank { "KFF-101" },
                            barcode = o.optString("barcode").ifBlank { "890100101" },
                            selectedModelLabel = o.optString("selectedModelLabel"),
                            fabric = o.optString("fabric"),
                            price = price,
                            assignedTailor = o.optString("assignedTailor"),
                            tailorPieceRate = rate,
                            sheilaLength = o.optString("sheilaLength").ifBlank { "2.5m" },
                            sheilaWidth = o.optString("sheilaWidth").ifBlank { "24\"" },
                            sheilaCustom = o.optString("sheilaCustom"),
                            notes = o.optString("notes"),
                            drawingNotes = o.optString("drawingNotes"),
                            workTags = tags,
                            shawlSketchPath = o.optString("shawlSketchPath"),
                            shawlSadaWork = o.optBoolean("shawlSadaWork", false),
                            shawlWorkSide = o.optBoolean("shawlWorkSide", false),
                            m = measurements,
                            photoPath = o.optString("photoPath"),
                            modelSketchPath = o.optString("modelSketchPath"),
                            extraChartPath = o.optString("extraChartPath"),
                            workPhotoPath = o.optString("workPhotoPath")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeAbayas(list: List<BespokeAbayaItem>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("modelNumber", a.modelNumber)
                    put("barcode", a.barcode)
                    put("selectedModelLabel", a.selectedModelLabel)
                    put("fabric", a.fabric)
                    put("price", a.price)
                    put("assignedTailor", a.assignedTailor)
                    put("tailorPieceRate", a.tailorPieceRate)
                    put("sheilaLength", a.sheilaLength)
                    put("sheilaWidth", a.sheilaWidth)
                    put("sheilaCustom", a.sheilaCustom)
                    put("notes", a.notes)
                    put("drawingNotes", a.drawingNotes)
                    put("workTags", JSONArray(a.workTags))
                    put("shawlSketchPath", a.shawlSketchPath)
                    put("shawlSadaWork", a.shawlSadaWork)
                    put("shawlWorkSide", a.shawlWorkSide)
                    put("photoPath", a.photoPath)
                    put("modelSketchPath", a.modelSketchPath)
                    put("extraChartPath", a.extraChartPath)
                    put("workPhotoPath", a.workPhotoPath)
                    put(
                        "m",
                        JSONObject().apply {
                            put("length", a.m.length)
                            put("sleeve", a.m.sleeve)
                            put("armhole", a.m.armhole)
                            put("sleeveEnd", a.m.sleeveEnd)
                            put("chest", a.m.chest)
                            put("hip", a.m.hip)
                            put("tapClose", a.m.tapClose)
                            put("neckShoulder", a.m.neckShoulder)
                            put("customBox", a.m.customBox)
                            put("waist", a.m.waist)
                        }
                    )
                }
            )
        }
        return arr.toString()
    }

    fun parseCartItems(json: String): List<RetailCartItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val p = o.optDouble("price", 0.0).let { if (it.isNaN()) 0.0 else it }
                    add(
                        RetailCartItem(
                            productId = o.optString("productId"),
                            modelNumber = o.optString("modelNumber"),
                            name = o.optString("name"),
                            price = p,
                            qty = o.optInt("qty", 1).coerceAtLeast(1)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeCartItems(list: List<RetailCartItem>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("modelNumber", item.modelNumber)
                    put("name", item.name)
                    put("price", item.price)
                    put("qty", item.qty)
                }
            )
        }
        return arr.toString()
    }

    // ==================== CRUD OPERATIONS ====================
    suspend fun saveCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.upsertCategory(category)
    }

    suspend fun deleteCategory(id: String) = withContext(Dispatchers.IO) {
        dao.deleteCategoryById(id)
    }

    suspend fun saveTailor(tailor: TailorEntity) = withContext(Dispatchers.IO) {
        dao.upsertTailor(tailor)
    }

    suspend fun deleteTailor(id: String) = withContext(Dispatchers.IO) {
        dao.deleteTailorById(id)
    }

    suspend fun setActiveStaff(staffId: String) = withContext(Dispatchers.IO) {
        val current = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(current.copy(activeStaffId = staffId))
    }

    suspend fun saveProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        dao.upsertProduct(product)
    }

    suspend fun saveShopSettings(settings: ShopSettingsEntity) = withContext(Dispatchers.IO) {
        dao.upsertShopSettings(settings)
    }

    private fun snapshotFileForCompany(companyId: String): File {
        val dir = File(context.filesDir, "tenant_snapshots").apply { mkdirs() }
        val clean = companyId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }
        return File(dir, "$clean.json")
    }

    private suspend fun saveCurrentRoomSnapshot(companyId: String) {
        if (companyId.isBlank()) return
        runCatching {
            val shop = dao.getShopSettings() ?: ShopSettingsEntity()
            val staff = dao.getStaffOnce()
            val tailors = dao.getTailorsOnce()
            val categories = dao.getCategoriesOnce()
            val products = dao.getProductsOnce()
            val orders = dao.getOrdersOnce()
            val sales = dao.getRetailSalesOnce()
            val expenses = dao.getExpensesOnce()
            val deleted = dao.getDeletedBillsOnce()

            val root = JSONObject().apply {
                put("shop", JSONObject().apply {
                    put("name", shop.name)
                    put("nameAr", shop.nameAr)
                    put("trn", shop.trn)
                    put("phone", shop.phone)
                    put("address", shop.address)
                    put("logoPath", shop.logoPath)
                    put("webhookUrl", shop.webhookUrl)
                    put("tailorPointer", shop.tailorPointer)
                    put("activeStaffId", shop.activeStaffId)
                    put("nextOrderNumber", shop.nextOrderNumber)
                })
                put("staff", JSONArray().apply {
                    staff.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id); put("name", s.name); put("role", s.role)
                            put("roleLabel", s.roleLabel); put("pin", s.pin); put("avatar", s.avatar)
                        })
                    }
                })
                put("tailors", JSONArray().apply {
                    tailors.forEach { t ->
                        put(JSONObject().apply { put("id", t.id); put("name", t.name); put("rate", t.rate) })
                    }
                })
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply { put("id", c.id); put("name", c.name); put("colorHex", c.colorHex) })
                    }
                })
                put("products", JSONArray().apply {
                    products.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id); put("modelNumber", p.modelNumber); put("barcode", p.barcode)
                            put("name", p.name); put("fabric", p.fabric); put("categoryId", p.categoryId)
                            put("sellPrice", p.sellPrice); put("buyCost", p.buyCost); put("vat", p.vat)
                            put("stock", p.stock); put("active", p.active)
                            put("imagePath", p.imagePath); put("sketchPath", p.sketchPath)
                        })
                    }
                })
                put("orders", JSONArray().apply {
                    orders.forEach { o ->
                        put(JSONObject().apply {
                            put("invoiceNo", o.invoiceNo); put("customerName", o.customerName)
                            put("mobile", o.mobile); put("staff", o.staff); put("deliveryDate", o.deliveryDate)
                            put("netTotal", o.netTotal); put("vat", o.vat); put("grossTotal", o.grossTotal)
                            put("advancePaid", o.advancePaid); put("balanceDue", o.balanceDue)
                            put("status", o.status); put("dateIso", o.dateIso); put("createdAtMillis", o.createdAtMillis)
                            put("deliveredDateIso", o.deliveredDateIso ?: "")
                            put("deliveredPaymentMethod", o.deliveredPaymentMethod ?: "")
                            put("finalSettlementPaid", o.finalSettlementPaid)
                            put("abayasJson", o.abayasJson)
                            put("refundAmount", o.refundAmount)
                            put("refundReason", o.refundReason ?: "")
                            put("refundedDateIso", o.refundedDateIso ?: "")
                        })
                    }
                })
                put("retailSales", JSONArray().apply {
                    sales.forEach { s ->
                        put(JSONObject().apply {
                            put("receiptNo", s.receiptNo); put("dateIso", s.dateIso)
                            put("createdAtMillis", s.createdAtMillis); put("staff", s.staff)
                            put("paymentMode", s.paymentMode); put("itemsJson", s.itemsJson)
                            put("subtotal", s.subtotal); put("vat", s.vat); put("grossTotal", s.grossTotal)
                            put("status", s.status); put("refundAmount", s.refundAmount)
                            put("refundReason", s.refundReason ?: "")
                            put("refundedDateIso", s.refundedDateIso ?: "")
                        })
                    }
                })
                put("expenses", JSONArray().apply {
                    expenses.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id); put("title", e.title); put("category", e.category)
                            put("amount", e.amount); put("vatAmount", e.vatAmount)
                            put("paymentMode", e.paymentMode); put("notes", e.notes)
                            put("staff", e.staff); put("dateIso", e.dateIso); put("createdAtMillis", e.createdAtMillis)
                        })
                    }
                })
                put("deletedBills", JSONArray().apply {
                    deleted.forEach { d ->
                        put(JSONObject().apply {
                            put("billId", d.billId); put("billType", d.billType)
                            put("deletedAtMillis", d.deletedAtMillis); put("syncedToCloud", d.syncedToCloud)
                        })
                    }
                })
            }
            snapshotFileForCompany(companyId).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    private suspend fun restoreCompanySnapshotIfPresent(companyId: String): Boolean {
        val file = snapshotFileForCompany(companyId)
        if (!file.exists()) return false
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            root.optJSONObject("shop")?.let { s ->
                dao.upsertShopSettings(
                    ShopSettingsEntity(
                        id = 1,
                        name = s.optString("name"),
                        nameAr = s.optString("nameAr"),
                        trn = s.optString("trn"),
                        phone = s.optString("phone"),
                        address = s.optString("address"),
                        logoPath = s.optString("logoPath"),
                        webhookUrl = s.optString("webhookUrl"),
                        tailorPointer = s.optInt("tailorPointer", 0),
                        activeStaffId = s.optString("activeStaffId"),
                        nextOrderNumber = s.optInt("nextOrderNumber", 1).coerceAtLeast(1)
                    )
                )
            }
            root.optJSONArray("staff")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        StaffEntity(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            role = o.optString("role"),
                            roleLabel = o.optString("roleLabel"),
                            pin = o.optString("pin"),
                            avatar = o.optString("avatar")
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllStaff(list)
            }
            root.optJSONArray("tailors")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        TailorEntity(o.optString("id"), o.optString("name"), o.optDouble("rate", 45.0))
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllTailors(list)
            }
            root.optJSONArray("categories")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        CategoryEntity(o.optString("id"), o.optString("name"), o.optLong("colorHex", 0xFF0F766EL))
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllCategories(list)
            }
            root.optJSONArray("products")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        ProductEntity(
                            id = o.optString("id"),
                            modelNumber = o.optString("modelNumber"),
                            barcode = o.optString("barcode"),
                            name = o.optString("name"),
                            fabric = o.optString("fabric"),
                            categoryId = o.optString("categoryId"),
                            sellPrice = o.optDouble("sellPrice", 0.0),
                            buyCost = o.optDouble("buyCost", 0.0),
                            vat = o.optDouble("vat", 5.0),
                            stock = o.optInt("stock", 0),
                            active = o.optBoolean("active", true),
                            imagePath = o.optString("imagePath"),
                            sketchPath = o.optString("sketchPath")
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllProducts(list)
            }
            root.optJSONArray("orders")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        OrderEntity(
                            invoiceNo = o.optString("invoiceNo"),
                            customerName = o.optString("customerName"),
                            mobile = o.optString("mobile"),
                            staff = o.optString("staff"),
                            deliveryDate = o.optString("deliveryDate"),
                            netTotal = o.optDouble("netTotal", 0.0),
                            vat = o.optDouble("vat", 0.0),
                            grossTotal = o.optDouble("grossTotal", 0.0),
                            advancePaid = o.optDouble("advancePaid", 0.0),
                            balanceDue = o.optDouble("balanceDue", 0.0),
                            status = o.optString("status"),
                            dateIso = o.optString("dateIso"),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            deliveredDateIso = o.optString("deliveredDateIso").takeIf { it.isNotBlank() },
                            deliveredPaymentMethod = o.optString("deliveredPaymentMethod").takeIf { it.isNotBlank() },
                            finalSettlementPaid = o.optDouble("finalSettlementPaid", 0.0),
                            abayasJson = o.optString("abayasJson", "[]"),
                            refundAmount = o.optDouble("refundAmount", 0.0),
                            refundReason = o.optString("refundReason").takeIf { it.isNotBlank() },
                            refundedDateIso = o.optString("refundedDateIso").takeIf { it.isNotBlank() }
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllOrders(list)
            }
            root.optJSONArray("retailSales")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        RetailSaleEntity(
                            receiptNo = o.optString("receiptNo"),
                            dateIso = o.optString("dateIso"),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            staff = o.optString("staff"),
                            paymentMode = o.optString("paymentMode"),
                            itemsJson = o.optString("itemsJson", "[]"),
                            subtotal = o.optDouble("subtotal", 0.0),
                            vat = o.optDouble("vat", 0.0),
                            grossTotal = o.optDouble("grossTotal", 0.0),
                            status = o.optString("status", "Paid"),
                            refundAmount = o.optDouble("refundAmount", 0.0),
                            refundReason = o.optString("refundReason").takeIf { it.isNotBlank() },
                            refundedDateIso = o.optString("refundedDateIso").takeIf { it.isNotBlank() }
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllRetailSales(list)
            }
            root.optJSONArray("expenses")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        ExpenseEntity(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            category = o.optString("category"),
                            amount = o.optDouble("amount", 0.0),
                            vatAmount = o.optDouble("vatAmount", 0.0),
                            paymentMode = o.optString("paymentMode"),
                            notes = o.optString("notes"),
                            staff = o.optString("staff"),
                            dateIso = o.optString("dateIso"),
                            createdAtMillis = o.optLong("createdAtMillis", 0L)
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllExpenses(list)
            }
            root.optJSONArray("deletedBills")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { o ->
                        DeletedBillEntity(
                            billId = o.optString("billId"),
                            billType = o.optString("billType", "BESPOKE"),
                            deletedAtMillis = o.optLong("deletedAtMillis", 0L),
                            syncedToCloud = o.optBoolean("syncedToCloud", true)
                        )
                    }
                }
                if (list.isNotEmpty()) dao.upsertAllDeletedBills(list)
            }
            true
        }.getOrDefault(false)
    }

    private fun looksLikeLeakedKifafStaff(staff: List<StaffEntity>): Boolean {
        if (staff.isEmpty() || staff.size > 4) return false
        val kifafIds = setOf("st1", "st2", "st3", "st4")
        val hasMubarak = staff.any { it.id == "st1" && it.name.equals("Mubarak", ignoreCase = true) && it.pin == "9988" }
        return hasMubarak && staff.all { it.id in kifafIds }
    }

    suspend fun bindCompanyTenant(company: CompanyTenant): Boolean = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE)
        val prevId = prefs.getString("bound_company_id", "").orEmpty()
        val isDefaultKifaf = company.companyCode.equals(DEFAULT_KIFAF_COMPANY_CODE, ignoreCase = true) ||
            company.id == DEFAULT_KIFAF_COMPANY_ID
        val switchingBetweenCompanies = prevId.isNotEmpty() && prevId != company.id
        val firstNonKifafBind = prevId.isEmpty() && !isDefaultKifaf
        val existingLeakedNonKifaf = !isDefaultKifaf && (
            looksLikeLeakedKifafStaff(dao.getStaffOnce()) ||
                (dao.getShopSettings()?.webhookUrl == DEFAULT_WEBHOOK_URL && company.webhookUrl.trim() != DEFAULT_WEBHOOK_URL)
            )
        val switched = switchingBetweenCompanies || firstNonKifafBind || existingLeakedNonKifaf

        val db = AppDatabase.getInstance(context)
        if (switchingBetweenCompanies) {
            saveCurrentRoomSnapshot(prevId)
        }

        var snapshotRestored = false
        db.withTransaction {
            if (switchingBetweenCompanies) {
                dao.clearOrders()
                dao.clearRetailSales()
                dao.clearExpenses()
                dao.clearDeletedBills()
                dao.clearProducts()
                dao.clearCategories()
                dao.clearTailors()
                dao.clearStaff()
            } else if (firstNonKifafBind || existingLeakedNonKifaf) {
                dao.clearOrders()
                dao.clearRetailSales()
                dao.clearExpenses()
                dao.clearDeletedBills()
                if (existingLeakedNonKifaf || looksLikeLeakedKifafStaff(dao.getStaffOnce())) {
                    dao.clearStaff()
                    dao.clearTailors()
                    dao.clearProducts()
                }
            }

            if (switchingBetweenCompanies || firstNonKifafBind) {
                snapshotRestored = restoreCompanySnapshotIfPresent(company.id)
            }

            val current = dao.getShopSettings() ?: if (isDefaultKifaf) ShopSettingsEntity() else ShopSettingsEntity(
                name = company.shopName,
                nameAr = company.shopNameAr,
                trn = company.trn,
                phone = company.phone,
                address = company.address,
                webhookUrl = company.webhookUrl.trim(),
                activeStaffId = ""
            )
            val resolvedWebhook = when {
                company.webhookUrl.isNotBlank() -> company.webhookUrl.trim()
                isDefaultKifaf -> current.webhookUrl.ifBlank { DEFAULT_WEBHOOK_URL }
                else -> if (snapshotRestored) current.webhookUrl else ""
            }
            val resolvedNextOrder = if (prevId == company.id || snapshotRestored) {
                maxOf(current.nextOrderNumber, company.nextOrderNumber.toInt().coerceAtLeast(1))
            } else {
                company.nextOrderNumber.toInt().coerceAtLeast(1)
            }
            val resolvedNameAr = when {
                company.shopNameAr.isNotBlank() -> company.shopNameAr
                isDefaultKifaf -> current.nameAr
                else -> if (snapshotRestored) current.nameAr else ""
            }
            val resolvedTrn = when {
                company.trn.isNotBlank() -> company.trn
                isDefaultKifaf -> current.trn
                else -> if (snapshotRestored) current.trn else ""
            }
            val resolvedPhone = when {
                company.phone.isNotBlank() -> company.phone
                isDefaultKifaf -> current.phone
                else -> if (snapshotRestored) current.phone else ""
            }
            val resolvedAddress = when {
                company.address.isNotBlank() -> company.address
                isDefaultKifaf -> current.address
                else -> if (snapshotRestored) current.address else ""
            }
            val currentStaff = dao.getStaffOnce()
            val resolvedActiveStaffId = when {
                currentStaff.isEmpty() -> ""
                currentStaff.any { it.id == current.activeStaffId } -> current.activeStaffId
                else -> currentStaff.first().id
            }
            dao.upsertShopSettings(
                current.copy(
                    id = 1,
                    name = company.shopName.ifBlank { current.name },
                    nameAr = resolvedNameAr,
                    trn = resolvedTrn,
                    phone = resolvedPhone,
                    address = resolvedAddress,
                    webhookUrl = resolvedWebhook,
                    nextOrderNumber = resolvedNextOrder,
                    activeStaffId = resolvedActiveStaffId,
                    logoPath = if (!isDefaultKifaf && !snapshotRestored && switched) "" else current.logoPath
                )
            )
        }
        ensureSeeded(isDefaultKifaf = isDefaultKifaf)
        prefs.edit().putString("bound_company_id", company.id).apply()
        if (switchingBetweenCompanies || firstNonKifafBind || existingLeakedNonKifaf) {
            saveCurrentRoomSnapshot(company.id)
        }
        return@withContext switched
    }

    suspend fun completeCompanyOnboarding(
        company: CompanyTenant,
        shopName: String,
        shopNameAr: String,
        phone: String,
        trn: String,
        address: String,
        staffToCreate: List<StaffEntity>,
        tailorsToCreate: List<TailorEntity>,
        activeStaffId: String
    ) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            val current = dao.getShopSettings() ?: ShopSettingsEntity(
                name = company.shopName,
                webhookUrl = company.webhookUrl.trim(),
                activeStaffId = ""
            )
            dao.clearStaff()
            if (staffToCreate.isNotEmpty()) {
                dao.upsertAllStaff(staffToCreate)
            }
            if (tailorsToCreate.isNotEmpty()) {
                dao.upsertAllTailors(tailorsToCreate)
            }
            dao.upsertShopSettings(
                current.copy(
                    id = 1,
                    name = shopName.ifBlank { company.shopName },
                    nameAr = shopNameAr,
                    phone = phone,
                    trn = trn,
                    address = address,
                    activeStaffId = activeStaffId
                )
            )
        }
        ensureSeeded(isDefaultKifaf = false)
        saveCurrentRoomSnapshot(company.id)
    }

    suspend fun saveStaff(staff: StaffEntity) = withContext(Dispatchers.IO) {
        dao.upsertStaff(staff)
    }

    suspend fun deleteStaff(id: String) = withContext(Dispatchers.IO) {
        dao.deleteStaffById(id)
    }

    // ==================== POS SALES ====================
    suspend fun recordRetailSale(
        sale: RetailSaleEntity,
        items: List<RetailCartItem>,
        webhookUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.upsertRetailSale(sale)
            items.forEach { ci ->
                val prod = dao.getProductById(ci.productId)
                if (prod != null) {
                    dao.upsertProduct(prod.copy(stock = (prod.stock - ci.qty).coerceAtLeast(0)))
                }
            }
        }
        if (webhookUrl.isBlank()) return@withContext Result.failure(IllegalStateException("Webhook URL empty"))
        cloudSyncService.postPayload(webhookUrl, saleToCloudPayload(sale, items))
    }

    suspend fun refundRetailSale(
        sale: RetailSaleEntity,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): CloudMutationResult<RetailSaleEntity> = withContext(Dispatchers.IO) {
        val updated = sale.copy(
            status = "Refunded",
            refundAmount = sale.grossTotal,
            refundReason = reason.ifBlank { "Customer Refund" },
            refundedDateIso = refundedDateIso
        )
        val items = parseCartItems(sale.itemsJson)
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.upsertRetailSale(updated)
            items.forEach { ci ->
                val prod = dao.getProductById(ci.productId)
                if (prod != null) {
                    dao.upsertProduct(prod.copy(stock = prod.stock + ci.qty))
                }
            }
        }
        val cloudRes = if (webhookUrl.isNotBlank()) {
            cloudSyncService.postPayload(
                webhookUrl,
                JSONObject().apply {
                    put("type", "POS_REFUNDED")
                    put("receiptNo", updated.receiptNo)
                    put("refundAmount", round2Str(updated.refundAmount))
                    put("refundReason", updated.refundReason.orEmpty())
                    put("refundedDate", refundedDateIso)
                }
            )
        } else {
            Result.failure(IllegalStateException("Webhook URL empty"))
        }
        CloudMutationResult(updated, cloudRes)
    }

    suspend fun deleteRetailSale(sale: RetailSaleEntity, webhookUrl: String) = withContext(Dispatchers.IO) {
        val key = sale.receiptNo.removePrefix("#").trim().uppercase()
        var pushed = false
        if (webhookUrl.isNotBlank()) {
            val payload = JSONObject().apply {
                put("type", "BILL_DELETED")
                put("billType", "POS")
                put("billId", sale.receiptNo)
                put("receiptNo", sale.receiptNo)
            }
            pushed = cloudSyncService.postPayload(webhookUrl, payload).isSuccess
        }
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.deleteRetailSaleByReceipt(sale.receiptNo)
            dao.upsertDeletedBill(
                DeletedBillEntity(
                    billId = key,
                    billType = "POS",
                    deletedAtMillis = System.currentTimeMillis(),
                    syncedToCloud = pushed
                )
            )
        }
    }

    // ==================== BESPOKE ORDERS ====================
    suspend fun saveBespokeOrder(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        nextTailorPointer: Int,
        webhookUrl: String,
        nextOrderNumber: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.upsertOrder(order)
            val currentShop = dao.getShopSettings() ?: ShopSettingsEntity()
            dao.upsertShopSettings(
                currentShop.copy(
                    tailorPointer = nextTailorPointer,
                    nextOrderNumber = nextOrderNumber.coerceAtLeast(currentShop.nextOrderNumber)
                )
            )
        }
        if (webhookUrl.isBlank()) return@withContext Result.failure(IllegalStateException("Webhook URL empty"))
        cloudSyncService.postPayload(webhookUrl, orderToCloudPayload(order, abayas))
    }

    suspend fun updateOrderStatus(
        order: OrderEntity,
        nextStatus: String,
        webhookUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val updated = order.copy(status = nextStatus)
        dao.upsertOrder(updated)
        if (webhookUrl.isBlank()) return@withContext Result.failure(IllegalStateException("Webhook URL empty"))
        cloudSyncService.postPayload(
            webhookUrl,
            JSONObject().apply {
                put("type", "STATUS_UPDATE")
                put("invoiceNo", order.invoiceNo)
                put("status", nextStatus)
                put("updatedAt", AtelierPrintManager.currentIsoTimestamp())
            }
        )
    }

    suspend fun settleAndDeliverOrder(
        order: OrderEntity,
        settledBalance: Double,
        paymentMode: String,
        deliveredDateIso: String,
        webhookUrl: String
    ): CloudMutationResult<OrderEntity> = withContext(Dispatchers.IO) {
        val updated = order.copy(
            status = OrderStatus.DELIVERED,
            advancePaid = order.grossTotal,
            balanceDue = 0.0,
            deliveredDateIso = deliveredDateIso,
            deliveredPaymentMethod = paymentMode,
            finalSettlementPaid = settledBalance
        )
        dao.upsertOrder(updated)
        val cloudRes = if (webhookUrl.isNotBlank()) {
            cloudSyncService.postPayload(
                webhookUrl,
                JSONObject().apply {
                    put("type", "DELIVERY_SETTLED")
                    put("invoiceNo", updated.invoiceNo)
                    put("status", OrderStatus.DELIVERED)
                    put("paymentMode", paymentMode)
                    put("deliveredPaymentMethod", paymentMode)
                    put("deliveredDate", deliveredDateIso)
                    put("settledBalance", round2Str(settledBalance))
                    put("advancePaid", round2Str(updated.advancePaid))
                    put("balanceDue", "0.00")
                }
            )
        } else {
            Result.failure(IllegalStateException("Webhook URL empty"))
        }
        CloudMutationResult(updated, cloudRes)
    }

    suspend fun refundBespokeOrder(
        order: OrderEntity,
        refundAmount: Double,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): CloudMutationResult<OrderEntity> = withContext(Dispatchers.IO) {
        val updated = order.copy(
            status = OrderStatus.REFUNDED,
            advancePaid = 0.0,
            balanceDue = 0.0,
            refundAmount = refundAmount,
            refundReason = reason.ifBlank { "Customer Refund" },
            refundedDateIso = refundedDateIso
        )
        dao.upsertOrder(updated)
        val cloudRes = if (webhookUrl.isNotBlank()) {
            cloudSyncService.postPayload(
                webhookUrl,
                JSONObject().apply {
                    put("type", "ORDER_REFUNDED")
                    put("invoiceNo", updated.invoiceNo)
                    put("status", OrderStatus.REFUNDED)
                    put("refundAmount", round2Str(refundAmount))
                    put("refundReason", updated.refundReason.orEmpty())
                    put("refundedDate", refundedDateIso)
                }
            )
        } else {
            Result.failure(IllegalStateException("Webhook URL empty"))
        }
        CloudMutationResult(updated, cloudRes)
    }

    suspend fun deleteBespokeOrder(order: OrderEntity, webhookUrl: String) = withContext(Dispatchers.IO) {
        val key = order.invoiceNo.removePrefix("#").trim().uppercase()
        var pushed = false
        if (webhookUrl.isNotBlank()) {
            val payload = JSONObject().apply {
                put("type", "BILL_DELETED")
                put("billType", "BESPOKE")
                put("billId", order.invoiceNo)
                put("invoiceNo", order.invoiceNo)
            }
            pushed = cloudSyncService.postPayload(webhookUrl, payload).isSuccess
        }
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.deleteOrderByInvoice(order.invoiceNo)
            dao.upsertDeletedBill(
                DeletedBillEntity(
                    billId = key,
                    billType = "BESPOKE",
                    deletedAtMillis = System.currentTimeMillis(),
                    syncedToCloud = pushed
                )
            )
        }
    }

    // ==================== EXPENSES ====================
    suspend fun addExpense(expense: ExpenseEntity, webhookUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        dao.upsertExpense(expense)
        if (webhookUrl.isBlank()) return@withContext Result.failure(IllegalStateException("Webhook URL empty"))
        cloudSyncService.postPayload(webhookUrl, expenseToCloudPayload(expense))
    }

    suspend fun deleteExpense(id: String, webhookUrl: String) = withContext(Dispatchers.IO) {
        val key = id.trim().uppercase()
        var pushed = false
        if (webhookUrl.isNotBlank()) {
            val payload = JSONObject().apply {
                put("type", "EXPENSE_DELETED")
                put("billType", "EXPENSE")
                put("billId", id)
                put("id", id)
                put("expenseId", id)
            }
            pushed = cloudSyncService.postPayload(webhookUrl, payload).isSuccess
        }
        val db = AppDatabase.getInstance(context)
        db.withTransaction {
            dao.deleteExpenseById(id)
            dao.upsertDeletedBill(
                DeletedBillEntity(
                    billId = key,
                    billType = "EXPENSE",
                    deletedAtMillis = System.currentTimeMillis(),
                    syncedToCloud = pushed
                )
            )
        }
    }

    // ==================== INTERCOM, CALL LOGS & ACCESS LOGS ====================
    suspend fun pushIntercomCall(webhookUrl: String, call: IntercomCallDto): Result<Unit> {
        if (webhookUrl.isBlank()) return Result.failure(IllegalStateException("Webhook URL empty"))
        val payload = JSONObject().apply {
            put("type", if (call.isReply) "INTERCOM_REPLY" else "INTERCOM_CALL")
            put("id", call.id)
            put("senderName", call.senderName)
            put("senderRole", call.senderRole)
            put("targetRole", call.targetRole)
            put("targetName", call.targetName)
            put("message", call.message)
            put("orderRef", call.orderRef)
            put("audioB64", call.audioB64)
            put("createdAtMillis", call.createdAtMillis)
            put("date", call.dateIso)
            put("isReply", call.isReply)
        }
        return cloudSyncService.postPayload(webhookUrl, payload)
    }

    suspend fun pushCustomerCall(webhookUrl: String, entry: CustomerCallRecord): Result<Unit> {
        if (webhookUrl.isBlank()) return Result.failure(IllegalStateException("Webhook URL empty"))
        val payload = JSONObject().apply {
            put("type", "CUSTOMER_CALL")
            put("id", entry.id)
            put("customerName", entry.customerName)
            put("mobile", entry.mobile)
            put("normalizedDigits", entry.normalizedDigits)
            put("invoiceNo", entry.invoiceNo)
            put("calledBy", entry.calledBy)
            put("calledAtMillis", entry.calledAtMillis)
            put("dateTimeDisplay", entry.dateTimeDisplay)
        }
        return cloudSyncService.postPayload(webhookUrl, payload)
    }

    suspend fun pushAppOpened(webhookUrl: String, record: AppAccessRecord): Result<Unit> {
        if (webhookUrl.isBlank()) return Result.failure(IllegalStateException("Webhook URL empty"))
        val payload = JSONObject().apply {
            put("type", "APP_OPENED")
            put("id", record.id)
            put("staffName", record.staffName)
            put("roleLabel", record.roleLabel)
            put("openedAtMillis", record.openedAtMillis)
            put("dateTimeDisplay", record.dateTimeDisplay)
            put("deviceName", record.deviceName)
        }
        return cloudSyncService.postPayload(webhookUrl, payload)
    }

    // ==================== TWO-WAY GOOGLE SHEETS SYNC ====================
    suspend fun syncCloudOrders(
        webhookUrl: String,
        pushLocalBackup: Boolean = false,
        maxPushItems: Int = 15,
        companyId: String = "default"
    ): Result<CloudSyncOutcome> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
        runCatching {
            val url = webhookUrl.trim()
            require(url.isNotEmpty()) { "Webhook URL is not configured" }

            val rows = cloudSyncService.fetchRows(url).getOrThrow()

            val localOrders = dao.getOrdersOnce()
            val localSales = dao.getRetailSalesOnce()
            val localExpenses = dao.getExpensesOnce()
            val localDeleted = dao.getDeletedBillsOnce()

            val deletedSet = localDeleted.map { normalizeKey(it.billId) }.filter { it.isNotEmpty() }.toMutableSet()
            val newlyDeletedEntries = mutableListOf<DeletedBillEntity>()

            val prevOrderKeys = localOrders.map { normalizeKey(it.invoiceNo) }.toSet()
            val ordersMap = linkedMapOf<String, OrderEntity>()
            localOrders.forEach { o -> ordersMap[normalizeKey(o.invoiceNo)] = o }

            val salesMap = linkedMapOf<String, RetailSaleEntity>()
            localSales.forEach { s -> salesMap[normalizeKey(s.receiptNo)] = s }

            val expMap = linkedMapOf<String, ExpenseEntity>()
            localExpenses.forEach { e -> expMap[normalizeKey(e.id)] = e }

            val intercomMap = linkedMapOf<String, IntercomCallDto>()
            val cloudCallLogs = mutableListOf<CustomerCallRecord>()
            val cloudAccessLogs = mutableListOf<AppAccessRecord>()
            val seenCloudOrderKeys = mutableSetOf<String>()
            val seenCloudSaleKeys = mutableSetOf<String>()
            val seenCloudExpKeys = mutableSetOf<String>()
            val cloudOrderStatusByKey = linkedMapOf<String, String>()
            val cloudSaleStatusByKey = linkedMapOf<String, String>()

            // Fold oldest -> newest (matching web sync logic)
            for (i in rows.indices.reversed()) {
                val obj = rows[i]
                val type = obj.optString("type").ifBlank {
                    when {
                        obj.optString("receiptNo").isNotBlank() -> "POS_SALE"
                        obj.optString("expenseId").isNotBlank() -> "EXPENSE"
                        else -> "BESPOKE_ORDER"
                    }
                }.trim().uppercase()

                if (type == "PING") continue

            if (type == "INTERCOM_CALL" || type == "INTERCOM_REPLY") {
                val cid = obj.optString("id").trim()
                if (cid.isEmpty()) continue
                val dateStr = obj.optString("date").ifBlank { obj.optString("createdAt") }
                val ms = obj.optLong("createdAtMillis", 0L).takeIf { it > 0L }
                    ?: parseIsoMillis(dateStr)
                    ?: System.currentTimeMillis()
                intercomMap[cid] = IntercomCallDto(
                    id = cid,
                    senderName = obj.optString("senderName").ifBlank { "Staff" },
                    senderRole = obj.optString("senderRole").ifBlank { "front_desk" },
                    targetRole = obj.optString("targetRole").ifBlank { "cutting_master" },
                    targetName = obj.optString("targetName").ifBlank { "Cutting Master" },
                    message = obj.optString("message").ifBlank { "Calling" },
                    orderRef = obj.optString("orderRef"),
                    audioB64 = obj.optString("audioB64"),
                    createdAtMillis = ms,
                    dateIso = dateStr,
                    isReply = type == "INTERCOM_REPLY" || obj.optBoolean("isReply", false)
                )
                continue
            }

            if (type == "CUSTOMER_CALL") {
                val mobile = obj.optString("mobile").trim()
                if (mobile.isNotEmpty()) {
                    val ts = obj.optLong("calledAtMillis", 0L).takeIf { it > 0L }
                        ?: System.currentTimeMillis()
                    val cid = obj.optString("id").ifBlank { "call_$ts" }
                    cloudCallLogs.add(
                        CustomerCallRecord(
                            id = cid,
                            customerName = obj.optString("customerName").ifBlank { "Customer" },
                            mobile = mobile,
                            normalizedDigits = obj.optString("normalizedDigits")
                                .ifBlank { CustomerCallLogStore.normalizeDigits(mobile) },
                            invoiceNo = obj.optString("invoiceNo"),
                            calledBy = obj.optString("calledBy"),
                            calledAtMillis = ts,
                            dateTimeDisplay = obj.optString("dateTimeDisplay")
                                .ifBlank { CustomerCallLogStore.formatDateTime(ts) }
                        )
                    )
                }
                continue
            }

            if (type == "APP_OPENED") {
                val ts = obj.optLong("openedAtMillis", 0L).takeIf { it > 0L }
                    ?: System.currentTimeMillis()
                val aid = obj.optString("id").ifBlank { "open_$ts" }
                cloudAccessLogs.add(
                    AppAccessRecord(
                        id = aid,
                        staffName = obj.optString("staffName").ifBlank { "Staff" },
                        roleLabel = obj.optString("roleLabel").ifBlank { "Staff" },
                        openedAtMillis = ts,
                        dateTimeDisplay = obj.optString("dateTimeDisplay")
                            .ifBlank { AppAccessLogStore.formatDateTime(ts) },
                        deviceName = obj.optString("deviceName").ifBlank { "Device" }
                    )
                )
                continue
            }

            if (type == "BILL_DELETED" || type == "EXPENSE_DELETED") {
                val billType = obj.optString("billType").ifBlank {
                    if (type == "EXPENSE_DELETED") "EXPENSE" else ""
                }.trim().uppercase()
                val rawId = obj.optString("billId")
                    .ifBlank { obj.optString("invoiceNo") }
                    .ifBlank { obj.optString("receiptNo") }
                    .ifBlank { obj.optString("expenseId") }
                    .ifBlank { obj.optString("id") }
                val key = normalizeKey(rawId)
                if (key.isEmpty()) continue
                if (deletedSet.add(key)) {
                    newlyDeletedEntries.add(
                        DeletedBillEntity(
                            billId = key,
                            billType = billType.ifBlank {
                                when {
                                    key.startsWith("POS-") -> "POS"
                                    key.startsWith("EXP_") -> "EXPENSE"
                                    else -> "BESPOKE"
                                }
                            },
                            deletedAtMillis = System.currentTimeMillis(),
                            syncedToCloud = true
                        )
                    )
                }
                when {
                    billType == "POS" || (billType.isEmpty() && key.startsWith("POS-")) -> salesMap.remove(key)
                    billType == "EXPENSE" || (billType.isEmpty() && key.startsWith("EXP_")) -> expMap.remove(key)
                    else -> ordersMap.remove(key)
                }
                continue
            }

            if (type == "EXPENSE") {
                val expId = obj.optString("id").ifBlank { obj.optString("expenseId") }.trim()
                val key = normalizeKey(expId)
                if (key.isEmpty() || key in deletedSet) continue
                seenCloudExpKeys.add(key)
                val dateStr = obj.optString("date").ifBlank { obj.optString("createdAt") }
                    .ifBlank { AtelierPrintManager.currentIsoTimestamp() }
                val amt = optDoubleSafe(obj, "amount", 0.0)
                val vatAmt = optDoubleSafe(obj, "vatAmount", 0.0)
                expMap[key] = ExpenseEntity(
                    id = expId,
                    title = obj.optString("title").ifBlank { "Expense" },
                    category = obj.optString("category").ifBlank { "General" },
                    amount = amt,
                    vatAmount = vatAmt,
                    paymentMode = obj.optString("paymentMode").ifBlank { "Cash" },
                    notes = obj.optString("notes"),
                    staff = obj.optString("staff").ifBlank { "Admin" },
                    dateIso = dateStr,
                    createdAtMillis = parseIsoMillis(dateStr) ?: System.currentTimeMillis()
                )
                continue
            }

            if (type == "POS_REFUNDED") {
                val key = normalizeKey(
                    obj.optString("receiptNo")
                        .ifBlank { obj.optString("billId") }
                        .ifBlank { obj.optString("id") }
                )
                if (key.isNotEmpty()) cloudSaleStatusByKey[key] = "Refunded"
                val existing = salesMap[key]
                if (existing != null) {
                    val refundAmt = optDoubleSafe(obj, "refundAmount", existing.grossTotal)
                        .let { if (it <= 0.0) existing.grossTotal else it }
                    salesMap[key] = existing.copy(
                        status = "Refunded",
                        refundAmount = refundAmt,
                        refundReason = obj.optString("refundReason").ifBlank { existing.refundReason ?: "Customer Refund" },
                        refundedDateIso = obj.optString("refundedDate").ifBlank { existing.refundedDateIso ?: "" }
                    )
                }
                continue
            }

            if (type == "POS_SALE") {
                val rec = obj.optString("receiptNo").ifBlank { obj.optString("id") }.trim()
                val key = normalizeKey(rec)
                if (key.isEmpty() || key in deletedSet) continue
                seenCloudSaleKeys.add(key)
                val existing = salesMap[key]
                val rawItems = parseJsonArrayFlexible(obj, "items", "itemsJson")
                val parsedItems = buildList {
                    for (j in 0 until rawItems.length()) {
                        val it = rawItems.optJSONObject(j) ?: continue
                        add(
                            RetailCartItem(
                                productId = it.optString("productId"),
                                modelNumber = it.optString("modelNumber"),
                                name = it.optString("name"),
                                price = optDoubleSafe(it, "price", 0.0),
                                qty = it.optInt("qty", 1).coerceAtLeast(1)
                            )
                        )
                    }
                }
                val itemsJson = if (parsedItems.isNotEmpty()) serializeCartItems(parsedItems)
                else existing?.itemsJson ?: "[]"

                val sub = if (hasNonBlank(obj, "subtotal")) optDoubleSafe(obj, "subtotal", 0.0) else (existing?.subtotal ?: 0.0)
                val vat = if (hasNonBlank(obj, "vat")) optDoubleSafe(obj, "vat", sub * 0.05) else (existing?.vat ?: sub * 0.05)
                val gross = if (hasNonBlank(obj, "grossTotal")) optDoubleSafe(obj, "grossTotal", sub + vat) else (existing?.grossTotal ?: sub + vat)
                val cloudSaleStatus = obj.optString("status").ifBlank { "Paid" }
                cloudSaleStatusByKey[key] = cloudSaleStatus
                val nextStatus = if (existing?.status == "Refunded") "Refunded"
                else obj.optString("status").ifBlank { existing?.status ?: "Paid" }
                val dateStr = obj.optString("date").ifBlank { obj.optString("createdAt") }
                    .ifBlank { existing?.dateIso ?: AtelierPrintManager.currentIsoTimestamp() }

                salesMap[key] = RetailSaleEntity(
                    receiptNo = rec,
                    dateIso = dateStr,
                    createdAtMillis = existing?.createdAtMillis ?: (parseIsoMillis(dateStr) ?: System.currentTimeMillis()),
                    staff = obj.optString("staff").ifBlank { existing?.staff ?: "Cashier" },
                    paymentMode = obj.optString("paymentMode").ifBlank { existing?.paymentMode ?: "Cash" },
                    itemsJson = itemsJson,
                    subtotal = sub,
                    vat = vat,
                    grossTotal = gross,
                    status = nextStatus,
                    refundAmount = optDoubleSafe(obj, "refundAmount", existing?.refundAmount ?: 0.0),
                    refundReason = obj.optString("refundReason").takeIf { it.isNotBlank() } ?: existing?.refundReason,
                    refundedDateIso = obj.optString("refundedDate").takeIf { it.isNotBlank() } ?: existing?.refundedDateIso
                )
                continue
            }

            // Order updates & bespoke orders
            val inv = obj.optString("invoiceNo")
                .ifBlank { obj.optString("invoice") }
                .ifBlank { obj.optString("id") }
                .removePrefix("#")
                .trim()
            val key = inv.uppercase()
            if (key.isEmpty()) continue

            if (type == "STATUS_UPDATE") {
                val cur = ordersMap[key]
                val incomingStatus = normalizeStatus(obj.optString("status"))
                cloudOrderStatusByKey[key] = incomingStatus
                if (cur != null && OrderStatus.rank(incomingStatus) >= OrderStatus.rank(cur.status)) {
                    ordersMap[key] = cur.copy(status = incomingStatus)
                }
                continue
            }

            if (type == "DELIVERY_SETTLED") {
                cloudOrderStatusByKey[key] = OrderStatus.DELIVERED
                val cur = ordersMap[key]
                if (cur != null && OrderStatus.rank(OrderStatus.DELIVERED) >= OrderStatus.rank(cur.status)) {
                    val payMode = obj.optString("paymentMode")
                        .ifBlank { obj.optString("deliveredPaymentMethod") }
                        .takeIf { it.isNotBlank() } ?: cur.deliveredPaymentMethod
                    val delDate = obj.optString("deliveredDate").takeIf { it.isNotBlank() } ?: cur.deliveredDateIso
                    val settled = optDoubleSafe(obj, "settledBalance", cur.finalSettlementPaid)
                    ordersMap[key] = cur.copy(
                        status = OrderStatus.DELIVERED,
                        advancePaid = cur.grossTotal,
                        balanceDue = 0.0,
                        deliveredDateIso = delDate,
                        deliveredPaymentMethod = payMode,
                        finalSettlementPaid = settled
                    )
                }
                continue
            }

            if (type == "ORDER_REFUNDED") {
                cloudOrderStatusByKey[key] = OrderStatus.REFUNDED
                val cur = ordersMap[key]
                if (cur != null) {
                    val refAmt = optDoubleSafe(obj, "refundAmount", cur.grossTotal)
                        .let { if (it <= 0.0) cur.grossTotal else it }
                    ordersMap[key] = cur.copy(
                        status = OrderStatus.REFUNDED,
                        advancePaid = 0.0,
                        balanceDue = 0.0,
                        refundAmount = refAmt,
                        refundReason = obj.optString("refundReason").ifBlank { cur.refundReason ?: "Customer Refund" },
                        refundedDateIso = obj.optString("refundedDate").ifBlank { cur.refundedDateIso ?: "" }
                    )
                }
                continue
            }

            // BESPOKE_ORDER
            if (key in deletedSet) continue
            seenCloudOrderKeys.add(key)
            val existing = ordersMap[key]
            val existingAbayas = existing?.let { parseAbayas(it.abayasJson) } ?: emptyList()

            val rawAbayas = parseJsonArrayFlexible(obj, "abayasData", "abayas", "abayasJson")
            var abayaPriceSum = 0.0
            var hasAbayaPrice = false
            for (j in 0 until rawAbayas.length()) {
                val aObj = rawAbayas.optJSONObject(j) ?: continue
                val p = optDoubleSafe(aObj, "price", 0.0)
                abayaPriceSum += p
                hasAbayaPrice = true
            }

            val gross = when {
                hasNonBlank(obj, "grossTotal") -> round2(optDoubleSafe(obj, "grossTotal", 0.0))
                hasNonBlank(obj, "totalAmount") -> round2(optDoubleSafe(obj, "totalAmount", 0.0))
                hasNonBlank(obj, "netTotal") && hasNonBlank(obj, "vat") -> round2(
                    optDoubleSafe(obj, "netTotal", 0.0) + optDoubleSafe(obj, "vat", 0.0)
                )
                hasAbayaPrice -> round2(abayaPriceSum)
                else -> existing?.grossTotal ?: 0.0
            }
            val net = if (hasNonBlank(obj, "netTotal")) round2(optDoubleSafe(obj, "netTotal", 0.0)) else round2(gross / 1.05)
            val vat = if (hasNonBlank(obj, "vat")) round2(optDoubleSafe(obj, "vat", 0.0)) else round2(gross - net)

            val cloudStatus = normalizeStatus(obj.optString("status").ifBlank { existing?.status ?: OrderStatus.IN_CUTTING })
            cloudOrderStatusByKey[key] = cloudStatus
            val mergedStatus = if (existing != null && OrderStatus.rank(existing.status) > OrderStatus.rank(cloudStatus)) {
                existing.status
            } else {
                cloudStatus
            }

            val adv = when (mergedStatus) {
                OrderStatus.DELIVERED -> gross
                OrderStatus.REFUNDED -> 0.0
                else -> if (hasNonBlank(obj, "advancePaid")) optDoubleSafe(obj, "advancePaid", 0.0) else (existing?.advancePaid ?: 0.0)
            }
            val bal = when (mergedStatus) {
                OrderStatus.DELIVERED, OrderStatus.REFUNDED -> 0.0
                else -> if (hasNonBlank(obj, "balanceDue")) optDoubleSafe(obj, "balanceDue", 0.0) else (gross - adv).coerceAtLeast(0.0)
            }

            val mappedAbayas: List<BespokeAbayaItem> = when {
                rawAbayas.length() > 0 -> {
                    buildList {
                        for (j in 0 until rawAbayas.length()) {
                            val a = rawAbayas.optJSONObject(j) ?: continue
                            val exAb = existingAbayas.getOrNull(j)
                            val mObj = a.optJSONObject("m") ?: a
                            val meas = UaeMeasurements(
                                length = mObj.optString("length").ifBlank { mObj.optString("len") }.ifBlank { a.optString("length") }.ifBlank { exAb?.m?.length ?: "56" },
                                sleeve = mObj.optString("sleeve").ifBlank { a.optString("sleeve") }.ifBlank { exAb?.m?.sleeve ?: "28" },
                                armhole = mObj.optString("armhole").ifBlank { a.optString("armhole") }.ifBlank { exAb?.m?.armhole ?: "9.5" },
                                sleeveEnd = mObj.optString("sleeveEnd").ifBlank { a.optString("sleeveEnd") }.ifBlank { exAb?.m?.sleeveEnd ?: "10" },
                                chest = mObj.optString("chest").ifBlank { a.optString("chest") }.ifBlank { exAb?.m?.chest ?: "22" },
                                hip = mObj.optString("hip").ifBlank { a.optString("hip") }.ifBlank { exAb?.m?.hip ?: "24" },
                                tapClose = mObj.optString("tapClose").ifBlank { a.optString("tapClose") }.ifBlank { exAb?.m?.tapClose ?: "" },
                                neckShoulder = mObj.optString("neckShoulder").ifBlank { a.optString("neckShoulder") }.ifBlank { exAb?.m?.neckShoulder ?: "15.5" },
                                customBox = mObj.optString("customBox").ifBlank { mObj.optString("blankBox") }.ifBlank { a.optString("customBox") }.ifBlank { exAb?.m?.customBox ?: "" },
                                waist = mObj.optString("waist").ifBlank { a.optString("waist") }.ifBlank { exAb?.m?.waist ?: "20" }
                            )
                            val tagsArr = parseJsonArrayFlexible(a, "workTags")
                            val tags = if (tagsArr.length() > 0) {
                                buildList {
                                    for (t in 0 until tagsArr.length()) {
                                        val v = tagsArr.optString(t).trim()
                                        if (v.isNotEmpty()) add(v)
                                    }
                                }
                            } else {
                                exAb?.workTags ?: emptyList()
                            }

                            val pPath = saveIfB64(a.optString("photoB64"), "cloud_${key}_${j}_photo.jpg")
                                .ifBlank { exAb?.photoPath.orEmpty() }
                            val skPath = saveIfB64(a.optString("sketchB64"), "cloud_${key}_${j}_sketch.jpg")
                                .ifBlank { exAb?.modelSketchPath.orEmpty() }
                            val exPath = saveIfB64(a.optString("extraB64"), "cloud_${key}_${j}_extra.jpg")
                                .ifBlank { exAb?.extraChartPath.orEmpty() }
                            val shPath = saveIfB64(a.optString("shawlB64"), "cloud_${key}_${j}_shawl.jpg")
                                .ifBlank { exAb?.shawlSketchPath.orEmpty() }
                            val wpPath = saveIfB64(a.optString("workPhotoB64"), "cloud_${key}_${j}_work.jpg")
                                .ifBlank { exAb?.workPhotoPath.orEmpty() }

                            val modelNum = a.optString("modelNumber").ifBlank { a.optString("model") }.ifBlank { exAb?.modelNumber ?: "CUSTOM" }
                            add(
                                BespokeAbayaItem(
                                    modelNumber = modelNum,
                                    barcode = a.optString("barcode").ifBlank { exAb?.barcode.orEmpty() },
                                    selectedModelLabel = a.optString("selectedModelLabel").ifBlank { exAb?.selectedModelLabel ?: modelNum },
                                    fabric = a.optString("fabric").ifBlank { exAb?.fabric ?: "Japanese Royal Nada" },
                                    price = optDoubleSafe(a, "price", exAb?.price ?: 0.0),
                                    assignedTailor = a.optString("assignedTailor").ifBlank { exAb?.assignedTailor.orEmpty() },
                                    tailorPieceRate = optDoubleSafe(a, "tailorPieceRate", exAb?.tailorPieceRate ?: 45.0),
                                    sheilaLength = a.optString("sheilaLength").ifBlank { exAb?.sheilaLength ?: "2.5m" },
                                    sheilaWidth = a.optString("sheilaWidth").ifBlank { exAb?.sheilaWidth ?: "24\"" },
                                    sheilaCustom = a.optString("sheilaCustom").ifBlank { exAb?.sheilaCustom.orEmpty() },
                                    notes = a.optString("notes").ifBlank { exAb?.notes.orEmpty() },
                                    drawingNotes = a.optString("drawingNotes").ifBlank { exAb?.drawingNotes.orEmpty() },
                                    workTags = tags,
                                    shawlSketchPath = shPath,
                                    shawlSadaWork = if (a.has("shawlSadaWork")) a.optBoolean("shawlSadaWork", false) else (exAb?.shawlSadaWork ?: false),
                                    shawlWorkSide = if (a.has("shawlWorkSide")) a.optBoolean("shawlWorkSide", false) else (exAb?.shawlWorkSide ?: false),
                                    m = meas,
                                    photoPath = pPath,
                                    modelSketchPath = skPath,
                                    extraChartPath = exPath,
                                    workPhotoPath = wpPath
                                )
                            )
                        }
                    }
                }
                existingAbayas.isNotEmpty() -> existingAbayas
                obj.optString("models").isNotBlank() -> {
                    val models = obj.optString("models").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val eachPrice = if (models.isNotEmpty()) net / models.size else 0.0
                    models.map { m ->
                        BespokeAbayaItem(
                            modelNumber = m,
                            fabric = "Synced Order ($m)",
                            price = eachPrice
                        )
                    }
                }
                else -> emptyList()
            }

            val dateStr = obj.optString("date").ifBlank { obj.optString("createdAt") }
                .ifBlank { existing?.dateIso ?: AtelierPrintManager.currentIsoTimestamp() }
            val dueStr = obj.optString("dueDate").ifBlank { obj.optString("deliveryDate") }
                .ifBlank { existing?.deliveryDate ?: AtelierPrintManager.defaultDueDateIso(10) }
            val createdMs = existing?.createdAtMillis
                ?: obj.optLong("createdAtMillis", 0L).takeIf { it > 0L }
                ?: parseIsoMillis(dateStr)
                ?: System.currentTimeMillis()

            ordersMap[key] = OrderEntity(
                invoiceNo = inv,
                customerName = obj.optString("customerName").ifBlank { obj.optString("customer") }.ifBlank { existing?.customerName ?: "Walk-in Client" },
                mobile = obj.optString("mobile").ifBlank { obj.optString("phone") }.ifBlank { existing?.mobile.orEmpty() },
                staff = obj.optString("staff").ifBlank { existing?.staff ?: "Staff" },
                deliveryDate = dueStr,
                netTotal = net,
                vat = vat,
                grossTotal = gross,
                advancePaid = adv,
                balanceDue = bal,
                status = mergedStatus,
                dateIso = dateStr,
                createdAtMillis = createdMs,
                deliveredDateIso = obj.optString("deliveredDate").takeIf { it.isNotBlank() } ?: existing?.deliveredDateIso,
                deliveredPaymentMethod = obj.optString("deliveredPaymentMethod")
                    .ifBlank { obj.optString("paymentMode") }
                    .takeIf { it.isNotBlank() } ?: existing?.deliveredPaymentMethod,
                finalSettlementPaid = optDoubleSafe(obj, "settledBalance", existing?.finalSettlementPaid ?: 0.0),
                abayasJson = serializeAbayas(mappedAbayas),
                refundAmount = optDoubleSafe(obj, "refundAmount", existing?.refundAmount ?: 0.0),
                refundReason = obj.optString("refundReason").takeIf { it.isNotBlank() } ?: existing?.refundReason,
                refundedDateIso = obj.optString("refundedDate").takeIf { it.isNotBlank() } ?: existing?.refundedDateIso
            )
        }

            // Persist merged state to Room safely (preserve any local changes made while fetchRows was in flight)
            val db = AppDatabase.getInstance(context)
            db.withTransaction {
                if (newlyDeletedEntries.isNotEmpty()) {
                    dao.upsertAllDeletedBills(newlyDeletedEntries)
                }
                val freshDeletedKeys = dao.getDeletedBillsOnce().map { normalizeKey(it.billId) }.toSet()
                val freshLocalOrders = dao.getOrdersOnce()
                val freshLocalSales = dao.getRetailSalesOnce()
                val freshLocalExpenses = dao.getExpensesOnce()

                // Remove any bills deleted in the cloud
                freshLocalOrders.forEach { old ->
                    val k = normalizeKey(old.invoiceNo)
                    if (k in freshDeletedKeys || k !in ordersMap) {
                        dao.deleteOrderByInvoice(old.invoiceNo)
                    }
                }
                val freshOrdersByKey = freshLocalOrders.associateBy { normalizeKey(it.invoiceNo) }
                val ordersToUpsert = ordersMap.values.filter { it ->
                    val k = normalizeKey(it.invoiceNo)
                    k !in freshDeletedKeys
                }.map { merged ->
                    val fresh = freshOrdersByKey[normalizeKey(merged.invoiceNo)]
                    if (fresh != null && OrderStatus.rank(fresh.status) > OrderStatus.rank(merged.status)) {
                        fresh
                    } else {
                        merged
                    }
                }
                if (ordersToUpsert.isNotEmpty()) {
                    dao.upsertAllOrders(ordersToUpsert)
                }

                freshLocalSales.forEach { old ->
                    val k = normalizeKey(old.receiptNo)
                    if (k in freshDeletedKeys || k !in salesMap) {
                        dao.deleteRetailSaleByReceipt(old.receiptNo)
                    }
                }
                val freshSalesByKey = freshLocalSales.associateBy { normalizeKey(it.receiptNo) }
                val salesToUpsert = salesMap.values.filter { normalizeKey(it.receiptNo) !in freshDeletedKeys }.map { merged ->
                    val fresh = freshSalesByKey[normalizeKey(merged.receiptNo)]
                    if (fresh?.status == "Refunded" && merged.status != "Refunded") fresh else merged
                }
                if (salesToUpsert.isNotEmpty()) {
                    dao.upsertAllRetailSales(salesToUpsert)
                }

                freshLocalExpenses.forEach { old ->
                    val k = normalizeKey(old.id)
                    if (k in freshDeletedKeys || k !in expMap) {
                        dao.deleteExpenseById(old.id)
                    }
                }
                val expToUpsert = expMap.values.filter { normalizeKey(it.id) !in freshDeletedKeys }
                if (expToUpsert.isNotEmpty()) {
                    dao.upsertAllExpenses(expToUpsert)
                }
            }

            // Merge call logs & app access logs into company-scoped local stores
            val mergedCalls = CustomerCallLogStore.mergeRemoteCalls(context, cloudCallLogs, companyId)
            val mergedAccess = AppAccessLogStore.mergeRemoteLogs(context, cloudAccessLogs, companyId)

            // Push any local records or offline status updates missing from cloud sheet
            var pushedCount = 0
            var pushFailures = 0
            var lastPushError: String? = null
            if (pushLocalBackup) {
                val pushLimit = maxPushItems.coerceAtLeast(1)

                // Retry any offline deletions not yet synced to cloud
                dao.getDeletedBillsOnce()
                    .filter { !it.syncedToCloud }
                    .take(pushLimit)
                    .forEach { del ->
                        val payload = when (del.billType) {
                            "POS" -> JSONObject().apply {
                                put("type", "BILL_DELETED")
                                put("billType", "POS")
                                put("billId", del.billId)
                                put("receiptNo", del.billId)
                            }
                            "EXPENSE" -> JSONObject().apply {
                                put("type", "EXPENSE_DELETED")
                                put("billType", "EXPENSE")
                                put("billId", del.billId)
                                put("id", del.billId)
                                put("expenseId", del.billId)
                            }
                            else -> JSONObject().apply {
                                put("type", "BILL_DELETED")
                                put("billType", "BESPOKE")
                                put("billId", del.billId)
                                put("invoiceNo", del.billId)
                            }
                        }
                        val res = cloudSyncService.postPayload(url, payload)
                        if (res.isSuccess) {
                            dao.upsertDeletedBill(del.copy(syncedToCloud = true))
                            pushedCount++
                        } else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }

                val latestOrders = dao.getOrdersOnce()
                latestOrders
                    .filter { o ->
                        val k = normalizeKey(o.invoiceNo)
                        k.isNotEmpty() && k !in deletedSet && k !in seenCloudOrderKeys
                    }
                    .take(pushLimit)
                    .forEach { o ->
                        val res = cloudSyncService.postPayload(url, orderToCloudPayload(o, parseAbayas(o.abayasJson)))
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }

                // Catch up offline status / delivery / refund updates for orders already on the Sheet
                latestOrders
                    .filter { o ->
                        val k = normalizeKey(o.invoiceNo)
                        val cloudSt = cloudOrderStatusByKey[k]
                        k in seenCloudOrderKeys && cloudSt != null &&
                            OrderStatus.rank(o.status) > OrderStatus.rank(cloudSt)
                    }
                    .take(pushLimit)
                    .forEach { o ->
                        val payload = when (o.status) {
                            OrderStatus.DELIVERED -> JSONObject().apply {
                                put("type", "DELIVERY_SETTLED")
                                put("invoiceNo", o.invoiceNo)
                                put("status", OrderStatus.DELIVERED)
                                put("paymentMode", o.deliveredPaymentMethod ?: "Cash")
                                put("deliveredPaymentMethod", o.deliveredPaymentMethod ?: "Cash")
                                put("deliveredDate", o.deliveredDateIso ?: AtelierPrintManager.currentIsoTimestamp())
                                put("settledBalance", round2Str(o.finalSettlementPaid))
                                put("advancePaid", round2Str(o.advancePaid))
                                put("balanceDue", "0.00")
                            }
                            OrderStatus.REFUNDED -> JSONObject().apply {
                                put("type", "ORDER_REFUNDED")
                                put("invoiceNo", o.invoiceNo)
                                put("status", OrderStatus.REFUNDED)
                                put("refundAmount", round2Str(o.refundAmount))
                                put("refundReason", o.refundReason.orEmpty())
                                put("refundedDate", o.refundedDateIso ?: AtelierPrintManager.currentIsoTimestamp())
                            }
                            else -> JSONObject().apply {
                                put("type", "STATUS_UPDATE")
                                put("invoiceNo", o.invoiceNo)
                                put("status", o.status)
                                put("updatedAt", AtelierPrintManager.currentIsoTimestamp())
                            }
                        }
                        val res = cloudSyncService.postPayload(url, payload)
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }

                val latestSales = dao.getRetailSalesOnce()
                latestSales
                    .filter { s ->
                        val k = normalizeKey(s.receiptNo)
                        k.isNotEmpty() && k !in deletedSet && k !in seenCloudSaleKeys
                    }
                    .take(pushLimit)
                    .forEach { s ->
                        val res = cloudSyncService.postPayload(url, saleToCloudPayload(s, parseCartItems(s.itemsJson)))
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }

                // Catch up offline POS refunds
                latestSales
                    .filter { s ->
                        val k = normalizeKey(s.receiptNo)
                        k in seenCloudSaleKeys && s.status == "Refunded" &&
                            cloudSaleStatusByKey[k] != "Refunded"
                    }
                    .take(pushLimit)
                    .forEach { s ->
                        val res = cloudSyncService.postPayload(
                            url,
                            JSONObject().apply {
                                put("type", "POS_REFUNDED")
                                put("receiptNo", s.receiptNo)
                                put("refundAmount", round2Str(s.refundAmount))
                                put("refundReason", s.refundReason.orEmpty())
                                put("refundedDate", s.refundedDateIso.orEmpty())
                            }
                        )
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }

                dao.getExpensesOnce()
                    .filter { e ->
                        val k = normalizeKey(e.id)
                        k.isNotEmpty() && k !in deletedSet && k !in seenCloudExpKeys
                    }
                    .take(pushLimit)
                    .forEach { e ->
                        val res = cloudSyncService.postPayload(url, expenseToCloudPayload(e))
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }
            }

            val finalOrders = dao.getOrdersOnce()
            val pulledNew = finalOrders.filter { o ->
                normalizeKey(o.invoiceNo) !in prevOrderKeys
            }
            val newActiveOrders = pulledNew.filter { o ->
                o.status == OrderStatus.IN_CUTTING || o.status == OrderStatus.IN_STITCHING
            }

            CloudSyncOutcome(
                totalOrders = finalOrders.size,
                pushedCount = pushedCount,
                pulledNewCount = pulledNew.size,
                pushFailures = pushFailures,
                lastPushError = lastPushError,
                newActiveOrders = newActiveOrders,
                intercomCalls = intercomMap.values.sortedByDescending { it.createdAtMillis }.take(40),
                mergedCallLogs = mergedCalls,
                mergedAppAccessLogs = mergedAccess
            )
        }
        }
    }

    // ==================== EXPORT / BACKUP ====================
    suspend fun buildExportHtml(): String = HtmlReplicaExporter.buildExportHtml(context, dao, this)

    suspend fun exportFullBackupJson(): String = FullBackupManager.exportFullBackupJson(context, dao, this)

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> = FullBackupManager.inspectBackupJson(rawJson)

    suspend fun restoreFullBackupJson(rawJson: String): Result<BackupSummary> =
        FullBackupManager.restoreFromBackupJson(context, AppDatabase.getInstance(context), dao, this, rawJson)

    // ==================== HELPERS ====================
    private fun normalizeKey(raw: String): String = raw.removePrefix("#").trim().uppercase()

    private fun normalizeStatus(raw: String): String = when (raw.trim()) {
        "Ready Pickup", "Ready For Dispatch", "Ready for Dispatch", "Ready" -> OrderStatus.READY_FOR_DISPATCH
        "In Cutting" -> OrderStatus.IN_CUTTING
        "In Stitching" -> OrderStatus.IN_STITCHING
        "Delivered" -> OrderStatus.DELIVERED
        "Refunded" -> OrderStatus.REFUNDED
        else -> raw.trim().ifBlank { OrderStatus.IN_CUTTING }
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0

    private fun round2Str(v: Double): String = String.format(Locale.US, "%.2f", v)

    private fun hasNonBlank(obj: JSONObject, key: String): Boolean {
        if (!obj.has(key) || obj.isNull(key)) return false
        return obj.optString(key).trim().isNotEmpty()
    }

    private fun optDoubleSafe(obj: JSONObject, key: String, fallback: Double): Double {
        if (!obj.has(key) || obj.isNull(key)) return fallback
        val str = obj.optString(key).trim()
        if (str.isEmpty()) return fallback
        str.toDoubleOrNull()?.let { if (!it.isNaN()) return it }
        val d = obj.optDouble(key, fallback)
        return if (d.isNaN()) fallback else d
    }

    private fun parseJsonArrayFlexible(obj: JSONObject, vararg keys: String): JSONArray {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val direct = obj.optJSONArray(k)
            if (direct != null) return direct
            val raw = obj.optString(k).trim()
            if (raw.startsWith("[")) {
                val parsed = runCatching { JSONArray(raw) }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        return JSONArray()
    }

    private fun saveIfB64(b64: String, filename: String): String {
        if (b64.isBlank()) return ""
        return SketchAndImageUtils.saveCloudBase64Image(context, b64, filename, overwrite = false)
    }

    private fun parseIsoMillis(raw: String): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            val ms = runCatching { SimpleDateFormat(p, Locale.US).parse(text)?.time }.getOrNull()
            if (ms != null) return ms
        }
        return null
    }

    private fun orderToCloudPayload(o: OrderEntity, abList: List<BespokeAbayaItem>): JSONObject {
        val abayasArr = JSONArray()
        abList.forEach { a ->
            val mObj = JSONObject().apply {
                put("length", a.m.length)
                put("sleeve", a.m.sleeve)
                put("armhole", a.m.armhole)
                put("sleeveEnd", a.m.sleeveEnd)
                put("chest", a.m.chest)
                put("hip", a.m.hip)
                put("tapClose", a.m.tapClose)
                put("neckShoulder", a.m.neckShoulder)
                put("customBox", a.m.customBox)
                put("waist", a.m.waist)
            }
            val itemObj = JSONObject().apply {
                put("modelNumber", a.modelNumber)
                put("barcode", a.barcode)
                put("selectedModelLabel", a.selectedModelLabel)
                put("fabric", a.fabric)
                put("price", a.price)
                put("assignedTailor", a.assignedTailor)
                put("tailorPieceRate", a.tailorPieceRate)
                put("sheilaLength", a.sheilaLength)
                put("sheilaWidth", a.sheilaWidth)
                put("sheilaCustom", a.sheilaCustom)
                put("shawlSadaWork", a.shawlSadaWork)
                put("shawlWorkSide", a.shawlWorkSide)
                put("notes", a.notes)
                put("drawingNotes", a.drawingNotes)
                put("workTags", JSONArray(a.workTags))
                put("status", o.status)
                put("m", mObj)
                put("length", a.m.length)
                put("sleeve", a.m.sleeve)
                put("armhole", a.m.armhole)
                put("sleeveEnd", a.m.sleeveEnd)
                put("chest", a.m.chest)
                put("hip", a.m.hip)
                put("tapClose", a.m.tapClose)
                put("neckShoulder", a.m.neckShoulder)
                put("customBox", a.m.customBox)
                put("waist", a.m.waist)
            }
            val perPieceBudget = (34_000 / abList.size.coerceAtLeast(1)).coerceIn(2_500, 26_000)
            val photoBudget = (perPieceBudget * 0.18).toInt().coerceIn(1_200, 6_000)
            val sketchBudget = (perPieceBudget * 0.30).toInt().coerceIn(1_600, 8_500)
            val extraBudget = (perPieceBudget * 0.28).toInt().coerceIn(1_600, 8_000)
            val shawlBudget = (perPieceBudget * 0.14).toInt().coerceIn(1_000, 5_000)
            val workPhotoBudget = (perPieceBudget * 0.10).toInt().coerceIn(900, 4_000)

            val pB64 = SketchAndImageUtils.encodeForCloudSync(a.photoPath, maxBase64Chars = photoBudget)
            val sB64 = SketchAndImageUtils.encodeForCloudSync(a.modelSketchPath, maxBase64Chars = sketchBudget)
            val eB64 = SketchAndImageUtils.encodeForCloudSync(a.extraChartPath, maxBase64Chars = extraBudget)
            val shB64 = SketchAndImageUtils.encodeForCloudSync(a.shawlSketchPath, maxBase64Chars = shawlBudget)
            val wB64 = SketchAndImageUtils.encodeForCloudSync(a.workPhotoPath, maxBase64Chars = workPhotoBudget)
            if (pB64.isNotEmpty()) itemObj.put("photoB64", pB64)
            if (sB64.isNotEmpty()) itemObj.put("sketchB64", sB64)
            if (eB64.isNotEmpty()) itemObj.put("extraB64", eB64)
            if (shB64.isNotEmpty()) itemObj.put("shawlB64", shB64)
            if (wB64.isNotEmpty()) itemObj.put("workPhotoB64", wB64)
            abayasArr.put(itemObj)
        }

        // Enforce Google Sheets 50,000-character single-cell limit on abayasData
        var abayasDataStr = abayasArr.toString()
        if (abayasDataStr.length > 44_000) {
            val trimOrder = listOf("workPhotoB64", "photoB64", "shawlB64", "extraB64", "sketchB64")
            for (field in trimOrder) {
                if (abayasDataStr.length <= 44_000) break
                for (i in 0 until abayasArr.length()) {
                    abayasArr.optJSONObject(i)?.remove(field)
                }
                abayasDataStr = abayasArr.toString()
            }
        }

        return JSONObject().apply {
            put("type", "BESPOKE_ORDER")
            put("invoiceNo", o.invoiceNo)
            put("date", o.dateIso)
            put("createdAtMillis", o.createdAtMillis)
            put("deliveryDate", o.deliveryDate)
            put("dueDate", o.deliveryDate)
            put("customerName", o.customerName)
            put("mobile", o.mobile)
            put("staff", o.staff)
            put("status", o.status)
            put("netTotal", round2Str(o.netTotal))
            put("vat", round2Str(o.vat))
            put("grossTotal", round2Str(o.grossTotal))
            put("advancePaid", round2Str(o.advancePaid))
            put("balanceDue", round2Str(o.balanceDue))
            put("paymentMode", o.deliveredPaymentMethod ?: "Cash")
            put("deliveredDate", o.deliveredDateIso ?: "")
            put("deliveredPaymentMethod", o.deliveredPaymentMethod ?: "")
            put("refundAmount", round2Str(o.refundAmount))
            put("refundReason", o.refundReason ?: "")
            put("refundedDate", o.refundedDateIso ?: "")
            put("models", abList.joinToString(", ") { it.modelNumber })
            put("pieces", abList.size)
            put("abayasData", abayasDataStr)
        }
    }

    private fun saleToCloudPayload(sale: RetailSaleEntity, items: List<RetailCartItem>): JSONObject {
        val itemsArr = JSONArray().apply {
            items.forEach { ci ->
                put(
                    JSONObject().apply {
                        put("productId", ci.productId)
                        put("modelNumber", ci.modelNumber)
                        put("name", ci.name)
                        put("price", ci.price)
                        put("qty", ci.qty)
                    }
                )
            }
        }
        return JSONObject().apply {
            put("type", "POS_SALE")
            put("receiptNo", sale.receiptNo)
            put("date", sale.dateIso)
            put("staff", sale.staff)
            put("paymentMode", sale.paymentMode)
            put("status", sale.status)
            put("subtotal", round2Str(sale.subtotal))
            put("vat", round2Str(sale.vat))
            put("grossTotal", round2Str(sale.grossTotal))
            put("items", itemsArr)
            put("itemsJson", itemsArr.toString())
        }
    }

    private fun expenseToCloudPayload(e: ExpenseEntity): JSONObject = JSONObject().apply {
        put("type", "EXPENSE")
        put("id", e.id)
        put("expenseId", e.id)
        put("title", e.title)
        put("category", e.category)
        put("amount", round2Str(e.amount))
        put("vatAmount", round2Str(e.vatAmount))
        put("paymentMode", e.paymentMode)
        put("notes", e.notes)
        put("staff", e.staff)
        put("date", e.dateIso)
    }

    companion object {
        private val syncMutex = Mutex()
    }
}
