package com.example

import com.example.cloud.CompanyActivation
import com.example.cloud.CompanyPlan
import com.example.cloud.CompanyStatus
import com.example.cloud.CompanyTenant
import com.example.cloud.TenantRepository
import com.example.data.BespokeAbayaItem
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.UaeMeasurements
import com.example.util.DueDateUtils
import com.example.util.DueUrgency
import com.example.util.PaymentChannel
import com.example.util.PaymentChannelAnalytics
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

    // ==================== CASH VS CARD ANALYTICS ====================

    @Test
    fun paymentChannelAnalytics_classifiesAndSeparatesCashCardAndTransfer() {
        assertEquals(PaymentChannel.CASH, PaymentChannelAnalytics.classifyPaymentMode("Cash (نقداً)"))
        assertEquals(PaymentChannel.CARD, PaymentChannelAnalytics.classifyPaymentMode("Card (بطاقة)"))
        assertEquals(PaymentChannel.TRANSFER, PaymentChannelAnalytics.classifyPaymentMode("Bank Transfer"))

        val now = 1_780_000_000_000L
        val orders = listOf(
            OrderEntity(
                invoiceNo = "FF-2026-301",
                customerName = "Hessa",
                mobile = "+971501112233",
                staff = "Mubarak",
                deliveryDate = "2026-10-01",
                netTotal = 700.0,
                vat = 35.0,
                grossTotal = 735.0,
                advancePaid = 735.0,
                finalSettlementPaid = 435.0,
                balanceDue = 0.0,
                status = OrderStatus.DELIVERED,
                deliveredPaymentMethod = "Card (بطاقة)",
                dateIso = "2026-09-15T10:00:00Z",
                createdAtMillis = now + 100L
            )
        )
        val sales = listOf(
            RetailSaleEntity(
                receiptNo = "POS-100",
                dateIso = "2026-09-15T11:00:00Z",
                staff = "Fatima",
                paymentMode = "Cash",
                itemsJson = "[]",
                subtotal = 200.0,
                vat = 10.0,
                grossTotal = 210.0,
                createdAtMillis = now + 200L
            ),
            RetailSaleEntity(
                receiptNo = "POS-101",
                dateIso = "2026-09-15T12:00:00Z",
                staff = "Fatima",
                paymentMode = "Card",
                itemsJson = "[]",
                subtotal = 300.0,
                vat = 15.0,
                grossTotal = 315.0,
                createdAtMillis = now + 300L
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = "EXP-1",
                title = "Packaging",
                category = "Packaging",
                amount = 60.0,
                vatAmount = 0.0,
                paymentMode = "Cash",
                dateIso = "2026-09-15",
                createdAtMillis = now + 400L
            )
        )

        val metrics = PaymentChannelAnalytics.computeShiftMetrics(
            openingBalance = 250.0,
            sinceMillis = now,
            orders = orders,
            retailSales = sales,
            expenses = expenses,
            advanceModeLookup = { "Cash" }
        )
        val b = metrics.paymentBreakdown
        assertEquals(210.0, b.posCash, 0.01)
        assertEquals(315.0, b.posCard, 0.01)
        assertEquals(300.0, b.bespokeCash, 0.01)
        assertEquals(435.0, b.bespokeCard, 0.01)
        assertEquals(510.0, b.totalCashCollected, 0.01)
        assertEquals(750.0, b.totalCardCollected, 0.01)
        assertEquals(450.0, b.netCash, 0.01)
        assertEquals(750.0, b.netCard, 0.01)
        assertEquals(700.0, metrics.expectedCashInDrawer, 0.01) // 250 + 510 - 60
    }

    // ==================== NEW COMPANY ONBOARDING & SHIFT SUGGESTION ====================

    @Test
    fun companyOnboardingValidator_validatesOwnerOptionalStaffAndDuplicatePins() {
        assertNull(
            com.example.ui.components.CompanyOnboardingValidator.validate(
                shopName = "Al Noor Couture",
                ownerName = "Rashid",
                ownerPin = "2468",
                includeSalesman = false,
                salesmanName = "",
                salesmanPin = "",
                includeWorkshopStaff = false,
                workshopName = "",
                workshopPin = "",
                workshopPieceRate = "0",
                openingBalance = "500"
            )
        )
        assertNull(
            com.example.ui.components.CompanyOnboardingValidator.validate(
                shopName = "Al Noor Couture",
                ownerName = "Rashid",
                ownerPin = "2468",
                includeSalesman = true,
                salesmanName = "Amina",
                salesmanPin = "1357",
                includeWorkshopStaff = true,
                workshopName = "Master Kareem",
                workshopPin = "8642",
                workshopPieceRate = "45",
                openingBalance = "0"
            )
        )
        assertNotNull(
            com.example.ui.components.CompanyOnboardingValidator.validate(
                shopName = "  ",
                ownerName = "Rashid",
                ownerPin = "2468",
                includeSalesman = false,
                salesmanName = "",
                salesmanPin = "",
                includeWorkshopStaff = false,
                workshopName = "",
                workshopPin = "",
                workshopPieceRate = "0",
                openingBalance = "0"
            )
        )
        assertNotNull(
            com.example.ui.components.CompanyOnboardingValidator.validate(
                shopName = "Al Noor",
                ownerName = "Rashid",
                ownerPin = "12",
                includeSalesman = false,
                salesmanName = "",
                salesmanPin = "",
                includeWorkshopStaff = false,
                workshopName = "",
                workshopPin = "",
                workshopPieceRate = "0",
                openingBalance = "0"
            )
        )
        assertNotNull(
            com.example.ui.components.CompanyOnboardingValidator.validate(
                shopName = "Al Noor",
                ownerName = "Rashid",
                ownerPin = "1111",
                includeSalesman = true,
                salesmanName = "Amina",
                salesmanPin = "1111",
                includeWorkshopStaff = false,
                workshopName = "",
                workshopPin = "",
                workshopPieceRate = "0",
                openingBalance = "0"
            )
        )
    }

    @Test
    fun computeSuggestedOpeningBalance_prioritizesOpenThenStaffCloseThenShopClose() {
        val empty = com.example.util.ShiftRegisterStore.computeSuggestedOpeningBalance(emptyList(), "s1")
        assertEquals(0.0, empty.suggestedOpening, 0.01)
        assertNull(empty.activeOpenShift)
        assertNull(empty.lastClosingBalance)

        val shopClosed = com.example.util.StaffShiftRecord(
            id = "sh_1",
            companyId = "comp_a",
            staffId = "s2",
            staffName = "Sales",
            roleLabel = "Salesman",
            openedAtMillis = 1000L,
            openedAtDisplay = "10:00",
            openingBalance = 100.0,
            closedAtMillis = 2000L,
            closedAtDisplay = "20:00",
            closingBalance = 640.0,
            isOpen = false
        )
        val fromShopClose = com.example.util.ShiftRegisterStore.computeSuggestedOpeningBalance(listOf(shopClosed), "s1")
        assertEquals(640.0, fromShopClose.suggestedOpening, 0.01)
        assertEquals(640.0, fromShopClose.lastClosingBalance!!, 0.01)
        assertTrue(fromShopClose.lastClosedByLabel.orEmpty().contains("Last drawer"))

        val staffClosed = com.example.util.StaffShiftRecord(
            id = "sh_2",
            companyId = "comp_a",
            staffId = "s1",
            staffName = "Owner",
            roleLabel = "Owner",
            openedAtMillis = 3000L,
            openedAtDisplay = "10:00",
            openingBalance = 640.0,
            closedAtMillis = 4000L,
            closedAtDisplay = "21:00",
            closingBalance = 920.0,
            isOpen = false
        )
        val fromStaffClose = com.example.util.ShiftRegisterStore.computeSuggestedOpeningBalance(
            listOf(shopClosed, staffClosed),
            "s1"
        )
        assertEquals(920.0, fromStaffClose.suggestedOpening, 0.01)
        assertEquals(920.0, fromStaffClose.lastClosingBalance!!, 0.01)
        assertTrue(fromStaffClose.lastClosedByLabel.orEmpty().startsWith("Owner"))

        val openShift = com.example.util.StaffShiftRecord(
            id = "sh_3",
            companyId = "comp_a",
            staffId = "s1",
            staffName = "Owner",
            roleLabel = "Owner",
            openedAtMillis = 5000L,
            openedAtDisplay = "09:00",
            openingBalance = 920.0,
            isOpen = true
        )
        val fromOpen = com.example.util.ShiftRegisterStore.computeSuggestedOpeningBalance(
            listOf(shopClosed, staffClosed, openShift),
            "s1"
        )
        assertNotNull(fromOpen.activeOpenShift)
        assertEquals(920.0, fromOpen.suggestedOpening, 0.01)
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
