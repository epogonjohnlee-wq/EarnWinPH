package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AnnouncementEntity
import com.example.data.AuthResult
import com.example.data.OfferTaskEntity
import com.example.data.PaymentConfigEntity
import com.example.data.PesoTaskRepository
import com.example.data.ReferralRecordEntity
import com.example.data.RewardCodeEntity
import com.example.data.TaskStatus
import com.example.data.UserEntity
import com.example.data.UserTaskEntity
import com.example.data.WithdrawalEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppSession {
    data object AuthPortal : AppSession
    data class UserDashboard(val userId: Long) : AppSession
    data object AdminDashboard : AppSession
}

enum class AuthMode {
    LOGIN,
    REGISTER
}

enum class UserTab(val label: String) {
    OFFER_TASK("Offer task"),
    PENDING_TASK("Pending task"),
    REFERRAL("Referrals"),
    ACCOUNT_CASHOUT("Account")
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val prefilledReferralCode: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class UserDashboardUiState(
    val user: UserEntity? = null,
    val offerTasks: List<OfferTaskEntity> = emptyList(),
    val userTasks: List<UserTaskEntity> = emptyList(),
    val referrals: List<ReferralRecordEntity> = emptyList(),
    val announcements: List<AnnouncementEntity> = emptyList(),
    val withdrawals: List<WithdrawalEntity> = emptyList(),
    val paymentConfig: PaymentConfigEntity = PaymentConfigEntity()
) {
    val activePendingCount: Int
        get() = userTasks.count { it.status == TaskStatus.STARTED || it.status == TaskStatus.SUBMITTED }
}

data class AdminDashboardUiState(
    val paymentConfig: PaymentConfigEntity = PaymentConfigEntity(),
    val allTasks: List<OfferTaskEntity> = emptyList(),
    val allUserTasks: List<UserTaskEntity> = emptyList(),
    val allAnnouncements: List<AnnouncementEntity> = emptyList(),
    val allRewardCodes: List<RewardCodeEntity> = emptyList(),
    val allWithdrawals: List<WithdrawalEntity> = emptyList(),
    val allUsers: List<UserEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: PesoTaskRepository
) : ViewModel() {

    private val _session = MutableStateFlow<AppSession>(AppSession.AuthPortal)
    val session: StateFlow<AppSession> = _session.asStateFlow()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _selectedUserTab = MutableStateFlow(UserTab.OFFER_TASK)
    val selectedUserTab: StateFlow<UserTab> = _selectedUserTab.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    val userDashboardState: StateFlow<UserDashboardUiState> =
        _session.flatMapLatest { currentSession ->
            if (currentSession is AppSession.UserDashboard) {
                val uid = currentSession.userId
                combine(
                    repository.observeUser(uid),
                    repository.observeActiveOfferTasks(),
                    repository.observeUserTasks(uid),
                    repository.observeReferrals(uid),
                    repository.observeActiveAnnouncements(),
                    repository.observeWithdrawals(uid),
                    repository.observePaymentConfig()
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    UserDashboardUiState(
                        user = values[0] as UserEntity?,
                        offerTasks = values[1] as List<OfferTaskEntity>,
                        userTasks = values[2] as List<UserTaskEntity>,
                        referrals = values[3] as List<ReferralRecordEntity>,
                        announcements = values[4] as List<AnnouncementEntity>,
                        withdrawals = values[5] as List<WithdrawalEntity>,
                        paymentConfig = values[6] as PaymentConfigEntity
                    )
                }
            } else {
                flowOf(UserDashboardUiState())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserDashboardUiState()
        )

    val adminDashboardState: StateFlow<AdminDashboardUiState> =
        _session.flatMapLatest { currentSession ->
            if (currentSession is AppSession.AdminDashboard) {
                combine(
                    repository.observePaymentConfig(),
                    repository.observeAllOfferTasks(),
                    repository.observeAllUserTasks(),
                    repository.observeAllAnnouncements(),
                    repository.observeAllRewardCodes(),
                    repository.observeAllWithdrawals(),
                    repository.observeAllUsers()
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    AdminDashboardUiState(
                        paymentConfig = values[0] as PaymentConfigEntity,
                        allTasks = values[1] as List<OfferTaskEntity>,
                        allUserTasks = values[2] as List<UserTaskEntity>,
                        allAnnouncements = values[3] as List<AnnouncementEntity>,
                        allRewardCodes = values[4] as List<RewardCodeEntity>,
                        allWithdrawals = values[5] as List<WithdrawalEntity>,
                        allUsers = values[6] as List<UserEntity>
                    )
                }
            } else {
                flowOf(AdminDashboardUiState())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AdminDashboardUiState()
        )

    fun applyIncomingReferralCode(code: String) {
        val clean = code.trim()
        if (clean.isNotEmpty()) {
            _authState.update {
                it.copy(
                    mode = AuthMode.REGISTER,
                    prefilledReferralCode = clean,
                    errorMessage = null
                )
            }
        }
    }

    fun switchAuthMode(mode: AuthMode) {
        _authState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun clearAuthError() {
        _authState.update { it.copy(errorMessage = null) }
    }

    fun selectUserTab(tab: UserTab) {
        _selectedUserTab.value = tab
    }

    fun logout() {
        _selectedUserTab.value = UserTab.OFFER_TASK
        _authState.update { it.copy(errorMessage = null, isSubmitting = false) }
        _session.value = AppSession.AuthPortal
    }

    fun revealUserPassword(user: UserEntity): String =
        repository.decryptUserPassword(user)

    fun submitLogin(name: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val result = repository.login(name, password)) {
                is AuthResult.AdminSuccess -> {
                    _authState.update { it.copy(isSubmitting = false, errorMessage = null) }
                    _session.value = AppSession.AdminDashboard
                }
                is AuthResult.UserSuccess -> {
                    _authState.update { it.copy(isSubmitting = false, errorMessage = null) }
                    _selectedUserTab.value = UserTab.OFFER_TASK
                    _session.value = AppSession.UserDashboard(result.user.id)
                }
                is AuthResult.Error -> {
                    _authState.update { it.copy(isSubmitting = false, errorMessage = result.message) }
                }
            }
        }
    }

    fun submitRegister(
        name: String,
        password: String,
        confirmPassword: String,
        referralCode: String
    ) {
        viewModelScope.launch {
            _authState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val result = repository.register(name, password, confirmPassword, referralCode)) {
                is AuthResult.UserSuccess -> {
                    _authState.update { it.copy(isSubmitting = false, errorMessage = null) }
                    _selectedUserTab.value = UserTab.OFFER_TASK
                    _session.value = AppSession.UserDashboard(result.user.id)
                    _snackbarMessages.tryEmit("Welcome ${result.user.username} (${Formatters.formatUid(result.user.id)})!")
                }
                is AuthResult.Error -> {
                    _authState.update { it.copy(isSubmitting = false, errorMessage = result.message) }
                }
                AuthResult.AdminSuccess -> {
                    _authState.update { it.copy(isSubmitting = false) }
                }
            }
        }
    }

    fun startOfferTask(offerTask: OfferTaskEntity) {
        val currentSession = _session.value as? AppSession.UserDashboard ?: return
        viewModelScope.launch {
            repository.startOfferTask(currentSession.userId, offerTask)
                .onSuccess {
                    _snackbarMessages.tryEmit("Timer started! Task added to Pending task.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Unable to start task.")
                }
        }
    }

    fun submitTaskScreenshot(offerTask: OfferTaskEntity, screenshotPath: String, onSuccess: () -> Unit) {
        val currentSession = _session.value as? AppSession.UserDashboard ?: return
        viewModelScope.launch {
            repository.submitTaskScreenshot(currentSession.userId, offerTask, screenshotPath)
                .onSuccess {
                    _snackbarMessages.tryEmit("Screenshot submitted! Moved to Pending task for verification.")
                    onSuccess()
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Unable to submit screenshot.")
                }
        }
    }

    fun markTaskExpiredIfNeeded(userTask: UserTaskEntity) {
        viewModelScope.launch {
            repository.markTaskExpiredIfNeeded(userTask)
        }
    }

    fun claimRewardCode(code: String, onSuccess: () -> Unit) {
        val currentSession = _session.value as? AppSession.UserDashboard ?: return
        viewModelScope.launch {
            repository.claimRewardCode(currentSession.userId, code)
                .onSuccess { claimed ->
                    _snackbarMessages.tryEmit(
                        "Code ${claimed.code} claimed! +${Formatters.formatPesoExact(claimed.rewardCentavos)} added."
                    )
                    onSuccess()
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Invalid reward code.")
                }
        }
    }

    fun requestWithdrawal(amountCentavos: Long, accountDetails: String, onSuccess: () -> Unit) {
        val currentSession = _session.value as? AppSession.UserDashboard ?: return
        viewModelScope.launch {
            repository.requestWithdrawal(currentSession.userId, amountCentavos, accountDetails)
                .onSuccess {
                    _snackbarMessages.tryEmit(
                        "Withdrawal request for ${Formatters.formatPesoSuffix(amountCentavos)} submitted!"
                    )
                    onSuccess()
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Unable to process withdrawal.")
                }
        }
    }

    // Admin actions
    fun updateAdminPaymentSettings(
        paymentName: String,
        tier1PesosText: String,
        tier2PesosText: String,
        tier3PesosText: String
    ) {
        val t1 = tier1PesosText.trim().toLongOrNull()
        val t2 = tier2PesosText.trim().toLongOrNull()
        val t3 = tier3PesosText.trim().toLongOrNull()
        if (t1 == null || t2 == null || t3 == null) {
            _snackbarMessages.tryEmit("Enter valid whole Peso amounts for all 3 payment tiers.")
            return
        }
        viewModelScope.launch {
            repository.updatePaymentSettings(paymentName, t1, t2, t3)
                .onSuccess {
                    _snackbarMessages.tryEmit(
                        "Updated payment: $paymentName (${t1}₱, ${t2}₱, ${t3}₱)"
                    )
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Failed to update payment settings.")
                }
        }
    }

    fun addAdminOfferTask(
        title: String,
        description: String,
        category: String,
        rewardPesosText: String,
        timerSecondsText: String,
        taskUrl: String,
        logoPath: String?,
        proofSamplePath: String?,
        onSuccess: () -> Unit
    ) {
        val rewardPesos = rewardPesosText.trim().toLongOrNull()
        val timerSeconds = timerSecondsText.trim().toIntOrNull() ?: 180
        if (rewardPesos == null) {
            _snackbarMessages.tryEmit("Enter a valid Peso reward amount.")
            return
        }
        viewModelScope.launch {
            repository.addOfferTask(
                title = title,
                description = description,
                category = category,
                rewardPesos = rewardPesos,
                timerSeconds = timerSeconds,
                taskUrl = taskUrl,
                logoPath = logoPath,
                proofSamplePath = proofSamplePath
            ).onSuccess {
                _snackbarMessages.tryEmit("Published task \"$title\" (+${rewardPesos}₱)")
                onSuccess()
            }.onFailure { error ->
                _snackbarMessages.tryEmit(error.message ?: "Could not publish task.")
            }
        }
    }

    fun toggleTaskActive(task: OfferTaskEntity) {
        viewModelScope.launch {
            repository.toggleOfferTaskActive(task)
        }
    }

    fun approveSubmittedTask(userTask: UserTaskEntity) {
        viewModelScope.launch {
            repository.approveSubmittedTask(userTask.id)
                .onSuccess {
                    _snackbarMessages.tryEmit(
                        "Approved ${userTask.username}'s task (+${Formatters.formatPesoSuffix(userTask.rewardCentavos)})!"
                    )
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Could not approve task.")
                }
        }
    }

    fun rejectSubmittedTask(userTask: UserTaskEntity) {
        viewModelScope.launch {
            repository.rejectSubmittedTask(userTask.id)
                .onSuccess { _snackbarMessages.tryEmit("Task submission rejected.") }
                .onFailure { error -> _snackbarMessages.tryEmit(error.message ?: "Could not reject task.") }
        }
    }

    fun addAdminAnnouncement(
        title: String,
        subtitle: String,
        imagePath: String?,
        linkUrl: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addAnnouncement(title, subtitle, imagePath, linkUrl)
                .onSuccess {
                    _snackbarMessages.tryEmit("Announcement published to Referrals!")
                    onSuccess()
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Could not add announcement.")
                }
        }
    }

    fun deleteAdminAnnouncement(id: Long) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
            _snackbarMessages.tryEmit("Announcement removed.")
        }
    }

    fun createAdminRewardCode(
        code: String,
        rewardPesosText: String,
        maxClaimsText: String,
        onSuccess: () -> Unit
    ) {
        val rewardPesos = rewardPesosText.trim().toLongOrNull()
        val maxClaims = maxClaimsText.trim().toIntOrNull() ?: 50
        if (rewardPesos == null) {
            _snackbarMessages.tryEmit("Enter a valid Peso reward amount.")
            return
        }
        viewModelScope.launch {
            repository.createRewardCode(code, rewardPesos, maxClaims)
                .onSuccess {
                    _snackbarMessages.tryEmit("Reward code ${code.trim().uppercase()} (+${rewardPesos}₱) created!")
                    onSuccess()
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Could not create reward code.")
                }
        }
    }

    fun toggleUserFrozen(user: UserEntity) {
        viewModelScope.launch {
            repository.toggleUserFrozen(user)
                .onSuccess { newStatus ->
                    _snackbarMessages.tryEmit("${Formatters.formatUid(user.id)} is now $newStatus.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Unable to update freeze status.")
                }
        }
    }

    fun banUser(user: UserEntity) {
        viewModelScope.launch {
            repository.banUser(user.id)
                .onSuccess { deducted ->
                    val suffix = if (deducted > 0L) {
                        " & deducted ${Formatters.formatPesoExact(deducted)} referral reward."
                    } else "."
                    _snackbarMessages.tryEmit("${Formatters.formatUid(user.id)} banned$suffix")
                }
        }
    }

    fun unbanUser(user: UserEntity) {
        viewModelScope.launch {
            repository.unbanUser(user.id)
                .onSuccess {
                    _snackbarMessages.tryEmit("${Formatters.formatUid(user.id)} unbanned.")
                }
        }
    }

    fun adjustUserFunds(user: UserEntity, amountPesosText: String, isAdd: Boolean) {
        val rawAmount = amountPesosText.trim().toLongOrNull()
        if (rawAmount == null || rawAmount <= 0L) {
            _snackbarMessages.tryEmit("Enter a valid positive Peso amount.")
            return
        }
        val delta = if (isAdd) rawAmount else -rawAmount
        viewModelScope.launch {
            repository.adjustUserFunds(user.id, delta)
                .onSuccess {
                    val action = if (isAdd) "Sent +${rawAmount}₱ to" else "Deducted -${rawAmount}₱ from"
                    _snackbarMessages.tryEmit("$action ${Formatters.formatUid(user.id)}")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Unable to adjust funds.")
                }
        }
    }

    fun resolveWithdrawal(withdrawalId: Long, approve: Boolean) {
        viewModelScope.launch {
            repository.resolveWithdrawal(withdrawalId, approve)
                .onSuccess {
                    val label = if (approve) "marked as Paid" else "rejected and refunded"
                    _snackbarMessages.tryEmit("Withdrawal $label.")
                }
                .onFailure { error ->
                    _snackbarMessages.tryEmit(error.message ?: "Could not update withdrawal.")
                }
        }
    }
}

class MainViewModelFactory(
    private val repository: PesoTaskRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
