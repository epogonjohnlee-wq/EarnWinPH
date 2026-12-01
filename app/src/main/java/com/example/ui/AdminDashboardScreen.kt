package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfferTaskEntity
import com.example.data.SecurityUtil
import com.example.data.UserEntity
import com.example.data.UserTaskEntity
import com.example.data.WithdrawalEntity
import com.example.data.WithdrawalStatus
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.GoldBright
import com.example.ui.theme.SlateNavy
import kotlinx.coroutines.flow.SharedFlow

enum class AdminTab(val label: String) {
    PAYMENTS("Payments"),
    TASKS("Tasks"),
    NOTICES("Notices"),
    MEMBERS("Members")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    uiState: AdminDashboardUiState,
    snackbarMessages: SharedFlow<String>,
    onSavePaymentSettings: (paymentName: String, tier1: String, tier2: String, tier3: String) -> Unit,
    onAddOfferTask: (
        title: String,
        desc: String,
        category: String,
        rewardPesos: String,
        timerSeconds: String,
        taskUrl: String,
        logoPath: String?,
        proofSamplePath: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleTaskActive: (OfferTaskEntity) -> Unit,
    onApproveSubmittedTask: (UserTaskEntity) -> Unit,
    onRejectSubmittedTask: (UserTaskEntity) -> Unit,
    onAddAnnouncement: (title: String, subtitle: String, imagePath: String?, linkUrl: String, onSuccess: () -> Unit) -> Unit,
    onDeleteAnnouncement: (Long) -> Unit,
    onCreateRewardCode: (code: String, rewardPesos: String, maxClaims: String, onSuccess: () -> Unit) -> Unit,
    onToggleUserFrozen: (UserEntity) -> Unit,
    onBanUser: (UserEntity) -> Unit,
    onUnbanUser: (UserEntity) -> Unit,
    onAdjustUserFunds: (UserEntity, String, Boolean) -> Unit,
    onResolveWithdrawal: (withdrawalId: Long, approve: Boolean) -> Unit,
    onRevealPassword: (UserEntity) -> String,
    onLogout: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(AdminTab.PAYMENTS) }

    LaunchedEffect(snackbarMessages) {
        snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != AdminTab.PAYMENTS) {
        selectedTab = AdminTab.PAYMENTS
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(id = R.string.admin_console_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = SecurityUtil.ADMIN_NAME,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .height(48.dp)
                            .testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Log Out",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Out", style = MaterialTheme.typography.labelLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == AdminTab.PAYMENTS,
                    onClick = { selectedTab = AdminTab.PAYMENTS },
                    icon = { Icon(Icons.Filled.Payments, contentDescription = "Payments") },
                    label = { Text("Payments") }
                )
                NavigationBarItem(
                    selected = selectedTab == AdminTab.TASKS,
                    onClick = { selectedTab = AdminTab.TASKS },
                    icon = { Icon(Icons.Filled.TaskAlt, contentDescription = "Tasks") },
                    label = { Text("Tasks") }
                )
                NavigationBarItem(
                    selected = selectedTab == AdminTab.NOTICES,
                    onClick = { selectedTab = AdminTab.NOTICES },
                    icon = { Icon(Icons.Filled.Campaign, contentDescription = "Notices") },
                    label = { Text("Notices") }
                )
                NavigationBarItem(
                    selected = selectedTab == AdminTab.MEMBERS,
                    onClick = { selectedTab = AdminTab.MEMBERS },
                    icon = { Icon(Icons.Filled.Group, contentDescription = "Members") },
                    label = { Text("Members") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                when (selectedTab) {
                    AdminTab.PAYMENTS -> AdminPaymentsTab(
                        uiState = uiState,
                        onSavePaymentSettings = onSavePaymentSettings,
                        onResolveWithdrawal = onResolveWithdrawal
                    )
                    AdminTab.TASKS -> AdminTasksAndProofsTab(
                        tasks = uiState.allTasks,
                        userTasks = uiState.allUserTasks,
                        onAddOfferTask = onAddOfferTask,
                        onToggleTaskActive = onToggleTaskActive,
                        onApproveSubmittedTask = onApproveSubmittedTask,
                        onRejectSubmittedTask = onRejectSubmittedTask
                    )
                    AdminTab.NOTICES -> AdminNoticesAndCodesTab(
                        announcements = uiState.allAnnouncements,
                        rewardCodes = uiState.allRewardCodes,
                        onAddAnnouncement = onAddAnnouncement,
                        onDeleteAnnouncement = onDeleteAnnouncement,
                        onCreateRewardCode = onCreateRewardCode
                    )
                    AdminTab.MEMBERS -> AdminMembersTab(
                        users = uiState.allUsers,
                        onToggleFrozen = onToggleUserFrozen,
                        onBanUser = onBanUser,
                        onUnbanUser = onUnbanUser,
                        onAdjustFunds = onAdjustUserFunds,
                        onRevealPassword = onRevealPassword
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminPaymentsTab(
    uiState: AdminDashboardUiState,
    onSavePaymentSettings: (paymentName: String, tier1: String, tier2: String, tier3: String) -> Unit,
    onResolveWithdrawal: (withdrawalId: Long, approve: Boolean) -> Unit
) {
    val config = uiState.paymentConfig
    var paymentNameInput by rememberSaveable(config.updatedAt) { mutableStateOf(config.paymentName) }
    var tier1Input by rememberSaveable(config.updatedAt) { mutableStateOf((config.tier1Centavos / 100L).toString()) }
    var tier2Input by rememberSaveable(config.updatedAt) { mutableStateOf((config.tier2Centavos / 100L).toString()) }
    var tier3Input by rememberSaveable(config.updatedAt) { mutableStateOf((config.tier3Centavos / 100L).toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(SlateNavy, EmeraldDark)))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Active Payout Channel",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = config.paymentName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Withdrawal Tiers: ${Formatters.formatPesoSuffix(config.tier1Centavos)} • ${Formatters.formatPesoSuffix(config.tier2Centavos)} • ${Formatters.formatPesoSuffix(config.tier3Centavos)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldBright
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(id = R.string.admin_payment_settings_title), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = paymentNameInput,
                        onValueChange = { paymentNameInput = it },
                        label = { Text(stringResource(id = R.string.payment_name_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_payment_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = tier1Input,
                            onValueChange = { tier1Input = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tier 1 (₱)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("admin_tier1_input")
                        )
                        OutlinedTextField(
                            value = tier2Input,
                            onValueChange = { tier2Input = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tier 2 (₱)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("admin_tier2_input")
                        )
                        OutlinedTextField(
                            value = tier3Input,
                            onValueChange = { tier3Input = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Tier 3 (₱)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("admin_tier3_input")
                        )
                    }

                    Button(
                        onClick = { onSavePaymentSettings(paymentNameInput, tier1Input, tier2Input, tier3Input) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_payment_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.save_payment_settings))
                    }
                }
            }
        }

        item {
            Text(
                text = "User Cash Out Requests (${uiState.allWithdrawals.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (uiState.allWithdrawals.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = "No withdrawal requests submitted yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.allWithdrawals, key = { it.id }) { withdrawal ->
                AdminWithdrawalCard(
                    withdrawal = withdrawal,
                    onApprove = { onResolveWithdrawal(withdrawal.id, true) },
                    onReject = { onResolveWithdrawal(withdrawal.id, false) }
                )
            }
        }
    }
}

@Composable
private fun AdminWithdrawalCard(
    withdrawal: WithdrawalEntity,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${Formatters.formatUid(withdrawal.userId)} (${withdrawal.username}) • ${Formatters.formatPesoSuffix(withdrawal.amountCentavos)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${withdrawal.paymentName}: ${withdrawal.accountDetails}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (withdrawal.status) {
                        WithdrawalStatus.PAID -> MaterialTheme.colorScheme.primaryContainer
                        WithdrawalStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = withdrawal.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (withdrawal.status == WithdrawalStatus.PENDING) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refund")
                    }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Paid")
                    }
                }
            }
        }
    }
}
