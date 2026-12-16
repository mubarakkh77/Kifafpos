package com.example.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OrderEntity
import com.example.data.ShopSettingsEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TenantSessionState {
    data object Loading : TenantSessionState
    data object NeedsActivation : TenantSessionState
    data class SuspendedOrExpired(val company: CompanyTenant) : TenantSessionState
    data class Active(val company: CompanyTenant) : TenantSessionState
    data class Error(val message: String) : TenantSessionState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TenantViewModel(
    private val repo: TenantRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val userEmailVerified: Boolean
) : ViewModel() {

    val isSuperAdmin: Boolean =
        userEmailVerified && userEmail.trim().equals(SUPER_ADMIN_EMAIL, ignoreCase = true)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val statusBanner = _statusBanner.asSharedFlow()

    private val _isBootstrapping = MutableStateFlow(true)
    private val _retryTrigger = MutableStateFlow(0)
    private var userExplicitlyLeftCompany = false
    private var lastActiveCompany: CompanyTenant? = null

    val userProfile: StateFlow<UserProfile?> = repo.observeUserProfile(currentUserId)
        .catch { err ->
            val causes = generateSequence(err) { it.cause }
            if (err is CancellationException && causes.none { it is FirebaseFirestoreException }) {
                throw err
            }
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val userCompanies: StateFlow<List<CompanyTenant>> = repo.observeUserCompanies(currentUserId)
        .catch { err ->
            val causes = generateSequence(err) { it.cause }
            if (err is CancellationException && causes.none { it is FirebaseFirestoreException }) {
                throw err
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCompanies: StateFlow<List<CompanyTenant>> = if (isSuperAdmin) {
        repo.observeAllCompaniesForAdmin()
            .catch { err ->
                val causes = generateSequence(err) { it.cause }
                if (err is CancellationException && causes.none { it is FirebaseFirestoreException }) {
                    throw err
                }
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val sessionState: StateFlow<TenantSessionState> = kotlinx.coroutines.flow.combine(
        _isBootstrapping,
        _retryTrigger
    ) { bootstrapping, trigger -> bootstrapping to trigger }
        .flatMapLatest { (bootstrapping, _) ->
            if (bootstrapping) {
                flowOf<TenantSessionState>(TenantSessionState.Loading)
            } else {
                repo.observeUserProfile(currentUserId)
                    .flatMapLatest { profile ->
                        val activeId = profile?.activeCompanyId.orEmpty()
                        if (activeId.isBlank()) {
                            if (userExplicitlyLeftCompany) {
                                flowOf<TenantSessionState>(TenantSessionState.NeedsActivation)
                            } else {
                                repo.observeUserCompanies(currentUserId).map { companies ->
                                    val usable = companies.filter { it.isUsable() }
                                    if (usable.size == 1) {
                                        val only = usable.first()
                                        lastActiveCompany = only
                                        viewModelScope.launch { repo.switchActiveCompany(only.id) }
                                        TenantSessionState.Active(only)
                                    } else {
                                        TenantSessionState.NeedsActivation
                                    }
                                }
                            }
                        } else {
                            repo.observeCompany(activeId).map { company ->
                                when {
                                    company == null -> TenantSessionState.NeedsActivation
                                    !company.isUsable() -> TenantSessionState.SuspendedOrExpired(company)
                                    else -> {
                                        lastActiveCompany = company
                                        TenantSessionState.Active(company)
                                    }
                                }
                            }
                        }
                    }
                    .catch { err ->
                        val causes = generateSequence(err) { it.cause }
                        val firestoreErr = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
                        if (err is CancellationException && firestoreErr == null) {
                            throw err
                        }
                        val cached = lastActiveCompany
                        if (cached != null && firestoreErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                            emit(TenantSessionState.Active(cached))
                        } else {
                            val msg = firestoreErr?.localizedMessage ?: err.localizedMessage ?: "Failed to load company session"
                            emit(TenantSessionState.Error(msg))
                        }
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TenantSessionState.Loading)

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            _isBootstrapping.value = true
            try {
                val profileRes = repo.ensureUserProfile(currentUserId, userEmail, userDisplayName)
                val profile = profileRes.getOrNull()
                if (isSuperAdmin && profile != null && profile.activeCompanyId.isBlank() && !userExplicitlyLeftCompany) {
                    repo.bootstrapDefaultKifafCompany(ShopSettingsEntity())
                }
            } finally {
                _isBootstrapping.value = false
            }
        }
    }

    fun retrySession() {
        bootstrapSession()
        _retryTrigger.value += 1
    }

    fun activateByCode(rawCode: String) {
        viewModelScope.launch {
            userExplicitlyLeftCompany = false
            _isBusy.value = true
            val res = repo.activateCompanyByCode(rawCode)
            _isBusy.value = false
            res.onSuccess { c ->
                lastActiveCompany = c
                _statusBanner.tryEmit("Activated ${c.shopName} (${c.companyCode})")
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Activation failed")
            }
        }
    }

    fun switchCompany(companyId: String) {
        viewModelScope.launch {
            userExplicitlyLeftCompany = false
            _isBusy.value = true
            val res = repo.switchActiveCompany(companyId)
            _isBusy.value = false
            res.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Could not switch company")
            }
        }
    }

    fun leaveCompanySelection() {
        viewModelScope.launch {
            userExplicitlyLeftCompany = true
            lastActiveCompany = null
            _isBusy.value = true
            repo.switchActiveCompany("")
            _isBusy.value = false
        }
    }

    fun bootstrapDefaultKifaf(shop: ShopSettingsEntity, onEntered: () -> Unit = {}) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.bootstrapDefaultKifafCompany(shop)
            _isBusy.value = false
            res.onSuccess { c ->
                _statusBanner.tryEmit("Opened ${c.shopName} (${c.companyCode})")
                onEntered()
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Could not initialize KIFAF company")
            }
        }
    }

    fun createCompany(
        shopName: String,
        shopNameAr: String,
        code: String,
        plan: String,
        ownerEmail: String,
        phone: String,
        trn: String,
        address: String,
        webhookUrl: String,
        notes: String = "",
        onCreated: () -> Unit = {}
    ) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.createCompanyAsAdmin(
                shopName = shopName,
                shopNameAr = shopNameAr,
                rawCode = code,
                plan = plan,
                ownerEmail = ownerEmail,
                phone = phone,
                trn = trn,
                address = address,
                webhookUrl = webhookUrl,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess { created ->
                _statusBanner.tryEmit("Created ${created.shopName} • Code: ${created.companyCode}")
                onCreated()
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Could not create company")
            }
        }
    }

    fun updateCompany(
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
        notes: String,
        onUpdated: () -> Unit = {}
    ) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateCompanyAsAdmin(
                company = company,
                shopName = shopName,
                shopNameAr = shopNameAr,
                ownerEmail = ownerEmail,
                phone = phone,
                trn = trn,
                address = address,
                plan = plan,
                status = status,
                webhookUrl = webhookUrl,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.tryEmit("Updated $shopName")
                onUpdated()
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Update failed")
            }
        }
    }

    fun toggleSuspension(company: CompanyTenant) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            val res = repo.toggleCompanyStatusAsAdmin(company)
            res.onSuccess { nextStatus ->
                _statusBanner.tryEmit("${company.shopName} is now ${nextStatus.uppercase()}")
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Status update failed")
            }
        }
    }

    fun extendExpiryDays(company: CompanyTenant, days: Int) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            val res = repo.extendCompanyExpiryAsAdmin(company, days)
            res.onSuccess {
                _statusBanner.tryEmit("Extended ${company.shopName} by +$days days")
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Extension failed")
            }
        }
    }

    fun deleteCompany(company: CompanyTenant) {
        if (!isSuperAdmin) return
        viewModelScope.launch {
            val res = repo.deleteCompanyAsAdmin(company)
            res.onSuccess {
                _statusBanner.tryEmit("Removed ${company.shopName}")
            }.onFailure { err ->
                _statusBanner.tryEmit(err.message ?: "Delete failed")
            }
        }
    }

    fun syncOwnerShopSettings(
        companyId: String,
        shopName: String,
        shopNameAr: String,
        trn: String,
        phone: String,
        address: String,
        webhookUrl: String,
        nextOrderNumber: Int
    ) {
        viewModelScope.launch {
            repo.updateCompanySettingsAsOwner(
                companyId = companyId,
                shopName = shopName,
                shopNameAr = shopNameAr,
                trn = trn,
                phone = phone,
                address = address,
                webhookUrl = webhookUrl,
                nextOrderNumber = nextOrderNumber
            )
        }
    }

    fun syncOrderSnapshotToCloud(
        order: OrderEntity,
        pieces: Int,
        modelsSummary: String
    ) {
        val activeCompany = (sessionState.value as? TenantSessionState.Active)?.company ?: return
        viewModelScope.launch {
            repo.syncOrderToFirestore(activeCompany, order, pieces, modelsSummary)
        }
    }
}
