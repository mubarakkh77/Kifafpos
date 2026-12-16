package com.example

import com.example.cloud.CompanyActivation
import com.example.cloud.CompanyPlan
import com.example.cloud.CompanyStatus
import com.example.cloud.CompanyTenant
import com.example.cloud.TenantRepository
import com.example.data.BespokeAbayaItem
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailCartItem
import com.example.data.UaeMeasurements
import com.example.util.DueDateUtils
import com.example.util.DueUrgency
import com.example.util.WeeklyReminderRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TenantLogicUnitTest {

    // ==================== COMPANY LICENSING & EXPIRY ====================

    @Test
    fun companyActivation_lifetimeActive_isAlwaysUsable() {
        val act = CompanyActivation(
            id = "KIFAF-2026",
            companyId = "company_kifaf_main",
            companyCode = "KIFAF-2026",
            shopName = "KIFAF COUTURE",
            status = CompanyStatus.ACTIVE,
            plan = CompanyPlan.LIFETIME,
            expiresAtMillis = 0L
        )
        assertTrue(act.isCurrentlyUsable(nowMillis = 1_900_000_000_000L))
    }

    @Test
    fun companyActivation_trialWithinWindow_isUsable_andExpiredIsBlocked() {
        val expiry = 1_800_000_000_000L
        val act = CompanyActivation(
            id = "TRIAL-1",
            companyId = "company_trial_1",
            companyCode = "TRIAL-1",
            shopName = "Trial Atelier",
            status = CompanyStatus.TRIAL,
            plan = CompanyPlan.TRIAL,
            expiresAtMillis = expiry
        )
        assertTrue(act.isCurrentlyUsable(nowMillis = expiry - 1_000L))
        assertTrue(act.isCurrentlyUsable(nowMillis = expiry))
        assertFalse(act.isCurrentlyUsable(nowMillis = expiry + 1L))
    }

    @Test
    fun companyActivation_suspended_isNeverUsable() {
        val act = CompanyActivation(
            id = "SUSP-1",
            companyId = "company_susp_1",
            companyCode = "SUSP-1",
            shopName = "Suspended Shop",
            status = CompanyStatus.SUSPENDED,
            plan = CompanyPlan.LIFETIME,
            expiresAtMillis = 0L
        )
        assertFalse(act.isCurrentlyUsable(nowMillis = 1_700_000_000_000L))
    }

    @Test
    fun companyActivation_unknownStatus_isRejected() {
        val act = CompanyActivation(
            id = "UNK-1",
            companyId = "company_unk_1",
            companyCode = "UNK-1",
            shopName = "Unknown Status",
            status = "pending_review",
            plan = CompanyPlan.MONTHLY,
            expiresAtMillis = 0L
        )
        assertFalse(act.isCurrentlyUsable())
    }

    @Test
    fun companyTenant_expiryAndSuspensionRules() {
        val futureExp = 1_900_000_000_000L
        val activeTenant = CompanyTenant(
            id = "c1",
            companyCode = "ALNOOR-2026",
            shopName = "Al Noor",
            status = CompanyStatus.ACTIVE,
            expiresAtMillis = futureExp
        )
        assertFalse(activeTenant.isExpired(nowMillis = futureExp - 1L))
        assertTrue(activeTenant.isUsable(nowMillis = futureExp - 1L))

        assertTrue(activeTenant.isExpired(nowMillis = futureExp + 1L))
        assertFalse(activeTenant.isUsable(nowMillis = futureExp + 1L))

        val suspendedTenant = activeTenant.copy(status = CompanyStatus.SUSPENDED)
        assertFalse(suspendedTenant.isExpired(nowMillis = futureExp - 1L))
        assertFalse(suspendedTenant.isUsable(nowMillis = futureExp - 1L))

        val lifetimeTenant = activeTenant.copy(expiresAtMillis = 0L)
        assertFalse(lifetimeTenant.isExpired(nowMillis = Long.MAX_VALUE))
        assertTrue(lifetimeTenant.isUsable(nowMillis = Long.MAX_VALUE))
    }

    // ==================== TENANT SANITIZERS ====================

    @Test
    fun sanitizeCompanyCode_normalizesAndStripsDisallowedChars() {
        assertEquals("ALNOOR-2026", TenantRepository.sanitizeCompanyCode("  alnoor-2026  "))
        assertEquals("SHOPUAE_99TEST", TenantRepository.sanitizeCompanyCode("shop uae!@#_99/test"))
        assertEquals("", TenantRepository.sanitizeCompanyCode("   !!!   "))
        assertEquals(32, TenantRepository.sanitizeCompanyCode("A".repeat(60)).length)
    }

    @Test
    fun sanitizeId_replacesUnsafeCharactersAndBoundsLength() {
        assertEquals("FF-2026-105", TenantRepository.sanitizeId(" FF-2026-105 "))
        assertEquals("company_1_test", TenantRepository.sanitizeId("company/1:test"))
        assertEquals(128, TenantRepository.sanitizeId("x".repeat(200)).length)
    }

    // ==================== DUE DATE & ORDER STATS ====================

    @Test
    fun invoiceNumberFormatting_andSequenceExtraction() {
        assertEquals("FF-2026-1", DueDateUtils.formatFfInvoiceNo(0, year = 2026))
        assertEquals("FF-2026-42", DueDateUtils.formatFfInvoiceNo(42, year = 2026))
        assertEquals(42, DueDateUtils.extractBillSeqNumber("FF-2026-42"))
        assertEquals(109, DueDateUtils.extractBillSeqNumber("ff-2025-109"))
        assertEquals(88, DueDateUtils.extractBillSeqNumber("INV-88"))
        assertEquals(-1, DueDateUtils.extractBillSeqNumber(""))
        assertEquals(-1, DueDateUtils.extractBillSeqNumber("NoDigitsHere"))
    }

    @Test
    fun parseDeliveryDateMillis_supportsAllWorkshopFormats() {
        assertNotNull(DueDateUtils.parseDeliveryDateMillis("2026-08-15"))
        assertNotNull(DueDateUtils.parseDeliveryDateMillis("2026-08-15T10:30:00Z"))
        assertNotNull(DueDateUtils.parseDeliveryDateMillis("15/08/2026"))
        assertNotNull(DueDateUtils.parseDeliveryDateMillis("15-08-2026"))
        assertNull(DueDateUtils.parseDeliveryDateMillis("-"))
        assertNull(DueDateUtils.parseDeliveryDateMillis(""))
        assertNull(DueDateUtils.parseDeliveryDateMillis("2026-02-31"))
    }

    @Test
    fun evaluateOrderDue_andProgressStats_classifyUrgencyAccurately() {
        fun isoDaysFromToday(offsetDays: Int): String {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offsetDays) }
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cal.timeInMillis))
        }

        val overdue = sampleOrder("FF-2026-1", OrderStatus.IN_CUTTING, isoDaysFromToday(-2))
        val dueToday = sampleOrder("FF-2026-2", OrderStatus.IN_STITCHING, isoDaysFromToday(0))
        val twoDays = sampleOrder("FF-2026-3", OrderStatus.READY_FOR_DISPATCH, isoDaysFromToday(2))
        val threeDays = sampleOrder("FF-2026-4", OrderStatus.IN_CUTTING, isoDaysFromToday(3))
        val upcoming = sampleOrder("FF-2026-5", OrderStatus.IN_STITCHING, isoDaysFromToday(8))
        val delivered = sampleOrder("FF-2026-6", OrderStatus.DELIVERED, isoDaysFromToday(-1))
        val refunded = sampleOrder("FF-2026-7", OrderStatus.REFUNDED, isoDaysFromToday(-1))

        assertEquals(DueUrgency.OVERDUE, DueDateUtils.evaluateOrderDue(overdue)?.urgency)
        assertEquals(DueUrgency.DUE_TODAY, DueDateUtils.evaluateOrderDue(dueToday)?.urgency)
        assertEquals(DueUrgency.WITHIN_TWO_DAYS, DueDateUtils.evaluateOrderDue(twoDays)?.urgency)
        assertEquals(DueUrgency.THREE_DAYS, DueDateUtils.evaluateOrderDue(threeDays)?.urgency)
        assertEquals(DueUrgency.UPCOMING, DueDateUtils.evaluateOrderDue(upcoming)?.urgency)
        assertNull(DueDateUtils.evaluateOrderDue(delivered))
        assertNull(DueDateUtils.evaluateOrderDue(refunded))

        val stats = DueDateUtils.computeOrderProgressStats(
            listOf(overdue, dueToday, twoDays, threeDays, upcoming, delivered, refunded)
        )
        assertEquals(6, stats.totalOrders) // Refunded excluded
        assertEquals(1, stats.completedOrders)
        assertEquals(5, stats.pendingOrders)
        assertEquals(2, stats.inCuttingCount)
        assertEquals(2, stats.inStitchingCount)
        assertEquals(1, stats.readyCount)
        assertEquals(listOf("FF-2026-1", "FF-2026-2", "FF-2026-3"), stats.urgentTwoDayOrders.map { it.order.invoiceNo })
        assertEquals(4, stats.nearDueThreeDayOrders.size)
        assertEquals(5, stats.allPendingByDueDate.size)
    }

    @Test
    fun findWeeklyPendingOrders_flagsOldPastDueAndUncollectedReadyOrders() {
        val dayMs = 86_400_000L
        val now = 1_780_000_000_000L
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val pastDue10Days = sampleOrder(
            invoiceNo = "FF-2026-10",
            status = OrderStatus.IN_STITCHING,
            deliveryDate = fmt.format(Date(now - 10 * dayMs)),
            createdAtMillis = now - 15 * dayMs
        )
        val readyOld = sampleOrder(
            invoiceNo = "FF-2026-11",
            status = OrderStatus.READY_FOR_DISPATCH,
            deliveryDate = fmt.format(Date(now + 2 * dayMs)),
            createdAtMillis = now - 9 * dayMs
        )
        val freshOrder = sampleOrder(
            invoiceNo = "FF-2026-12",
            status = OrderStatus.IN_CUTTING,
            deliveryDate = fmt.format(Date(now + 5 * dayMs)),
            createdAtMillis = now - 2 * dayMs
        )

        val reminders = mapOf(
            "FF-2026-10" to WeeklyReminderRecord(lastSentMillis = now - 2 * dayMs, count = 1)
        )
        val pending = DueDateUtils.findWeeklyPendingOrders(
            orders = listOf(pastDue10Days, readyOld, freshOrder),
            reminderMap = reminders,
            nowMillis = now
        )
        assertEquals(2, pending.size)
        assertEquals("FF-2026-10", pending[0].order.invoiceNo)
        assertFalse(pending[0].isWeeklyReminderDue) // Reminded 2 days ago
        assertEquals(1, pending[0].reminderCount)

        assertEquals("FF-2026-11", pending[1].order.invoiceNo)
        assertTrue(pending[1].isReadyUncollected)
        assertTrue(pending[1].isWeeklyReminderDue) // Never reminded
    }

    @Test
    fun bespokeAbayaAndCartModels_holdValidDefaults() {
        val abaya = BespokeAbayaItem(
            modelNumber = "KFF-101",
            price = 750.0,
            workTags = listOf("TT", "Hand Work Only"),
            m = UaeMeasurements(length = "58", sleeve = "29")
        )
        val cart = RetailCartItem(
            productId = "p1",
            modelNumber = "KFF-101",
            name = "Royal Nada Bisht",
            price = 750.0,
            qty = 2
        )
        assertEquals("58", abaya.m.length)
        assertEquals(2, abaya.workTags.size)
        assertEquals(1500.0, cart.price * cart.qty, 0.001)
    }

    private fun sampleOrder(
        invoiceNo: String,
        status: String,
        deliveryDate: String,
        createdAtMillis: Long = System.currentTimeMillis()
    ) = OrderEntity(
        invoiceNo = invoiceNo,
        customerName = "Amina",
        mobile = "+971501234567",
        staff = "Fatima",
        deliveryDate = deliveryDate,
        netTotal = 500.0,
        vat = 25.0,
        grossTotal = 525.0,
        advancePaid = 200.0,
        balanceDue = 325.0,
        status = status,
        dateIso = "2026-01-01T10:00:00Z",
        createdAtMillis = createdAtMillis
    )
}
