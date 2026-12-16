package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sync.WorkshopMonitorService
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.cloud.CompanyTenant
import com.example.cloud.GoogleSignInScreen
import com.example.cloud.TenantRepository
import com.example.cloud.TenantSessionState
import com.example.cloud.TenantViewModel
import com.example.cloud.authStateFlow
import com.example.cloud.signOutFromCloud
import com.example.data.AtelierWorkspace
import com.example.ui.AtelierViewModel
import com.example.ui.components.CompanyOnboardingSetupScreen
import com.example.ui.components.PinLoginScreen
import com.example.ui.modals.BarcodePrinterDialog
import com.example.ui.modals.DocPrintCenterDialog
import com.example.ui.modals.IntercomDialog
import com.example.ui.modals.ProductEditorDialog
import com.example.ui.modals.ShiftBalanceDialog
import com.example.ui.screens.BespokeOrderScreen
import com.example.ui.screens.CompanyActivationScreen
import com.example.ui.screens.CompanyLockedScreen
import com.example.ui.screens.CopySizesDialog
import com.example.ui.screens.CustomerDetailsDialog
import com.example.ui.screens.CustomerDirectoryPopupDialog
import com.example.ui.screens.CuttingKotScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliverySettlementDialog
import com.example.ui.screens.OrdersAndDeliveryScreen
import com.example.ui.screens.PosReceiptDialog
import com.example.ui.screens.PosRegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuperAdminDashboardScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.KifafCoutureTheme
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.DocPrintTab
import com.example.util.KotNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AtelierViewModel = viewModel()
            val isDarkTheme by vm.isDarkTheme.collectAsStateWithLifecycle()
            KifafCoutureTheme(darkTheme = isDarkTheme) {
                KifafCloudRoot(atelierVm = vm, isDarkTheme = isDarkTheme)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            WorkshopMonitorService.startIfEnabled(appCtx, allowForegroundService = false)
        }
    }

    override fun onResume() {
        super.onResume()
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            val hasSignedInUser = runCatching {
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    FirebaseApp.initializeApp(appCtx)
                }
                FirebaseApp.getApps(appCtx).isNotEmpty() && Firebase.auth.currentUser != null
            }.getOrDefault(false)
            if (hasSignedInUser) {
                WorkshopMonitorService.startIfEnabled(appCtx, allowForegroundService = true)
            }
        }
    }
}

private sealed interface CloudBootstrapState {
    data object Loading : CloudBootstrapState
    data class Error(val message: String) : CloudBootstrapState
    data class Ready(val credentialManager: CredentialManager?) : CloudBootstrapState
}

private sealed interface FirestoreInitState {
    data object Loading : FirestoreInitState
    data class Error(val message: String) : FirestoreInitState
    data class Ready(val firestore: FirebaseFirestore) : FirestoreInitState
}

@Composable
fun KifafCloudRoot(atelierVm: AtelierViewModel, isDarkTheme: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bootstrapState by produceState<CloudBootstrapState>(
        initialValue = CloudBootstrapState.Loading,
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            val err = runCatching {
                val appCtx = context.applicationContext
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    FirebaseApp.initializeApp(appCtx)
                }
                check(FirebaseApp.getApps(appCtx).isNotEmpty()) {
                    "Cloud configuration is missing in this APK build."
                }
                Firebase.auth
                null as String?
            }.getOrElse { ex ->
                ex.localizedMessage ?: "Failed to initialize cloud services."
            }
            if (err != null) {
                CloudBootstrapState.Error(err)
            } else {
                val cm = runCatching { CredentialManager.create(context) }.getOrNull()
                CloudBootstrapState.Ready(cm)
            }
        }
    }

    when (val boot = bootstrapState) {
        CloudBootstrapState.Loading -> {
            BrandStartupLoadingScreen(
                shopName = "KIFAF COUTURE",
                shopNameAr = "كفاف للأزياء الراقية"
            )
            return
        }
        is CloudBootstrapState.Error -> {
            val kc = LocalKifafColors.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(kc.pageBg)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Startup Configuration Error",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = kc.textPrimary
                    )
                    Text(
                        text = boot.message,
                        fontSize = 13.sp,
                        color = kc.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return
        }
        is CloudBootstrapState.Ready -> {
            val credentialManager = boot.credentialManager
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            val user = currentUser
            if (user == null) {
                GoogleSignInScreen(onAuthSuccess = {})
                return
            }

            key(user.uid) {
                val dbState by produceState<FirestoreInitState>(
                    initialValue = FirestoreInitState.Loading,
                    key1 = user.uid
                ) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            val appCtx = context.applicationContext
                            val dbId = appCtx.getString(R.string.firestore_database_id)
                            FirestoreInitState.Ready(FirebaseFirestore.getInstance(dbId))
                        }.getOrElse { err ->
                            FirestoreInitState.Error(
                                err.localizedMessage ?: "Unable to connect to Firestore."
                            )
                        }
                    }
                }
                when (val dbSt = dbState) {
                    FirestoreInitState.Loading -> {
                        BrandStartupLoadingScreen(
                            shopName = "KIFAF COUTURE",
                            shopNameAr = "جاري الاتصال بالسحابة..."
                        )
                    }
                    is FirestoreInitState.Error -> {
                        val kc = LocalKifafColors.current
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(kc.pageBg)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Cloud Database Unavailable",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = kc.textPrimary
                                )
                                Text(
                                    text = dbSt.message,
                                    fontSize = 13.sp,
                                    color = kc.textMuted,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = { signOutFromCloud(credentialManager = credentialManager, scope = scope) }
                                ) {
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                    is FirestoreInitState.Ready -> {
                        val firestore = dbSt.firestore
            val tenantVm: TenantViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val repo = TenantRepository(
                            db = firestore,
                            auth = Firebase.auth
                        )
                        TenantViewModel(
                            repo = repo,
                            currentUserId = user.uid,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            userEmailVerified = user.isEmailVerified
                        )
                    }
                }
            )

        val sessionState by tenantVm.sessionState.collectAsStateWithLifecycle()
        val userCompanies by tenantVm.userCompanies.collectAsStateWithLifecycle()
        val allCompanies by tenantVm.allCompanies.collectAsStateWithLifecycle()
        val isBusy by tenantVm.isBusy.collectAsStateWithLifecycle()
        val shopSnapshot by atelierVm.shopSettings.collectAsStateWithLifecycle()

        var showSuperAdminConsole by remember(user.uid) { mutableStateOf(false) }

        DisposableEffect(tenantVm, atelierVm) {
            atelierVm.onShopSettingsSavedToCloud = { companyId, name, nameAr, trn, phone, address, webhookUrl, nextOrder ->
                tenantVm.syncOwnerShopSettings(companyId, name, nameAr, trn, phone, address, webhookUrl, nextOrder)
            }
            atelierVm.onOrderSyncedToCloud = { order, pieces, modelsSummary ->
                tenantVm.syncOrderSnapshotToCloud(order, pieces, modelsSummary)
            }
            onDispose {
                atelierVm.onShopSettingsSavedToCloud = null
                atelierVm.onOrderSyncedToCloud = null
            }
        }

        val handleSignOut: () -> Unit = {
            showSuperAdminConsole = false
            atelierVm.clearPersistedPinSession()
            signOutFromCloud(credentialManager = credentialManager, scope = scope)
        }

        if (showSuperAdminConsole && tenantVm.isSuperAdmin) {
            SuperAdminDashboardScreen(
                tenantVm = tenantVm,
                companies = allCompanies,
                isBusy = isBusy,
                hasActiveCompany = sessionState is TenantSessionState.Active,
                onBack = { showSuperAdminConsole = false },
                onEnterCompany = { company ->
                    tenantVm.switchCompany(company.id)
                    showSuperAdminConsole = false
                },
                onSignOut = handleSignOut
            )
        } else when (val st = sessionState) {
            TenantSessionState.Loading -> {
                BrandStartupLoadingScreen(shopName = "KIFAF COUTURE", shopNameAr = "جاري التحقق من الحساب...")
            }
            TenantSessionState.NeedsActivation -> {
                CompanyActivationScreen(
                    userEmail = tenantVm.userEmail,
                    userDisplayName = tenantVm.userDisplayName,
                    isSuperAdmin = tenantVm.isSuperAdmin,
                    isBusy = isBusy,
                    joinedCompanies = userCompanies,
                    bannerMessages = tenantVm.statusBanner,
                    onActivateCode = tenantVm::activateByCode,
                    onSelectCompany = { company -> tenantVm.switchCompany(company.id) },
                    onOpenSuperAdmin = { showSuperAdminConsole = true },
                    onQuickEnterKifaf = { tenantVm.bootstrapDefaultKifaf(shopSnapshot) },
                    onSignOut = handleSignOut
                )
            }
            is TenantSessionState.SuspendedOrExpired -> {
                CompanyLockedScreen(
                    company = st.company,
                    isSuperAdmin = tenantVm.isSuperAdmin,
                    onReactivateAsAdmin = { tenantVm.extendExpiryDays(st.company, 30) },
                    onSwitchCompany = { tenantVm.leaveCompanySelection() },
                    onOpenSuperAdmin = { showSuperAdminConsole = true },
                    onSignOut = handleSignOut
                )
            }
            is TenantSessionState.Error -> {
                val kc = LocalKifafColors.current
                Box(
                    modifier = Modifier.fillMaxSize().background(kc.pageBg).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Cloud Connection Issue", fontWeight = FontWeight.Black, fontSize = 18.sp, color = kc.textPrimary)
                        Text(st.message, fontSize = 13.sp, color = kc.textMuted, textAlign = TextAlign.Center)
                        Button(
                            onClick = { tenantVm.retrySession() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                contentColor = if (kc.isDark) NavyObsidian else PureWhite
                            ),
                            modifier = Modifier.testTag("retry_cloud_session_btn")
                        ) {
                            Text("Retry Connection")
                        }
                        OutlinedButton(onClick = { tenantVm.leaveCompanySelection() }) {
                            Text("Choose Company License")
                        }
                        OutlinedButton(onClick = handleSignOut) {
                            Text("Sign Out")
                        }
                    }
                }
            }
            is TenantSessionState.Active -> {
                LaunchedEffect(
                    st.company.id,
                    st.company.shopName,
                    st.company.shopNameAr,
                    st.company.trn,
                    st.company.phone,
                    st.company.address,
                    st.company.webhookUrl,
                    st.company.nextOrderNumber
                ) {
                    atelierVm.bindCompanyTenant(st.company)
                }
                KifafAtelierApp(
                    vm = atelierVm,
                    isDarkTheme = isDarkTheme,
                    activeCompany = st.company,
                    userEmail = tenantVm.userEmail,
                    isSuperAdmin = tenantVm.isSuperAdmin,
                    onSwitchCompany = { tenantVm.leaveCompanySelection() },
                    onOpenSuperAdmin = { showSuperAdminConsole = true },
                    onSignOut = handleSignOut
                )
            }
        }
                    }
                }
            }
        }
    }
}

@Composable
fun KifafAtelierApp(
    vm: AtelierViewModel,
    isDarkTheme: Boolean,
    activeCompany: CompanyTenant? = null,
    userEmail: String = "",
    isSuperAdmin: Boolean = false,
    onSwitchCompany: () -> Unit = {},
    onOpenSuperAdmin: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val shop by vm.shopSettings.collectAsStateWithLifecycle()
    val staffList by vm.staffList.collectAsStateWithLifecycle()
    val activeStaff by vm.activeStaff.collectAsStateWithLifecycle()
    val tailors by vm.tailors.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val retailSales by vm.retailSales.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()

    val workspace by vm.currentWorkspace.collectAsStateWithLifecycle()
    val pendingOrdersCount by vm.pendingOrdersCount.collectAsStateWithLifecycle()
    val kotPendingCount by vm.kotPendingCount.collectAsStateWithLifecycle()
    val customerSummaries by vm.customerSummaries.collectAsStateWithLifecycle()
    val weeklyReminders by vm.weeklyReminders.collectAsStateWithLifecycle()

    val isPinVisible by vm.isPinOverlayVisible.collectAsStateWithLifecycle()
    val pinStaffId by vm.pinSelectedStaffId.collectAsStateWithLifecycle()
    val pinBuffer by vm.pinBuffer.collectAsStateWithLifecycle()
    val pinError by vm.pinError.collectAsStateWithLifecycle()
    val keepUnlocked by vm.keepUnlockedSession.collectAsStateWithLifecycle()

    val posSearch by vm.posSearchQuery.collectAsStateWithLifecycle()
    val selectedCat by vm.selectedCategoryId.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val cartPayMode by vm.cartPayMode.collectAsStateWithLifecycle()
    val receiptModalSale by vm.receiptModalSale.collectAsStateWithLifecycle()

    val bespokeDraft by vm.bespokeDraft.collectAsStateWithLifecycle()
    val copySizesIdx by vm.copySizesSourceIdx.collectAsStateWithLifecycle()

    val docPrintOrder by vm.docPrintOrder.collectAsStateWithLifecycle()
    val docPrintTab by vm.docPrintTab.collectAsStateWithLifecycle()
    val settlementOrder by vm.settlementOrder.collectAsStateWithLifecycle()
    val kotBanner by vm.kotBanner.collectAsStateWithLifecycle()

    val productEditor by vm.productEditor.collectAsStateWithLifecycle()
    val barcodePrinter by vm.barcodePrinter.collectAsStateWithLifecycle()
    val ordersSearch by vm.ordersSearchQuery.collectAsStateWithLifecycle()
    val ordersFilter by vm.ordersStatusFilter.collectAsStateWithLifecycle()
    val cloudSyncStatus by vm.cloudSyncStatus.collectAsStateWithLifecycle()

    val intercomCalls by vm.intercomCalls.collectAsStateWithLifecycle()
    val unreadIntercomCount by vm.unreadIntercomCount.collectAsStateWithLifecycle()
    val intercomBanner by vm.intercomBanner.collectAsStateWithLifecycle()
    val isIntercomOpen by vm.isIntercomOpen.collectAsStateWithLifecycle()
    val staffPhones by vm.staffPhones.collectAsStateWithLifecycle()
    val playingIntercomId by vm.playingIntercomId.collectAsStateWithLifecycle()

    val allowedWorkspaces by vm.allowedWorkspaces.collectAsStateWithLifecycle()
    val primaryTabs by vm.primaryNavTabs.collectAsStateWithLifecycle()
    val workTickOptions by vm.workTickOptions.collectAsStateWithLifecycle()
    val customerCallLogs by vm.customerCallLogs.collectAsStateWithLifecycle()
    val appAccessLogs by vm.appAccessLogs.collectAsStateWithLifecycle()
    val bgMonitorEnabled by vm.bgMonitorEnabled.collectAsStateWithLifecycle()
    val shiftHistory by vm.shiftHistory.collectAsStateWithLifecycle()
    val activeStaffOpenShift by vm.activeStaffOpenShift.collectAsStateWithLifecycle()
    val activeStaffLastClosedShift by vm.activeStaffLastClosedShift.collectAsStateWithLifecycle()
    val pinOpeningBalanceInput by vm.pinOpeningBalanceInput.collectAsStateWithLifecycle()
    val isShiftClosingDialogOpen by vm.isShiftClosingDialogOpen.collectAsStateWithLifecycle()
    val boundCompanyId by vm.boundCompanyId.collectAsStateWithLifecycle()
    val isOnboardingSaving by vm.isOnboardingSaving.collectAsStateWithLifecycle()
    val onboardingError by vm.onboardingError.collectAsStateWithLifecycle()
    val role = activeStaff?.role
    val isAdmin = role == "admin"
    val isCuttingMaster = role == "cutting_master"
    val isTailorOnly = role == "tailor"
    val isWorkshopRestricted = isCuttingMaster || isTailorOnly
    val homeWorkspace = allowedWorkspaces.firstOrNull() ?: AtelierWorkspace.POS

    val context = LocalContext.current
    val appScope = rememberCoroutineScope()
    var askedNotifPerm by remember { mutableStateOf(false) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            appScope.launch(Dispatchers.IO) {
                WorkshopMonitorService.startIfEnabled(context, allowForegroundService = true)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            KotNotificationHelper.ensureChannel(context)
        }
        if (!askedNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotifPerm = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        vm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(role, isPinVisible, workspace) {
        if (!isPinVisible && workspace !in allowedWorkspaces) {
            vm.navigateTo(homeWorkspace)
        }
    }

    BackHandler(enabled = !isPinVisible && workspace != homeWorkspace) {
        vm.navigateTo(homeWorkspace)
    }

    if (activeCompany != null && boundCompanyId != activeCompany.id) {
        BrandStartupLoadingScreen(
            shopName = activeCompany.shopName.ifBlank { shop.name },
            shopNameAr = activeCompany.shopNameAr.ifBlank { shop.nameAr }
        )
        return
    }

    if (staffList.isEmpty()) {
        if (activeCompany != null) {
            CompanyOnboardingSetupScreen(
                company = activeCompany,
                shop = shop,
                isBusy = isOnboardingSaving,
                errorMessage = onboardingError,
                onCompleteSetup = { sName, sAr, ph, t, addr, oName, oPin, incSales, slsName, slsPin, incWork, wName, wPin, wRole, wRate, openBal ->
                    vm.completeNewCompanyOnboarding(
                        company = activeCompany,
                        shopName = sName,
                        shopNameAr = sAr,
                        phone = ph,
                        trn = t,
                        address = addr,
                        ownerName = oName,
                        ownerPin = oPin,
                        includeSalesman = incSales,
                        salesmanName = slsName,
                        salesmanPin = slsPin,
                        includeWorkshopStaff = incWork,
                        workshopName = wName,
                        workshopPin = wPin,
                        workshopRole = wRole,
                        workshopPieceRate = wRate,
                        openingBalanceInput = openBal
                    )
                },
                onSwitchCompany = onSwitchCompany,
                onSignOut = onSignOut
            )
        } else {
            BrandStartupLoadingScreen(shopName = shop.name, shopNameAr = shop.nameAr)
        }
        return
    }

    if (isPinVisible) {
        PinLoginScreen(
            shop = shop,
            staffList = staffList,
            selectedStaffId = pinStaffId,
            pinBuffer = pinBuffer,
            pinError = pinError,
            keepUnlocked = keepUnlocked,
            lastOpenedRecord = appAccessLogs.firstOrNull(),
            openingBalanceInput = pinOpeningBalanceInput,
            balanceSuggestion = remember(pinStaffId, shiftHistory) { vm.getPinStaffBalanceSuggestion(pinStaffId) },
            onOpeningBalanceChange = vm::updatePinOpeningBalanceInput,
            onSelectStaff = vm::selectPinStaff,
            onDigit = vm::onPinDigit,
            onBackspace = vm::onPinBackspace,
            onClear = vm::onPinClear,
            onSubmit = vm::submitPin,
            onToggleKeepUnlocked = vm::setKeepUnlocked
        )
        return
    }

    var showCustomerDirectoryPopup by remember { mutableStateOf(false) }
    var selectedGlobalCustomerKey by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val kc = LocalKifafColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = kc.pageBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                AtelierTopHeader(
                    shopName = shop.name,
                    shopNameAr = shop.nameAr,
                    logoPath = shop.logoPath,
                    staffName = activeStaff?.name ?: "Staff",
                    staffRole = activeStaff?.roleLabel ?: "Atelier",
                    staffAvatar = activeStaff?.avatar ?: "M",
                    isDarkTheme = isDarkTheme,
                    canViewClients = !isWorkshopRestricted,
                    canManageCatalog = isAdmin,
                    canViewDashboard = isAdmin,
                    canOpenSettings = isAdmin,
                    unreadIntercomCount = unreadIntercomCount,
                    onToggleTheme = vm::toggleTheme,
                    onOpenClients = { showCustomerDirectoryPopup = true },
                    onOpenIntercom = vm::openIntercom,
                    onOpenAddModel = {
                        if (workspace == AtelierWorkspace.POS) {
                            vm.openProductEditor(null, defaultCategoryId = "cat_readymade", readyMadeOnly = true)
                        } else {
                            vm.openProductEditor(null)
                        }
                    },
                    onOpenBarcodes = { vm.openBarcodePrinter(null) },
                    onOpenDashboard = { vm.navigateTo(AtelierWorkspace.DASHBOARD) },
                    onOpenSettings = { vm.navigateTo(AtelierWorkspace.SETTINGS) },
                    onSwitchStaff = vm::openSwitchStaffOverlay,
                    openShiftBalance = activeStaffOpenShift?.openingBalance,
                    lastClosedBalance = activeStaffLastClosedShift?.closingBalance,
                    onOpenShiftBalance = vm::openShiftClosingDialog,
                    isSuperAdmin = isSuperAdmin,
                    hasCloudAccount = activeCompany != null,
                    onSwitchCompany = onSwitchCompany,
                    onOpenSuperAdmin = onOpenSuperAdmin,
                    onSignOut = onSignOut
                )
            },
            bottomBar = {
                if (!isExpanded && primaryTabs.size > 1) {
                    NavigationBar(
                        containerColor = NavyObsidian,
                        contentColor = GoldLight
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = workspace == tab
                            val badgeCount = when (tab) {
                                AtelierWorkspace.ORDERS -> pendingOrdersCount
                                AtelierWorkspace.KOT -> kotPendingCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.navigateTo(tab) },
                                icon = { WorkspaceIcon(tab = tab, badgeCount = badgeCount) },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyObsidian,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = BurnishedGold,
                                    unselectedIconColor = GoldLight.copy(alpha = 0.78f),
                                    unselectedTextColor = GoldLight.copy(alpha = 0.78f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                intercomBanner?.let { incoming ->
                    Surface(
                        color = androidx.compose.ui.graphics.Color(0xFF991B1B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("incoming_intercom_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "INTERCOM CALL: ${incoming.senderName} → ${incoming.targetName}",
                                    color = BurnishedGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = incoming.message + if (incoming.orderRef.isNotBlank()) " (#${incoming.orderRef})" else "",
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (incoming.audioB64.isNotBlank()) {
                                IconButton(
                                    onClick = { vm.togglePlayIntercomAudio(incoming) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (playingIntercomId == incoming.id) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Play voice call",
                                        tint = PureWhite
                                    )
                                }
                            }
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    vm.sendIntercomCall(
                                        targetRole = incoming.senderRole,
                                        targetName = incoming.senderName,
                                        message = "✅ Coming / Received",
                                        orderRef = incoming.orderRef,
                                        audioB64 = "",
                                        isReply = true
                                    )
                                    vm.dismissIntercomBanner()
                                }
                            ) {
                                Text("Coming", color = GoldLight, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            }
                            IconButton(
                                onClick = vm::dismissIntercomBanner,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Dismiss call banner", tint = PureWhite)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isExpanded && allowedWorkspaces.size > 1) {
                    NavigationRail(
                        containerColor = NavyObsidian,
                        contentColor = GoldLight,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        allowedWorkspaces.forEach { tab ->
                            val selected = workspace == tab
                            val badgeCount = when (tab) {
                                AtelierWorkspace.ORDERS -> pendingOrdersCount
                                AtelierWorkspace.KOT -> kotPendingCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(tab) },
                                icon = { WorkspaceIcon(tab = tab, badgeCount = badgeCount) },
                                label = { Text(tab.label, fontSize = 10.5.sp, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyObsidian,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = BurnishedGold,
                                    unselectedIconColor = GoldLight.copy(alpha = 0.78f),
                                    unselectedTextColor = GoldLight.copy(alpha = 0.78f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (workspace) {
                        AtelierWorkspace.POS -> PosRegisterScreen(
                            isExpandedWidth = isExpanded,
                            shop = shop,
                            products = products,
                            categories = categories,
                            retailSales = retailSales,
                            searchQuery = posSearch,
                            selectedCategoryId = selectedCat,
                            cartItems = cartItems,
                            cartPayMode = cartPayMode,
                            canManageBills = isAdmin,
                            parseSaleItems = vm::parseSaleItems,
                            onSearchChange = vm::updatePosSearch,
                            onCategorySelect = vm::selectCategory,
                            onAddCategory = { name -> vm.addCategory(name, selectInPos = true) },
                            onAddToCart = vm::addToCart,
                            onChangeCartQty = vm::changeCartQty,
                            onClearCart = vm::clearCart,
                            onPayModeChange = vm::setCartPayMode,
                            onCheckout = vm::checkoutRetailCart,
                            onOpenAddModel = if (isAdmin) { { vm.openProductEditor(null, defaultCategoryId = "cat_readymade", readyMadeOnly = true) } } else null,
                            onOpenBarcodeForProduct = { id -> vm.openBarcodePrinter(id) },
                            onScanBarcodeToCart = vm::scanBarcodeToCart,
                            onAddModelWithBarcode = if (isAdmin) { { code -> vm.openProductEditor(null, code, defaultCategoryId = "cat_readymade", readyMadeOnly = true) } } else null,
                            onViewSaleReceipt = vm::openPosSaleReceipt,
                            onRefundSale = vm::refundRetailSale,
                            onDeleteSale = vm::deleteRetailSale
                        )
                        AtelierWorkspace.BESPOKE -> BespokeOrderScreen(
                            draft = bespokeDraft,
                            isVip = vm.isLoyalCustomer(bespokeDraft.customerName, bespokeDraft.mobile),
                            shop = shop,
                            matchedCustomer = remember(bespokeDraft.customerName, bespokeDraft.mobile, customerSummaries) {
                                vm.findCustomerSummaryFor(bespokeDraft.customerName, bespokeDraft.mobile)
                            },
                            staffList = staffList,
                            tailors = tailors,
                            products = products,
                            workTickOptions = workTickOptions,
                            onAddWorkTickOption = vm::addWorkTickOption,
                            parseAbayas = vm::parseOrderAbayas,
                            searchPastCustomers = vm::searchPastCustomers,
                            onApplyPastCustomer = vm::applyPastCustomer,
                            onApplyPastPiece = vm::applyPastPieceToCurrentDraft,
                            onUpdateMeta = vm::updateBespokeMeta,
                            onUpdateAbaya = vm::updateAbayaItem,
                            onApplyModel = vm::applyModelToAbaya,
                            onUploadRefPhoto = vm::uploadAbayaRefPhoto,
                            onUploadWorkPhoto = vm::uploadAbayaWorkPhoto,
                            onAddModelStroke = vm::addModelSketchStroke,
                            onUndoModelStroke = vm::undoModelSketchStroke,
                            onClearModelStrokes = vm::clearModelSketchStrokes,
                            onAddExtraStroke = vm::addExtraChartStroke,
                            onUndoExtraStroke = vm::undoExtraChartStroke,
                            onClearExtraStrokes = vm::clearExtraChartStrokes,
                            onAddShawlStroke = vm::addShawlChartStroke,
                            onUndoShawlStroke = vm::undoShawlChartStroke,
                            onClearShawlStrokes = vm::clearShawlChartStrokes,
                            onAddAbaya = vm::addAbayaCard,
                            onRemoveAbaya = vm::removeAbayaCard,
                            onOpenCopySizes = vm::openCopySizesPopup,
                            onResetDraft = vm::resetBespokeDraft,
                            onSubmitOrder = vm::submitBespokeOrder
                        )
                        AtelierWorkspace.ORDERS -> OrdersAndDeliveryScreen(
                            shop = shop,
                            orders = orders,
                            customers = customerSummaries,
                            callLogs = customerCallLogs,
                            weeklyReminders = weeklyReminders,
                            searchQuery = ordersSearch,
                            statusFilter = ordersFilter,
                            canManageBills = isAdmin,
                            parseAbayas = vm::parseOrderAbayas,
                            onSearchChange = vm::updateOrdersSearch,
                            onStatusFilterChange = vm::updateOrdersStatusFilter,
                            onSyncCloud = vm::syncCloudOrders,
                            onNewOrderClick = { vm.navigateTo(AtelierWorkspace.BESPOKE) },
                            onStartOrderForCustomer = vm::startNewOrderForCustomer,
                            onStartOrderWithPiece = vm::startOrderWithAbayaPiece,
                            onOpenPrint = vm::openDocPrintModal,
                            onOpenSettlement = vm::openSettlementModal,
                            onRecordWeeklyReminder = vm::markWeeklyReminderSent,
                            onCallCustomer = vm::recordCustomerCall,
                            onRefundOrder = vm::refundBespokeOrder,
                            onDeleteOrder = vm::deleteBespokeOrder
                        )
                        AtelierWorkspace.KOT -> CuttingKotScreen(
                            shop = shop,
                            orders = orders,
                            kotBanner = kotBanner,
                            canSettleOrders = !isWorkshopRestricted,
                            isTailorOnly = isTailorOnly,
                            activeTailorName = activeStaff?.name.orEmpty(),
                            bgMonitorEnabled = bgMonitorEnabled,
                            onToggleBgMonitor = vm::setBgMonitorEnabled,
                            parseAbayas = vm::parseOrderAbayas,
                            onDismissBanner = vm::dismissKotBanner,
                            onTestBell = vm::testKotBell,
                            onSyncCloud = vm::syncCloudOrders,
                            onAdvanceStatus = vm::advanceOrderStatus,
                            onPrintGatePass = { o -> vm.openDocPrintModal(o, DocPrintTab.KOT) }
                        )
                        AtelierWorkspace.DASHBOARD -> if (isAdmin) {
                            DashboardScreen(
                                shop = shop,
                                orders = orders,
                                retailSales = retailSales,
                                expenses = expenses,
                                products = products,
                                staffList = staffList,
                                activeStaff = activeStaff,
                                shiftHistory = shiftHistory,
                                activeOpenShift = activeStaffOpenShift,
                                lastClosedShift = activeStaffLastClosedShift,
                                weeklyReminders = weeklyReminders,
                                callLogs = customerCallLogs,
                                appAccessLogs = appAccessLogs,
                                parseAbayas = vm::parseOrderAbayas,
                                parseSaleItems = vm::parseSaleItems,
                                getOrderAdvancePayMode = vm::getOrderAdvancePayMode,
                                computeLiveMetricsForShift = vm::computeLiveMetricsForShift,
                                onOpenShiftClosingDialog = vm::openShiftClosingDialog,
                                onUpdateOpeningBalance = vm::updateActiveStaffOpeningBalance,
                                onAddModel = { vm.openProductEditor(null) },
                                onEditModel = { p -> vm.openProductEditor(p) },
                                onBarcodeModel = { id -> vm.openBarcodePrinter(id) },
                                onAddExpense = vm::addExpense,
                                onDeleteExpense = vm::deleteExpense,
                                onRecordWeeklyReminder = vm::markWeeklyReminderSent,
                                onCallCustomer = vm::recordCustomerCall,
                                onOpenOrder = { o -> vm.openDocPrintModal(o, DocPrintTab.ALL) },
                                onToast = vm::emitToast
                            )
                        }
                        AtelierWorkspace.SETTINGS -> if (isAdmin) {
                            SettingsScreen(
                                shop = shop,
                                staffList = staffList,
                                categories = categories,
                                tailors = tailors,
                                appAccessLogs = appAccessLogs,
                                cloudSyncStatus = cloudSyncStatus,
                                isDarkTheme = isDarkTheme,
                                bgMonitorEnabled = bgMonitorEnabled,
                                activeCompany = activeCompany,
                                userEmail = userEmail,
                                isSuperAdmin = isSuperAdmin,
                                onSwitchCompany = onSwitchCompany,
                                onOpenSuperAdmin = onOpenSuperAdmin,
                                onSignOut = onSignOut,
                                onToggleTheme = vm::setDarkTheme,
                                onToggleBgMonitor = vm::setBgMonitorEnabled,
                                onTestNotification = vm::testKotBell,
                                onSaveShop = vm::saveShopSettings,
                                onSyncNow = vm::syncCloudOrders,
                                onUploadLogo = vm::uploadShopLogo,
                                onRemoveLogo = vm::removeShopLogo,
                                onAddStaff = vm::addStaffMember,
                                onUpdateStaffPin = vm::updateStaffPin,
                                onDeleteStaff = vm::deleteStaff,
                                onAddCategory = { n -> vm.addCategory(n) },
                                onDeleteCategory = vm::deleteCategory,
                                onAddTailor = vm::addTailor,
                                onDeleteTailor = vm::deleteTailor,
                                onBuildExportHtml = vm::buildExportHtmlString,
                                onBuildFullBackupJson = vm::buildFullBackupJsonString,
                                onInspectBackupJson = vm::inspectBackupJson,
                                onRestoreBackupJson = vm::restoreFullBackupJson
                            )
                        }
                    }
                }
            }
            }
        }
    }

    receiptModalSale?.let { (sale, items) ->
        PosReceiptDialog(
            shop = shop,
            sale = sale,
            items = items,
            onDismiss = vm::closePosReceiptModal
        )
    }

    copySizesIdx?.let { sourceIdx ->
        CopySizesDialog(
            sourceIdx = sourceIdx,
            draft = bespokeDraft,
            onDismiss = vm::closeCopySizesPopup,
            onAddAndCopy = {
                vm.closeCopySizesPopup()
                vm.addAbayaCard(true)
            },
            onApplyCopy = { targets -> vm.applyCopySizes(sourceIdx, targets) }
        )
    }

    docPrintOrder?.let { order ->
        DocPrintCenterDialog(
            shop = shop,
            order = order,
            abayas = vm.parseOrderAbayas(order),
            activeTab = if (isWorkshopRestricted) DocPrintTab.KOT else docPrintTab,
            canViewPrices = !isWorkshopRestricted,
            onSwitchTab = vm::switchDocPrintTab,
            onDismiss = vm::closeDocPrintModal
        )
    }

    settlementOrder?.let { order ->
        DeliverySettlementDialog(
            order = order,
            onDismiss = vm::closeSettlementModal,
            onConfirm = vm::confirmSettlement
        )
    }

    if (productEditor.isOpen && isAdmin) {
        ProductEditorDialog(
            state = productEditor,
            categories = categories,
            nextModelNumber = { vm.nextModelNumber(productEditor.categoryId) },
            nextBarcodeNumber = vm::nextBarcodeNumber,
            onUpdateState = vm::updateProductEditor,
            onAddCategory = { name -> vm.addCategory(name, selectInEditor = true) },
            onPickPhoto = vm::loadProductEditorPhoto,
            onPickCustomPng = vm::loadCustomPngSketch,
            onSliderChange = vm::regenerateSketchFromDetail,
            onSave = vm::saveProductFromEditor,
            onDismiss = vm::closeProductEditor
        )
    }

    if (barcodePrinter.isOpen && !isWorkshopRestricted) {
        BarcodePrinterDialog(
            shop = shop,
            state = barcodePrinter,
            products = products,
            onUpdate = vm::updateBarcodePrinter,
            onDismiss = vm::closeBarcodePrinter
        )
    }

    if (isIntercomOpen) {
        IntercomDialog(
            activeStaff = activeStaff,
            staffList = staffList,
            calls = intercomCalls,
            staffPhones = staffPhones,
            playingCallId = playingIntercomId,
            onDismiss = vm::closeIntercom,
            onSendCall = vm::sendIntercomCall,
            onSavePhone = vm::saveStaffPhone,
            onTogglePlayAudio = vm::togglePlayIntercomAudio,
            onToast = vm::emitToast
        )
    }

    if (showCustomerDirectoryPopup && !isWorkshopRestricted) {
        CustomerDirectoryPopupDialog(
            customers = customerSummaries,
            callLogs = customerCallLogs,
            onCallCustomer = vm::recordCustomerCall,
            onSelectCustomer = { c ->
                selectedGlobalCustomerKey = c.key
            },
            onDismiss = { showCustomerDirectoryPopup = false }
        )
    }

    selectedGlobalCustomerKey?.let { key ->
        val customer = customerSummaries.firstOrNull { it.key == key }
        if (customer != null) {
            CustomerDetailsDialog(
                shop = shop,
                customer = customer,
                callLogs = customerCallLogs,
                onCallCustomer = vm::recordCustomerCall,
                parseAbayas = vm::parseOrderAbayas,
                onDismiss = { selectedGlobalCustomerKey = null },
                onNewOrderForCustomer = { cust ->
                    selectedGlobalCustomerKey = null
                    showCustomerDirectoryPopup = false
                    vm.startNewOrderForCustomer(cust)
                },
                onApplyPieceToOrder = { cust, ab, withModel ->
                    selectedGlobalCustomerKey = null
                    showCustomerDirectoryPopup = false
                    vm.startOrderWithAbayaPiece(cust, ab, withModel)
                },
                onOpenPrint = vm::openDocPrintModal,
                onShareOrderPdf = { orderItem, tab ->
                    AtelierPrintManager.shareBespokePdfToWhatsApp(
                        context = context,
                        shop = shop,
                        order = orderItem,
                        abayas = vm.parseOrderAbayas(orderItem),
                        tab = tab
                    )
                },
                onOpenSettlement = vm::openSettlementModal
            )
        }
    }

    if (isShiftClosingDialogOpen) {
        val liveMetrics = remember(activeStaffOpenShift, orders, retailSales, expenses, shiftHistory) {
            vm.computeLiveMetricsForShift(activeStaffOpenShift)
        }
        ShiftBalanceDialog(
            activeStaff = activeStaff,
            openShift = activeStaffOpenShift,
            lastClosedShift = activeStaffLastClosedShift,
            liveMetrics = liveMetrics,
            onUpdateOpeningBalance = vm::updateActiveStaffOpeningBalance,
            onConfirmCloseShift = vm::confirmCloseShift,
            onDismiss = vm::closeShiftClosingDialog
        )
    }
}

@Composable
private fun WorkspaceIcon(tab: AtelierWorkspace, badgeCount: Int) {
    val icon = when (tab) {
        AtelierWorkspace.POS -> Icons.Default.ShoppingBag
        AtelierWorkspace.BESPOKE -> Icons.Default.ContentCut
        AtelierWorkspace.ORDERS -> Icons.Default.ReceiptLong
        AtelierWorkspace.KOT -> Icons.Default.PointOfSale
        AtelierWorkspace.DASHBOARD -> Icons.Default.Analytics
        AtelierWorkspace.SETTINGS -> Icons.Default.Settings
    }
    if (badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(badgeCount.toString()) } }) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}

@Composable
private fun AtelierTopHeader(
    shopName: String,
    shopNameAr: String,
    logoPath: String,
    staffName: String,
    staffRole: String,
    staffAvatar: String,
    isDarkTheme: Boolean,
    canViewClients: Boolean,
    canManageCatalog: Boolean,
    canViewDashboard: Boolean,
    canOpenSettings: Boolean,
    unreadIntercomCount: Int,
    onToggleTheme: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenIntercom: () -> Unit,
    onOpenAddModel: () -> Unit,
    onOpenBarcodes: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchStaff: () -> Unit,
    openShiftBalance: Double? = null,
    lastClosedBalance: Double? = null,
    onOpenShiftBalance: () -> Unit = {},
    isSuperAdmin: Boolean = false,
    hasCloudAccount: Boolean = false,
    onSwitchCompany: () -> Unit = {},
    onOpenSuperAdmin: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        color = NavyObsidian,
        shadowElevation = 4.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NavySlate)
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoFile by produceState<File?>(initialValue = null, key1 = logoPath) {
                            value = withContext(Dispatchers.IO) {
                                logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                            }
                        }
                        val fallbackPainter = painterResource(id = R.drawable.kifaf_brand_logo)
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = shopName,
                                placeholder = fallbackPainter,
                                error = fallbackPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = fallbackPainter,
                                contentDescription = shopName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shopName,
                            color = PureWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$shopNameAr • $staffName ($staffRole)",
                            color = GoldLight,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                            tint = GoldLight
                        )
                    }
                    if (canViewClients) {
                        IconButton(
                            onClick = onOpenClients,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_clients_btn")
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = "Customer Details & Lookup", tint = GoldLight)
                        }
                    }
                    IconButton(
                        onClick = onOpenIntercom,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_intercom_btn")
                    ) {
                        if (unreadIntercomCount > 0) {
                            BadgedBox(badge = { Badge { Text(unreadIntercomCount.toString()) } }) {
                                Icon(Icons.Default.PhoneInTalk, contentDescription = "Atelier Intercom", tint = BurnishedGold)
                            }
                        } else {
                            Icon(Icons.Default.PhoneInTalk, contentDescription = "Atelier Intercom", tint = BurnishedGold)
                        }
                    }
                    if (canManageCatalog) {
                        IconButton(
                            onClick = onOpenAddModel,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_add_model_btn")
                        ) {
                            Icon(Icons.Default.AddBox, contentDescription = "Add Model", tint = GoldLight)
                        }
                        IconButton(
                            onClick = onOpenBarcodes,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_barcodes_btn")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = "Barcodes", tint = GoldLight)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GoldDark)
                            .border(1.5.dp, PureWhite.copy(alpha = 0.85f), CircleShape)
                            .clickable(onClick = onSwitchStaff)
                            .testTag("hdr_switch_staff_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(staffAvatar, color = PureWhite, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_more_menu_btn")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More tools", tint = PureWhite)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (canViewClients) {
                                DropdownMenuItem(
                                    text = { Text("Customer Details & Lookup") },
                                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenClients() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                onClick = { menuOpen = false; onToggleTheme() }
                            )
                            if (canViewDashboard) {
                                DropdownMenuItem(
                                    text = { Text("Dashboard & VAT Reports") },
                                    leadingIcon = { Icon(Icons.Default.Analytics, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenDashboard() }
                                )
                            }
                            if (canOpenSettings) {
                                DropdownMenuItem(
                                    text = { Text("Settings & Staff PINs") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenSettings() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Account Shift & Cash Drawer") },
                                leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                                modifier = Modifier.testTag("menu_shift_balance"),
                                onClick = { menuOpen = false; onOpenShiftBalance() }
                            )
                            DropdownMenuItem(
                                text = { Text("Switch Staff / Lock") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                onClick = { menuOpen = false; onSwitchStaff() }
                            )
                            if (isSuperAdmin) {
                                DropdownMenuItem(
                                    text = { Text("Super Admin Console") },
                                    leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenSuperAdmin() }
                                )
                            }
                            if (hasCloudAccount) {
                                DropdownMenuItem(
                                    text = { Text("Switch Company License") },
                                    leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                                    onClick = { menuOpen = false; onSwitchCompany() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign Out Google Account") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                                    onClick = { menuOpen = false; onSignOut() }
                                )
                            }
                        }
                    }
                }
            }
            Surface(
                color = NavySlate,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenShiftBalance)
                    .testTag("hdr_shift_balance_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Account Shift Balance",
                            tint = BurnishedGold,
                            modifier = Modifier.size(15.dp)
                        )
                        val openTxt = AtelierPrintManager.formatMoney(openShiftBalance ?: 0.0)
                        val closeTxt = lastClosedBalance?.let { AtelierPrintManager.formatMoney(it) } ?: "—"
                        Text(
                            text = "Open: $openTxt  •  Last Close: $closeTxt",
                            color = GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Close Shift →",
                        color = BurnishedGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BurnishedGold)
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun BrandStartupLoadingScreen(
    shopName: String,
    shopNameAr: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(NavySlate, Color(0xFF090D16))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(NavyObsidian)
                    .border(2.dp, BurnishedGold, RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kifaf_brand_logo),
                    contentDescription = shopName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = shopName.ifBlank { "KIFAF COUTURE" },
                color = PureWhite,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = shopNameAr.ifBlank { "كفاف للأزياء الراقية" },
                color = GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            CircularProgressIndicator(
                color = BurnishedGold,
                trackColor = NavySlate,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
