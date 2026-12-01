package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.PesoTaskRepository
import com.example.ui.AdminDashboardScreen
import com.example.ui.AppSession
import com.example.ui.AuthPortalScreen
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.UserDashboardScreen
import com.example.ui.theme.PesoTaskTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val repository = PesoTaskRepository(database.pesoTaskDao())
        val viewModelFactory = MainViewModelFactory(repository)
        val incomingReferralCode = extractReferralCodeFromIntent(intent)

        setContent {
            PesoTaskTheme {
                val viewModel: MainViewModel = viewModel(factory = viewModelFactory)
                LaunchedEffect(incomingReferralCode) {
                    if (!incomingReferralCode.isNullOrBlank()) {
                        viewModel.applyIncomingReferralCode(incomingReferralCode)
                    }
                }

                val session by viewModel.session.collectAsStateWithLifecycle()
                val authState by viewModel.authState.collectAsStateWithLifecycle()
                val selectedUserTab by viewModel.selectedUserTab.collectAsStateWithLifecycle()
                val userDashboardState by viewModel.userDashboardState.collectAsStateWithLifecycle()
                val adminDashboardState by viewModel.adminDashboardState.collectAsStateWithLifecycle()

                Crossfade(targetState = session, label = "app_session") { currentSession ->
                    when (currentSession) {
                        AppSession.AuthPortal -> AuthPortalScreen(
                            authState = authState,
                            onSwitchMode = viewModel::switchAuthMode,
                            onLogin = viewModel::submitLogin,
                            onRegister = viewModel::submitRegister,
                            onClearError = viewModel::clearAuthError
                        )

                        is AppSession.UserDashboard -> UserDashboardScreen(
                            uiState = userDashboardState,
                            selectedTab = selectedUserTab,
                            snackbarMessages = viewModel.snackbarMessages,
                            onSelectTab = viewModel::selectUserTab,
                            onStartTask = viewModel::startOfferTask,
                            onSubmitScreenshot = viewModel::submitTaskScreenshot,
                            onExpired = viewModel::markTaskExpiredIfNeeded,
                            onClaimRewardCode = viewModel::claimRewardCode,
                            onRequestWithdrawal = viewModel::requestWithdrawal,
                            onLogout = viewModel::logout
                        )

                        AppSession.AdminDashboard -> AdminDashboardScreen(
                            uiState = adminDashboardState,
                            snackbarMessages = viewModel.snackbarMessages,
                            onSavePaymentSettings = viewModel::updateAdminPaymentSettings,
                            onAddOfferTask = viewModel::addAdminOfferTask,
                            onToggleTaskActive = viewModel::toggleTaskActive,
                            onApproveSubmittedTask = viewModel::approveSubmittedTask,
                            onRejectSubmittedTask = viewModel::rejectSubmittedTask,
                            onAddAnnouncement = viewModel::addAdminAnnouncement,
                            onDeleteAnnouncement = viewModel::deleteAdminAnnouncement,
                            onCreateRewardCode = viewModel::createAdminRewardCode,
                            onToggleUserFrozen = viewModel::toggleUserFrozen,
                            onBanUser = viewModel::banUser,
                            onUnbanUser = viewModel::unbanUser,
                            onAdjustUserFunds = viewModel::adjustUserFunds,
                            onResolveWithdrawal = viewModel::resolveWithdrawal,
                            onRevealPassword = viewModel::revealUserPassword,
                            onLogout = viewModel::logout
                        )
                    }
                }
            }
        }
    }

    private fun extractReferralCodeFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return data.getQueryParameter("ref")?.trim()?.takeIf { it.isNotEmpty() }
    }
}
