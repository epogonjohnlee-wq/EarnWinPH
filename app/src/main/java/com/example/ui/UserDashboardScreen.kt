package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfferTaskEntity
import com.example.data.UserTaskEntity
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDashboardScreen(
    uiState: UserDashboardUiState,
    selectedTab: UserTab,
    snackbarMessages: SharedFlow<String>,
    onSelectTab: (UserTab) -> Unit,
    onStartTask: (OfferTaskEntity) -> Unit,
    onSubmitScreenshot: (OfferTaskEntity, String, () -> Unit) -> Unit,
    onExpired: (UserTaskEntity) -> Unit,
    onClaimRewardCode: (String, () -> Unit) -> Unit,
    onRequestWithdrawal: (Long, String, () -> Unit) -> Unit,
    onLogout: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    LaunchedEffect(snackbarMessages) {
        snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != UserTab.OFFER_TASK) {
        onSelectTab(UserTab.OFFER_TASK)
    }

    val pendingCount = uiState.activePendingCount

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_brand_logo),
                                contentDescription = "EARNWINPH logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = selectedTab.label,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { onSelectTab(UserTab.ACCOUNT_CASHOUT) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("topbar_balance_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = "Wallet balance",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = Formatters.formatPesoExact(uiState.user?.balanceCentavos ?: 0L),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        UserTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            val tag = when (tab) {
                                UserTab.OFFER_TASK -> "nav_offer_task"
                                UserTab.PENDING_TASK -> "nav_pending_task"
                                UserTab.REFERRAL -> "nav_referral"
                                UserTab.ACCOUNT_CASHOUT -> "nav_account_cashout"
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, pendingCount = pendingCount)
                                },
                                label = {
                                    Text(
                                        text = when (tab) {
                                            UserTab.OFFER_TASK -> "Offer task"
                                            UserTab.PENDING_TASK -> "Pending task"
                                            UserTab.REFERRAL -> "Referrals"
                                            UserTab.ACCOUNT_CASHOUT -> "Account"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        UserTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    TabIcon(tab = tab, selected = selected, pendingCount = pendingCount)
                                },
                                label = { Text(tab.label) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        when (selectedTab) {
                            UserTab.OFFER_TASK -> OfferTaskTab(
                                uiState = uiState,
                                onStartTask = onStartTask,
                                onSubmitScreenshot = onSubmitScreenshot,
                                onExpired = onExpired,
                                onNavigateTab = onSelectTab
                            )
                            UserTab.PENDING_TASK -> PendingTaskTab(
                                uiState = uiState,
                                onStartTask = onStartTask,
                                onSubmitScreenshot = onSubmitScreenshot,
                                onExpired = onExpired,
                                onBrowseOffers = { onSelectTab(UserTab.OFFER_TASK) }
                            )
                            UserTab.REFERRAL -> ReferralTab(
                                uiState = uiState,
                                onNotify = { msg ->
                                    snackbarScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                            UserTab.ACCOUNT_CASHOUT -> AccountCashOutTab(
                                uiState = uiState,
                                onClaimRewardCode = onClaimRewardCode,
                                onRequestWithdrawal = onRequestWithdrawal,
                                onLogout = onLogout
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: UserTab,
    selected: Boolean,
    pendingCount: Int
) {
    val icon = when (tab) {
        UserTab.OFFER_TASK -> if (selected) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
        UserTab.PENDING_TASK -> if (selected) Icons.Filled.PendingActions else Icons.Outlined.PendingActions
        UserTab.REFERRAL -> if (selected) Icons.Filled.CardGiftcard else Icons.Outlined.CardGiftcard
        UserTab.ACCOUNT_CASHOUT -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    }

    if (tab == UserTab.PENDING_TASK && pendingCount > 0) {
        BadgedBox(badge = { Badge { Text(pendingCount.toString()) } }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
