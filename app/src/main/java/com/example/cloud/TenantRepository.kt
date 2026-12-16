package com.example.cloud

import android.content.Context
import com.example.R
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.OrderEntity
import com.example.data.ShopSettingsEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

class TenantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        auth = Firebase.auth
    )

    private fun usersCol() = db.collection("users")
    private fun companiesCol() = db.collection("companies")
    private fun activationsCol() = db.collection("companyActivations")
    private fun ordersCol(companyId: String) = companiesCol().document(companyId).collection("orders")

    // ==================== FLOWS ====================
    fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = usersCol().document(uid)
        val reg = docRef.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, "users/$uid")
                close(err)
                return@addSnapshotListener
            }
            if (snap != null && !snap.exists() && snap.metadata.isFromCache) {
                return@addSnapshotListener
            }
            val profile = snap?.takeIf { it.exists() }?.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            trySend(profile)
        }
        awaitClose { reg.remove() }
    }

    fun observeCompany(companyId: String): Flow<CompanyTenant?> = callbackFlow {
        val cleanId = sanitizeId(companyId)
        if (cleanId.isEmpty()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = companiesCol().document(cleanId)
        val reg = docRef.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.GET, "companies/$cleanId")
                close(err)
                return@addSnapshotListener
            }
            if (snap != null && !snap.exists() && snap.metadata.isFromCache) {
                return@addSnapshotListener
            }
            val company = snap?.takeIf { it.exists() }?.toObject(
                CompanyTenant::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            trySend(company)
        }
        awaitClose { reg.remove() }
    }

    fun observeUserCompanies(uid: String): Flow<List<CompanyTenant>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = companiesCol().whereArrayContains("memberUids", uid)
        val reg = q.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "companies")
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(CompanyTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedBy { it.shopName.lowercase(Locale.US) }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeAllCompaniesForAdmin(): Flow<List<CompanyTenant>> = callbackFlow {
        val reg = companiesCol().addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "companies")
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(CompanyTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    fun observeTenantOrders(companyId: String, uid: String): Flow<List<TenantOrderDoc>> = callbackFlow {
        val cleanId = sanitizeId(companyId)
        if (cleanId.isEmpty() || uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val q = ordersCol(cleanId).whereArrayContains("memberUids", uid)
        val reg = q.addSnapshotListener { snap, err ->
            if (err != null) {
                handleFirestoreError(err, OperationType.LIST, "companies/$cleanId/orders")
                close(err)
                return@addSnapshotListener
            }
            val list = snap?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(TenantOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    // ==================== USER & ACTIVATION ====================
    suspend fun ensureUserProfile(uid: String, email: String, displayName: String): Result<UserProfile> {
        val path = "users/$uid"
        return try {
            val cleanUid = sanitizeId(uid)
            require(cleanUid.isNotEmpty()) { "Invalid user id" }
            val safeEmail = email.trim().take(120)
            val safeName = displayName.trim().ifBlank { safeEmail.substringBefore("@").ifBlank { "Atelier User" } }.take(100)

            val snap = usersCol().document(cleanUid).get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to cleanUid,
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "activeCompanyId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                usersCol().document(cleanUid).set(payload).await()
                val created = usersCol().document(cleanUid).get().await().toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = cleanUid, userId = cleanUid, email = safeEmail, displayName = safeName)
                Result.success(created)
            } else {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = cleanUid, userId = cleanUid)
                if (existing.email != safeEmail || existing.displayName != safeName) {
                    usersCol().document(cleanUid).update(
                        mapOf(
                            "email" to safeEmail,
                            "displayName" to safeName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(existing.copy(email = safeEmail, displayName = safeName))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun activateCompanyByCode(rawCode: String): Result<CompanyTenant> {
        val code = sanitizeCompanyCode(rawCode)
        if (code.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a valid company license code (min 2 characters)."))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val actSnap = activationsCol().document(code).get().await()
            val activation = actSnap.takeIf { it.exists() }?.toObject(
                CompanyActivation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalArgumentException("License code \"$code\" was not found."))

            if (!activation.isCurrentlyUsable()) {
                return Result.failure(
                    IllegalStateException(
                        if (activation.status == CompanyStatus.SUSPENDED) {
                            "License \"$code\" is currently suspended by Super Admin."
                        } else {
                            "License \"$code\" has expired. Contact Super Admin to renew."
                        }
                    )
                )
            }

            val companyId = sanitizeId(activation.companyId)
            require(companyId.isNotEmpty()) { "Invalid company reference" }

            // Check if already a member (or Super Admin) via get(); if permission denied, join via arrayUnion first
            val alreadyReadable = try {
                companiesCol().document(companyId).get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
            }

            if (alreadyReadable == null || !alreadyReadable.exists()) {
                companiesCol().document(companyId).update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val curMembers = (alreadyReadable.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (uid !in curMembers) {
                    companiesCol().document(companyId).update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            usersCol().document(uid).update(
                mapOf(
                    "activeCompanyId" to companyId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val companySnap = companiesCol().document(companyId).get().await()
            val company = companySnap.toObject(
                CompanyTenant::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: error("Could not load activated company.")
            Result.success(company)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "companyActivations/$code")
            Result.failure(e)
        }
    }

    suspend fun switchActiveCompany(companyId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = sanitizeId(companyId)
        return try {
            usersCol().document(uid).update(
                mapOf(
                    "activeCompanyId" to cleanId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // ==================== SUPER ADMIN OPERATIONS ====================
    suspend fun bootstrapDefaultKifafCompany(shop: ShopSettingsEntity): Result<CompanyTenant> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            ensureUserProfile(user.uid, user.email.orEmpty(), user.displayName.orEmpty())
            val existing = companiesCol().document(DEFAULT_KIFAF_COMPANY_ID).get().await()
            if (existing.exists()) {
                val curMembers = (existing.get("memberUids") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (user.uid !in curMembers) {
                    companiesCol().document(DEFAULT_KIFAF_COMPANY_ID).update(
                        mapOf(
                            "memberUids" to FieldValue.arrayUnion(user.uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                usersCol().document(user.uid).update(
                    mapOf(
                        "activeCompanyId" to DEFAULT_KIFAF_COMPANY_ID,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val loaded = companiesCol().document(DEFAULT_KIFAF_COMPANY_ID).get().await()
                    .toObject(
                        CompanyTenant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )!!
                return Result.success(loaded)
            }

            val shopName = shop.name.trim().ifBlank { "KIFAF COUTURE" }.take(80)
            val shopNameAr = shop.nameAr.trim().ifBlank { "كفاف كوتور" }.take(80)
            val batch = db.batch()
            batch.set(
                companiesCol().document(DEFAULT_KIFAF_COMPANY_ID),
                mapOf(
                    "companyCode" to DEFAULT_KIFAF_COMPANY_CODE,
                    "shopName" to shopName,
                    "shopNameAr" to shopNameAr,
                    "trn" to shop.trn.take(32),
                    "phone" to shop.phone.take(32),
                    "address" to shop.address.take(160),
                    "ownerUid" to user.uid,
                    "ownerEmail" to (user.email ?: SUPER_ADMIN_EMAIL).take(120),
                    "memberUids" to listOf(user.uid),
                    "status" to CompanyStatus.ACTIVE,
                    "plan" to CompanyPlan.LIFETIME,
                    "expiresAtMillis" to 0L,
                    "webhookUrl" to shop.webhookUrl.ifBlank { DEFAULT_WEBHOOK_URL }.take(500),
                    "nextOrderNumber" to shop.nextOrderNumber.coerceAtLeast(1),
                    "notes" to "Primary KIFAF Couture Flagship Atelier",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                activationsCol().document(DEFAULT_KIFAF_COMPANY_CODE),
                mapOf(
                    "companyId" to DEFAULT_KIFAF_COMPANY_ID,
                    "companyCode" to DEFAULT_KIFAF_COMPANY_CODE,
                    "shopName" to shopName,
                    "status" to CompanyStatus.ACTIVE,
                    "plan" to CompanyPlan.LIFETIME,
                    "expiresAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            usersCol().document(user.uid).update(
                mapOf(
                    "activeCompanyId" to DEFAULT_KIFAF_COMPANY_ID,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val loaded = companiesCol().document(DEFAULT_KIFAF_COMPANY_ID).get().await()
                .toObject(CompanyTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)!!
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "companies/$DEFAULT_KIFAF_COMPANY_ID")
            Result.failure(e)
        }
    }

    suspend fun createCompanyAsAdmin(
        shopName: String,
        shopNameAr: String,
        rawCode: String,
        plan: String,
        ownerEmail: String,
        phone: String,
        trn: String,
        address: String,
        webhookUrl: String,
        notes: String = ""
    ): Result<CompanyTenant> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = shopName.trim().take(80)
        val code = sanitizeCompanyCode(rawCode)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Enter Shop Name"))
        if (code.length < 2) return Result.failure(IllegalArgumentException("License code must be at least 2 characters (letters/numbers/-)"))

        return try {
            val existingAct = activationsCol().document(code).get().await()
            if (existingAct.exists()) {
                return Result.failure(IllegalStateException("License code \"$code\" is already in use."))
            }

            val validPlan = if (plan in CompanyPlan.all) plan else CompanyPlan.MONTHLY
            val status = if (validPlan == CompanyPlan.TRIAL) CompanyStatus.TRIAL else CompanyStatus.ACTIVE
            val now = System.currentTimeMillis()
            val expiresAtMillis = when (validPlan) {
                CompanyPlan.LIFETIME -> 0L
                CompanyPlan.YEARLY -> now + 365L * 86_400_000L
                CompanyPlan.TRIAL -> now + 7L * 86_400_000L
                else -> now + 30L * 86_400_000L
            }
            val companyId = "company_${code.lowercase(Locale.US)}_${now % 10_000L}"

            val batch = db.batch()
            batch.set(
                companiesCol().document(companyId),
                mapOf(
                    "companyCode" to code,
                    "shopName" to cleanName,
                    "shopNameAr" to shopNameAr.trim().take(80),
                    "trn" to trn.trim().take(32),
                    "phone" to phone.trim().take(32),
                    "address" to address.trim().take(160),
                    "ownerUid" to user.uid,
                    "ownerEmail" to ownerEmail.trim().take(120),
                    "memberUids" to listOf(user.uid),
                    "status" to status,
                    "plan" to validPlan,
                    "expiresAtMillis" to expiresAtMillis,
                    "webhookUrl" to webhookUrl.trim().take(500),
                    "nextOrderNumber" to 1,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                activationsCol().document(code),
                mapOf(
                    "companyId" to companyId,
                    "companyCode" to code,
                    "shopName" to cleanName,
                    "status" to status,
                    "plan" to validPlan,
                    "expiresAtMillis" to expiresAtMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            val loaded = companiesCol().document(companyId).get().await()
                .toObject(CompanyTenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: CompanyTenant(
                    id = companyId,
                    companyCode = code,
                    shopName = cleanName,
                    shopNameAr = shopNameAr.trim(),
                    trn = trn.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    ownerUid = user.uid,
                    ownerEmail = ownerEmail.trim(),
                    memberUids = listOf(user.uid),
                    status = status,
                    plan = validPlan,
                    expiresAtMillis = expiresAtMillis,
                    webhookUrl = webhookUrl.trim(),
                    notes = notes.trim()
                )
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "companies")
            Result.failure(e)
        }
    }

    suspend fun updateCompanyAsAdmin(
        company: CompanyTenant,
        shopName: String,
        shopNameAr: String,
        ownerEmail: String,
        phone: String,
        trn: String,
        address: String,
        plan: String,
        status: String,
        webhookUrl: String,
        notes: String
    ): Result<Unit> {
        val cleanName = shopName.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Shop Name required"))
        val validPlan = if (plan in CompanyPlan.all) plan else company.plan
        val validStatus = if (status in CompanyStatus.all) status else company.status
        val nextExp = if (validPlan == CompanyPlan.LIFETIME) 0L else company.expiresAtMillis

        return try {
            val batch = db.batch()
            batch.update(
                companiesCol().document(company.id),
                mapOf(
                    "shopName" to cleanName,
                    "shopNameAr" to shopNameAr.trim().take(80),
                    "ownerEmail" to ownerEmail.trim().take(120),
                    "phone" to phone.trim().take(32),
                    "trn" to trn.trim().take(32),
                    "address" to address.trim().take(160),
                    "plan" to validPlan,
                    "status" to validStatus,
                    "expiresAtMillis" to nextExp,
                    "webhookUrl" to webhookUrl.trim().take(500),
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                activationsCol().document(company.companyCode),
                mapOf(
                    "shopName" to cleanName,
                    "status" to validStatus,
                    "plan" to validPlan,
                    "expiresAtMillis" to nextExp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/${company.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleCompanyStatusAsAdmin(company: CompanyTenant): Result<String> {
        val nextStatus = if (company.status == CompanyStatus.SUSPENDED) CompanyStatus.ACTIVE else CompanyStatus.SUSPENDED
        return try {
            val batch = db.batch()
            batch.update(
                companiesCol().document(company.id),
                mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                activationsCol().document(company.companyCode),
                mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(nextStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/${company.id}")
            Result.failure(e)
        }
    }

    suspend fun extendCompanyExpiryAsAdmin(company: CompanyTenant, addDays: Int): Result<Long> {
        val now = System.currentTimeMillis()
        val base = maxOf(now, company.expiresAtMillis)
        val nextExp = base + addDays.toLong() * 86_400_000L
        val nextPlan = if (addDays >= 360) CompanyPlan.YEARLY else if (company.plan == CompanyPlan.TRIAL) CompanyPlan.MONTHLY else company.plan
        return try {
            val batch = db.batch()
            batch.update(
                companiesCol().document(company.id),
                mapOf(
                    "status" to CompanyStatus.ACTIVE,
                    "plan" to nextPlan,
                    "expiresAtMillis" to nextExp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                activationsCol().document(company.companyCode),
                mapOf(
                    "status" to CompanyStatus.ACTIVE,
                    "plan" to nextPlan,
                    "expiresAtMillis" to nextExp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(nextExp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/${company.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteCompanyAsAdmin(company: CompanyTenant): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.delete(companiesCol().document(company.id))
            if (company.companyCode.isNotBlank()) {
                batch.delete(activationsCol().document(company.companyCode))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "companies/${company.id}")
            Result.failure(e)
        }
    }

    // ==================== ACTIVE TENANT SHOP & ORDER SYNC ====================
    suspend fun updateCompanySettingsAsOwner(
        companyId: String,
        shopName: String,
        shopNameAr: String,
        trn: String,
        phone: String,
        address: String,
        webhookUrl: String,
        nextOrderNumber: Int
    ): Result<Unit> {
        val cleanId = sanitizeId(companyId)
        if (cleanId.isEmpty()) return Result.failure(IllegalArgumentException("Missing companyId"))
        return try {
            companiesCol().document(cleanId).update(
                mapOf(
                    "shopName" to shopName.trim().ifBlank { "Atelier" }.take(80),
                    "shopNameAr" to shopNameAr.trim().take(80),
                    "trn" to trn.trim().take(32),
                    "phone" to phone.trim().take(32),
                    "address" to address.trim().take(160),
                    "webhookUrl" to webhookUrl.trim().take(500),
                    "nextOrderNumber" to nextOrderNumber.coerceAtLeast(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$cleanId")
            Result.failure(e)
        }
    }

    suspend fun syncOrderToFirestore(
        company: CompanyTenant,
        order: OrderEntity,
        pieces: Int,
        modelsSummary: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanCompanyId = sanitizeId(company.id)
        val orderDocId = sanitizeId(order.invoiceNo)
        if (cleanCompanyId.isEmpty() || orderDocId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid company or invoice id"))
        }
        val members = (company.memberUids + uid).distinct().take(50)
        val validStatus = when (order.status) {
            "In Cutting", "In Stitching", "Ready Pickup", "Delivered", "Refunded" -> order.status
            else -> "In Cutting"
        }
        val docRef = ordersCol(cleanCompanyId).document(orderDocId)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "companyId" to cleanCompanyId,
                        "invoiceNo" to order.invoiceNo.take(40),
                        "customerName" to order.customerName.trim().ifBlank { "Customer" }.take(100),
                        "mobile" to order.mobile.take(32),
                        "staff" to order.staff.take(60),
                        "deliveryDate" to order.deliveryDate.take(32),
                        "netTotal" to order.netTotal.coerceAtLeast(0.0),
                        "vat" to order.vat.coerceAtLeast(0.0),
                        "grossTotal" to order.grossTotal.coerceAtLeast(0.0),
                        "advancePaid" to order.advancePaid.coerceAtLeast(0.0),
                        "balanceDue" to order.balanceDue.coerceAtLeast(0.0),
                        "status" to validStatus,
                        "pieces" to pieces.coerceIn(0, 500),
                        "modelsSummary" to modelsSummary.take(200),
                        "dateIso" to order.dateIso.take(40),
                        "memberUids" to members,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (snap.getString("status") != "Refunded") {
                docRef.update(
                    mapOf(
                        "customerName" to order.customerName.trim().ifBlank { "Customer" }.take(100),
                        "mobile" to order.mobile.take(32),
                        "staff" to order.staff.take(60),
                        "deliveryDate" to order.deliveryDate.take(32),
                        "netTotal" to order.netTotal.coerceAtLeast(0.0),
                        "vat" to order.vat.coerceAtLeast(0.0),
                        "grossTotal" to order.grossTotal.coerceAtLeast(0.0),
                        "advancePaid" to order.advancePaid.coerceAtLeast(0.0),
                        "balanceDue" to order.balanceDue.coerceAtLeast(0.0),
                        "status" to validStatus,
                        "pieces" to pieces.coerceIn(0, 500),
                        "modelsSummary" to modelsSummary.take(200),
                        "dateIso" to order.dateIso.take(40),
                        "memberUids" to members,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "companies/$cleanCompanyId/orders/$orderDocId")
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeId(raw: String): String =
            raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(128)

        fun sanitizeCompanyCode(raw: String): String =
            raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "").take(32)
    }
}
