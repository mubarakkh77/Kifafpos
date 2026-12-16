package com.example.util

import android.content.Context
import android.util.Base64
import androidx.room.withTransaction
import com.example.data.AppDatabase
import com.example.data.AtelierDao
import com.example.data.AtelierRepository
import com.example.data.BespokeAbayaItem
import com.example.data.CategoryEntity
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.DeletedBillEntity
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.data.UaeMeasurements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class BackupSummary(
    val shopName: String,
    val exportedAt: String,
    val ordersCount: Int,
    val productsCount: Int,
    val retailSalesCount: Int,
    val expensesCount: Int,
    val staffCount: Int
)

object FullBackupManager {

    private fun mediaDir(context: Context): File {
        return File(context.filesDir, "atelier_media").apply { mkdirs() }
    }

    private fun safeKey(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "item" }
    }

    private fun saveDataUriToMediaFile(context: Context, dataUri: String, baseName: String): String {
        val cleanUri = dataUri.trim()
        if (cleanUri.isBlank() || cleanUri.startsWith("data:image/svg+xml", ignoreCase = true)) {
            return ""
        }
        val b64Index = cleanUri.indexOf("base64,", ignoreCase = true)
        if (b64Index < 0) return ""
        val header = cleanUri.substring(0, b64Index).lowercase()
        val ext = if (header.contains("image/png")) "png" else "jpg"
        val b64Payload = cleanUri.substring(b64Index + 7).trim()
        if (b64Payload.isBlank()) return ""
        return runCatching {
            val bytes = Base64.decode(b64Payload, Base64.DEFAULT)
            if (bytes.isEmpty()) return@runCatching ""
            val out = File(mediaDir(context), "${safeKey(baseName)}.$ext")
            FileOutputStream(out).use { it.write(bytes) }
            out.absolutePath
        }.getOrDefault("")
    }

    suspend fun exportFullBackupJson(
        context: Context,
        dao: AtelierDao,
        repo: AtelierRepository
    ): String = withContext(Dispatchers.IO) {
        val shop = dao.getShopSettings() ?: ShopSettingsEntity()
        val staff = dao.getStaffOnce()
        val tailors = dao.getTailorsOnce()
        val categories = dao.getCategoriesOnce()
        val products = dao.getProductsOnce()
        val orders = dao.getOrdersOnce()
        val retailSales = dao.getRetailSalesOnce()
        val expenses = dao.getExpensesOnce()
        val deletedBills = dao.getDeletedBillsOnce()

        val root = JSONObject().apply {
            put("backupFormat", "kifaf_couture_backup_v1")
            put("exportedAt", AtelierPrintManager.currentIsoTimestamp())
            put(
                "shop",
                JSONObject().apply {
                    put("name", shop.name)
                    put("nameAr", shop.nameAr)
                    put("trn", shop.trn)
                    put("phone", shop.phone)
                    put("address", shop.address)
                    put("webhookUrl", shop.webhookUrl)
                    put("tailorPointer", shop.tailorPointer)
                    put("activeStaffId", shop.activeStaffId)
                    put("nextOrderNumber", shop.nextOrderNumber)
                    put("logoDataUri", SketchAndImageUtils.fileToDataUri(shop.logoPath))
                }
            )
            val companyKey = context.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE)
                .getString("bound_company_id", "").orEmpty().ifBlank { "default" }
            put("weeklyReminders", WeeklyReminderStore.exportJsonObject(context, companyKey))
            put("workTickOptions", WorkTickStore.exportJsonArray(context, companyKey))
            put("callLogs", CustomerCallLogStore.exportJsonArray(context, companyKey))
            put("appAccessLogs", AppAccessLogStore.exportJsonArray(context, companyKey))
            put("shiftHistory", ShiftRegisterStore.exportJsonArray(context, companyKey))
            put("orderAdvancePayModes", OrderAdvancePayModeStore.exportJsonObject(context, companyKey))
            put(
                "staff",
                JSONArray().apply {
                    staff.forEach { st ->
                        put(
                            JSONObject().apply {
                                put("id", st.id)
                                put("name", st.name)
                                put("role", st.role)
                                put("roleLabel", st.roleLabel)
                                put("pin", st.pin)
                                put("avatar", st.avatar)
                            }
                        )
                    }
                }
            )
            put(
                "tailors",
                JSONArray().apply {
                    tailors.forEach { t ->
                        put(
                            JSONObject().apply {
                                put("id", t.id)
                                put("name", t.name)
                                put("rate", t.rate)
                                put("pieceRate", t.rate)
                            }
                        )
                    }
                }
            )
            put(
                "categories",
                JSONArray().apply {
                    categories.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("name", c.name)
                                put("colorHex", c.colorHex)
                            }
                        )
                    }
                }
            )
            put(
                "products",
                JSONArray().apply {
                    products.forEach { p ->
                        put(
                            JSONObject().apply {
                                put("id", p.id)
                                put("modelNumber", p.modelNumber)
                                put("barcode", p.barcode)
                                put("name", p.name)
                                put("fabric", p.fabric)
                                put("categoryId", p.categoryId)
                                put("sellPrice", p.sellPrice)
                                put("buyCost", p.buyCost)
                                put("costPrice", p.buyCost)
                                put("vat", p.vat)
                                put("stock", p.stock)
                                put("active", p.active)
                                put("imageDataUri", SketchAndImageUtils.fileToDataUri(p.imagePath))
                                put(
                                    "sketchDataUri",
                                    if (p.categoryId == "cat_abayas") SketchAndImageUtils.fileToDataUri(p.sketchPath) else ""
                                )
                            }
                        )
                    }
                }
            )
            put(
                "orders",
                JSONArray().apply {
                    orders.forEach { o ->
                        val abayas = repo.parseAbayas(o.abayasJson)
                        put(
                            JSONObject().apply {
                                put("id", "ord_${o.invoiceNo}")
                                put("invoiceNo", o.invoiceNo)
                                put("customerName", o.customerName)
                                put("mobile", o.mobile)
                                put("staff", o.staff)
                                put("deliveryDate", o.deliveryDate)
                                put("dueDate", o.deliveryDate)
                                put("netTotal", o.netTotal)
                                put("vat", o.vat)
                                put("grossTotal", o.grossTotal)
                                put("advancePaid", o.advancePaid)
                                put("balanceDue", o.balanceDue)
                                put("status", o.status)
                                put("paymentMode", o.deliveredPaymentMethod ?: "Cash")
                                put("dateIso", o.dateIso)
                                put("createdAtMillis", o.createdAtMillis)
                                put("deliveredDateIso", o.deliveredDateIso ?: "")
                                put("deliveredPaymentMethod", o.deliveredPaymentMethod ?: "")
                                put("finalSettlementPaid", o.finalSettlementPaid)
                                put("refundAmount", o.refundAmount)
                                put("refundReason", o.refundReason ?: "")
                                put("refundedDateIso", o.refundedDateIso ?: "")
                                put(
                                    "abayas",
                                    JSONArray().apply {
                                        abayas.forEachIndexed { idx, a ->
                                            put(
                                                JSONObject().apply {
                                                    put("id", "ab_${o.invoiceNo}_$idx")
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
                                                    put("shawlSadaWork", a.shawlSadaWork)
                                                    put("shawlWorkSide", a.shawlWorkSide)
                                                    put("status", o.status)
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
                                                    put("photoDataUri", SketchAndImageUtils.fileToDataUri(a.photoPath))
                                                    put("modelFlatDataUri", SketchAndImageUtils.fileToDataUri(a.modelSketchPath))
                                                    put("extraFlatDataUri", SketchAndImageUtils.fileToDataUri(a.extraChartPath))
                                                    put("shawlFlatDataUri", SketchAndImageUtils.fileToDataUri(a.shawlSketchPath))
                                                    put("workPhotoDataUri", SketchAndImageUtils.fileToDataUri(a.workPhotoPath))
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
            put(
                "retailSales",
                JSONArray().apply {
                    retailSales.forEach { s ->
                        val items = repo.parseCartItems(s.itemsJson)
                        put(
                            JSONObject().apply {
                                put("id", "pos_${s.receiptNo}")
                                put("receiptNo", s.receiptNo)
                                put("dateIso", s.dateIso)
                                put("createdAtMillis", s.createdAtMillis)
                                put("staff", s.staff)
                                put("paymentMode", s.paymentMode)
                                put("subtotal", s.subtotal)
                                put("vat", s.vat)
                                put("grossTotal", s.grossTotal)
                                put("status", s.status)
                                put("refundAmount", s.refundAmount)
                                put("refundReason", s.refundReason ?: "")
                                put("refundedDateIso", s.refundedDateIso ?: "")
                                put(
                                    "items",
                                    JSONArray().apply {
                                        items.forEach { it ->
                                            put(
                                                JSONObject().apply {
                                                    put("productId", it.productId)
                                                    put("modelNumber", it.modelNumber)
                                                    put("name", it.name)
                                                    put("price", it.price)
                                                    put("qty", it.qty)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            )
            put(
                "expenses",
                JSONArray().apply {
                    expenses.forEach { e ->
                        put(
                            JSONObject().apply {
                                put("id", e.id)
                                put("title", e.title)
                                put("category", e.category)
                                put("amount", e.amount)
                                put("vatAmount", e.vatAmount)
                                put("paymentMode", e.paymentMode)
                                put("notes", e.notes)
                                put("staff", e.staff)
                                put("dateIso", e.dateIso)
                                put("createdAtMillis", e.createdAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "deletedBills",
                JSONArray().apply {
                    deletedBills.forEach { d ->
                        put(
                            JSONObject().apply {
                                put("billId", d.billId)
                                put("billType", d.billType)
                                put("deletedAtMillis", d.deletedAtMillis)
                                put("syncedToCloud", d.syncedToCloud)
                            }
                        )
                    }
                }
            )
        }
        root.toString(2)
    }

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> = runCatching {
        val root = JSONObject(rawJson)
        val hasCoreSection = root.has("shop") || root.has("orders") ||
            root.has("products") || root.has("retailSales")
        require(hasCoreSection) { "This file is not a valid KIFAF Couture backup." }

        val shopObj = root.optJSONObject("shop")
        val shopName = shopObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "KIFAF COUTURE"
        val exportedAt = root.optString("exportedAt").ifBlank { "Saved Backup" }
        BackupSummary(
            shopName = shopName,
            exportedAt = exportedAt,
            ordersCount = root.optJSONArray("orders")?.length() ?: 0,
            productsCount = root.optJSONArray("products")?.length() ?: 0,
            retailSalesCount = root.optJSONArray("retailSales")?.length() ?: 0,
            expensesCount = root.optJSONArray("expenses")?.length() ?: 0,
            staffCount = root.optJSONArray("staff")?.length() ?: 0
        )
    }

    suspend fun restoreFromBackupJson(
        context: Context,
        db: AppDatabase,
        dao: AtelierDao,
        repo: AtelierRepository,
        rawJson: String
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val summary = inspectBackupJson(rawJson).getOrThrow()
            val root = JSONObject(rawJson)

            val shopObj = root.optJSONObject("shop")
            val existingShop = dao.getShopSettings() ?: ShopSettingsEntity()
            val restoredLogoPath = shopObj?.optString("logoDataUri")
                ?.takeIf { it.isNotBlank() }
                ?.let { saveDataUriToMediaFile(context, it, "shop_logo_restored_${System.currentTimeMillis()}") }
                ?: ""

            val restoredStaff = mutableListOf<StaffEntity>()
            val staffArr = root.optJSONArray("staff")
            if (staffArr != null) {
                for (i in 0 until staffArr.length()) {
                    val o = staffArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "st_$i" }
                    val name = o.optString("name").ifBlank { "Staff" }
                    val role = o.optString("role").ifBlank { "front_desk" }
                    val roleLabel = o.optString("roleLabel").ifBlank { role }
                    val pin = o.optString("pin").filter { it.isDigit() }.take(4).ifBlank { "9988" }
                    val avatar = o.optString("avatar").ifBlank { name.take(1).uppercase() }
                    restoredStaff.add(StaffEntity(id, name, role, roleLabel, pin, avatar))
                }
            }
            val companyKey = context.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE)
                .getString("bound_company_id", "").orEmpty().ifBlank { "default" }
            val isDefaultKifaf = companyKey == com.example.cloud.DEFAULT_KIFAF_COMPANY_ID
            if (restoredStaff.none { it.role == "admin" } && isDefaultKifaf) {
                restoredStaff.add(
                    0,
                    StaffEntity("st1", "Mubarak", "admin", "Owner / Admin", "9988", "M")
                )
            }

            val firstAdminId = restoredStaff.firstOrNull { it.role == "admin" }?.id
                ?: restoredStaff.firstOrNull()?.id.orEmpty()
            val rawActiveStaffId = shopObj?.optString("activeStaffId").orEmpty()
            val validActiveStaffId = if (restoredStaff.any { it.id == rawActiveStaffId }) rawActiveStaffId else firstAdminId
            val restoredWebhook = shopObj?.optString("webhookUrl")?.trim().orEmpty().let { raw ->
                if (raw.isNotBlank()) raw else if (isDefaultKifaf) DEFAULT_WEBHOOK_URL else ""
            }

            val restoredShop = ShopSettingsEntity(
                id = 1,
                name = shopObj?.optString("name")?.ifBlank { existingShop.name } ?: existingShop.name,
                nameAr = shopObj?.optString("nameAr")?.ifBlank { existingShop.nameAr } ?: existingShop.nameAr,
                trn = shopObj?.optString("trn")?.ifBlank { existingShop.trn } ?: existingShop.trn,
                phone = shopObj?.optString("phone")?.ifBlank { existingShop.phone } ?: existingShop.phone,
                address = shopObj?.optString("address")?.ifBlank { existingShop.address } ?: existingShop.address,
                logoPath = restoredLogoPath,
                webhookUrl = restoredWebhook,
                tailorPointer = shopObj?.optInt("tailorPointer", 0) ?: 0,
                activeStaffId = validActiveStaffId,
                nextOrderNumber = (shopObj?.optInt("nextOrderNumber", existingShop.nextOrderNumber) ?: existingShop.nextOrderNumber).coerceAtLeast(1)
            )

            val restoredTailors = mutableListOf<TailorEntity>()
            val tailorsArr = root.optJSONArray("tailors")
            if (tailorsArr != null) {
                for (i in 0 until tailorsArr.length()) {
                    val o = tailorsArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "t_${i + 1}" }
                    val name = o.optString("name").ifBlank { "Tailor ${i + 1}" }
                    val rate = o.optDouble("rate", o.optDouble("pieceRate", 45.0))
                    restoredTailors.add(TailorEntity(id, name, if (rate.isNaN()) 45.0 else rate))
                }
            }

            val restoredCategories = mutableListOf<CategoryEntity>()
            val catsArr = root.optJSONArray("categories")
            if (catsArr != null) {
                val fallbackColors = listOf(0xFFB45309L, 0xFFBE123CL, 0xFF0D9488L)
                for (i in 0 until catsArr.length()) {
                    val o = catsArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "cat_$i" }
                    val name = o.optString("name").ifBlank { "Category" }
                    val hex = if (o.has("colorHex")) o.optLong("colorHex", fallbackColors[i % fallbackColors.size]) else fallbackColors[i % fallbackColors.size]
                    restoredCategories.add(CategoryEntity(id, name, hex))
                }
            }

            val restoredProducts = mutableListOf<ProductEntity>()
            val prodsArr = root.optJSONArray("products")
            if (prodsArr != null) {
                for (i in 0 until prodsArr.length()) {
                    val o = prodsArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "p_${System.currentTimeMillis()}_$i" }
                    val model = o.optString("modelNumber").ifBlank { "KFF-${101 + i}" }
                    val imgPath = saveDataUriToMediaFile(context, o.optString("imageDataUri"), "prod_img_${id}_${model}")
                    val catId = o.optString("categoryId").ifBlank { "cat_abayas" }
                    val sketchPath = if (catId == "cat_abayas") {
                        saveDataUriToMediaFile(context, o.optString("sketchDataUri"), "prod_sketch_${id}_${model}")
                    } else {
                        ""
                    }
                    val sell = o.optDouble("sellPrice", 0.0).let { if (it.isNaN()) 0.0 else it }
                    val buy = o.optDouble("buyCost", o.optDouble("costPrice", 0.0)).let { if (it.isNaN()) 0.0 else it }
                    val vat = o.optDouble("vat", 5.0).let { if (it.isNaN()) 5.0 else it }
                    restoredProducts.add(
                        ProductEntity(
                            id = id,
                            modelNumber = model,
                            barcode = o.optString("barcode").ifBlank { model },
                            name = o.optString("name").ifBlank { model },
                            fabric = o.optString("fabric"),
                            categoryId = catId,
                            sellPrice = sell,
                            buyCost = buy,
                            vat = vat,
                            stock = o.optInt("stock", 0),
                            active = o.optBoolean("active", true),
                            imagePath = imgPath,
                            sketchPath = sketchPath
                        )
                    )
                }
            }

            val restoredOrders = mutableListOf<OrderEntity>()
            val ordersArr = root.optJSONArray("orders")
            if (ordersArr != null) {
                for (i in 0 until ordersArr.length()) {
                    val o = ordersArr.optJSONObject(i) ?: continue
                    val inv = o.optString("invoiceNo").ifBlank { "KFF-${1000 + i}" }
                    val abayasArr = o.optJSONArray("abayas")
                    val abayaList = mutableListOf<BespokeAbayaItem>()
                    if (abayasArr != null) {
                        for (j in 0 until abayasArr.length()) {
                            val a = abayasArr.optJSONObject(j) ?: continue
                            val measObj = a.optJSONObject("m")
                            val m = UaeMeasurements(
                                length = (measObj?.optString("length") ?: a.optString("length")).ifBlank { "56" },
                                sleeve = (measObj?.optString("sleeve") ?: a.optString("sleeve")).ifBlank { "28" },
                                armhole = (measObj?.optString("armhole") ?: a.optString("armhole")).ifBlank { "9.5" },
                                sleeveEnd = (measObj?.optString("sleeveEnd") ?: a.optString("sleeveEnd")).ifBlank { "10" },
                                chest = (measObj?.optString("chest") ?: a.optString("chest")).ifBlank { "22" },
                                hip = (measObj?.optString("hip") ?: a.optString("hip")).ifBlank { "24" },
                                tapClose = (measObj?.optString("tapClose") ?: a.optString("tapClose")),
                                neckShoulder = (measObj?.optString("neckShoulder") ?: a.optString("neckShoulder")).ifBlank { "15.5" },
                                customBox = (measObj?.optString("customBox") ?: a.optString("customBox")).ifBlank { (measObj?.optString("blankBox") ?: a.optString("blankBox")) },
                                waist = (measObj?.optString("waist") ?: a.optString("waist")).ifBlank { "20" }
                            )
                            val tagsArr = a.optJSONArray("workTags")
                            val parsedTags = buildList {
                                if (tagsArr != null) {
                                    for (tIdx in 0 until tagsArr.length()) {
                                        val v = tagsArr.optString(tIdx).trim()
                                        if (v.isNotEmpty()) add(v)
                                    }
                                }
                            }
                            val pPath = saveDataUriToMediaFile(context, a.optString("photoDataUri"), "ord_${inv}_p${j}_photo")
                            val mPath = saveDataUriToMediaFile(context, a.optString("modelFlatDataUri"), "ord_${inv}_p${j}_model")
                            val ePath = saveDataUriToMediaFile(context, a.optString("extraFlatDataUri"), "ord_${inv}_p${j}_extra")
                            val shPath = saveDataUriToMediaFile(context, a.optString("shawlFlatDataUri"), "ord_${inv}_p${j}_shawl")
                            val wpPath = saveDataUriToMediaFile(context, a.optString("workPhotoDataUri"), "ord_${inv}_p${j}_workphoto")
                            val price = a.optDouble("price", 0.0).let { if (it.isNaN()) 0.0 else it }
                            val tRate = a.optDouble("tailorPieceRate", 45.0).let { if (it.isNaN()) 45.0 else it }
                            abayaList.add(
                                BespokeAbayaItem(
                                    modelNumber = a.optString("modelNumber").ifBlank { "KFF-101" },
                                    barcode = a.optString("barcode").ifBlank { "890100101" },
                                    selectedModelLabel = a.optString("selectedModelLabel"),
                                    fabric = a.optString("fabric"),
                                    price = price,
                                    assignedTailor = a.optString("assignedTailor"),
                                    tailorPieceRate = tRate,
                                    sheilaLength = a.optString("sheilaLength").ifBlank { "2.5m" },
                                    sheilaWidth = a.optString("sheilaWidth").ifBlank { "24\"" },
                                    sheilaCustom = a.optString("sheilaCustom"),
                                    notes = a.optString("notes"),
                                    drawingNotes = a.optString("drawingNotes"),
                                    workTags = parsedTags,
                                    shawlSketchPath = shPath,
                                    shawlSadaWork = a.optBoolean("shawlSadaWork", false),
                                    shawlWorkSide = a.optBoolean("shawlWorkSide", false),
                                    m = m,
                                    photoPath = pPath,
                                    modelSketchPath = mPath,
                                    extraChartPath = ePath,
                                    workPhotoPath = wpPath
                                )
                            )
                        }
                    }

                    val rawStatus = o.optString("status").ifBlank { OrderStatus.IN_CUTTING }
                    val mappedStatus = when (rawStatus) {
                        "Ready Pickup" -> OrderStatus.READY_FOR_DISPATCH
                        else -> rawStatus
                    }
                    val due = o.optString("deliveryDate").ifBlank { o.optString("dueDate") }
                    val deliveredIso = o.optString("deliveredDateIso").takeIf { it.isNotBlank() }
                    val deliveredPay = o.optString("deliveredPaymentMethod").takeIf { it.isNotBlank() }
                    val refundReason = o.optString("refundReason").takeIf { it.isNotBlank() }
                    val refundedIso = o.optString("refundedDateIso").takeIf { it.isNotBlank() }
                    restoredOrders.add(
                        OrderEntity(
                            invoiceNo = inv,
                            customerName = o.optString("customerName").ifBlank { "Customer" },
                            mobile = o.optString("mobile"),
                            staff = o.optString("staff").ifBlank { "Admin" },
                            deliveryDate = due,
                            netTotal = o.optDouble("netTotal", 0.0).let { if (it.isNaN()) 0.0 else it },
                            vat = o.optDouble("vat", 0.0).let { if (it.isNaN()) 0.0 else it },
                            grossTotal = o.optDouble("grossTotal", 0.0).let { if (it.isNaN()) 0.0 else it },
                            advancePaid = o.optDouble("advancePaid", 0.0).let { if (it.isNaN()) 0.0 else it },
                            balanceDue = o.optDouble("balanceDue", 0.0).let { if (it.isNaN()) 0.0 else it },
                            status = mappedStatus,
                            dateIso = o.optString("dateIso").ifBlank { AtelierPrintManager.currentIsoTimestamp() },
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            deliveredDateIso = deliveredIso,
                            deliveredPaymentMethod = deliveredPay,
                            finalSettlementPaid = o.optDouble("finalSettlementPaid", 0.0).let { if (it.isNaN()) 0.0 else it },
                            abayasJson = repo.serializeAbayas(abayaList),
                            refundAmount = o.optDouble("refundAmount", 0.0).let { if (it.isNaN()) 0.0 else it },
                            refundReason = refundReason,
                            refundedDateIso = refundedIso
                        )
                    )
                }
            }

            val restoredSales = mutableListOf<RetailSaleEntity>()
            val salesArr = root.optJSONArray("retailSales")
            if (salesArr != null) {
                for (i in 0 until salesArr.length()) {
                    val o = salesArr.optJSONObject(i) ?: continue
                    val rNo = o.optString("receiptNo").ifBlank { "POS-${10000 + i}" }
                    val itemsArr = o.optJSONArray("items")
                    val cartList = mutableListOf<RetailCartItem>()
                    if (itemsArr != null) {
                        for (j in 0 until itemsArr.length()) {
                            val it = itemsArr.optJSONObject(j) ?: continue
                            cartList.add(
                                RetailCartItem(
                                    productId = it.optString("productId"),
                                    modelNumber = it.optString("modelNumber"),
                                    name = it.optString("name"),
                                    price = it.optDouble("price", 0.0).let { v -> if (v.isNaN()) 0.0 else v },
                                    qty = it.optInt("qty", 1)
                                )
                            )
                        }
                    }
                    val itemsJson = if (cartList.isNotEmpty()) repo.serializeCartItems(cartList)
                    else o.optString("itemsJson").ifBlank { "[]" }
                    restoredSales.add(
                        RetailSaleEntity(
                            receiptNo = rNo,
                            dateIso = o.optString("dateIso").ifBlank { AtelierPrintManager.currentIsoTimestamp() },
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                            staff = o.optString("staff").ifBlank { "Admin" },
                            paymentMode = o.optString("paymentMode").ifBlank { "Cash" },
                            itemsJson = itemsJson,
                            subtotal = o.optDouble("subtotal", 0.0).let { if (it.isNaN()) 0.0 else it },
                            vat = o.optDouble("vat", 0.0).let { if (it.isNaN()) 0.0 else it },
                            grossTotal = o.optDouble("grossTotal", 0.0).let { if (it.isNaN()) 0.0 else it },
                            status = o.optString("status").ifBlank { "Paid" },
                            refundAmount = o.optDouble("refundAmount", 0.0).let { if (it.isNaN()) 0.0 else it },
                            refundReason = o.optString("refundReason").takeIf { it.isNotBlank() },
                            refundedDateIso = o.optString("refundedDateIso").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            val restoredExpenses = mutableListOf<ExpenseEntity>()
            val expArr = root.optJSONArray("expenses")
            if (expArr != null) {
                for (i in 0 until expArr.length()) {
                    val o = expArr.optJSONObject(i) ?: continue
                    restoredExpenses.add(
                        ExpenseEntity(
                            id = o.optString("id").ifBlank { "exp_${System.currentTimeMillis()}_$i" },
                            title = o.optString("title").ifBlank { "Expense" },
                            category = o.optString("category").ifBlank { "Other" },
                            amount = o.optDouble("amount", 0.0).let { if (it.isNaN()) 0.0 else it },
                            vatAmount = o.optDouble("vatAmount", 0.0).let { if (it.isNaN()) 0.0 else it },
                            paymentMode = o.optString("paymentMode").ifBlank { "Cash" },
                            notes = o.optString("notes"),
                            staff = o.optString("staff").ifBlank { "Admin" },
                            dateIso = o.optString("dateIso").ifBlank { AtelierPrintManager.currentIsoTimestamp() },
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val restoredDeleted = mutableListOf<DeletedBillEntity>()
            val delArr = root.optJSONArray("deletedBills")
            if (delArr != null) {
                for (i in 0 until delArr.length()) {
                    val elem = delArr.opt(i)
                    if (elem is JSONObject) {
                        val bId = elem.optString("billId")
                        if (bId.isNotBlank()) {
                            restoredDeleted.add(
                                DeletedBillEntity(
                                    billId = bId,
                                    billType = elem.optString("billType").ifBlank { "BESPOKE" },
                                    deletedAtMillis = elem.optLong("deletedAtMillis", System.currentTimeMillis()),
                                    syncedToCloud = elem.optBoolean("syncedToCloud", true)
                                )
                            )
                        }
                    } else if (elem is String && elem.isNotBlank()) {
                        restoredDeleted.add(
                            DeletedBillEntity(
                                billId = elem,
                                billType = "BESPOKE",
                                deletedAtMillis = System.currentTimeMillis(),
                                syncedToCloud = true
                            )
                        )
                    }
                }
            }

            db.withTransaction {
                dao.clearDeletedBills()
                dao.clearExpenses()
                dao.clearRetailSales()
                dao.clearOrders()
                dao.clearProducts()
                dao.clearCategories()
                dao.clearTailors()
                dao.clearStaff()

                dao.upsertShopSettings(restoredShop)
                dao.upsertAllStaff(restoredStaff)
                if (restoredTailors.isNotEmpty()) dao.upsertAllTailors(restoredTailors)
                if (restoredCategories.isNotEmpty()) dao.upsertAllCategories(restoredCategories)
                if (restoredProducts.isNotEmpty()) dao.upsertAllProducts(restoredProducts)
                if (restoredOrders.isNotEmpty()) dao.upsertAllOrders(restoredOrders)
                if (restoredSales.isNotEmpty()) dao.upsertAllRetailSales(restoredSales)
                if (restoredExpenses.isNotEmpty()) dao.upsertAllExpenses(restoredExpenses)
                if (restoredDeleted.isNotEmpty()) dao.upsertAllDeletedBills(restoredDeleted)
            }

            WeeklyReminderStore.importJsonObject(context, root.optJSONObject("weeklyReminders"), companyKey)
            WorkTickStore.importJsonArray(context, root.optJSONArray("workTickOptions"), companyKey)
            CustomerCallLogStore.importJsonArray(context, root.optJSONArray("callLogs"), companyKey)
            AppAccessLogStore.importJsonArray(context, root.optJSONArray("appAccessLogs"), companyKey)
            ShiftRegisterStore.importJsonArray(context, companyKey, root.optJSONArray("shiftHistory"))
            OrderAdvancePayModeStore.importJsonObject(context, companyKey, root.optJSONObject("orderAdvancePayModes"))
            repo.ensureSeeded(isDefaultKifaf = isDefaultKifaf)
            summary
        }
    }
}
