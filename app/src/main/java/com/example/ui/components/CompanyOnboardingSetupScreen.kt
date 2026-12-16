package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cloud.CompanyTenant
import com.example.data.ShopSettingsEntity
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate
import com.example.ui.theme.PureWhite

object CompanyOnboardingValidator {
    fun validate(
        shopName: String,
        ownerName: String,
        ownerPin: String,
        includeSalesman: Boolean,
        salesmanName: String,
        salesmanPin: String,
        includeWorkshopStaff: Boolean,
        workshopName: String,
        workshopPin: String,
        workshopPieceRate: String,
        openingBalance: String
    ): String? {
        if (shopName.trim().isEmpty()) return "Enter your shop / atelier name."
        if (ownerName.trim().isEmpty()) return "Enter the Owner / Admin name."
        val cleanOwnerPin = ownerPin.filter { it.isDigit() }
        if (cleanOwnerPin.length != 4) return "Owner PIN must be exactly 4 digits."

        val usedPins = mutableListOf(cleanOwnerPin)

        if (includeSalesman) {
            if (salesmanName.trim().isEmpty()) return "Enter the Salesman / Front Desk staff name."
            val cleanSalesPin = salesmanPin.filter { it.isDigit() }
            if (cleanSalesPin.length != 4) return "Salesman PIN must be exactly 4 digits."
            if (cleanSalesPin in usedPins) return "Salesman PIN must be different from Owner PIN."
            usedPins.add(cleanSalesPin)
        }

        if (includeWorkshopStaff) {
            if (workshopName.trim().isEmpty()) return "Enter the Cutting Master / Tailor name."
            val cleanWorkPin = workshopPin.filter { it.isDigit() }
            if (cleanWorkPin.length != 4) return "Cutting Master / Tailor PIN must be exactly 4 digits."
            if (cleanWorkPin in usedPins) return "Each staff member must have a unique 4-digit PIN."
            val rate = workshopPieceRate.trim().toDoubleOrNull()
            if (rate == null || rate < 0.0) return "Enter a valid piece rate (AED)."
        }

        val bal = openingBalance.trim().ifEmpty { "0" }.toDoubleOrNull()
        if (bal == null || bal < 0.0) return "Enter a valid starting opening balance (0 or higher)."
        return null
    }
}

@Composable
fun CompanyOnboardingSetupScreen(
    company: CompanyTenant,
    shop: ShopSettingsEntity,
    isBusy: Boolean = false,
    errorMessage: String? = null,
    onCompleteSetup: (
        shopName: String,
        shopNameAr: String,
        phone: String,
        trn: String,
        address: String,
        ownerName: String,
        ownerPin: String,
        includeSalesman: Boolean,
        salesmanName: String,
        salesmanPin: String,
        includeWorkshopStaff: Boolean,
        workshopName: String,
        workshopPin: String,
        workshopRole: String,
        workshopPieceRate: String,
        openingBalance: String
    ) -> Unit,
    onSwitchCompany: () -> Unit,
    onSignOut: () -> Unit
) {
    val kc = LocalKifafColors.current

    var shopName by rememberSaveable(company.id) {
        mutableStateOf(company.shopName.ifBlank { shop.name }.ifBlank { "" })
    }
    var shopNameAr by rememberSaveable(company.id) {
        mutableStateOf(company.shopNameAr.ifBlank { shop.nameAr })
    }
    var phone by rememberSaveable(company.id) {
        mutableStateOf(company.phone.ifBlank { shop.phone })
    }
    var trn by rememberSaveable(company.id) {
        mutableStateOf(company.trn.ifBlank { shop.trn })
    }
    var address by rememberSaveable(company.id) {
        mutableStateOf(company.address.ifBlank { shop.address })
    }

    var ownerName by rememberSaveable(company.id) { mutableStateOf("") }
    var ownerPin by rememberSaveable(company.id) { mutableStateOf("") }

    var includeSalesman by rememberSaveable(company.id) { mutableStateOf(false) }
    var salesmanName by rememberSaveable(company.id) { mutableStateOf("") }
    var salesmanPin by rememberSaveable(company.id) { mutableStateOf("") }

    var includeWorkshopStaff by rememberSaveable(company.id) { mutableStateOf(false) }
    var workshopName by rememberSaveable(company.id) { mutableStateOf("") }
    var workshopPin by rememberSaveable(company.id) { mutableStateOf("") }
    var workshopRole by rememberSaveable(company.id) { mutableStateOf("cutting_master") }
    var workshopPieceRate by rememberSaveable(company.id) { mutableStateOf("45") }

    var openingBalance by rememberSaveable(company.id) { mutableStateOf("0") }
    var localError by rememberSaveable(company.id) { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = kc.subtleBg,
        unfocusedContainerColor = kc.subtleBg,
        focusedBorderColor = BurnishedGold,
        unfocusedBorderColor = kc.slateBorder,
        focusedTextColor = kc.textPrimary,
        unfocusedTextColor = kc.textPrimary
    )

    val displayedError = localError ?: errorMessage

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyObsidian, kc.pageBg)
                )
            )
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Branded Header Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavySlate)
                                .border(1.5.dp, BurnishedGold, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.kifaf_brand_logo),
                                contentDescription = company.shopName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "New Account Setup",
                                color = BurnishedGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = company.shopName.ifBlank { "Your Atelier Workspace" },
                                color = PureWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "License: ${company.companyCode} • Isolated Private Workspace",
                                color = GoldLight,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "Create your own Owner & team PINs to start fresh with zero external orders, call logs, or staff data.",
                        color = PureWhite.copy(alpha = 0.84f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            // Section 1: Owner / Admin Account (Required)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = kc.cardBg,
                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Owner Setup",
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "1. Owner / Admin Account (Required)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = kc.textPrimary
                            )
                            Text(
                                text = "Full access to POS, Orders, Reports, Staff & Settings",
                                fontSize = 11.sp,
                                color = kc.textMuted
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it; localError = null },
                        label = { Text("Owner / Admin Full Name *") },
                        placeholder = { Text("e.g. Rashid Al Maktoum") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_owner_name_input")
                    )

                    OutlinedTextField(
                        value = ownerPin,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            ownerPin = digits
                            localError = null
                        },
                        label = { Text("Owner 4-Digit Login PIN *") },
                        placeholder = { Text("4 digits (e.g. 1234)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_owner_pin_input")
                    )
                }
            }

            // Section 2: Shop Profile
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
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
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = "Shop Profile",
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "2. Shop & Invoice Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it; localError = null },
                        label = { Text("Shop / Atelier Name *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_shop_name_input")
                    )

                    OutlinedTextField(
                        value = shopNameAr,
                        onValueChange = { shopNameAr = it },
                        label = { Text("Arabic Name (Optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_shop_name_ar_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Shop Phone") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_phone_input")
                        )
                        OutlinedTextField(
                            value = trn,
                            onValueChange = { trn = it },
                            label = { Text("VAT TRN") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_trn_input")
                        )
                    }

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Shop Location / Address (Optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_address_input")
                    )
                }
            }

            // Section 3: Optional Team Accounts (Salesman & Master / Tailor)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Optional Staff",
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "3. Add Team Members (Optional)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = kc.textPrimary
                            )
                            Text(
                                text = "You can also add or edit staff anytime in Settings",
                                fontSize = 11.sp,
                                color = kc.textMuted
                            )
                        }
                    }

                    // Optional Front Desk / Salesman toggle
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, if (includeSalesman) BurnishedGold else kc.sandBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add Salesman / Front Desk",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        text = "POS & Bespoke orders (no Settings or VAT totals)",
                                        fontSize = 11.sp,
                                        color = kc.textMuted
                                    )
                                }
                                Switch(
                                    checked = includeSalesman,
                                    onCheckedChange = { includeSalesman = it; localError = null },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NavyObsidian,
                                        checkedTrackColor = BurnishedGold
                                    ),
                                    modifier = Modifier.testTag("onboarding_salesman_toggle")
                                )
                            }
                            AnimatedVisibility(visible = includeSalesman) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = salesmanName,
                                        onValueChange = { salesmanName = it; localError = null },
                                        label = { Text("Salesman Name *") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_salesman_name_input")
                                    )
                                    OutlinedTextField(
                                        value = salesmanPin,
                                        onValueChange = { raw ->
                                            salesmanPin = raw.filter { it.isDigit() }.take(4)
                                            localError = null
                                        },
                                        label = { Text("Salesman 4-Digit PIN *") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_salesman_pin_input")
                                    )
                                }
                            }
                        }
                    }

                    // Optional Cutting Master / Tailor toggle
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, if (includeWorkshopStaff) BurnishedGold else kc.sandBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Add Cutting Master / Tailor",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        text = "Cutting tickets, measurements & work drawings",
                                        fontSize = 11.sp,
                                        color = kc.textMuted
                                    )
                                }
                                Switch(
                                    checked = includeWorkshopStaff,
                                    onCheckedChange = { includeWorkshopStaff = it; localError = null },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NavyObsidian,
                                        checkedTrackColor = BurnishedGold
                                    ),
                                    modifier = Modifier.testTag("onboarding_master_toggle")
                                )
                            }
                            AnimatedVisibility(visible = includeWorkshopStaff) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val roles = listOf(
                                            "cutting_master" to "Cutting Master",
                                            "tailor" to "Tailor Only"
                                        )
                                        roles.forEach { (roleId, roleTitle) ->
                                            val selected = workshopRole == roleId
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { workshopRole = roleId },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) kc.amberSoft else kc.cardBg,
                                                border = BorderStroke(
                                                    width = if (selected) 1.6.dp else 1.dp,
                                                    color = if (selected) BurnishedGold else kc.slateBorder
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCut,
                                                        contentDescription = null,
                                                        tint = if (selected) kc.goldText else kc.textMuted,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = roleTitle,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) kc.amberOnSoft else kc.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = workshopName,
                                        onValueChange = { workshopName = it; localError = null },
                                        label = { Text("Master / Tailor Name *") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        colors = fieldColors,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_master_name_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = workshopPin,
                                            onValueChange = { raw ->
                                                workshopPin = raw.filter { it.isDigit() }.take(4)
                                                localError = null
                                            },
                                            label = { Text("4-Digit PIN *") },
                                            singleLine = true,
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            colors = fieldColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_master_pin_input")
                                        )
                                        OutlinedTextField(
                                            value = workshopPieceRate,
                                            onValueChange = { workshopPieceRate = it; localError = null },
                                            label = { Text("Piece Rate (AED)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            colors = fieldColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_master_rate_input")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 4: Starting Cash Drawer Balance
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Opening Balance",
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "4. Starting Cash Drawer Balance",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = kc.textPrimary
                        )
                    }
                    OutlinedTextField(
                        value = openingBalance,
                        onValueChange = { openingBalance = it; localError = null },
                        label = { Text("Opening Cash Balance (AED)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_opening_balance_input")
                    )
                }
            }

            AnimatedVisibility(visible = !displayedError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.crimsonSoft,
                    border = BorderStroke(1.dp, kc.crimson.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = displayedError.orEmpty(),
                        color = kc.crimson,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val validationError = CompanyOnboardingValidator.validate(
                        shopName = shopName,
                        ownerName = ownerName,
                        ownerPin = ownerPin,
                        includeSalesman = includeSalesman,
                        salesmanName = salesmanName,
                        salesmanPin = salesmanPin,
                        includeWorkshopStaff = includeWorkshopStaff,
                        workshopName = workshopName,
                        workshopPin = workshopPin,
                        workshopPieceRate = workshopPieceRate,
                        openingBalance = openingBalance
                    )
                    if (validationError != null) {
                        localError = validationError
                    } else {
                        localError = null
                        onCompleteSetup(
                            shopName.trim(),
                            shopNameAr.trim(),
                            phone.trim(),
                            trn.trim(),
                            address.trim(),
                            ownerName.trim(),
                            ownerPin.filter { it.isDigit() },
                            includeSalesman,
                            salesmanName.trim(),
                            salesmanPin.filter { it.isDigit() },
                            includeWorkshopStaff,
                            workshopName.trim(),
                            workshopPin.filter { it.isDigit() },
                            workshopRole,
                            workshopPieceRate.trim(),
                            openingBalance.trim().ifEmpty { "0" }
                        )
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (kc.isDark) BurnishedGold else GoldDark,
                    contentColor = if (kc.isDark) NavyObsidian else PureWhite
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_submit_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = if (kc.isDark) NavyObsidian else PureWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Creating Workspace...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create My Atelier & Open POS", fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSwitchCompany,
                    border = BorderStroke(1.dp, kc.slateBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_switch_company_btn")
                ) {
                    Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(16.dp), tint = kc.textPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Switch License", color = kc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, kc.crimson.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = kc.crimson)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", color = kc.crimson, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
