package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.CompanyPlan
import com.example.cloud.CompanyStatus
import com.example.cloud.CompanyTenant
import com.example.cloud.DEFAULT_KIFAF_COMPANY_CODE
import com.example.cloud.DEFAULT_KIFAF_COMPANY_ID
import com.example.cloud.SUPER_ADMIN_EMAIL
import com.example.cloud.SuperAdminWebExporter
import com.example.data.AppDatabase
import com.example.data.AtelierRepository
import com.example.data.BespokeAbayaItem
import com.example.data.CloudSyncService
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.ExpenseEntity
import com.example.data.CategoryEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.UaeMeasurements
import com.example.ui.ProductEditorState
import com.example.ui.components.PinLoginScreen
import com.example.ui.modals.ProductEditorDialog
import com.example.ui.modals.ShiftBalanceDialog
import com.example.ui.screens.CompanyActivationScreen
import com.example.ui.screens.CompanyLockedScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PosRegisterScreen
import com.example.ui.theme.KifafCoutureTheme
import com.example.util.CustomerCallLogStore
import com.example.util.HtmlReplicaExporter
import com.example.util.OpeningBalanceSuggestion
import com.example.util.PaymentChannelAnalytics
import com.example.util.ShiftRegisterStore
import com.example.util.WeeklyReminderStore
import com.example.util.WorkTickStore
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to 36 per Robolectric 4.16.1 requirement
class AtelierRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("kifaf_tenant_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kifaf_work_tick_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kifaf_weekly_reminders", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kifaf_customer_call_logs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kifaf_shift_register", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("kifaf_order_adv_pay_modes", Context.MODE_PRIVATE).edit().clear().commit()
    }

    // ==================== COMPOSE UI & CUJ TESTS ====================

    @Test
    fun companyActivationScreen_shopOwnerFlow_enablesAndSubmitsUppercaseCode() {
        var submittedCode: String? = null
        var signOutClicked = false

        composeTestRule.setContent {
            KifafCoutureTheme {
                CompanyActivationScreen(
                    userEmail = "owner@alnoor.ae",
                    userDisplayName = "Al Noor Owner",
                    isSuperAdmin = false,
                    isBusy = false,
                    joinedCompanies = emptyList(),
                    bannerMessages = emptyFlow(),
                    onActivateCode = { submittedCode = it },
                    onSelectCompany = {},
                    onOpenSuperAdmin = {},
                    onQuickEnterKifaf = {},
                    onSignOut = { signOutClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Super Admin controls must stay hidden for regular shop owners
        composeTestRule.onNodeWithTag("open_super_admin_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_enter_kifaf_btn").assertDoesNotExist()

        // Activation button disabled until >= 2 chars entered
        composeTestRule.onNodeWithTag("activate_company_btn").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("license_code_input").performTextInput("alnoor-2026")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("activate_company_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("activate_company_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("ALNOOR-2026", submittedCode)

        composeTestRule.onNodeWithTag("activation_sign_out_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(signOutClicked)
    }

    @Test
    fun companyActivationScreen_superAdminAndJoinedCompanies_navigatesCorrectly() {
        var openedAdmin = false
        var quickEnteredKifaf = false
        var selectedCompany: CompanyTenant? = null

        val kifaf = CompanyTenant(
            id = DEFAULT_KIFAF_COMPANY_ID,
            companyCode = DEFAULT_KIFAF_COMPANY_CODE,
            shopName = "KIFAF COUTURE",
            status = CompanyStatus.ACTIVE,
            plan = CompanyPlan.LIFETIME
        )
        val alNoor = CompanyTenant(
            id = "company_alnoor_1",
            companyCode = "ALNOOR-2026",
            shopName = "Al Noor Abaya",
            status = CompanyStatus.TRIAL,
            plan = CompanyPlan.TRIAL
        )

        composeTestRule.setContent {
            KifafCoutureTheme {
                CompanyActivationScreen(
                    userEmail = SUPER_ADMIN_EMAIL,
                    userDisplayName = "Mubarak",
                    isSuperAdmin = true,
                    isBusy = false,
                    joinedCompanies = listOf(kifaf, alNoor),
                    bannerMessages = emptyFlow(),
                    onActivateCode = {},
                    onSelectCompany = { selectedCompany = it },
                    onOpenSuperAdmin = { openedAdmin = true },
                    onQuickEnterKifaf = { quickEnteredKifaf = true },
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_super_admin_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(openedAdmin)

        composeTestRule.onNodeWithTag("quick_enter_kifaf_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(quickEnteredKifaf)

        composeTestRule.onNodeWithTag("joined_company_ALNOOR-2026")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals("company_alnoor_1", selectedCompany?.id)
    }

    @Test
    fun companyLockedScreen_displaysSuspensionAndAdminRecoveryActions() {
        var reactivated = false
        var switched = false

        val suspended = CompanyTenant(
            id = "company_almas_1",
            companyCode = "ALMAS-2026",
            shopName = "Almas Boutique",
            status = CompanyStatus.SUSPENDED,
            plan = CompanyPlan.MONTHLY
        )

        composeTestRule.setContent {
            KifafCoutureTheme {
                CompanyLockedScreen(
                    company = suspended,
                    isSuperAdmin = true,
                    onReactivateAsAdmin = { reactivated = true },
                    onSwitchCompany = { switched = true },
                    onOpenSuperAdmin = {},
                    onSignOut = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Subscription Locked").assertIsDisplayed()
        composeTestRule.onNodeWithText("Almas Boutique").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reactivate +30 Days (Super Admin)").performClick()
        composeTestRule.waitForIdle()
        assertTrue(reactivated)

        composeTestRule.onNodeWithText("Enter Different License Code").performClick()
        composeTestRule.waitForIdle()
        assertTrue(switched)
    }

    // ==================== MULTI-TENANT DATABASE ISOLATION & REPO ====================

    @Test
    fun bindCompanyTenant_isolatesLocalOrdersAndClearsPreviousWebhook() = runTest {
        val db = AppDatabase.getInstance(context)
        val dao = db.atelierDao()
        val repo = AtelierRepository(context, dao, CloudSyncService())

        // Reset and seed KIFAF data
        dao.clearOrders()
        dao.clearRetailSales()
        dao.clearExpenses()
        dao.clearDeletedBills()
        dao.upsertShopSettings(
            ShopSettingsEntity(
                name = "KIFAF COUTURE",
                webhookUrl = DEFAULT_WEBHOOK_URL,
                nextOrderNumber = 15
            )
        )
        dao.upsertOrder(
            OrderEntity(
                invoiceNo = "FF-2026-14",
                customerName = "Kifaf VIP",
                mobile = "+971500000001",
                staff = "Mubarak",
                deliveryDate = "2026-09-01",
                netTotal = 700.0,
                vat = 35.0,
                grossTotal = 735.0,
                advancePaid = 300.0,
                balanceDue = 435.0,
                status = OrderStatus.IN_CUTTING,
                dateIso = "2026-08-20T10:00:00Z"
            )
        )
        dao.upsertRetailSale(
            RetailSaleEntity(
                receiptNo = "POS-100",
                dateIso = "2026-08-20T11:00:00Z",
                staff = "Fatima",
                paymentMode = "Cash",
                itemsJson = "[]",
                subtotal = 200.0,
                vat = 10.0,
                grossTotal = 210.0
            )
        )
        dao.upsertExpense(
            ExpenseEntity(
                id = "EXP_1",
                title = "Silk Fabric",
                category = "Materials",
                amount = 150.0,
                vatAmount = 7.5,
                paymentMode = "Card",
                dateIso = "2026-08-20"
            )
        )

        // Bind to default KIFAF first
        val kifafTenant = CompanyTenant(
            id = DEFAULT_KIFAF_COMPANY_ID,
            companyCode = DEFAULT_KIFAF_COMPANY_CODE,
            shopName = "KIFAF COUTURE",
            nextOrderNumber = 15
        )
        val firstSwitch = repo.bindCompanyTenant(kifafTenant)
        assertFalse(firstSwitch)
        assertEquals(1, dao.getOrdersOnce().size)

        // Switch to a brand new tenant company without webhook
        val secondTenant = CompanyTenant(
            id = "company_alnoor_22",
            companyCode = "ALNOOR-22",
            shopName = "Al Noor Couture",
            shopNameAr = "النور كوتور",
            phone = "+971559998877",
            webhookUrl = "",
            nextOrderNumber = 1
        )
        val didSwitch = repo.bindCompanyTenant(secondTenant)
        assertTrue(didSwitch)

        // Previous tenant orders, sales, and expenses must be cleared to protect tenant privacy
        assertTrue(dao.getOrdersOnce().isEmpty())
        assertTrue(dao.getRetailSalesOnce().isEmpty())
        assertTrue(dao.getExpensesOnce().isEmpty())

        val updatedSettings = dao.getShopSettings()!!
        assertEquals("Al Noor Couture", updatedSettings.name)
        assertEquals("النور كوتور", updatedSettings.nameAr)
        assertEquals("+971559998877", updatedSettings.phone)
        assertEquals("", updatedSettings.webhookUrl) // Must NOT leak KIFAF webhook
        assertEquals(1, updatedSettings.nextOrderNumber)
    }

    @Test
    fun repositoryJsonSerialization_roundTripsAbayasAndCartItems() {
        val db = AppDatabase.getInstance(context)
        val repo = AtelierRepository(context, db.atelierDao(), CloudSyncService())

        val abayas = listOf(
            BespokeAbayaItem(
                modelNumber = "KFF-104",
                barcode = "890100104",
                fabric = "Silk Velvet",
                price = 820.0,
                assignedTailor = "Master Raheem",
                workTags = listOf("TT", "Front & Back"),
                shawlSadaWork = true,
                m = UaeMeasurements(length = "57", chest = "23", waist = "21")
            )
        )
        val abayasJson = repo.serializeAbayas(abayas)
        val parsedAbayas = repo.parseAbayas(abayasJson)
        assertEquals(1, parsedAbayas.size)
        assertEquals("KFF-104", parsedAbayas[0].modelNumber)
        assertEquals(820.0, parsedAbayas[0].price, 0.001)
        assertEquals("57", parsedAbayas[0].m.length)
        assertTrue(parsedAbayas[0].shawlSadaWork)
        assertEquals(listOf("TT", "Front & Back"), parsedAbayas[0].workTags)

        val cart = listOf(
            RetailCartItem(productId = "rm1", modelNumber = "RM-101", name = "Plain Sada", price = 280.0, qty = 3)
        )
        val cartJson = repo.serializeCartItems(cart)
        val parsedCart = repo.parseCartItems(cartJson)
        assertEquals(1, parsedCart.size)
        assertEquals(3, parsedCart[0].qty)
        assertEquals("RM-101", parsedCart[0].modelNumber)
    }

    // ==================== WEB PORTAL & LOCAL STORES ====================

    @Test
    fun superAdminWebExporter_embedsFirebaseProjectDatabaseAndAdminEmail() {
        val html = SuperAdminWebExporter.buildHtml(context)
        val expectedDbId = context.getString(R.string.firestore_database_id)

        assertTrue(html.startsWith("<!DOCTYPE html>"))
        assertTrue(html.contains("gen-lang-client-0818289865"))
        assertTrue(html.contains(expectedDbId))
        assertTrue(html.contains(SUPER_ADMIN_EMAIL))
        assertTrue(html.contains("companyActivations"))
        assertFalse(html.contains("tr.innerHTML"))
        assertTrue(html.contains("Delete"))
    }

    @Test
    fun htmlReplicaExporter_injectsLiveWorkshopStateIntoAtelierWebsite() = runTest {
        val db = AppDatabase.getInstance(context)
        val dao = db.atelierDao()
        val repo = AtelierRepository(context, dao, CloudSyncService())

        dao.clearOrders()
        dao.upsertShopSettings(
            ShopSettingsEntity(
                name = "KIFAF COUTURE TEST",
                phone = "+971501112233",
                nextOrderNumber = 9
            )
        )
        dao.upsertOrder(
            OrderEntity(
                invoiceNo = "FF-2026-88",
                customerName = "Nadia",
                mobile = "+971509876543",
                staff = "Fatima",
                deliveryDate = "2026-10-01",
                netTotal = 500.0,
                vat = 25.0,
                grossTotal = 525.0,
                advancePaid = 200.0,
                balanceDue = 325.0,
                status = OrderStatus.IN_STITCHING,
                dateIso = "2026-09-20T10:00:00Z"
            )
        )

        val exportedHtml = HtmlReplicaExporter.buildExportHtml(context, dao, repo)
        assertTrue(exportedHtml.contains("<!DOCTYPE html>"))
        assertTrue(exportedHtml.contains("window.__KIFAF_IMPORTED_STATE__"))
        assertTrue(exportedHtml.contains("KIFAF COUTURE TEST"))
        assertTrue(exportedHtml.contains("FF-2026-88"))
    }

    @Test
    fun localUtilityStores_persistCustomTicksRemindersAndCallLogs() {
        val added = WorkTickStore.addOption(context, "Gold Beading")
        assertTrue(added.contains("Gold Beading"))
        val afterRemove = WorkTickStore.removeCustomOption(context, "Gold Beading")
        assertFalse(afterRemove.contains("Gold Beading"))

        val updatedMap = WeeklyReminderStore.recordReminderSent(context, "FF-2026-99", nowMillis = 1_750_000_000_000L)
        assertEquals(1, updatedMap["FF-2026-99"]?.count)

        val (entry, logs) = CustomerCallLogStore.recordCallWithEntry(
            context = context,
            customerName = "Mariam",
            mobile = "+971 50 765 4321",
            invoiceNo = "FF-2026-99",
            calledBy = "Fatima",
            nowMillis = 1_750_000_000_000L
        )
        assertEquals("507654321", entry?.normalizedDigits)
        assertEquals(1, logs.size)
    }

    @Test
    fun repositoryEnsureSeeded_providesNonAbayaReadyMadeCatalogForPos() = runTest {
        val db = AppDatabase.getInstance(context)
        val dao = db.atelierDao()
        val repo = AtelierRepository(context, dao, CloudSyncService())

        dao.clearOrders()
        // Trigger seeding on fresh/existing database and inspect POS-eligible products
        repo.ensureSeeded()

        val categories = dao.getCategoriesOnce()
        val readyCat = categories.firstOrNull { it.id == "cat_readymade" }
        assertEquals("Ready-Made", readyCat?.name)

        val posProducts = dao.getProductsOnce().filter { it.categoryId != "cat_abayas" }
        assertTrue(posProducts.isNotEmpty())
        assertTrue(posProducts.none { it.name.contains("Abaya", ignoreCase = true) })
        assertTrue(posProducts.any { it.categoryId == "cat_readymade" })
        assertTrue(posProducts.any { it.categoryId == "cat_clothing" })
        assertTrue(posProducts.any { it.categoryId == "cat_accessories" })
    }

    @Test
    fun posRegisterScreen_excludesAbayaCategoryAndAbayaProducts() {
        val categories = listOf(
            CategoryEntity("cat_abayas", "Abayas", 0xFF0F172AL),
            CategoryEntity("cat_readymade", "Ready-Made", 0xFF0F766EL),
            CategoryEntity("cat_clothing", "Clothing", 0xFFB45309L),
            CategoryEntity("cat_accessories", "Accessories", 0xFFBE123CL)
        )
        val products = listOf(
            ProductEntity("p1", "KFF-101", "890100101", "Royal Nada Bisht", "Royal Nada", "cat_abayas", 750.0, 340.0, 5.0, 10, true, "", ""),
            ProductEntity("rm1", "RM-101", "890200101", "Ready-Made Maxi Dress", "Soft Crepe", "cat_readymade", 280.0, 120.0, 5.0, 15, true, "", ""),
            ProductEntity("rm2", "RM-102", "890200102", "Ready-Made Linen Co-ord Set", "Emirati Linen", "cat_clothing", 320.0, 140.0, 5.0, 12, true, "", "")
        )
        var addedItemClicked = false

        composeTestRule.setContent {
            KifafCoutureTheme {
                PosRegisterScreen(
                    isExpandedWidth = false,
                    shop = ShopSettingsEntity(),
                    products = products,
                    categories = categories,
                    retailSales = emptyList(),
                    searchQuery = "",
                    selectedCategoryId = "all",
                    cartItems = emptyList(),
                    cartPayMode = "Cash",
                    canManageBills = true,
                    parseSaleItems = { emptyList() },
                    onSearchChange = {},
                    onCategorySelect = {},
                    onAddCategory = {},
                    onAddToCart = {},
                    onChangeCartQty = { _, _ -> },
                    onClearCart = {},
                    onPayModeChange = {},
                    onCheckout = {},
                    onOpenAddModel = { addedItemClicked = true },
                    onOpenBarcodeForProduct = {},
                    onScanBarcodeToCart = { null },
                    onAddModelWithBarcode = {},
                    onViewSaleReceipt = {},
                    onRefundSale = { _, _ -> },
                    onDeleteSale = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Abayas").assertDoesNotExist()
        composeTestRule.onNodeWithTag("product_tile_KFF-101").assertDoesNotExist()
        composeTestRule.onNodeWithTag("product_tile_RM-101").assertIsDisplayed()
        composeTestRule.onNodeWithTag("product_tile_RM-102").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pos_add_readymade_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(addedItemClicked)
    }

    @Test
    fun productEditorDialog_whenReadyMadeOnly_hidesAbayaCategoryAndSketchTools() {
        val categories = listOf(
            CategoryEntity("cat_abayas", "Abayas", 0xFF0F172AL),
            CategoryEntity("cat_readymade", "Ready-Made", 0xFF0F766EL),
            CategoryEntity("cat_clothing", "Clothing", 0xFFB45309L),
            CategoryEntity("cat_accessories", "Accessories", 0xFFBE123CL)
        )
        composeTestRule.setContent {
            KifafCoutureTheme {
                ProductEditorDialog(
                    state = ProductEditorState(
                        isOpen = true,
                        modelNumber = "RM-104",
                        barcode = "890200104",
                        categoryId = "cat_readymade",
                        readyMadeOnly = true
                    ),
                    categories = categories,
                    nextModelNumber = { "RM-105" },
                    nextBarcodeNumber = { "890200105" },
                    onUpdateState = {},
                    onAddCategory = {},
                    onPickPhoto = {},
                    onPickCustomPng = {},
                    onSliderChange = {},
                    onSave = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Ready-Made Item").assertIsDisplayed()
        composeTestRule.onNodeWithTag("product_cat_cat_abayas").assertDoesNotExist()
        composeTestRule.onNodeWithTag("product_cat_cat_readymade").assertIsDisplayed()
        composeTestRule.onNodeWithTag("product_cat_cat_clothing").assertIsDisplayed()
        composeTestRule.onNodeWithTag("product_cat_cat_accessories").assertIsDisplayed()
    }

    @Test
    fun mainActivity_coldLaunchLifecycle_completesWithoutCrashing() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
            .create()
            .start()
            .resume()
            .visible()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        assertFalse(activity.isDestroyed)

        // Ensure background monitor service can also start & stop cleanly without crashing
        val serviceController = org.robolectric.Robolectric.buildService(com.example.sync.WorkshopMonitorService::class.java)
            .create()
            .startCommand(0, 1)
        serviceController.destroy()

        controller.pause().stop().destroy()
    }

    @Test
    fun shiftRegisterStore_tracksOpeningLastClosingAndCompanyIsolation() {
        val companyA = "company_a"
        val companyB = "company_b"

        ShiftRegisterStore.openOrResumeShift(
            context = context,
            companyId = companyA,
            staffId = "s_owner",
            staffName = "Mubarak",
            roleLabel = "Owner",
            openingBalance = 500.0,
            nowMillis = 1_780_000_000_000L
        )
        val openShift = ShiftRegisterStore.getActiveOpenShift(context, companyA, "s_owner")
        assertEquals(500.0, openShift!!.openingBalance, 0.001)
        assertTrue(openShift.isOpen)

        ShiftRegisterStore.closeShift(
            context = context,
            companyId = companyA,
            staffId = "s_owner",
            staffName = "Mubarak",
            roleLabel = "Owner",
            closingBalance = 1250.0,
            expectedCash = 1250.0,
            cashCollected = 850.0,
            cardCollected = 400.0,
            transferCollected = 0.0,
            cashExpenses = 100.0,
            notes = "Evening drawer count",
            nowMillis = 1_780_030_000_000L
        )
        assertEquals(null, ShiftRegisterStore.getActiveOpenShift(context, companyA, "s_owner"))
        val lastClosed = ShiftRegisterStore.getLastClosedShift(context, companyA, "s_owner")
        assertEquals(1250.0, lastClosed!!.closingBalance!!, 0.001)

        val suggestionNextLogin = ShiftRegisterStore.getSuggestedOpeningBalance(context, companyA, "s_owner")
        assertEquals(1250.0, suggestionNextLogin.lastClosingBalance!!, 0.001)
        assertEquals(1250.0, suggestionNextLogin.suggestedOpening, 0.001)

        // Company B must stay completely isolated
        assertTrue(ShiftRegisterStore.getAllShifts(context, companyB).isEmpty())
    }

    @Test
    fun paymentChannelAnalytics_separatesCashAndCardAcrossPosBespokeAndExpenses() {
        val now = 1_780_000_000_000L
        val orders = listOf(
            OrderEntity(
                invoiceNo = "FF-2026-201",
                customerName = "Amina",
                mobile = "+971501112233",
                staff = "Fatima",
                deliveryDate = "2026-09-10",
                netTotal = 700.0,
                vat = 35.0,
                grossTotal = 735.0,
                advancePaid = 735.0,
                finalSettlementPaid = 435.0,
                balanceDue = 0.0,
                status = OrderStatus.DELIVERED,
                deliveredPaymentMethod = "Card (بطاقة)",
                dateIso = "2026-09-01T10:00:00Z",
                createdAtMillis = now + 1000L
            ),
            OrderEntity(
                invoiceNo = "FF-2026-202",
                customerName = "Refunded Client",
                mobile = "+971500000000",
                staff = "Fatima",
                deliveryDate = "2026-09-10",
                netTotal = 500.0,
                vat = 25.0,
                grossTotal = 525.0,
                advancePaid = 200.0,
                balanceDue = 0.0,
                status = OrderStatus.REFUNDED,
                dateIso = "2026-09-01T10:00:00Z",
                createdAtMillis = now + 2000L
            )
        )
        val sales = listOf(
            RetailSaleEntity(
                receiptNo = "POS-1",
                dateIso = "2026-09-01T11:00:00Z",
                staff = "Fatima",
                paymentMode = "Cash",
                itemsJson = "[]",
                subtotal = 200.0,
                vat = 10.0,
                grossTotal = 210.0,
                createdAtMillis = now + 3000L
            ),
            RetailSaleEntity(
                receiptNo = "POS-2",
                dateIso = "2026-09-01T12:00:00Z",
                staff = "Fatima",
                paymentMode = "Card",
                itemsJson = "[]",
                subtotal = 400.0,
                vat = 20.0,
                grossTotal = 420.0,
                createdAtMillis = now + 4000L
            ),
            RetailSaleEntity(
                receiptNo = "POS-3",
                dateIso = "2026-09-01T13:00:00Z",
                staff = "Fatima",
                paymentMode = "Cash",
                itemsJson = "[]",
                subtotal = 100.0,
                vat = 5.0,
                grossTotal = 105.0,
                status = "Refunded",
                createdAtMillis = now + 5000L
            )
        )
        val expenses = listOf(
            ExpenseEntity(
                id = "E1",
                title = "Lace",
                category = "Fabric",
                amount = 50.0,
                vatAmount = 0.0,
                paymentMode = "Cash",
                dateIso = "2026-09-01",
                createdAtMillis = now + 6000L
            ),
            ExpenseEntity(
                id = "E2",
                title = "Electricity",
                category = "Utilities",
                amount = 120.0,
                vatAmount = 0.0,
                paymentMode = "Card",
                dateIso = "2026-09-01",
                createdAtMillis = now + 7000L
            )
        )

        // Advance of FF-2026-201 was 300.0 in Cash; final settlement was 435.0 in Card
        val metrics = PaymentChannelAnalytics.computeShiftMetrics(
            openingBalance = 500.0,
            sinceMillis = now,
            orders = orders,
            retailSales = sales,
            expenses = expenses,
            advanceModeLookup = { "Cash" }
        )
        val b = metrics.paymentBreakdown
        assertEquals(210.0, b.posCash, 0.01)
        assertEquals(420.0, b.posCard, 0.01)
        assertEquals(300.0, b.bespokeCash, 0.01)
        assertEquals(435.0, b.bespokeCard, 0.01)
        assertEquals(510.0, b.totalCashCollected, 0.01)
        assertEquals(855.0, b.totalCardCollected, 0.01)
        assertEquals(50.0, b.expenseCash, 0.01)
        assertEquals(960.0, metrics.expectedCashInDrawer, 0.01)
    }

    @Test
    fun pinLoginScreen_darkTheme_displaysOpeningAndLastClosingBalances() {
        val staff = listOf(StaffEntity("s1", "Mubarak", "Owner", "admin", "1234", "M"))
        val suggestion = OpeningBalanceSuggestion(
            suggestedOpening = 750.0,
            lastClosingBalance = 750.0,
            lastClosedByLabel = "Mubarak • 15 Dec, 10:00 PM",
            activeOpenShift = null
        )

        composeTestRule.setContent {
            KifafCoutureTheme(darkTheme = true) {
                PinLoginScreen(
                    shop = ShopSettingsEntity(),
                    staffList = staff,
                    selectedStaffId = "s1",
                    pinBuffer = "",
                    pinError = null,
                    keepUnlocked = false,
                    openingBalanceInput = "750",
                    balanceSuggestion = suggestion,
                    onOpeningBalanceChange = {},
                    onSelectStaff = {},
                    onDigit = {},
                    onBackspace = {},
                    onClear = {},
                    onSubmit = {},
                    onToggleKeepUnlocked = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_balance_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("LAST CLOSING BALANCE").assertIsDisplayed()
        composeTestRule.onNodeWithText("750.00 AED").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_opening_balance_input").assertIsDisplayed()
    }

    @Test
    fun dashboardAndShiftDialog_darkTheme_displaySeparateCashCardAndShiftControls() {
        val now = System.currentTimeMillis()
        val staff = StaffEntity("s1", "Mubarak", "Owner", "admin", "1234", "M")
        val openShift = ShiftRegisterStore.openOrResumeShift(
            context = context,
            companyId = "default",
            staffId = "s1",
            staffName = "Mubarak",
            roleLabel = "Owner",
            openingBalance = 400.0,
            nowMillis = now - 60_000L
        ).first()
        val sales = listOf(
            RetailSaleEntity(
                receiptNo = "POS-10",
                dateIso = "2026-12-16T09:00:00Z",
                staff = "Mubarak",
                paymentMode = "Cash",
                itemsJson = "[]",
                subtotal = 200.0,
                vat = 10.0,
                grossTotal = 210.0,
                createdAtMillis = now
            ),
            RetailSaleEntity(
                receiptNo = "POS-11",
                dateIso = "2026-12-16T09:05:00Z",
                staff = "Mubarak",
                paymentMode = "Card",
                itemsJson = "[]",
                subtotal = 300.0,
                vat = 15.0,
                grossTotal = 315.0,
                createdAtMillis = now
            )
        )
        val liveMetrics = PaymentChannelAnalytics.computeShiftMetrics(
            openingBalance = openShift.openingBalance,
            sinceMillis = openShift.openedAtMillis,
            orders = emptyList(),
            retailSales = sales,
            expenses = emptyList(),
            advanceModeLookup = { "Cash" }
        )

        composeTestRule.setContent {
            KifafCoutureTheme(darkTheme = true) {
                DashboardScreen(
                    shop = ShopSettingsEntity(),
                    orders = emptyList(),
                    retailSales = sales,
                    expenses = emptyList(),
                    products = emptyList(),
                    staffList = listOf(staff),
                    activeStaff = staff,
                    shiftHistory = listOf(openShift),
                    activeOpenShift = openShift,
                    lastClosedShift = null,
                    parseAbayas = { emptyList() },
                    parseSaleItems = { emptyList() },
                    computeLiveMetricsForShift = { liveMetrics },
                    onAddModel = {},
                    onEditModel = {},
                    onBarcodeModel = {},
                    onAddExpense = { _, _, _, _, _, _ -> },
                    onDeleteExpense = {},
                    onToast = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dash_shift_drawer_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_cash").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_kpi_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dash_cash_card_breakdown").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun shiftBalanceDialog_darkTheme_rendersOpeningAndClosingInputs() {
        val staff = StaffEntity("s1", "Fatima", "Sales", "front_desk", "1111", "F")
        val metrics = PaymentChannelAnalytics.computeShiftMetrics(
            openingBalance = 300.0,
            sinceMillis = 0L,
            orders = emptyList(),
            retailSales = emptyList(),
            expenses = emptyList(),
            advanceModeLookup = { "Cash" }
        )
        var savedOpening: String? = null

        composeTestRule.setContent {
            KifafCoutureTheme(darkTheme = true) {
                ShiftBalanceDialog(
                    activeStaff = staff,
                    openShift = null,
                    lastClosedShift = null,
                    liveMetrics = metrics,
                    onUpdateOpeningBalance = { savedOpening = it },
                    onConfirmCloseShift = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dialog_opening_balance_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_closing_balance_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_save_opening_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("0", savedOpening)
    }
}
