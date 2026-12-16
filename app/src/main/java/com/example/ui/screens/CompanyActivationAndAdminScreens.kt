package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.cloud.CompanyPlan
import com.example.cloud.CompanyStatus
import com.example.cloud.CompanyTenant
import com.example.cloud.DEFAULT_KIFAF_COMPANY_CODE
import com.example.cloud.SuperAdminWebExporter
import com.example.cloud.TenantViewModel
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CompanyActivationScreen(
    userEmail: String,
    userDisplayName: String,
    isSuperAdmin: Boolean,
    isBusy: Boolean,
    joinedCompanies: List<CompanyTenant>,
    bannerMessages: kotlinx.coroutines.flow.Flow<String>,
    onActivateCode: (String) -> Unit,
    onSelectCompany: (CompanyTenant) -> Unit,
    onOpenSuperAdmin: () -> Unit,
    onQuickEnterKifaf: () -> Unit,
    onSignOut: () -> Unit
) {
    val kc = LocalKifafColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var licenseInput by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        bannerMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = kc.pageBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(20.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.kifaf_brand_logo),
                            contentDescription = "KIFAF Couture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Company Workspace Activation",
                            color = BurnishedGold,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        Text(
                            text = userDisplayName.ifBlank { userEmail },
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userEmail,
                            color = GoldLight,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("activation_sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign Out",
                            tint = GoldLight
                        )
                    }
                }
            }

            if (isSuperAdmin) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.5.dp, BurnishedGold)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = kc.goldText)
                            Text(
                                text = "Super Admin Access Detected",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = kc.textPrimary
                            )
                        }
                        Text(
                            text = "Manage all subscribing tailoring shops, create activation license keys, suspend/renew plans, or export the standalone Super Admin Website.",
                            fontSize = 12.sp,
                            color = kc.textMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenSuperAdmin,
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("open_super_admin_btn")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Super Admin", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onQuickEnterKifaf,
                                enabled = !isBusy,
                                border = BorderStroke(1.5.dp, BurnishedGold),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("quick_enter_kifaf_btn")
                            ) {
                                Text(
                                    text = "Open KIFAF Shop",
                                    fontWeight = FontWeight.Bold,
                                    color = kc.goldText
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(16.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = kc.goldText)
                        Text(
                            text = "Enter Company License Code",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = kc.textPrimary
                        )
                    }
                    Text(
                        text = "Enter the activation code issued by the Super Admin (for example: KIFAF-2026) to unlock your isolated shop workspace.",
                        fontSize = 12.sp,
                        color = kc.textMuted
                    )
                    OutlinedTextField(
                        value = licenseInput,
                        onValueChange = { licenseInput = it.uppercase(Locale.US) },
                        label = { Text("License Code") },
                        placeholder = { Text("e.g. KIFAF-2026 or ALNOOR-2026") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("license_code_input")
                    )
                    Button(
                        onClick = { onActivateCode(licenseInput) },
                        enabled = !isBusy && licenseInput.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                            contentColor = if (kc.isDark) NavyObsidian else PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("activate_company_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Activate & Enter Shop", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (joinedCompanies.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Your Authorized Companies (${joinedCompanies.size})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            color = kc.textPrimary
                        )
                        joinedCompanies.forEach { company ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = kc.subtleBg,
                                border = BorderStroke(1.dp, if (company.isUsable()) BurnishedGold else CrimsonError.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isBusy) { onSelectCompany(company) }
                                    .testTag("joined_company_${company.companyCode}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = company.shopName,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = kc.textPrimary
                                        )
                                        Text(
                                            text = "${company.companyCode} • ${company.plan.uppercase(Locale.US)} • ${formatExpiryShort(company.expiresAtMillis)}",
                                            fontSize = 11.5.sp,
                                            color = kc.textMuted
                                        )
                                    }
                                    CompanyStatusChip(company)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompanyLockedScreen(
    company: CompanyTenant,
    isSuperAdmin: Boolean,
    onReactivateAsAdmin: () -> Unit,
    onSwitchCompany: () -> Unit,
    onOpenSuperAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val kc = LocalKifafColors.current
    val reason = when {
        company.status == CompanyStatus.SUSPENDED -> "This company license (${company.companyCode}) has been suspended by the Super Admin."
        company.isExpired() -> "The subscription for ${company.shopName} (${company.companyCode}) expired on ${formatExpiryShort(company.expiresAtMillis)}."
        else -> "Access for ${company.shopName} is currently locked."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyObsidian, kc.pageBg)))
            .statusBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(22.dp),
            color = kc.cardBg,
            border = BorderStroke(1.5.dp, CrimsonError)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Subscription Locked",
                    tint = CrimsonError,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Subscription Locked",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = CrimsonError
                )
                Text(
                    text = company.shopName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = kc.textPrimary
                )
                Text(
                    text = reason,
                    fontSize = 13.sp,
                    color = kc.textMuted,
                    textAlign = TextAlign.Center
                )
                if (isSuperAdmin) {
                    Button(
                        onClick = onReactivateAsAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Reactivate +30 Days (Super Admin)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenSuperAdmin,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("Open Super Admin Console", fontWeight = FontWeight.Bold, color = kc.goldText)
                    }
                }
                OutlinedButton(
                    onClick = onSwitchCompany,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Enter Different License Code", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onSignOut) {
                    Text("Sign Out", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SuperAdminDashboardScreen(
    tenantVm: TenantViewModel,
    companies: List<CompanyTenant>,
    isBusy: Boolean,
    hasActiveCompany: Boolean,
    onBack: () -> Unit,
    onEnterCompany: (CompanyTenant) -> Unit,
    onSignOut: () -> Unit
) {
    val kc = LocalKifafColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCompany by remember { mutableStateOf<CompanyTenant?>(null) }
    var deletingCompany by remember { mutableStateOf<CompanyTenant?>(null) }
    var previewWebHtml by remember { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = hasActiveCompany) {
        onBack()
    }

    LaunchedEffect(Unit) {
        tenantVm.statusBanner.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val webExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val html = SuperAdminWebExporter.buildHtml(context)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(html.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot write HTML")
                    }
                }.isSuccess
                Toast.makeText(
                    context,
                    if (ok) "Super Admin Website (.html) exported!" else "Failed to export Super Admin HTML",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val filtered = remember(companies, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) companies
        else companies.filter {
            it.shopName.lowercase(Locale.US).contains(q) ||
                it.companyCode.lowercase(Locale.US).contains(q) ||
                it.ownerEmail.lowercase(Locale.US).contains(q)
        }
    }

    Scaffold(
        containerColor = kc.pageBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = NavyObsidian, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (hasActiveCompany) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("super_admin_back_btn")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to shop", tint = GoldLight)
                            }
                        } else {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BurnishedGold)
                        }
                        Column {
                            Text(
                                text = "Super Admin Console",
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "${tenantVm.userEmail} • Multi-Company SaaS",
                                color = GoldLight,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("super_admin_signout_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out", tint = GoldLight)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // KPI Row
            item {
                val activeCount = companies.count { it.status == CompanyStatus.ACTIVE && !it.isExpired() }
                val trialCount = companies.count { it.status == CompanyStatus.TRIAL && !it.isExpired() }
                val suspendedCount = companies.count { it.status == CompanyStatus.SUSPENDED || it.isExpired() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard("Total", companies.size.toString(), BurnishedGold, Modifier.weight(1f))
                    AdminStatCard("Active", activeCount.toString(), kc.emerald, Modifier.weight(1f))
                    AdminStatCard("Trial", trialCount.toString(), kc.goldText, Modifier.weight(1f))
                    AdminStatCard("Locked", suspendedCount.toString(), kc.crimson, Modifier.weight(1f))
                }
            }

            // Primary Actions + Web Portal Export
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.5.dp, BurnishedGold)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                                ),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_company_btn")
                            ) {
                                Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Company", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { webExportLauncher.launch("super_admin_portal.html") },
                                border = BorderStroke(1.dp, kc.slateBorder),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("export_super_admin_web_btn")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Web Portal .html", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        if (companies.none { it.companyCode == DEFAULT_KIFAF_COMPANY_CODE }) {
                            OutlinedButton(
                                onClick = {
                                    tenantVm.bootstrapDefaultKifaf(com.example.data.ShopSettingsEntity())
                                },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, BurnishedGold),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("Register Flagship KIFAF Couture ($DEFAULT_KIFAF_COMPANY_CODE)", fontWeight = FontWeight.Bold, color = kc.goldText)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search shop, code or owner email") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { previewWebHtml = SuperAdminWebExporter.buildHtml(context) },
                                border = BorderStroke(1.dp, BurnishedGold),
                                modifier = Modifier.height(54.dp).testTag("preview_super_admin_web_btn")
                            ) {
                                Text("Preview", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.goldText)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            val html = SuperAdminWebExporter.buildHtml(context)
                                            val outFile = withContext(Dispatchers.IO) {
                                                val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                                                File(dir, "super_admin_portal.html").apply { writeText(html, Charsets.UTF_8) }
                                            }
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/html"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, "KIFAF SaaS Super Admin Website (HTML)")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Super Admin Website"))
                                        }
                                    }
                                },
                                modifier = Modifier.height(54.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Web HTML")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = kc.cardBg,
                        border = BorderStroke(1.dp, kc.sandBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Business, contentDescription = null, tint = kc.goldText, modifier = Modifier.size(36.dp))
                            Text("No client companies yet", fontWeight = FontWeight.Bold, color = kc.textPrimary)
                            Text(
                                "Tap 'Add Company' above to onboard your first tailoring shop and generate their activation code.",
                                fontSize = 12.sp,
                                color = kc.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { company ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, if (company.isUsable()) kc.sandBorder else CrimsonError.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(company.shopName, fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = kc.textPrimary)
                                if (company.shopNameAr.isNotBlank()) {
                                    Text(company.shopNameAr, fontSize = 12.sp, color = kc.goldText, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "Code: ${company.companyCode} • Plan: ${company.plan.uppercase(Locale.US)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textPrimary
                                )
                                Text(
                                    text = "Expires: ${formatExpiryShort(company.expiresAtMillis)} • Devices/Users: ${company.memberUids.size}",
                                    fontSize = 11.5.sp,
                                    color = kc.textMuted
                                )
                                if (company.ownerEmail.isNotBlank()) {
                                    Text("Owner: ${company.ownerEmail}", fontSize = 11.sp, color = kc.textMuted)
                                }
                            }
                            CompanyStatusChip(company)
                        }

                        HorizontalDivider(color = kc.sandBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { onEnterCompany(company) },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = GoldLight),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).height(40.dp)
                            ) {
                                Text("Open Shop", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { tenantVm.extendExpiryDays(company, 30) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("+30d", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { tenantVm.toggleSuspension(company) },
                                border = BorderStroke(1.dp, if (company.status == CompanyStatus.SUSPENDED) EmeraldSuccess else CrimsonError),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (company.status == CompanyStatus.SUSPENDED) Icons.Default.PlayCircle else Icons.Default.PauseCircle,
                                    contentDescription = null,
                                    tint = if (company.status == CompanyStatus.SUSPENDED) EmeraldSuccess else CrimsonError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (company.status == CompanyStatus.SUSPENDED) "Activate" else "Suspend",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (company.status == CompanyStatus.SUSPENDED) EmeraldSuccess else CrimsonError
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        val invite = "KIFAF Couture App Activation\nShop: ${company.shopName}\nLicense Code: ${company.companyCode}\nPlan: ${company.plan.uppercase(Locale.US)}"
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Company License", invite))
                                        Toast.makeText(context, "License copied for ${company.shopName}", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Key", fontSize = 11.5.sp)
                                }
                                TextButton(
                                    onClick = {
                                        val msg = "Assalamu Alaikum! Your ${company.shopName} Couture App is ready.\nLicense Activation Code: *${company.companyCode}*\nSign in with Google and enter this code to activate."
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://wa.me/?text=${Uri.encode(msg)}")
                                        )
                                        runCatching { context.startActivity(intent) }
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WhatsApp Key", fontSize = 11.5.sp)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingCompany = company }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${company.shopName}", tint = kc.blue)
                                }
                                if (company.companyCode != DEFAULT_KIFAF_COMPANY_CODE) {
                                    IconButton(onClick = { deletingCompany = company }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete ${company.shopName}", tint = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CompanyEditorDialog(
            initial = null,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onSave = { name, nameAr, code, email, phone, trn, address, plan, _, webhook, notes ->
                tenantVm.createCompany(
                    shopName = name,
                    shopNameAr = nameAr,
                    code = code,
                    plan = plan,
                    ownerEmail = email,
                    phone = phone,
                    trn = trn,
                    address = address,
                    webhookUrl = webhook,
                    notes = notes,
                    onCreated = { showCreateDialog = false }
                )
            }
        )
    }

    editingCompany?.let { target ->
        CompanyEditorDialog(
            initial = target,
            isBusy = isBusy,
            onDismiss = { editingCompany = null },
            onSave = { name, nameAr, _, email, phone, trn, address, plan, status, webhook, notes ->
                tenantVm.updateCompany(
                    company = target,
                    shopName = name,
                    shopNameAr = nameAr,
                    ownerEmail = email,
                    phone = phone,
                    trn = trn,
                    address = address,
                    plan = plan,
                    status = status,
                    webhookUrl = webhook,
                    notes = notes,
                    onUpdated = { editingCompany = null }
                )
            }
        )
    }

    deletingCompany?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCompany = null },
            title = { Text("Delete ${target.shopName}?") },
            text = { Text("This permanently revokes license code ${target.companyCode} and blocks login for its shop users.") },
            confirmButton = {
                Button(
                    onClick = {
                        tenantVm.deleteCompany(target)
                        deletingCompany = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = PureWhite)
                ) {
                    Text("Delete Company")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCompany = null }) { Text("Cancel") }
            }
        )
    }

    previewWebHtml?.let { htmlContent ->
        AlertDialog(
            onDismissRequest = { previewWebHtml = null },
            title = { Text("Super Admin Website Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Previewing super_admin_portal.html. Export & open in Chrome/Firebase Hosting for full Google Sign-In popup support.",
                        fontSize = 11.5.sp,
                        color = kc.textMuted
                    )
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                loadDataWithBaseURL(
                                    "https://gen-lang-client-0818289865.firebaseapp.com/",
                                    htmlContent,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, kc.sandBorder, RoundedCornerShape(10.dp))
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    previewWebHtml = null
                    webExportLauncher.launch("super_admin_portal.html")
                }) {
                    Text("Export .html")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewWebHtml = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CompanyEditorDialog(
    initial: CompanyTenant?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        nameAr: String,
        code: String,
        email: String,
        phone: String,
        trn: String,
        address: String,
        plan: String,
        status: String,
        webhook: String,
        notes: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.shopName.orEmpty()) }
    var nameAr by remember { mutableStateOf(initial?.shopNameAr.orEmpty()) }
    var code by remember {
        mutableStateOf(
            initial?.companyCode ?: "SHOP-${(System.currentTimeMillis() % 9000 + 1000)}"
        )
    }
    var email by remember { mutableStateOf(initial?.ownerEmail.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var trn by remember { mutableStateOf(initial?.trn.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var plan by remember { mutableStateOf(initial?.plan ?: CompanyPlan.MONTHLY) }
    var status by remember { mutableStateOf(initial?.status ?: CompanyStatus.ACTIVE) }
    var webhook by remember { mutableStateOf(initial?.webhookUrl.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Onboard New Client Company" else "Edit ${initial.shopName}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name (EN) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Shop Name (AR)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (initial == null) code = it.uppercase(Locale.US) },
                    readOnly = initial != null,
                    label = { Text("License Activation Code *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Subscription Plan", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanyPlan.all.forEach { p ->
                        val selected = plan == p
                        OutlinedButton(
                            onClick = { plan = p },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) NavyObsidian else Color.Transparent,
                                contentColor = if (selected) GoldLight else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).height(36.dp)
                        ) {
                            Text(p.replaceFirstChar { it.uppercaseChar() }, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
                if (initial != null) {
                    Text("Status", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompanyStatus.all.forEach { st ->
                            val selected = status == st
                            OutlinedButton(
                                onClick = { status = st },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) GoldDark else Color.Transparent,
                                    contentColor = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.weight(1f).height(36.dp)
                            ) {
                                Text(st.replaceFirstChar { it.uppercaseChar() }, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Owner Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = trn, onValueChange = { trn = it }, label = { Text("UAE VAT TRN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = webhook, onValueChange = { webhook = it }, label = { Text("Optional Google Sheet /exec URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Admin Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, nameAr, code, email, phone, trn, address, plan, status, webhook, notes) },
                enabled = !isBusy && name.isNotBlank() && code.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite)
            ) {
                Text(if (initial == null) "Create Company" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminStatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = kc.cardBg,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
            Text(label, fontSize = 11.sp, color = kc.textMuted, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CompanyStatusChip(company: CompanyTenant) {
    val kc = LocalKifafColors.current
    val (bg, fg, label) = when {
        company.status == CompanyStatus.SUSPENDED -> Triple(kc.crimsonSoft, kc.crimson, "SUSPENDED")
        company.isExpired() -> Triple(kc.crimsonSoft, kc.crimson, "EXPIRED")
        company.status == CompanyStatus.TRIAL -> Triple(kc.amberSoft, kc.amberOnSoft, "TRIAL")
        else -> Triple(kc.emeraldSoft, kc.emerald, "ACTIVE")
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

fun formatExpiryShort(expiresAtMillis: Long): String {
    if (expiresAtMillis <= 0L) return "Lifetime"
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(expiresAtMillis))
}
