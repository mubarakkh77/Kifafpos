package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.AtelierDao
import com.example.data.AtelierRepository
import com.example.data.ShopSettingsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

object HtmlReplicaExporter {

    private const val SENTINEL = "<!-- __KIFAF_LIVE_STATE__ -->"

    private fun compactDataUri(
        path: String,
        maxDim: Int = 240,
        jpegQuality: Int = 72
    ): String {
        if (path.isBlank()) return ""
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return ""
        val isPng = path.endsWith(".png", ignoreCase = true)
        return runCatching {
            if (file.length() <= 40_000L) {
                val bytes = file.readBytes()
                val mime = if (isPng) "image/png" else "image/jpeg"
                return@runCatching "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching ""
            val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
            val w = (raw.width * scale).roundToInt().coerceAtLeast(1)
            val h = (raw.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = if (w == raw.width && h == raw.height) raw else Bitmap.createScaledBitmap(raw, w, h, true)
            val baos = ByteArrayOutputStream()
            if (isPng) {
                scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
            } else {
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
            }
            if (scaled !== raw) scaled.recycle()
            raw.recycle()
            val mime = if (isPng) "image/png" else "image/jpeg"
            "data:$mime;base64,${Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)}"
        }.getOrDefault("")
    }

    suspend fun buildExportHtml(
        context: Context,
        dao: AtelierDao,
        repo: AtelierRepository
    ): String = withContext(Dispatchers.IO) {
        val template = context.assets.open("kifaf_couture_atelier.html")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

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
            put("snapshotId", "snap_${System.currentTimeMillis()}")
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
                    put("nextOrderNumber", shop.nextOrderNumber)
                    put("logoDataUri", compactDataUri(shop.logoPath, maxDim = 240, jpegQuality = 82))
                }
            )
            val companyKey = context.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE)
                .getString("bound_company_id", "").orEmpty().ifBlank { "default" }
            put("weeklyReminders", WeeklyReminderStore.exportJsonObject(context, companyKey))
            put("workTickOptions", WorkTickStore.exportJsonArray(context, companyKey))
            put("callLogs", CustomerCallLogStore.exportJsonArray(context, companyKey))
            put("appAccessLogs", AppAccessLogStore.exportJsonArray(context, companyKey))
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
                                put("costPrice", p.buyCost)
                                put("stock", p.stock)
                                put("sketchThreshold", 40)
                                put("imageDataUri", compactDataUri(p.imagePath, maxDim = 260, jpegQuality = 75))
                                put(
                                    "sketchDataUri",
                                    if (p.categoryId == "cat_abayas") compactDataUri(p.sketchPath, maxDim = 260, jpegQuality = 75) else ""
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
                                put("dateIso", o.dateIso)
                                put("createdAtMillis", o.createdAtMillis)
                                put("dueDate", o.deliveryDate)
                                put("customerName", o.customerName)
                                put("mobile", o.mobile)
                                put("staff", o.staff)
                                put("status", o.status)
                                put("netTotal", o.netTotal)
                                put("vat", o.vat)
                                put("grossTotal", o.grossTotal)
                                put("advancePaid", o.advancePaid)
                                put("balanceDue", o.balanceDue)
                                put("paymentMode", o.deliveredPaymentMethod ?: "Cash")
                                put("deliveredDateIso", o.deliveredDateIso ?: "")
                                put("deliveredPaymentMethod", o.deliveredPaymentMethod ?: "")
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
                                                    put("photoDataUri", compactDataUri(a.photoPath, maxDim = 220, jpegQuality = 68))
                                                    put("modelFlatDataUri", compactDataUri(a.modelSketchPath, maxDim = 240, jpegQuality = 72))
                                                    put("extraFlatDataUri", compactDataUri(a.extraChartPath, maxDim = 240, jpegQuality = 72))
                                                    put("shawlFlatDataUri", compactDataUri(a.shawlSketchPath, maxDim = 220, jpegQuality = 70))
                                                    put("workPhotoDataUri", compactDataUri(a.workPhotoPath, maxDim = 240, jpegQuality = 72))
                                                    put("sketchBaseDataUri", "")
                                                    put("modelPenDataUri", "")
                                                    put("extraPenDataUri", "")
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
                                put("status", s.status)
                                put("subtotal", s.subtotal)
                                put("vat", s.vat)
                                put("grossTotal", s.grossTotal)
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
                    deletedBills.forEach { put(it.billId) }
                }
            )
        }

        val safeJson = root.toString().replace("</", "<\\/")
        val injection = "<script>window.__KIFAF_IMPORTED_STATE__ = $safeJson;</script>"
        if (template.contains(SENTINEL)) {
            template.replace(SENTINEL, "$injection\n$SENTINEL")
        } else {
            template.replace("<script>", "$injection\n<script>")
        }
    }
}
