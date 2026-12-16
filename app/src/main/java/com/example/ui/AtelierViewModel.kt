package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.CompanyTenant
import com.example.data.AppAccessRecord
import com.example.data.AppDatabase
import com.example.data.AtelierRepository
import com.example.data.AtelierWorkspace
import com.example.data.BespokeAbayaItem
import com.example.data.CategoryEntity
import com.example.data.CloudSyncService
import com.example.data.CustomerCallRecord
import com.example.data.CustomerProfile
import com.example.data.CustomerSummary
import com.example.data.CustomerVipTier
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
import com.example.sync.BackgroundAlertEngine
import com.example.sync.WorkshopMonitorService
import com.example.util.AppAccessLogStore
import com.example.util.AtelierPrintManager
import com.example.util.BackupSummary
import com.example.util.CanvasStroke
import com.example.util.CustomerCallLogStore
import com.example.util.DocPrintTab
import com.example.util.DueDateUtils
import com.example.util.IntercomCallDto
import com.example.util.IntercomManager
import com.example.util.KotNotificationHelper
import com.example.util.OpeningBalanceSuggestion
import com.example.util.OrderAdvancePayModeStore
import com.example.util.PaymentChannelAnalytics
import com.example.util.ShiftLiveMetrics
import com.example.util.ShiftRegisterStore
import com.example.util.SketchAndImageUtils
import com.example.util.SketchGuideType
import com.example.util.SoundAlertHelper
import com.example.util.StaffShiftRecord
import com.example.util.WeeklyReminderRecord
import com.example.util.WeeklyReminderStore
import com.example.util.WorkTickStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

data class AbayaCardDraft(
    val localId: String = "ab_${System.nanoTime()}",
    val item: BespokeAbayaItem = BespokeAbayaItem(),
    val modelSketchStrokes: List<CanvasStroke> = emptyList(),
    val extraChartStrokes: List<CanvasStroke> = emptyList(),
    val shawlChartStrokes: List<CanvasStroke> = emptyList()
)

data class BespokeDraftState(
    val invoiceNo: String = DueDateUtils.formatFfInvoiceNo(1),
    val customerName: String = "",
    val mobile: String = "",
    val staffName: String = "Mubarak",
    val deliveryDate: String = AtelierPrintManager.defaultDueDateIso(10),
    val advancePaidInput: String = "0",
    val advancePayMode: String = "Cash",
    val abayas: List<AbayaCardDraft> = listOf(AbayaCardDraft())
)

data class KotBannerState(
    val invoiceNo: String,
    val customerName: String,
    val pieces: Int
)

data class ProductEditorState(
    val isOpen: Boolean = false,
    val editId: String? = null,
    val modelNumber: String = "",
    val barcode: String = "",
    val name: String = "",
    val categoryId: String = "cat_abayas",
    val readyMadeOnly: Boolean = false,
    val sellPrice: String = "",
    val sellPriceIncludesVat: Boolean = true,
    val buyCost: String = "",
    val buyCostIncludesVat: Boolean = false,
    val stock: String = "10",
    val fabric: String = "",
    val detailLevel: Int = 50,
    val photoBitmap: Bitmap? = null,
    val photoPath: String = "",
    val sketchBitmap: Bitmap? = null,
    val sketchPath: String = ""
)

data class BarcodePrinterState(
    val isOpen: Boolean = false,
    val selectedProductId: String = "",
    val isThermal50x30: Boolean = true,
    val copies: Int = 4,
    val inclVat: Boolean = true
)

data class CloudSyncStatus(
    val isSyncing: Boolean = false,
    val lastMessage: String = "Ready for Google Sheets Sync",
    val lastSyncedAt: String = "",
    val isError: Boolean = false
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repo = AtelierRepository(application, db.atelierDao(), CloudSyncService())

    val shopSettings: StateFlow<ShopSettingsEntity> = repo.shopSettings
        .map { it ?: ShopSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    val staffList: StateFlow<List<StaffEntity>> = repo.staffList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tailors: StateFlow<List<TailorEntity>> = repo.tailors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repo.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repo.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repo.orders
        .map { it.sortedWith(DueDateUtils.orderNewestFirstComparator) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val retailSales: StateFlow<List<RetailSaleEntity>> = repo.retailSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repo.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeStaff: StateFlow<StaffEntity?> = combine(staffList, shopSettings) { list, shop ->
        list.firstOrNull { it.id == shop.activeStaffId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val pendingOrdersCount: StateFlow<Int> = orders
        .map { list -> list.count { it.status != OrderStatus.DELIVERED && it.status != OrderStatus.REFUNDED } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val kotPendingCount: StateFlow<Int> = orders
        .map { list ->
            list.count {
                it.status != OrderStatus.DELIVERED &&
                    it.status != OrderStatus.READY_FOR_DISPATCH &&
                    it.status != OrderStatus.REFUNDED
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val customerSummaries: StateFlow<List<CustomerSummary>> = orders
        .map { list -> buildCustomerSummaries(list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allowedWorkspaces: StateFlow<List<AtelierWorkspace>> = activeStaff
        .map { allowedWorkspacesForRole(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allowedWorkspacesForRole(null))

    val primaryNavTabs: StateFlow<List<AtelierWorkspace>> = activeStaff
        .map { primaryNavTabsForRole(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), primaryNavTabsForRole(null))

    private val _currentWorkspace = MutableStateFlow(AtelierWorkspace.POS)
    val currentWorkspace: StateFlow<AtelierWorkspace> = _currentWorkspace.asStateFlow()

    // PIN Screen State
    private val _isPinOverlayVisible = MutableStateFlow(true)
    val isPinOverlayVisible: StateFlow<Boolean> = _isPinOverlayVisible.asStateFlow()

    private val _pinSelectedStaffId = MutableStateFlow("st1")
    val pinSelectedStaffId: StateFlow<String> = _pinSelectedStaffId.asStateFlow()

    private val _pinBuffer = MutableStateFlow("")
    val pinBuffer: StateFlow<String> = _pinBuffer.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _keepUnlockedSession = MutableStateFlow(true)
    val keepUnlockedSession: StateFlow<Boolean> = _keepUnlockedSession.asStateFlow()

    // POS State
    private val _posSearchQuery = MutableStateFlow("")
    val posSearchQuery: StateFlow<String> = _posSearchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow("all")
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _cartItems = MutableStateFlow<List<RetailCartItem>>(emptyList())
    val cartItems: StateFlow<List<RetailCartItem>> = _cartItems.asStateFlow()

    private val _cartPayMode = MutableStateFlow("Cash")
    val cartPayMode: StateFlow<String> = _cartPayMode.asStateFlow()

    private val _receiptModalSale = MutableStateFlow<Pair<RetailSaleEntity, List<RetailCartItem>>?>(null)
    val receiptModalSale: StateFlow<Pair<RetailSaleEntity, List<RetailCartItem>>?> = _receiptModalSale.asStateFlow()

    // Bespoke Draft State
    private val _bespokeDraft = MutableStateFlow(BespokeDraftState())
    val bespokeDraft: StateFlow<BespokeDraftState> = _bespokeDraft.asStateFlow()

    private val _copySizesSourceIdx = MutableStateFlow<Int?>(null)
    val copySizesSourceIdx: StateFlow<Int?> = _copySizesSourceIdx.asStateFlow()

    // Print Center & Settlement Modals
    private val _docPrintOrder = MutableStateFlow<OrderEntity?>(null)
    val docPrintOrder: StateFlow<OrderEntity?> = _docPrintOrder.asStateFlow()

    private val _docPrintTab = MutableStateFlow(DocPrintTab.ALL)
    val docPrintTab: StateFlow<DocPrintTab> = _docPrintTab.asStateFlow()

    private val _settlementOrder = MutableStateFlow<OrderEntity?>(null)
    val settlementOrder: StateFlow<OrderEntity?> = _settlementOrder.asStateFlow()

    private val _kotBanner = MutableStateFlow<KotBannerState?>(null)
    val kotBanner: StateFlow<KotBannerState?> = _kotBanner.asStateFlow()

    // Product Editor & Barcode Printer
    private val _productEditor = MutableStateFlow(ProductEditorState())
    val productEditor: StateFlow<ProductEditorState> = _productEditor.asStateFlow()

    private val _barcodePrinter = MutableStateFlow(BarcodePrinterState())
    val barcodePrinter: StateFlow<BarcodePrinterState> = _barcodePrinter.asStateFlow()

    // Orders filter
    private val _ordersSearchQuery = MutableStateFlow("")
    val ordersSearchQuery: StateFlow<String> = _ordersSearchQuery.asStateFlow()

    private val _ordersStatusFilter = MutableStateFlow("all")
    val ordersStatusFilter: StateFlow<String> = _ordersStatusFilter.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _cloudSyncStatus = MutableStateFlow(CloudSyncStatus())
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    // Intercom State
    private val _intercomCalls = MutableStateFlow(IntercomManager.loadCalls(application))
    val intercomCalls: StateFlow<List<IntercomCallDto>> = _intercomCalls.asStateFlow()

    private val _unreadIntercomCount = MutableStateFlow(0)
    val unreadIntercomCount: StateFlow<Int> = _unreadIntercomCount.asStateFlow()

    private val _intercomBanner = MutableStateFlow<IntercomCallDto?>(null)
    val intercomBanner: StateFlow<IntercomCallDto?> = _intercomBanner.asStateFlow()

    private val _isIntercomOpen = MutableStateFlow(false)
    val isIntercomOpen: StateFlow<Boolean> = _isIntercomOpen.asStateFlow()

    private val _staffPhones = MutableStateFlow(IntercomManager.loadPhones(application))
    val staffPhones: StateFlow<Map<String, String>> = _staffPhones.asStateFlow()

    private val _playingIntercomId = MutableStateFlow<String?>(null)
    val playingIntercomId: StateFlow<String?> = _playingIntercomId.asStateFlow()

    private val _weeklyReminders = MutableStateFlow(WeeklyReminderStore.getMap(application))
    val weeklyReminders: StateFlow<Map<String, WeeklyReminderRecord>> = _weeklyReminders.asStateFlow()

    private val _workTickOptions = MutableStateFlow(WorkTickStore.getAllOptions(application))
    val workTickOptions: StateFlow<List<String>> = _workTickOptions.asStateFlow()

    private val _customerCallLogs = MutableStateFlow(CustomerCallLogStore.getAllCalls(application))
    val customerCallLogs: StateFlow<List<CustomerCallRecord>> = _customerCallLogs.asStateFlow()

    private val _appAccessLogs = MutableStateFlow(AppAccessLogStore.getAllLogs(application))
    val appAccessLogs: StateFlow<List<AppAccessRecord>> = _appAccessLogs.asStateFlow()

    private fun currentShiftCompanyKey(): String {
        return boundCompanyId.ifBlank {
            getApplication<Application>()
                .getSharedPreferences("kifaf_tenant_prefs", android.content.Context.MODE_PRIVATE)
                .getString("bound_company_id", "")
                .orEmpty()
                .ifBlank { "default" }
        }
    }

    private fun formatShiftInputAmount(amount: Double): String {
        return if (amount == amount.toLong().toDouble()) {
            amount.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", amount)
        }
    }

    private val _shiftHistory = MutableStateFlow(
        ShiftRegisterStore.getAllShifts(application, currentShiftCompanyKey())
    )
    val shiftHistory: StateFlow<List<StaffShiftRecord>> = _shiftHistory.asStateFlow()

    val activeStaffOpenShift: StateFlow<StaffShiftRecord?> = combine(activeStaff, _shiftHistory) { staff, shifts ->
        val sid = staff?.id ?: return@combine null
        shifts.firstOrNull { it.staffId == sid && it.isOpen }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeStaffLastClosedShift: StateFlow<StaffShiftRecord?> = combine(activeStaff, _shiftHistory) { staff, shifts ->
        val sid = staff?.id ?: return@combine null
        shifts
            .filter { it.staffId == sid && !it.isOpen && it.closingBalance != null }
            .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }
            ?: shifts
                .filter { !it.isOpen && it.closingBalance != null }
                .maxByOrNull { it.closedAtMillis ?: it.openedAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _pinOpeningBalanceInput = MutableStateFlow(
        formatShiftInputAmount(
            ShiftRegisterStore.getSuggestedOpeningBalance(
                application,
                currentShiftCompanyKey(),
                "st1"
            ).suggestedOpening
        )
    )
    val pinOpeningBalanceInput: StateFlow<String> = _pinOpeningBalanceInput.asStateFlow()

    private val _isShiftClosingDialogOpen = MutableStateFlow(false)
    val isShiftClosingDialogOpen: StateFlow<Boolean> = _isShiftClosingDialogOpen.asStateFlow()

    private val themePrefs = application.getSharedPreferences("kifaf_theme_prefs", android.content.Context.MODE_PRIVATE)
    private val _isDarkTheme = MutableStateFlow(themePrefs.getBoolean("is_dark_theme", false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun setDarkTheme(dark: Boolean) {
        _isDarkTheme.value = dark
        themePrefs.edit().putBoolean("is_dark_theme", dark).apply()
    }

    fun toggleTheme() {
        setDarkTheme(!_isDarkTheme.value)
    }

    private val _bgMonitorEnabled = MutableStateFlow(BackgroundAlertEngine.isMonitorEnabled(application))
    val bgMonitorEnabled: StateFlow<Boolean> = _bgMonitorEnabled.asStateFlow()

    fun setBgMonitorEnabled(enabled: Boolean) {
        _bgMonitorEnabled.value = enabled
        val ctx = getApplication<Application>()
        BackgroundAlertEngine.setMonitorEnabled(ctx, enabled)
        if (enabled) {
            WorkshopMonitorService.startIfEnabled(ctx, allowForegroundService = true)
            emitToast("Lock-Screen & Closed-App Alerts Enabled")
        } else {
            WorkshopMonitorService.stop(ctx)
            emitToast("Background Lock-Screen Alerts Paused")
        }
    }

    @Volatile
    private var isSyncingCloud = false
    private var hasCompletedInitialSync = false
    private var pollTickCount = 0
    private var boundCompanyId: String = ""
    var onShopSettingsSavedToCloud: ((companyId: String, name: String, nameAr: String, trn: String, phone: String, address: String, webhookUrl: String, nextOrderNumber: Int) -> Unit)? = null
    var onOrderSyncedToCloud: ((order: OrderEntity, pieces: Int, modelsSummary: String) -> Unit)? = null
    private val alertedDueInvoiceIds = mutableSetOf<String>()
    private val seenIntercomIds = java.util.Collections.synchronizedSet(
        IntercomManager.loadCalls(application).map { it.id }.toMutableSet()
    )
    private val localSentIntercomIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun bindCompanyTenant(company: CompanyTenant) {
        viewModelScope.launch {
            repo.ensureSeeded()
            val switched = repo.bindCompanyTenant(company)
            boundCompanyId = company.id
            _shiftHistory.value = ShiftRegisterStore.getAllShifts(getApplication(), currentShiftCompanyKey())
            refreshPinOpeningBalanceSuggestion(_pinSelectedStaffId.value)
            if (switched) {
                hasCompletedInitialSync = false
                _docPrintOrder.value = null
                _settlementOrder.value = null
                _receiptModalSale.value = null
                _cloudSyncStatus.value = CloudSyncStatus(
                    isSyncing = false,
                    lastMessage = "Workspace synced for ${company.shopName}"
                )
            }
            resetBespokeDraft(overrideNextNumber = company.nextOrderNumber.toInt().coerceAtLeast(1))
            syncCloudOrdersInternal(isManual = false, pushLocalBackup = false)
        }
    }

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            resetBespokeDraft()
            syncCloudOrdersInternal(isManual = false, pushLocalBackup = true)
            while (isActive) {
                delay(5_000L)
                pollTickCount++
                syncCloudOrdersInternal(
                    isManual = false,
                    pushLocalBackup = (pollTickCount % 12 == 0)
                )
            }
        }
        viewModelScope.launch {
            combine(shopSettings, orders) { settings, orderList ->
                DueDateUtils.formatFfInvoiceNo(computeNextOrderNumber(settings.nextOrderNumber, orderList))
            }.collect { nextInv ->
                _bespokeDraft.update { d ->
                    if (d.customerName.isBlank() && d.mobile.isBlank() && d.invoiceNo != nextInv) {
                        d.copy(invoiceNo = nextInv)
                    } else d
                }
            }
        }
        viewModelScope.launch {
            orders.collect { list ->
                val urgent = DueDateUtils.computeOrderProgressStats(list).urgentTwoDayOrders
                var newlyNotified = 0
                urgent.forEach { info ->
                    val key = "${info.order.invoiceNo}_${info.daysRemaining}"
                    if (alertedDueInvoiceIds.add(key) &&
                        BackgroundAlertEngine.markDueNotifiedToday(getApplication(), info.order.invoiceNo, info.daysRemaining)
                    ) {
                        KotNotificationHelper.showDueDateNotification(getApplication(), info)
                        newlyNotified++
                    }
                }
                if (newlyNotified > 0 && urgent.isNotEmpty()) {
                    val first = urgent.first()
                    emitToast("Due Date Alert: #${first.order.invoiceNo} (${first.order.customerName}) — ${first.badgeText}")
                }
            }
        }
    }

    private fun computeNextOrderNumber(baseNext: Int, existingOrders: List<OrderEntity>): Int {
        val used = existingOrders.map { it.invoiceNo.trim().uppercase() }.toSet()
        var candidate = baseNext.coerceAtLeast(1)
        while (DueDateUtils.formatFfInvoiceNo(candidate).uppercase() in used && candidate < 10_000_000) {
            candidate++
        }
        return candidate
    }

    fun markWeeklyReminderSent(invoiceNo: String) {
        _weeklyReminders.value = WeeklyReminderStore.recordReminderSent(getApplication(), invoiceNo)
        emitToast("Weekly reminder recorded for #$invoiceNo")
    }

    fun emitToast(msg: String) {
        _toastMessages.tryEmit(msg)
    }

    fun addWorkTickOption(rawOption: String) {
        val clean = rawOption.trim()
        if (clean.isEmpty()) {
            emitToast("Enter a work tick label")
            return
        }
        _workTickOptions.value = WorkTickStore.addOption(getApplication(), clean)
        emitToast("Work option \"$clean\" added")
    }

    fun removeCustomWorkTickOption(option: String) {
        _workTickOptions.value = WorkTickStore.removeCustomOption(getApplication(), option)
        emitToast("Removed \"$option\"")
    }

    fun recordCustomerCall(customerName: String, mobile: String, invoiceNo: String = "") {
        val staffName = activeStaff.value?.name ?: "Staff"
        val (entry, updated) = CustomerCallLogStore.recordCallWithEntry(
            context = getApplication(),
            customerName = customerName,
            mobile = mobile,
            invoiceNo = invoiceNo,
            calledBy = staffName
        )
        _customerCallLogs.value = updated
        if (entry != null) {
            viewModelScope.launch {
                repo.pushCustomerCall(shopSettings.value.webhookUrl, entry)
            }
        }
    }

    fun addCategory(rawName: String, selectInPos: Boolean = false, selectInEditor: Boolean = false) {
        val clean = rawName.trim()
        if (clean.isEmpty()) {
            emitToast("Enter category name")
            return
        }
        val existing = categories.value.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (existing != null) {
            if (selectInPos && existing.id != "cat_abayas") _selectedCategoryId.value = existing.id
            if (selectInEditor) _productEditor.update { it.copy(categoryId = existing.id) }
            emitToast("Category \"${existing.name}\" selected")
            return
        }
        val palette = listOf(0xFF0F766EL, 0xFF7C3AEDL, 0xFFB45309L, 0xFF0369A1L, 0xFFBE123CL, 0xFF047857L)
        val newCat = CategoryEntity(
            id = "cat_${System.currentTimeMillis()}",
            name = clean,
            colorHex = palette[categories.value.size % palette.size]
        )
        viewModelScope.launch {
            repo.saveCategory(newCat)
            if (selectInPos) _selectedCategoryId.value = newCat.id
            if (selectInEditor) {
                _productEditor.update { st ->
                    val next = st.copy(categoryId = newCat.id)
                    if (next.categoryId != "cat_abayas") next.copy(sketchBitmap = null, sketchPath = "") else next
                }
            }
            emitToast("Category \"$clean\" added!")
        }
    }

    fun deleteCategory(id: String) {
        if (id == "cat_abayas" || id == "cat_readymade" || id == "cat_clothing" || id == "cat_accessories") {
            emitToast("Default categories cannot be deleted")
            return
        }
        viewModelScope.launch {
            repo.deleteCategory(id)
            if (_selectedCategoryId.value == id) _selectedCategoryId.value = "all"
            emitToast("Category removed")
        }
    }

    fun addTailor(rawName: String, rateInput: String) {
        val clean = rawName.trim()
        val rate = rateInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 45.0
        if (clean.isEmpty()) {
            emitToast("Enter tailor name")
            return
        }
        viewModelScope.launch {
            repo.saveTailor(TailorEntity(id = "t_${System.currentTimeMillis()}", name = clean, rate = rate))
            emitToast("Tailor $clean added!")
        }
    }

    fun deleteTailor(id: String) {
        viewModelScope.launch {
            repo.deleteTailor(id)
            emitToast("Tailor removed")
        }
    }

    private fun allowedWorkspacesForRole(role: String?): List<AtelierWorkspace> = when (role) {
        "admin" -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT,
            AtelierWorkspace.DASHBOARD,
            AtelierWorkspace.SETTINGS
        )
        "cutting_master", "tailor" -> listOf(AtelierWorkspace.KOT)
        else -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT
        )
    }

    private fun primaryNavTabsForRole(role: String?): List<AtelierWorkspace> = when (role) {
        "admin" -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT,
            AtelierWorkspace.DASHBOARD
        )
        "cutting_master", "tailor" -> listOf(AtelierWorkspace.KOT)
        else -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT
        )
    }

    fun navigateTo(workspace: AtelierWorkspace) {
        val allowed = allowedWorkspacesForRole(activeStaff.value?.role)
        val target = if (workspace in allowed) {
            workspace
        } else {
            emitToast("Access restricted for ${activeStaff.value?.roleLabel ?: "Staff"}")
            allowed.first()
        }
        _currentWorkspace.value = target
        if (target == AtelierWorkspace.KOT || target == AtelierWorkspace.ORDERS) {
            viewModelScope.launch { syncCloudOrdersInternal(isManual = false) }
        }
    }

    // ==================== PIN AUTH & ACCOUNT SHIFT BALANCES ====================
    private fun refreshPinOpeningBalanceSuggestion(staffId: String) {
        val suggestion = ShiftRegisterStore.getSuggestedOpeningBalance(
            context = getApplication(),
            companyId = currentShiftCompanyKey(),
            staffId = staffId
        )
        _pinOpeningBalanceInput.value = formatShiftInputAmount(suggestion.suggestedOpening)
    }

    fun getPinStaffBalanceSuggestion(staffId: String): OpeningBalanceSuggestion {
        return ShiftRegisterStore.getSuggestedOpeningBalance(
            context = getApplication(),
            companyId = currentShiftCompanyKey(),
            staffId = staffId
        )
    }

    fun updatePinOpeningBalanceInput(input: String) {
        _pinOpeningBalanceInput.value = input
    }

    fun getOrderAdvancePayMode(invoiceNo: String): String {
        return OrderAdvancePayModeStore.getMode(getApplication(), currentShiftCompanyKey(), invoiceNo)
    }

    fun computeLiveMetricsForShift(shift: StaffShiftRecord?): ShiftLiveMetrics {
        val opening = shift?.openingBalance ?: 0.0
        val since = shift?.openedAtMillis ?: 0L
        return PaymentChannelAnalytics.computeShiftMetrics(
            openingBalance = opening,
            sinceMillis = since,
            orders = orders.value,
            retailSales = retailSales.value,
            expenses = expenses.value,
            advanceModeLookup = { inv -> getOrderAdvancePayMode(inv) }
        )
    }

    fun openShiftClosingDialog() {
        _isShiftClosingDialogOpen.value = true
    }

    fun closeShiftClosingDialog() {
        _isShiftClosingDialogOpen.value = false
    }

    fun updateActiveStaffOpeningBalance(openingInput: String) {
        val staff = activeStaff.value ?: return
        val amount = openingInput.toDoubleOrNull()?.coerceAtLeast(0.0)
        if (amount == null) {
            emitToast("Enter a valid Opening Balance amount")
            return
        }
        _shiftHistory.value = ShiftRegisterStore.updateOpenShiftOpeningBalance(
            context = getApplication(),
            companyId = currentShiftCompanyKey(),
            staffId = staff.id,
            staffName = staff.name,
            roleLabel = staff.roleLabel,
            newOpeningBalance = amount
        )
        emitToast("Opening Balance updated to ${AtelierPrintManager.formatMoney(amount)}")
    }

    fun confirmCloseShift(
        closingBalanceInput: String,
        notes: String = "",
        lockAccountAfterClose: Boolean = false
    ) {
        val staff = activeStaff.value ?: return
        val closingBal = closingBalanceInput.toDoubleOrNull()?.coerceAtLeast(0.0)
        if (closingBal == null) {
            emitToast("Enter a valid Closing Balance amount")
            return
        }
        val currentOpen = activeStaffOpenShift.value
        val metrics = computeLiveMetricsForShift(currentOpen)
        _shiftHistory.value = ShiftRegisterStore.closeShift(
            context = getApplication(),
            companyId = currentShiftCompanyKey(),
            staffId = staff.id,
            staffName = staff.name,
            roleLabel = staff.roleLabel,
            closingBalance = closingBal,
            expectedCash = metrics.expectedCashInDrawer,
            cashCollected = metrics.paymentBreakdown.totalCashCollected,
            cardCollected = metrics.paymentBreakdown.totalCardCollected,
            transferCollected = metrics.paymentBreakdown.totalTransferCollected,
            cashExpenses = metrics.paymentBreakdown.expenseCash,
            notes = notes
        )
        _isShiftClosingDialogOpen.value = false
        emitToast("Shift closed for ${staff.name} • Closing Balance ${AtelierPrintManager.formatMoney(closingBal)}")
        if (lockAccountAfterClose) {
            openSwitchStaffOverlay()
        }
    }

    fun openSwitchStaffOverlay() {
        val staffId = activeStaff.value?.id ?: "st1"
        _pinBuffer.value = ""
        _pinError.value = null
        _pinSelectedStaffId.value = staffId
        _shiftHistory.value = ShiftRegisterStore.getAllShifts(getApplication(), currentShiftCompanyKey())
        refreshPinOpeningBalanceSuggestion(staffId)
        _isPinOverlayVisible.value = true
    }

    fun selectPinStaff(staffId: String) {
        _pinSelectedStaffId.value = staffId
        _pinBuffer.value = ""
        _pinError.value = null
        refreshPinOpeningBalanceSuggestion(staffId)
    }

    fun setKeepUnlocked(keep: Boolean) {
        _keepUnlockedSession.value = keep
    }

    fun onPinDigit(digit: Char) {
        if (_pinBuffer.value.length >= 4 || !digit.isDigit()) return
        val next = _pinBuffer.value + digit
        _pinBuffer.value = next
        _pinError.value = null
        if (next.length == 4) {
            submitPin()
        }
    }

    fun onPinBackspace() {
        if (_pinBuffer.value.isNotEmpty()) {
            _pinBuffer.value = _pinBuffer.value.dropLast(1)
            _pinError.value = null
        }
    }

    fun onPinClear() {
        _pinBuffer.value = ""
        _pinError.value = null
    }

    fun submitPin() {
        val code = _pinBuffer.value
        if (code.length < 4) {
            _pinError.value = "Enter all 4 digits."
            return
        }
        val list = staffList.value
        val matched = list.firstOrNull { it.id == _pinSelectedStaffId.value && it.pin == code }
            ?: list.firstOrNull { it.pin == code }
        if (matched == null) {
            _pinError.value = "Incorrect PIN. Please try again."
            _pinBuffer.value = ""
            return
        }
        val requestedOpening = _pinOpeningBalanceInput.value.toDoubleOrNull()?.coerceAtLeast(0.0)
            ?: ShiftRegisterStore.getSuggestedOpeningBalance(
                getApplication(),
                currentShiftCompanyKey(),
                matched.id
            ).suggestedOpening
        viewModelScope.launch {
            repo.setActiveStaff(matched.id)
            _pinSelectedStaffId.value = matched.id
            _pinBuffer.value = ""
            _pinError.value = null
            _isPinOverlayVisible.value = false
            _currentWorkspace.value = allowedWorkspacesForRole(matched.role).first()
            _shiftHistory.value = ShiftRegisterStore.openOrResumeShift(
                context = getApplication(),
                companyId = currentShiftCompanyKey(),
                staffId = matched.id,
                staffName = matched.name,
                roleLabel = matched.roleLabel,
                openingBalance = requestedOpening
            )
            val (accessRec, updatedAccessLogs) = AppAccessLogStore.recordOpen(
                context = getApplication(),
                staffName = matched.name,
                roleLabel = matched.roleLabel
            )
            _appAccessLogs.value = updatedAccessLogs
            emitToast("Welcome, ${matched.name}! Opening: ${AtelierPrintManager.formatMoney(requestedOpening)}")
            launch { repo.pushAppOpened(shopSettings.value.webhookUrl, accessRec) }
            syncCloudOrdersInternal(isManual = false)
        }
    }

    // ==================== POS REGISTER ====================
    fun updatePosSearch(q: String) {
        _posSearchQuery.value = q
    }

    fun selectCategory(id: String) {
        _selectedCategoryId.value = if (id == "cat_abayas") "all" else id
    }

    fun addToCart(product: ProductEntity) {
        if (product.categoryId == "cat_abayas") {
            emitToast("Bespoke Abaya models are for Custom Orders only — POS sells Ready-Made only")
            return
        }
        val inclPrice = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
        _cartItems.update { list ->
            val idx = list.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                list.toMutableList().apply {
                    val existing = this[idx]
                    this[idx] = existing.copy(qty = existing.qty + 1)
                }
            } else {
                list + RetailCartItem(
                    productId = product.id,
                    modelNumber = product.modelNumber,
                    name = product.name,
                    price = inclPrice,
                    qty = 1
                )
            }
        }
    }

    fun scanBarcodeToCart(rawCode: String): ProductEntity? {
        val clean = rawCode.trim()
        if (clean.isEmpty()) return null
        val sanitizedQuery = clean.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' }
        val activeProducts = products.value.filter { it.active }
        val matchedReadyMade = activeProducts.firstOrNull { p ->
            if (p.categoryId == "cat_abayas") return@firstOrNull false
            val bc = p.barcode.trim()
            val mod = p.modelNumber.trim()
            bc.equals(clean, ignoreCase = true) ||
                mod.equals(clean, ignoreCase = true) ||
                (bc.isNotEmpty() && sanitizedQuery.isNotEmpty() &&
                    bc.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' } == sanitizedQuery)
        }
        if (matchedReadyMade != null) {
            addToCart(matchedReadyMade)
            SoundAlertHelper.playScanBeep()
            emitToast("Scanned: ${matchedReadyMade.modelNumber} • ${matchedReadyMade.name}")
            return matchedReadyMade
        }
        val matchedBespoke = activeProducts.firstOrNull { p ->
            if (p.categoryId != "cat_abayas") return@firstOrNull false
            val bc = p.barcode.trim()
            val mod = p.modelNumber.trim()
            bc.equals(clean, ignoreCase = true) ||
                mod.equals(clean, ignoreCase = true) ||
                (bc.isNotEmpty() && sanitizedQuery.isNotEmpty() &&
                    bc.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' } == sanitizedQuery)
        }
        if (matchedBespoke != null) {
            emitToast("Model ${matchedBespoke.modelNumber} is a Bespoke tailoring model (POS sells Ready-Made only)")
        }
        return null
    }

    fun changeCartQty(productId: String, delta: Int) {
        _cartItems.update { list ->
            list.mapNotNull { item ->
                if (item.productId != productId) item
                else {
                    val newQty = item.qty + delta
                    if (newQty <= 0) null else item.copy(qty = newQty)
                }
            }
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun setCartPayMode(mode: String) {
        _cartPayMode.value = mode
    }

    fun checkoutRetailCart() {
        val items = _cartItems.value
        if (items.isEmpty()) {
            emitToast("Add an item to cart first")
            return
        }
        val gross = kotlin.math.round(items.sumOf { it.price * it.qty } * 100.0) / 100.0
        val subtotal = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
        val vat = kotlin.math.round((gross - subtotal) * 100.0) / 100.0
        val sale = RetailSaleEntity(
            receiptNo = "POS-${Random.nextInt(1000, 9999)}",
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            createdAtMillis = System.currentTimeMillis(),
            staff = activeStaff.value?.name ?: "Staff",
            paymentMode = _cartPayMode.value,
            itemsJson = repo.serializeCartItems(items),
            subtotal = subtotal,
            vat = vat,
            grossTotal = gross
        )
        viewModelScope.launch {
            val cloudRes = repo.recordRetailSale(sale, items, shopSettings.value.webhookUrl)
            _cartItems.value = emptyList()
            _receiptModalSale.value = sale to items
            if (cloudRes.isSuccess) {
                emitToast("Sale ${sale.receiptNo} saved & backed up!")
            } else {
                emitToast("Sale ${sale.receiptNo} saved locally (cloud backup queued)")
            }
        }
    }

    fun closePosReceiptModal() {
        _receiptModalSale.value = null
    }

    fun openPosSaleReceipt(sale: RetailSaleEntity) {
        _receiptModalSale.value = sale to parseSaleItems(sale)
    }

    fun refundRetailSale(sale: RetailSaleEntity, reason: String) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can process refunds")
            return
        }
        viewModelScope.launch {
            val (updated, cloudRes) = repo.refundRetailSale(
                sale = sale,
                reason = reason,
                refundedDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            if (_receiptModalSale.value?.first?.receiptNo == sale.receiptNo) {
                _receiptModalSale.value = updated to parseSaleItems(updated)
            }
            if (cloudRes.isSuccess) {
                emitToast("Bill ${sale.receiptNo} refunded, stock restored & synced!")
            } else {
                emitToast("Bill ${sale.receiptNo} refunded locally (cloud sync queued)")
            }
        }
    }

    fun deleteRetailSale(sale: RetailSaleEntity) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete bills")
            return
        }
        viewModelScope.launch {
            repo.deleteRetailSale(sale, shopSettings.value.webhookUrl)
            if (_receiptModalSale.value?.first?.receiptNo == sale.receiptNo) {
                _receiptModalSale.value = null
            }
            emitToast("Bill ${sale.receiptNo} deleted!")
        }
    }

    // ==================== BESPOKE ORDER WORKSPACE ====================
    fun parseOrderAbayas(order: OrderEntity): List<BespokeAbayaItem> = repo.parseAbayas(order.abayasJson)
    fun parseSaleItems(sale: RetailSaleEntity): List<RetailCartItem> = repo.parseCartItems(sale.itemsJson)

    fun resetBespokeDraft(overrideNextNumber: Int? = null) {
        val tailorList = tailors.value
        val ptr = shopSettings.value.tailorPointer
        val firstTailor = if (tailorList.isNotEmpty()) {
            tailorList[ptr % tailorList.size]
        } else {
            TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0)
        }
        val nextInv = DueDateUtils.formatFfInvoiceNo(
            computeNextOrderNumber(
                overrideNextNumber ?: shopSettings.value.nextOrderNumber,
                orders.value
            )
        )
        _bespokeDraft.value = BespokeDraftState(
            invoiceNo = nextInv,
            staffName = activeStaff.value?.name ?: "Mubarak",
            deliveryDate = AtelierPrintManager.defaultDueDateIso(10),
            abayas = listOf(
                AbayaCardDraft(
                    item = BespokeAbayaItem(
                        modelNumber = "KFF-101",
                        barcode = "890100101",
                        assignedTailor = firstTailor.name,
                        tailorPieceRate = firstTailor.rate
                    )
                )
            )
        )
    }

    fun updateBespokeMeta(
        customerName: String? = null,
        mobile: String? = null,
        staffName: String? = null,
        deliveryDate: String? = null,
        advancePaidInput: String? = null,
        advancePayMode: String? = null
    ) {
        _bespokeDraft.update { d ->
            d.copy(
                customerName = customerName ?: d.customerName,
                mobile = mobile ?: d.mobile,
                staffName = staffName ?: d.staffName,
                deliveryDate = deliveryDate ?: d.deliveryDate,
                advancePaidInput = advancePaidInput ?: d.advancePaidInput,
                advancePayMode = advancePayMode ?: d.advancePayMode
            )
        }
    }

    private fun normalizePhoneKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        val trimmed = when {
            digits.startsWith("00971") -> digits.drop(5)
            digits.startsWith("971") && digits.length >= 11 -> digits.drop(3)
            digits.startsWith("0") && digits.length >= 10 -> digits.drop(1)
            else -> digits
        }
        return if (trimmed.length >= 9) trimmed.takeLast(9) else trimmed
    }

    private fun computeVipTier(orderCount: Int, totalSpend: Double): CustomerVipTier {
        return when {
            totalSpend >= 3000.0 || orderCount >= 5 -> CustomerVipTier.GOLD_VIP
            totalSpend >= 1500.0 || orderCount >= 2 -> CustomerVipTier.VIP
            else -> CustomerVipTier.REGULAR
        }
    }

    private fun buildCustomerSummaries(orderList: List<OrderEntity>): List<CustomerSummary> {
        val grouped = linkedMapOf<String, MutableList<OrderEntity>>()
        orderList.forEach { o ->
            val phoneKey = normalizePhoneKey(o.mobile)
            val key = if (phoneKey.isNotEmpty()) "p:$phoneKey" else "n:${o.customerName.trim().lowercase()}"
            grouped.getOrPut(key) { mutableListOf() }.add(o)
        }
        return grouped.entries.map { (key, list) ->
            val sorted = list.sortedWith(DueDateUtils.orderNewestFirstComparator)
            val activeOrders = sorted.filter { it.status != OrderStatus.REFUNDED }
            val latest = activeOrders.firstOrNull() ?: sorted.first()
            val latestAbaya = parseOrderAbayas(latest).firstOrNull()
            val orderCount = activeOrders.size
            val totalSpend = activeOrders.sumOf { it.grossTotal }
            val totalPaid = activeOrders.sumOf { it.advancePaid }
            val totalBalance = activeOrders.sumOf { it.balanceDue }
            CustomerSummary(
                key = key,
                name = latest.customerName,
                mobile = latest.mobile,
                normalizedDigits = latest.mobile.filter { it.isDigit() },
                orderCount = orderCount,
                totalSpend = totalSpend,
                totalPaid = totalPaid,
                totalBalanceDue = totalBalance,
                readyCount = activeOrders.count { it.status == OrderStatus.READY_FOR_DISPATCH },
                inProgressCount = activeOrders.count { it.status == OrderStatus.IN_CUTTING || it.status == OrderStatus.IN_STITCHING },
                deliveredCount = activeOrders.count { it.status == OrderStatus.DELIVERED },
                lastInvoiceNo = latest.invoiceNo,
                lastOrderDateIso = latest.dateIso,
                lastMeasurements = latestAbaya?.m ?: UaeMeasurements(),
                lastSheilaLength = latestAbaya?.sheilaLength ?: "2.5m",
                lastSheilaWidth = latestAbaya?.sheilaWidth ?: "24\"",
                vipTier = computeVipTier(orderCount, totalSpend),
                orders = sorted
            )
        }.sortedByDescending { it.totalSpend }
    }

    fun isLoyalCustomer(name: String, phone: String): Boolean {
        val cp = normalizePhoneKey(phone)
        val cn = name.trim().lowercase()
        if (cp.isEmpty() && cn.isEmpty()) return false
        val matched = customerSummaries.value.firstOrNull { c ->
            val cPhone = normalizePhoneKey(c.mobile)
            (cp.isNotEmpty() && cPhone.isNotEmpty() && (cPhone == cp || cPhone.contains(cp) || cp.contains(cPhone))) ||
                (cn.isNotEmpty() && c.name.trim().lowercase() == cn)
        } ?: return false
        return matched.vipTier != CustomerVipTier.REGULAR
    }

    fun searchPastCustomers(query: String): List<CustomerProfile> {
        val q = query.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        if (q.length < 2) return emptyList()
        return customerSummaries.value
            .filter { c ->
                c.name.lowercase().contains(q) ||
                    c.mobile.lowercase().contains(q) ||
                    (qDigits.length >= 2 && c.normalizedDigits.contains(qDigits)) ||
                    c.orders.any { it.invoiceNo.lowercase().contains(q) }
            }
            .take(8)
            .map { c ->
                CustomerProfile(
                    name = c.name,
                    mobile = c.mobile,
                    orderCount = c.orderCount,
                    totalSpend = c.totalSpend,
                    lastInvoiceNo = c.lastInvoiceNo,
                    lastMeasurements = c.lastMeasurements,
                    lastSheilaLength = c.lastSheilaLength,
                    lastSheilaWidth = c.lastSheilaWidth
                )
            }
    }

    fun findCustomerSummaryFor(name: String, mobile: String): CustomerSummary? {
        val cp = normalizePhoneKey(mobile)
        val cn = name.trim().lowercase()
        if (cp.isEmpty() && cn.isEmpty()) return null
        return customerSummaries.value.firstOrNull { c ->
            val cPhone = normalizePhoneKey(c.mobile)
            (cp.isNotEmpty() && cPhone.isNotEmpty() && (cPhone == cp || cPhone.contains(cp) || cp.contains(cPhone))) ||
                (cn.isNotEmpty() && c.name.trim().lowercase() == cn)
        }
    }

    fun applyPastCustomer(profile: CustomerProfile) {
        _bespokeDraft.update { d ->
            val updatedAbayas = d.abayas.mapIndexed { idx, card ->
                if (idx == 0) {
                    card.copy(
                        item = card.item.copy(
                            m = profile.lastMeasurements,
                            sheilaLength = profile.lastSheilaLength,
                            sheilaWidth = profile.lastSheilaWidth
                        )
                    )
                } else card
            }
            d.copy(
                customerName = profile.name,
                mobile = profile.mobile,
                abayas = updatedAbayas
            )
        }
        emitToast("Loaded ${profile.name} + latest sizes (${profile.orderCount} past order(s) available to view)")
    }

    fun startNewOrderForCustomer(customer: CustomerSummary) {
        resetBespokeDraft()
        _bespokeDraft.update { d ->
            d.copy(
                customerName = customer.name,
                mobile = customer.mobile
            )
        }
        _currentWorkspace.value = AtelierWorkspace.BESPOKE
        emitToast("New order started for ${customer.name} — tap History if you want to copy a past size/model")
    }

    fun applyPastPieceToCurrentDraft(piece: BespokeAbayaItem, copyModelAndDrawing: Boolean) {
        _bespokeDraft.update { d ->
            val updated = d.abayas.mapIndexed { idx, card ->
                if (idx == 0) {
                    val base = card.item.copy(
                        m = piece.m,
                        sheilaLength = piece.sheilaLength,
                        sheilaWidth = piece.sheilaWidth,
                        sheilaCustom = piece.sheilaCustom
                    )
                    val nextItem = if (copyModelAndDrawing) {
                        base.copy(
                            modelNumber = piece.modelNumber,
                            barcode = piece.barcode,
                            selectedModelLabel = piece.selectedModelLabel.ifBlank { piece.modelNumber },
                            fabric = piece.fabric,
                            price = piece.price,
                            notes = piece.notes,
                            drawingNotes = piece.drawingNotes,
                            workTags = piece.workTags,
                            shawlSadaWork = piece.shawlSadaWork,
                            shawlWorkSide = piece.shawlWorkSide,
                            shawlSketchPath = piece.shawlSketchPath,
                            photoPath = piece.photoPath,
                            modelSketchPath = piece.modelSketchPath,
                            extraChartPath = piece.extraChartPath,
                            workPhotoPath = piece.workPhotoPath
                        )
                    } else {
                        base.copy(
                            shawlSadaWork = piece.shawlSadaWork,
                            shawlWorkSide = piece.shawlWorkSide
                        )
                    }
                    card.copy(
                        item = nextItem,
                        modelSketchStrokes = if (copyModelAndDrawing) card.modelSketchStrokes else emptyList(),
                        extraChartStrokes = if (copyModelAndDrawing) card.extraChartStrokes else emptyList(),
                        shawlChartStrokes = if (copyModelAndDrawing) card.shawlChartStrokes else emptyList()
                    )
                } else card
            }
            d.copy(abayas = updated)
        }
        emitToast(if (copyModelAndDrawing) "Loaded model ${piece.modelNumber} & measurements" else "Copied clean measurements only")
    }

    fun startOrderWithAbayaPiece(
        customer: CustomerSummary,
        piece: BespokeAbayaItem,
        copyModelAndDrawing: Boolean
    ) {
        resetBespokeDraft()
        _bespokeDraft.update { it.copy(customerName = customer.name, mobile = customer.mobile) }
        applyPastPieceToCurrentDraft(piece, copyModelAndDrawing)
        _currentWorkspace.value = AtelierWorkspace.BESPOKE
    }

    fun updateAbayaItem(idx: Int, transform: (BespokeAbayaItem) -> BespokeAbayaItem) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(item = transform(list[idx].item))
            d.copy(abayas = list)
        }
    }

    fun applyModelToAbaya(idx: Int, product: ProductEntity) {
        if (product.categoryId != "cat_abayas") {
            emitToast("Accessories cannot be loaded as Bespoke Abaya models")
            return
        }
        updateAbayaItem(idx) { item ->
            val inclusiveRate = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
            item.copy(
                modelNumber = product.modelNumber,
                barcode = product.barcode.ifBlank { product.modelNumber },
                selectedModelLabel = "${product.modelNumber} — ${product.name}",
                fabric = if (product.fabric.isNotBlank()) "${product.name} (${product.fabric})" else product.name,
                price = inclusiveRate,
                photoPath = product.imagePath,
                modelSketchPath = product.sketchPath
            )
        }
        emitToast("Loaded model ${product.modelNumber}")
    }

    fun uploadAbayaRefPhoto(idx: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 480) ?: return@launch
            val ts = System.currentTimeMillis()
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "draft_ref_${ts}.jpg",
                asPng = false
            )
            val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(bmp, 55)
            val sketchPath = SketchAndImageUtils.saveBitmap(
                getApplication(),
                sketchBmp,
                "draft_sketch_${ts}.png",
                asPng = true
            )
            updateAbayaItem(idx) { it.copy(photoPath = path, modelSketchPath = sketchPath) }
            emitToast("Photo & PNG sketch loaded!")
        }
    }

    fun uploadAbayaWorkPhoto(idx: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 720) ?: return@launch
            val ts = System.currentTimeMillis()
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "draft_work_${ts}.jpg",
                asPng = false
            )
            updateAbayaItem(idx) { it.copy(workPhotoPath = path) }
            emitToast("Work piece photo added!")
        }
    }

    fun clearAbayaWorkPhoto(idx: Int) {
        updateAbayaItem(idx) { it.copy(workPhotoPath = "") }
    }

    fun addModelSketchStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(modelSketchStrokes = list[idx].modelSketchStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoModelSketchStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].modelSketchStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(modelSketchStrokes = list[idx].modelSketchStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearModelSketchStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(modelSketchStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addExtraChartStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(extraChartStrokes = list[idx].extraChartStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoExtraChartStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].extraChartStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(extraChartStrokes = list[idx].extraChartStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearExtraChartStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(extraChartStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addShawlChartStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(shawlChartStrokes = list[idx].shawlChartStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoShawlChartStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].shawlChartStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(shawlChartStrokes = list[idx].shawlChartStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearShawlChartStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(shawlChartStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addAbayaCard(copyFromFirst: Boolean) {
        _bespokeDraft.update { d ->
            val idx = d.abayas.size
            val tailorList = tailors.value
            val rotTailor = if (tailorList.isNotEmpty()) {
                tailorList[(shopSettings.value.tailorPointer + idx) % tailorList.size]
            } else {
                TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0)
            }
            val src = if (copyFromFirst) d.abayas.firstOrNull()?.item else null
            val newItem = if (src != null) {
                src.copy(
                    assignedTailor = rotTailor.name,
                    tailorPieceRate = rotTailor.rate,
                    photoPath = "",
                    modelSketchPath = "",
                    extraChartPath = "",
                    shawlSketchPath = "",
                    workPhotoPath = ""
                )
            } else {
                BespokeAbayaItem(
                    modelNumber = "KFF-10${idx + 1}",
                    barcode = "89010010${idx + 1}",
                    assignedTailor = rotTailor.name,
                    tailorPieceRate = rotTailor.rate
                )
            }
            d.copy(abayas = d.abayas + AbayaCardDraft(item = newItem))
        }
        emitToast(if (copyFromFirst) "Added Abaya with sizes copied from #1!" else "Added blank Abaya card")
    }

    fun removeAbayaCard(idx: Int) {
        _bespokeDraft.update { d ->
            if (d.abayas.size <= 1 || idx !in d.abayas.indices) return@update d
            d.copy(abayas = d.abayas.toMutableList().apply { removeAt(idx) })
        }
    }

    fun openCopySizesPopup(sourceIdx: Int = 0) {
        _copySizesSourceIdx.value = sourceIdx
    }

    fun closeCopySizesPopup() {
        _copySizesSourceIdx.value = null
    }

    fun applyCopySizes(sourceIdx: Int, targetIndices: List<Int>) {
        _bespokeDraft.update { d ->
            val src = d.abayas.getOrNull(sourceIdx)?.item ?: return@update d
            val list = d.abayas.mapIndexed { idx, card ->
                if (idx in targetIndices) {
                    card.copy(
                        item = card.item.copy(
                            m = src.m,
                            sheilaLength = src.sheilaLength,
                            sheilaWidth = src.sheilaWidth,
                            sheilaCustom = src.sheilaCustom,
                            shawlSadaWork = src.shawlSadaWork,
                            shawlWorkSide = src.shawlWorkSide,
                            workTags = src.workTags,
                            drawingNotes = src.drawingNotes,
                            notes = src.notes
                        )
                    )
                } else card
            }
            d.copy(abayas = list)
        }
        _copySizesSourceIdx.value = null
        emitToast("Copied sizes to ${targetIndices.size} Abaya(s)!")
    }

    fun submitBespokeOrder() {
        val draft = _bespokeDraft.value
        val name = draft.customerName.trim()
        val mobile = draft.mobile.trim()
        if (name.isEmpty()) {
            emitToast("Please enter Customer Name")
            return
        }
        if (mobile.isEmpty()) {
            emitToast("Please enter WhatsApp / Mobile Number")
            return
        }

        viewModelScope.launch {
            val context = getApplication<Application>()
            val finalizedItems = draft.abayas.mapIndexed { idx, card ->
                val sketchFile = if (card.modelSketchStrokes.isNotEmpty() || card.item.modelSketchPath.isNotBlank()) {
                    if (card.modelSketchStrokes.isNotEmpty()) {
                        SketchAndImageUtils.renderCanvasToFile(
                            context = context,
                            baseImagePath = card.item.modelSketchPath,
                            strokes = card.modelSketchStrokes,
                            drawAbayaOutlineGuide = false,
                            filename = "order_${draft.invoiceNo}_m_${idx}_${System.currentTimeMillis()}.png"
                        )
                    } else card.item.modelSketchPath
                } else ""

                val chartFile = if (card.extraChartStrokes.isNotEmpty()) {
                    SketchAndImageUtils.renderCanvasToFile(
                        context = context,
                        baseImagePath = null,
                        strokes = card.extraChartStrokes,
                        drawAbayaOutlineGuide = true,
                        filename = "order_${draft.invoiceNo}_c_${idx}_${System.currentTimeMillis()}.png"
                    )
                } else card.item.extraChartPath

                val shawlFile = if (card.shawlChartStrokes.isNotEmpty()) {
                    SketchAndImageUtils.renderCanvasToFile(
                        context = context,
                        baseImagePath = null,
                        strokes = card.shawlChartStrokes,
                        drawAbayaOutlineGuide = false,
                        guideType = SketchGuideType.SHAWL_PLAIN,
                        filename = "order_${draft.invoiceNo}_sh_${idx}_${System.currentTimeMillis()}.png"
                    )
                } else card.item.shawlSketchPath

                card.item.copy(
                    modelSketchPath = sketchFile,
                    extraChartPath = chartFile,
                    shawlSketchPath = shawlFile
                )
            }

            val gross = kotlin.math.round(finalizedItems.sumOf { it.price } * 100.0) / 100.0
            val net = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
            val vat = kotlin.math.round((gross - net) * 100.0) / 100.0
            val adv = draft.advancePaidInput.toDoubleOrNull() ?: 0.0
            val bal = kotlin.math.round((gross - adv).coerceAtLeast(0.0) * 100.0) / 100.0

            val requestedNum = DueDateUtils.extractBillSeqNumber(draft.invoiceNo).takeIf { it > 0 }
                ?: shopSettings.value.nextOrderNumber
            val finalOrderNum = computeNextOrderNumber(requestedNum, orders.value)
            val finalInvoiceNo = DueDateUtils.formatFfInvoiceNo(finalOrderNum)

            val order = OrderEntity(
                invoiceNo = finalInvoiceNo,
                customerName = name,
                mobile = mobile,
                staff = draft.staffName.ifBlank { activeStaff.value?.name ?: "Staff" },
                deliveryDate = draft.deliveryDate,
                netTotal = net,
                vat = vat,
                grossTotal = gross,
                advancePaid = adv,
                balanceDue = bal,
                status = OrderStatus.IN_CUTTING,
                dateIso = AtelierPrintManager.currentIsoTimestamp(),
                createdAtMillis = System.currentTimeMillis(),
                abayasJson = repo.serializeAbayas(finalizedItems)
            )

            val tailorCount = tailors.value.size.coerceAtLeast(1)
            val nextPtr = (shopSettings.value.tailorPointer + finalizedItems.size) % tailorCount
            val nextOrderNumToSave = (finalOrderNum + 1).coerceAtLeast(1)
            val cloudRes = repo.saveBespokeOrder(
                order = order,
                abayas = finalizedItems,
                nextTailorPointer = nextPtr,
                webhookUrl = shopSettings.value.webhookUrl,
                nextOrderNumber = nextOrderNumToSave
            )
            OrderAdvancePayModeStore.setMode(
                context = context,
                companyId = currentShiftCompanyKey(),
                invoiceNo = order.invoiceNo,
                mode = draft.advancePayMode
            )
            onOrderSyncedToCloud?.invoke(
                order,
                finalizedItems.size,
                finalizedItems.joinToString(", ") { it.modelNumber }
            )

            BackgroundAlertEngine.markKotNotified(context, listOf(order.invoiceNo))
            SoundAlertHelper.playKotBell()
            _kotBanner.value = KotBannerState(order.invoiceNo, order.customerName, finalizedItems.size)
            resetBespokeDraft(overrideNextNumber = nextOrderNumToSave)
            _docPrintTab.value = DocPrintTab.ALL
            _docPrintOrder.value = order
            if (cloudRes.isSuccess) {
                emitToast("Order #${order.invoiceNo} saved & synced to Cloud!")
            } else {
                emitToast("Order #${order.invoiceNo} saved!")
            }
        }
    }

    // ==================== ORDERS, KOT & PRINT CENTER ====================
    fun updateOrdersSearch(q: String) {
        _ordersSearchQuery.value = q
    }

    fun updateOrdersStatusFilter(status: String) {
        _ordersStatusFilter.value = status
    }

    fun dismissKotBanner() {
        _kotBanner.value = null
    }

    fun testKotBell() {
        SoundAlertHelper.playKotBell()
        val posted = KotNotificationHelper.showTestLockScreenNotification(getApplication())
        emitToast(
            if (posted) "Lock-screen notification & KOT bell tested!"
            else "Bell played (allow Notifications in Android Settings for lock screen)"
        )
    }

    fun advanceOrderStatus(order: OrderEntity, nextStatus: String) {
        if (nextStatus == OrderStatus.DELIVERED) {
            val r = activeStaff.value?.role
            if (r == "cutting_master" || r == "tailor") {
                emitToast("Ready for Front Desk / Owner settlement")
                return
            }
            openSettlementModal(order)
            return
        }
        viewModelScope.launch {
            val cloudRes = repo.updateOrderStatus(order, nextStatus, shopSettings.value.webhookUrl)
            val abayas = parseOrderAbayas(order)
            onOrderSyncedToCloud?.invoke(
                order.copy(status = nextStatus),
                abayas.size,
                abayas.joinToString(", ") { it.modelNumber }
            )
            if (cloudRes.isSuccess) {
                emitToast("#${order.invoiceNo} updated to $nextStatus & synced")
            } else {
                emitToast("#${order.invoiceNo} updated to $nextStatus")
            }
        }
    }

    fun openSettlementModal(order: OrderEntity) {
        if (order.balanceDue <= 0.0) {
            finalizeDelivery(order, 0.0, "Pre-settled")
            return
        }
        _settlementOrder.value = order
    }

    fun closeSettlementModal() {
        _settlementOrder.value = null
    }

    fun confirmSettlement(order: OrderEntity, paymentMode: String) {
        _settlementOrder.value = null
        finalizeDelivery(order, order.balanceDue, paymentMode)
    }

    private fun finalizeDelivery(order: OrderEntity, settledBal: Double, payMode: String) {
        viewModelScope.launch {
            val (updated, cloudRes) = repo.settleAndDeliverOrder(
                order = order,
                settledBalance = settledBal,
                paymentMode = payMode,
                deliveredDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            val abayas = parseOrderAbayas(updated)
            onOrderSyncedToCloud?.invoke(
                updated,
                abayas.size,
                abayas.joinToString(", ") { it.modelNumber }
            )
            _docPrintTab.value = DocPrintTab.ALL
            _docPrintOrder.value = updated
            if (cloudRes.isSuccess) {
                emitToast("#${order.invoiceNo} delivered, settled & synced!")
            } else {
                emitToast("#${order.invoiceNo} delivered & settled!")
            }
        }
    }

    fun openDocPrintModal(order: OrderEntity, tab: DocPrintTab = DocPrintTab.ALL) {
        _docPrintTab.value = tab
        _docPrintOrder.value = order
    }

    fun switchDocPrintTab(tab: DocPrintTab) {
        _docPrintTab.value = tab
    }

    fun closeDocPrintModal() {
        _docPrintOrder.value = null
    }

    fun refundBespokeOrder(order: OrderEntity, refundAmount: Double, reason: String) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can process refunds")
            return
        }
        viewModelScope.launch {
            val (updated, cloudRes) = repo.refundBespokeOrder(
                order = order,
                refundAmount = refundAmount,
                reason = reason,
                refundedDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            val abayas = parseOrderAbayas(updated)
            onOrderSyncedToCloud?.invoke(
                updated,
                abayas.size,
                abayas.joinToString(", ") { it.modelNumber }
            )
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = updated
            }
            if (cloudRes.isSuccess) {
                emitToast("Order #${order.invoiceNo} marked as Refunded & synced!")
            } else {
                emitToast("Order #${order.invoiceNo} marked as Refunded")
            }
        }
    }

    fun deleteBespokeOrder(order: OrderEntity) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete bills")
            return
        }
        viewModelScope.launch {
            repo.deleteBespokeOrder(order, shopSettings.value.webhookUrl)
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = null
            }
            if (_settlementOrder.value?.invoiceNo == order.invoiceNo) {
                _settlementOrder.value = null
            }
            emitToast("Bill #${order.invoiceNo} permanently deleted!")
        }
    }

    fun syncCloudOrders() {
        viewModelScope.launch {
            syncCloudOrdersInternal(isManual = true, pushLocalBackup = true)
        }
    }

    private suspend fun syncCloudOrdersInternal(
        isManual: Boolean,
        pushLocalBackup: Boolean = isManual
    ) {
        if (isSyncingCloud || boundCompanyId.isBlank()) return
        val url = shopSettings.value.webhookUrl.trim()
        if (url.isEmpty()) {
            _cloudSyncStatus.value = CloudSyncStatus(
                isSyncing = false,
                lastMessage = "Firestore Cloud Active (Google Sheet URL optional)",
                isError = false
            )
            if (isManual) emitToast("Firestore Cloud is active. Add a Google Sheet /exec URL if you also want Sheet sync.")
            return
        }
        isSyncingCloud = true
        _cloudSyncStatus.update { it.copy(isSyncing = true) }
        try {
            if (isManual) emitToast("Syncing & backing up with Google Sheets...")
            val res = repo.syncCloudOrders(
                webhookUrl = url,
                pushLocalBackup = pushLocalBackup,
                maxPushItems = if (isManual) Int.MAX_VALUE else 15
            )
            res.onSuccess { outcome ->
                val now = System.currentTimeMillis()
                val timeLabel = AtelierPrintManager.formatDateTime(AtelierPrintManager.currentIsoTimestamp())
                val rawOrdersToAlert = if (hasCompletedInitialSync) {
                    outcome.newActiveOrders
                } else {
                    outcome.newActiveOrders.filter { now - it.createdAtMillis <= 12L * 3600_000L }
                }
                val ordersToAlert = rawOrdersToAlert.filter {
                    !BackgroundAlertEngine.isKotNotified(getApplication(), it.invoiceNo)
                }
                hasCompletedInitialSync = true

                val summaryMsg = buildString {
                    append("${outcome.totalOrders} orders synced")
                    if (outcome.pushedCount > 0) append(" • ${outcome.pushedCount} backed up to Sheet")
                    if (outcome.pulledNewCount > 0) append(" • ${outcome.pulledNewCount} pulled")
                    if (outcome.pushFailures > 0) {
                        append(" • ${outcome.pushFailures} upload failed")
                        outcome.lastPushError?.let { append(" ($it)") }
                    }
                }
                _cloudSyncStatus.value = CloudSyncStatus(
                    isSyncing = false,
                    lastMessage = summaryMsg,
                    lastSyncedAt = timeLabel,
                    isError = outcome.pushFailures > 0
                )

                if (outcome.mergedCallLogs.isNotEmpty() || _customerCallLogs.value.isNotEmpty()) {
                    _customerCallLogs.value = outcome.mergedCallLogs
                }
                if (outcome.mergedAppAccessLogs.isNotEmpty() || _appAccessLogs.value.isNotEmpty()) {
                    _appAccessLogs.value = outcome.mergedAppAccessLogs
                }

                if (ordersToAlert.isNotEmpty()) {
                    BackgroundAlertEngine.markKotNotified(getApplication(), ordersToAlert.map { it.invoiceNo })
                    val latest = ordersToAlert.first()
                    val pieces = parseOrderAbayas(latest).size.coerceAtLeast(1)
                    SoundAlertHelper.playKotBell()
                    _kotBanner.value = KotBannerState(latest.invoiceNo, latest.customerName, pieces)
                    KotNotificationHelper.showNewOrderNotification(getApplication(), latest, pieces)
                    emitToast("New order #${latest.invoiceNo} (${latest.customerName}) synced!")
                } else if (isManual) {
                    emitToast("Google Sheets Sync: $summaryMsg")
                }

                // Merge & alert incoming Intercom Calls
                if (outcome.intercomCalls.isNotEmpty()) {
                    val myRole = activeStaff.value?.role.orEmpty()
                    val myName = activeStaff.value?.name.orEmpty()
                    val freshlyArrived = outcome.intercomCalls.filter { call ->
                        val notSeenLocally = seenIntercomIds.add(call.id)
                        val notSeenInBg = !BackgroundAlertEngine.isIntercomSeen(getApplication(), call.id)
                        notSeenLocally && notSeenInBg &&
                            call.id !in localSentIntercomIds &&
                            (hasCompletedInitialSync || now - call.createdAtMillis <= 180_000L)
                    }
                    BackgroundAlertEngine.markIntercomSeen(getApplication(), outcome.intercomCalls.map { it.id })
                    val mergedCalls = (_intercomCalls.value + outcome.intercomCalls)
                        .distinctBy { it.id }
                        .sortedByDescending { it.createdAtMillis }
                        .take(40)
                    _intercomCalls.value = mergedCalls
                    IntercomManager.saveCalls(getApplication(), mergedCalls)

                    val matchingCalls = freshlyArrived.filter { call ->
                        BackgroundAlertEngine.matchesStaffTarget(call, myRole, myName)
                    }
                    if (matchingCalls.isNotEmpty()) {
                        val newest = matchingCalls.maxByOrNull { it.createdAtMillis }!!
                        SoundAlertHelper.playIntercomRing()
                        KotNotificationHelper.showIntercomNotification(
                            getApplication(),
                            newest.id,
                            newest.senderName,
                            newest.targetName,
                            newest.message,
                            newest.orderRef
                        )
                        _intercomBanner.value = newest
                        if (!_isIntercomOpen.value) {
                            _unreadIntercomCount.update { it + matchingCalls.size }
                        }
                    }
                }
            }.onFailure { err ->
                val errMsg = err.message ?: "Offline / Unreachable"
                _cloudSyncStatus.update {
                    it.copy(
                        isSyncing = false,
                        lastMessage = "Sync error: $errMsg",
                        isError = true
                    )
                }
                if (isManual) emitToast("Google Sheets sync failed: $errMsg")
            }
        } finally {
            isSyncingCloud = false
            _cloudSyncStatus.update { it.copy(isSyncing = false) }
        }
    }

    // ==================== INTERCOM CALLS ====================
    fun openIntercom() {
        _isIntercomOpen.value = true
        _unreadIntercomCount.value = 0
    }

    fun closeIntercom() {
        _isIntercomOpen.value = false
        IntercomManager.stopPlayback()
        _playingIntercomId.value = null
    }

    fun dismissIntercomBanner() {
        _intercomBanner.value = null
    }

    fun saveStaffPhone(key: String, phone: String) {
        IntercomManager.savePhone(getApplication(), key, phone)
        _staffPhones.value = IntercomManager.loadPhones(getApplication())
        emitToast("Phone number saved")
    }

    fun sendIntercomCall(
        targetRole: String,
        targetName: String,
        message: String,
        orderRef: String = "",
        audioB64: String = "",
        isReply: Boolean = false
    ) {
        val sender = activeStaff.value
        val now = System.currentTimeMillis()
        val call = IntercomCallDto(
            id = "IC-$now-${Random.nextInt(100, 999)}",
            senderName = sender?.name ?: "Staff",
            senderRole = sender?.role ?: "front_desk",
            targetRole = targetRole,
            targetName = targetName,
            message = message.trim().ifBlank { "Calling" },
            orderRef = orderRef.trim(),
            audioB64 = audioB64,
            createdAtMillis = now,
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            isReply = isReply
        )
        localSentIntercomIds.add(call.id)
        seenIntercomIds.add(call.id)
        BackgroundAlertEngine.markIntercomSeen(getApplication(), listOf(call.id))

        val updated = (listOf(call) + _intercomCalls.value)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAtMillis }
            .take(40)
        _intercomCalls.value = updated
        IntercomManager.saveCalls(getApplication(), updated)

        viewModelScope.launch {
            val res = repo.pushIntercomCall(shopSettings.value.webhookUrl, call)
            if (res.isSuccess) {
                emitToast("Intercom sent to $targetName 🔔")
            } else {
                emitToast("Saved locally (Cloud offline — check connection)")
            }
        }
    }

    fun togglePlayIntercomAudio(call: IntercomCallDto) {
        if (_playingIntercomId.value == call.id) {
            IntercomManager.stopPlayback()
            _playingIntercomId.value = null
            return
        }
        val started = IntercomManager.playAudio(getApplication(), call.audioB64) {
            _playingIntercomId.value = null
        }
        if (started) {
            _playingIntercomId.value = call.id
        } else {
            _playingIntercomId.value = null
            emitToast("Could not play this audio clip")
        }
    }

    // ==================== PRODUCT EDITOR & BARCODE PRINTER ====================
    fun nextModelNumber(categoryId: String = "cat_abayas"): String {
        val prefix = if (categoryId == "cat_abayas") "KFF-" else "RM-"
        val maxN = products.value
            .filter { it.modelNumber.startsWith(prefix, ignoreCase = true) }
            .mapNotNull { p ->
                Regex("(\\d+)$").find(p.modelNumber)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }.maxOrNull() ?: 100
        return "$prefix${maxN + 1}"
    }

    fun nextBarcodeNumber(): String {
        val maxB = products.value.mapNotNull { p ->
            p.barcode.filter { it.isDigit() }.toLongOrNull()
        }.filter { it >= 890100100L }.maxOrNull() ?: 890100100L
        return (maxB + 1).toString()
    }

    fun openProductEditor(
        product: ProductEntity? = null,
        prefillBarcode: String? = null,
        defaultCategoryId: String = "cat_abayas",
        readyMadeOnly: Boolean = false
    ) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can edit catalog & cost")
            return
        }
        if (product == null) {
            val preferredCat = if (readyMadeOnly && defaultCategoryId == "cat_abayas") {
                "cat_readymade"
            } else {
                defaultCategoryId
            }
            val pool = if (readyMadeOnly) categories.value.filter { it.id != "cat_abayas" } else categories.value
            val catId = pool.firstOrNull { it.id == preferredCat }?.id
                ?: pool.firstOrNull()?.id
                ?: preferredCat
            _productEditor.value = ProductEditorState(
                isOpen = true,
                modelNumber = nextModelNumber(catId),
                barcode = prefillBarcode?.trim()?.takeIf { it.isNotEmpty() } ?: nextBarcodeNumber(),
                categoryId = catId,
                readyMadeOnly = readyMadeOnly
            )
        } else {
            val inclSell = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
            val fmtSell = if (inclSell % 1.0 == 0.0) {
                inclSell.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", inclSell)
            }
            val fmtBuy = if (product.buyCost % 1.0 == 0.0) {
                product.buyCost.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", product.buyCost)
            }
            _productEditor.value = ProductEditorState(
                isOpen = true,
                editId = product.id,
                modelNumber = product.modelNumber,
                barcode = product.barcode,
                name = product.name,
                categoryId = product.categoryId,
                sellPrice = fmtSell,
                sellPriceIncludesVat = true,
                buyCost = fmtBuy,
                buyCostIncludesVat = false,
                stock = product.stock.toString(),
                fabric = product.fabric,
                photoPath = product.imagePath,
                sketchPath = product.sketchPath
            )
        }
    }

    fun closeProductEditor() {
        _productEditor.value = ProductEditorState(isOpen = false)
    }

    fun updateProductEditor(transform: (ProductEditorState) -> ProductEditorState) {
        _productEditor.update { cur ->
            val next = transform(cur)
            if (next.categoryId != "cat_abayas") {
                next.copy(sketchBitmap = null, sketchPath = "")
            } else {
                next
            }
        }
        val after = _productEditor.value
        if (after.categoryId == "cat_abayas" && after.sketchPath.isBlank() &&
            (after.photoBitmap != null || after.photoPath.isNotBlank())
        ) {
            regenerateSketchFromDetail(after.detailLevel)
        }
    }

    fun loadProductEditorPhoto(uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 400) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "prod_photo_${System.currentTimeMillis()}.jpg",
                asPng = false
            )
            val isAbayaCategory = _productEditor.value.categoryId == "cat_abayas"
            if (isAbayaCategory) {
                val detail = _productEditor.value.detailLevel
                val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(bmp, detail)
                val sketchPath = SketchAndImageUtils.saveBitmap(
                    getApplication(),
                    sketchBmp,
                    "prod_sketch_${System.currentTimeMillis()}.png",
                    asPng = true
                )
                _productEditor.update {
                    it.copy(
                        photoBitmap = bmp,
                        photoPath = path,
                        sketchBitmap = sketchBmp,
                        sketchPath = sketchPath
                    )
                }
                emitToast("Abaya photo & PNG sketch generated!")
            } else {
                _productEditor.update {
                    it.copy(
                        photoBitmap = bmp,
                        photoPath = path,
                        sketchBitmap = null,
                        sketchPath = ""
                    )
                }
                emitToast("Product photo uploaded!")
            }
        }
    }

    fun loadCustomPngSketch(uri: Uri) {
        if (_productEditor.value.categoryId != "cat_abayas") return
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 400) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "prod_custom_sketch_${System.currentTimeMillis()}.png",
                asPng = true
            )
            _productEditor.update { it.copy(sketchBitmap = bmp, sketchPath = path) }
            emitToast("Custom PNG sketch loaded!")
        }
    }

    fun regenerateSketchFromDetail(newLevel: Int) {
        if (_productEditor.value.categoryId != "cat_abayas") return
        _productEditor.update { it.copy(detailLevel = newLevel) }
        val st = _productEditor.value
        val srcBmp = st.photoBitmap ?: run {
            if (st.photoPath.isNotBlank()) android.graphics.BitmapFactory.decodeFile(st.photoPath) else null
        } ?: return
        viewModelScope.launch {
            val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(srcBmp, newLevel)
            val sketchPath = SketchAndImageUtils.saveBitmap(
                getApplication(),
                sketchBmp,
                "prod_sketch_${System.currentTimeMillis()}.png",
                asPng = true
            )
            _productEditor.update { it.copy(sketchBitmap = sketchBmp, sketchPath = sketchPath) }
        }
    }

    fun saveProductFromEditor() {
        val st = _productEditor.value
        val modelNum = st.modelNumber.trim().uppercase()
        val name = st.name.trim()
        if (modelNum.isEmpty() || name.isEmpty()) {
            emitToast("Enter Model Number and Name")
            return
        }
        val barcode = st.barcode.trim().uppercase().ifEmpty { nextBarcodeNumber() }
        val finalSketchPath = if (st.categoryId == "cat_abayas") st.sketchPath else ""
        val rawSell = st.sellPrice.toDoubleOrNull() ?: 0.0
        val rawBuy = st.buyCost.toDoubleOrNull() ?: 0.0
        val netSellPrice = if (st.sellPriceIncludesVat) {
            kotlin.math.round((rawSell / 1.05) * 10000.0) / 10000.0
        } else {
            rawSell
        }
        val netBuyCost = if (st.buyCostIncludesVat) {
            kotlin.math.round((rawBuy / 1.05) * 10000.0) / 10000.0
        } else {
            rawBuy
        }
        val prod = ProductEntity(
            id = st.editId ?: "p_${System.currentTimeMillis()}",
            modelNumber = modelNum,
            barcode = barcode,
            name = name,
            fabric = st.fabric.trim(),
            categoryId = st.categoryId,
            sellPrice = netSellPrice,
            buyCost = netBuyCost,
            vat = 5.0,
            stock = st.stock.toIntOrNull() ?: 0,
            active = true,
            imagePath = st.photoPath,
            sketchPath = finalSketchPath
        )
        viewModelScope.launch {
            repo.saveProduct(prod)
            closeProductEditor()
            emitToast("Model $modelNum saved!")
        }
    }

    fun openBarcodePrinter(productId: String? = null) {
        val r = activeStaff.value?.role
        if (r == "cutting_master" || r == "tailor") {
            emitToast("Restricted for ${activeStaff.value?.roleLabel ?: "Workshop"}")
            return
        }
        val targetId = productId ?: products.value.firstOrNull()?.id.orEmpty()
        _barcodePrinter.value = BarcodePrinterState(isOpen = true, selectedProductId = targetId)
    }

    fun closeBarcodePrinter() {
        _barcodePrinter.update { it.copy(isOpen = false) }
    }

    fun updateBarcodePrinter(transform: (BarcodePrinterState) -> BarcodePrinterState) {
        _barcodePrinter.update(transform)
    }

    // ==================== SETTINGS & STAFF PINS ====================
    fun saveShopSettings(
        name: String,
        nameAr: String,
        trn: String,
        phone: String,
        address: String,
        webhookUrl: String,
        nextOrderNumberInput: String
    ) {
        viewModelScope.launch {
            val current = shopSettings.value
            val cleanName = name.trim().ifEmpty { current.name.ifBlank { "KIFAF COUTURE" } }
            val cleanNameAr = nameAr.trim()
            val cleanTrn = trn.trim()
            val cleanPhone = phone.trim()
            val cleanAddr = address.trim()
            val cleanWebhook = webhookUrl.trim()
            val parsedNext = nextOrderNumberInput.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1)
                ?: current.nextOrderNumber
            repo.saveShopSettings(
                current.copy(
                    name = cleanName,
                    nameAr = cleanNameAr,
                    trn = cleanTrn,
                    phone = cleanPhone,
                    address = cleanAddr,
                    webhookUrl = cleanWebhook,
                    nextOrderNumber = parsedNext
                )
            )
            if (boundCompanyId.isNotBlank()) {
                onShopSettingsSavedToCloud?.invoke(
                    boundCompanyId,
                    cleanName,
                    cleanNameAr,
                    cleanTrn,
                    cleanPhone,
                    cleanAddr,
                    cleanWebhook,
                    parsedNext
                )
            }
            val resolvedNext = DueDateUtils.formatFfInvoiceNo(computeNextOrderNumber(parsedNext, orders.value))
            _bespokeDraft.update { d ->
                if (d.customerName.isBlank() && d.mobile.isBlank()) d.copy(invoiceNo = resolvedNext) else d
            }
            emitToast("Settings saved! Next Order #$resolvedNext")
            syncCloudOrdersInternal(isManual = true, pushLocalBackup = true)
        }
    }

    fun uploadShopLogo(uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 260) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "shop_logo_${System.currentTimeMillis()}.png",
                asPng = true
            )
            repo.saveShopSettings(shopSettings.value.copy(logoPath = path))
            emitToast("Shop logo updated!")
        }
    }

    fun removeShopLogo() {
        viewModelScope.launch {
            repo.saveShopSettings(shopSettings.value.copy(logoPath = ""))
            emitToast("Shop logo removed")
        }
    }

    // ==================== EXPENSES ====================
    fun addExpense(
        title: String,
        category: String,
        amountInput: String,
        includesVat: Boolean,
        paymentMode: String,
        notes: String
    ) {
        val cleanTitle = title.trim()
        val total = amountInput.toDoubleOrNull()
        if (cleanTitle.isEmpty()) {
            emitToast("Please enter expense title")
            return
        }
        if (total == null || total <= 0.0) {
            emitToast("Please enter a valid expense amount")
            return
        }
        // If total includes 5% UAE VAT, Input VAT = total * (5 / 105)
        val inputVat = if (includesVat) total * (5.0 / 105.0) else 0.0
        val expense = ExpenseEntity(
            id = "exp_${System.currentTimeMillis()}",
            title = cleanTitle,
            category = category.ifBlank { "General" },
            amount = total,
            vatAmount = inputVat,
            paymentMode = paymentMode.ifBlank { "Cash" },
            notes = notes.trim(),
            staff = activeStaff.value?.name ?: "Admin",
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val cloudRes = repo.addExpense(expense, shopSettings.value.webhookUrl)
            if (cloudRes.isSuccess) {
                emitToast("Expense added & synced: ${AtelierPrintManager.formatMoney(total)}")
            } else {
                emitToast("Expense saved locally (cloud sync queued): ${AtelierPrintManager.formatMoney(total)}")
            }
        }
    }

    fun deleteExpense(id: String) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete expenses")
            return
        }
        viewModelScope.launch {
            repo.deleteExpense(id, shopSettings.value.webhookUrl)
            emitToast("Expense removed")
        }
    }

    fun addStaffMember(name: String, pin: String, role: String) {
        val cleanName = name.trim()
        val cleanPin = pin.filter { it.isDigit() }
        if (cleanName.isEmpty() || cleanPin.length != 4) {
            emitToast("Enter staff name & 4-digit PIN")
            return
        }
        val roleLabel = when (role) {
            "admin" -> "Owner / Admin"
            "cutting_master" -> "Cutting Master"
            "tailor" -> "Tailor (Drawings & Sizes)"
            "delivery" -> "Tailor / POS"
            else -> "Front Desk / Sales"
        }
        viewModelScope.launch {
            repo.saveStaff(
                StaffEntity(
                    id = "st_${System.currentTimeMillis()}",
                    name = cleanName,
                    role = role,
                    roleLabel = roleLabel,
                    pin = cleanPin,
                    avatar = cleanName.first().uppercase()
                )
            )
            if (role == "tailor") {
                val alreadyExists = tailors.value.any { t ->
                    t.name.equals(cleanName, ignoreCase = true) ||
                        t.name.substringBefore("(").trim().equals(cleanName, ignoreCase = true)
                }
                if (!alreadyExists) {
                    repo.saveTailor(
                        TailorEntity(
                            id = "t_${System.currentTimeMillis()}",
                            name = cleanName,
                            rate = 45.0
                        )
                    )
                }
            }
            emitToast("Staff $cleanName added!")
        }
    }

    fun updateStaffPin(staff: StaffEntity, newPin: String) {
        val cleanPin = newPin.filter { it.isDigit() }
        if (cleanPin.length != 4) {
            emitToast("PIN must be 4 digits")
            return
        }
        viewModelScope.launch {
            repo.saveStaff(staff.copy(pin = cleanPin))
            emitToast("PIN updated for ${staff.name}")
        }
    }

    fun deleteStaff(id: String) {
        if (id == "st1") return
        viewModelScope.launch {
            repo.deleteStaff(id)
            emitToast("Staff removed")
        }
    }

    suspend fun buildExportHtmlString(): String = repo.buildExportHtml()

    suspend fun buildFullBackupJsonString(): String = repo.exportFullBackupJson()

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> = repo.inspectBackupJson(rawJson)

    suspend fun restoreFullBackupJson(rawJson: String): Result<BackupSummary> {
        val res = repo.restoreFullBackupJson(rawJson)
        res.onSuccess { summary ->
            _docPrintOrder.value = null
            _settlementOrder.value = null
            _receiptModalSale.value = null
            _productEditor.value = ProductEditorState()
            _barcodePrinter.value = BarcodePrinterState()
            _weeklyReminders.value = WeeklyReminderStore.getMap(getApplication())
            _workTickOptions.value = WorkTickStore.getAllOptions(getApplication())
            _customerCallLogs.value = CustomerCallLogStore.getAllCalls(getApplication())
            _appAccessLogs.value = AppAccessLogStore.getAllLogs(getApplication())
            _shiftHistory.value = ShiftRegisterStore.getAllShifts(getApplication(), currentShiftCompanyKey())
            resetBespokeDraft()
            emitToast(
                "Backup restored: ${summary.ordersCount} orders, ${summary.productsCount} catalog items, ${summary.retailSalesCount} POS bills!"
            )
        }.onFailure { err ->
            emitToast("Restore failed: ${err.message ?: "Invalid backup file"}")
        }
        return res
    }
}
