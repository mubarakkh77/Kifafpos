package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

const val DEFAULT_WEBHOOK_URL =
    "https://script.google.com/macros/s/AKfycbySO0xDMdOHCj7ZCg4J7PTX2WEqzAwg1EQOp4_hO2-lix4YWy1OErchekuoNtpmc1QB/exec"

val DEFAULT_WORK_TICK_OPTIONS = listOf(
    "TT",
    "HW",
    "Hand Work Only",
    "Front Work Only",
    "Back Work Only",
    "Front & Back"
)

enum class AtelierWorkspace(val label: String) {
    POS("POS"),
    BESPOKE("Bespoke"),
    ORDERS("Orders"),
    KOT("KOT"),
    DASHBOARD("Dashboard"),
    SETTINGS("Settings")
}

object OrderStatus {
    const val IN_CUTTING = "In Cutting"
    const val IN_STITCHING = "In Stitching"
    const val READY_FOR_DISPATCH = "Ready Pickup"
    const val DELIVERED = "Delivered"
    const val REFUNDED = "Refunded"

    fun rank(status: String?): Int = when (status?.trim()) {
        IN_CUTTING -> 1
        IN_STITCHING -> 2
        READY_FOR_DISPATCH -> 3
        DELIVERED -> 4
        REFUNDED -> 5
        else -> 0
    }
}

enum class CustomerVipTier(val label: String) {
    REGULAR("Regular"),
    VIP("VIP"),
    GOLD_VIP("Gold VIP")
}

data class UaeMeasurements(
    val length: String = "56",
    val sleeve: String = "28",
    val armhole: String = "9.5",
    val sleeveEnd: String = "10",
    val chest: String = "22",
    val hip: String = "24",
    val tapClose: String = "",
    val neckShoulder: String = "15.5",
    val customBox: String = "",
    val waist: String = "20"
)

data class BespokeAbayaItem(
    val modelNumber: String = "KFF-101",
    val barcode: String = "890100101",
    val selectedModelLabel: String = "",
    val fabric: String = "",
    val price: Double = 0.0,
    val assignedTailor: String = "",
    val tailorPieceRate: Double = 45.0,
    val sheilaLength: String = "2.5m",
    val sheilaWidth: String = "24\"",
    val sheilaCustom: String = "",
    val notes: String = "",
    val drawingNotes: String = "",
    val workTags: List<String> = emptyList(),
    val shawlSketchPath: String = "",
    val shawlSadaWork: Boolean = false,
    val shawlWorkSide: Boolean = false,
    val m: UaeMeasurements = UaeMeasurements(),
    val photoPath: String = "",
    val modelSketchPath: String = "",
    val extraChartPath: String = "",
    val workPhotoPath: String = ""
)

data class RetailCartItem(
    val productId: String,
    val modelNumber: String = "",
    val name: String,
    val price: Double,
    val qty: Int
)

data class CustomerSummary(
    val key: String,
    val name: String,
    val mobile: String,
    val normalizedDigits: String,
    val orderCount: Int,
    val totalSpend: Double,
    val totalPaid: Double,
    val totalBalanceDue: Double,
    val readyCount: Int,
    val inProgressCount: Int,
    val deliveredCount: Int,
    val lastInvoiceNo: String,
    val lastOrderDateIso: String,
    val lastMeasurements: UaeMeasurements,
    val lastSheilaLength: String,
    val lastSheilaWidth: String,
    val vipTier: CustomerVipTier,
    val orders: List<OrderEntity>
)

data class CustomerProfile(
    val name: String,
    val mobile: String,
    val orderCount: Int,
    val totalSpend: Double,
    val lastInvoiceNo: String,
    val lastMeasurements: UaeMeasurements,
    val lastSheilaLength: String,
    val lastSheilaWidth: String
)

data class CustomerCallRecord(
    val id: String,
    val customerName: String,
    val mobile: String,
    val normalizedDigits: String,
    val invoiceNo: String,
    val calledBy: String,
    val calledAtMillis: Long,
    val dateTimeDisplay: String
)

data class AppAccessRecord(
    val id: String,
    val staffName: String,
    val roleLabel: String,
    val openedAtMillis: Long,
    val dateTimeDisplay: String,
    val deviceName: String
)

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "KIFAF COUTURE",
    val nameAr: String = "كفاف كوتور",
    val trn: String = "100482910400003",
    val phone: String = "+971 50 123 4567",
    val address: String = "Villa 14, Al Wasl Road, Jumeirah, Dubai, UAE",
    val logoPath: String = "",
    val webhookUrl: String = DEFAULT_WEBHOOK_URL,
    val tailorPointer: Int = 0,
    val activeStaffId: String = "st1",
    val nextOrderNumber: Int = 1
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val roleLabel: String,
    val pin: String,
    val avatar: String
)

@Entity(tableName = "tailors")
data class TailorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rate: Double = 45.0
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val modelNumber: String,
    val barcode: String,
    val name: String,
    val fabric: String = "",
    val categoryId: String,
    val sellPrice: Double,
    val buyCost: Double = 0.0,
    val vat: Double = 5.0,
    val stock: Int = 0,
    val active: Boolean = true,
    val imagePath: String = "",
    val sketchPath: String = ""
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val invoiceNo: String,
    val customerName: String,
    val mobile: String,
    val staff: String,
    val deliveryDate: String,
    val netTotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val advancePaid: Double,
    val balanceDue: Double,
    val status: String,
    val dateIso: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val deliveredDateIso: String? = null,
    val deliveredPaymentMethod: String? = null,
    val finalSettlementPaid: Double = 0.0,
    val abayasJson: String = "[]",
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null
)

@Entity(tableName = "retail_sales")
data class RetailSaleEntity(
    @PrimaryKey val receiptNo: String,
    val dateIso: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val staff: String,
    val paymentMode: String,
    val itemsJson: String,
    val subtotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val status: String = "Paid",
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val vatAmount: Double,
    val paymentMode: String,
    val notes: String = "",
    val staff: String = "Admin",
    val dateIso: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "deleted_bills")
data class DeletedBillEntity(
    @PrimaryKey val billId: String,
    val billType: String = "BESPOKE",
    val deletedAtMillis: Long = System.currentTimeMillis(),
    val syncedToCloud: Boolean = true
)
