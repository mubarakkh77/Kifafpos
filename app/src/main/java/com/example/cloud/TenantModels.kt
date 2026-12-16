package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val SUPER_ADMIN_EMAIL = "mubachuballa@gmail.com"
const val DEFAULT_KIFAF_COMPANY_ID = "company_kifaf_main"
const val DEFAULT_KIFAF_COMPANY_CODE = "KIFAF-2026"

object CompanyStatus {
    const val ACTIVE = "active"
    const val TRIAL = "trial"
    const val SUSPENDED = "suspended"

    val all = listOf(ACTIVE, TRIAL, SUSPENDED)
}

object CompanyPlan {
    const val TRIAL = "trial"
    const val MONTHLY = "monthly"
    const val YEARLY = "yearly"
    const val LIFETIME = "lifetime"

    val all = listOf(TRIAL, MONTHLY, YEARLY, LIFETIME)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val activeCompanyId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanyActivation(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val companyCode: String = "",
    val shopName: String = "",
    val status: String = CompanyStatus.ACTIVE,
    val plan: String = CompanyPlan.MONTHLY,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyUsable(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (status == CompanyStatus.SUSPENDED) return false
        if (expiresAtMillis > 0L && nowMillis > expiresAtMillis) return false
        return status == CompanyStatus.ACTIVE || status == CompanyStatus.TRIAL
    }
}

@Keep
@IgnoreExtraProperties
data class CompanyTenant(
    @DocumentId val id: String = "",
    val companyCode: String = "",
    val shopName: String = "",
    val shopNameAr: String = "",
    val trn: String = "",
    val phone: String = "",
    val address: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = CompanyStatus.ACTIVE,
    val plan: String = CompanyPlan.MONTHLY,
    val expiresAtMillis: Long = 0L,
    val webhookUrl: String = "",
    val nextOrderNumber: Long = 1L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMillis > expiresAtMillis

    fun isUsable(nowMillis: Long = System.currentTimeMillis()): Boolean =
        status != CompanyStatus.SUSPENDED && !isExpired(nowMillis)
}

@Keep
@IgnoreExtraProperties
data class TenantOrderDoc(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val invoiceNo: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val staff: String = "",
    val deliveryDate: String = "",
    val netTotal: Double = 0.0,
    val vat: Double = 0.0,
    val grossTotal: Double = 0.0,
    val advancePaid: Double = 0.0,
    val balanceDue: Double = 0.0,
    val status: String = "In Cutting",
    val pieces: Long = 1L,
    val modelsSummary: String = "",
    val dateIso: String = "",
    val memberUids: List<String> = emptyList(),
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
