package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.OfferTaskEntity
import com.example.data.TaskStatus
import com.example.data.UserTaskEntity
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright

@Composable
fun OfferTaskTab(
    uiState: UserDashboardUiState,
    onStartTask: (OfferTaskEntity) -> Unit,
    onSubmitScreenshot: (OfferTaskEntity, String, () -> Unit) -> Unit,
    onExpired: (UserTaskEntity) -> Unit,
    onNavigateTab: (UserTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = remember(uiState.offerTasks) {
        listOf("All") + uiState.offerTasks.map { it.category }.distinct()
    }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var activeOfferModal by remember { mutableStateOf<OfferTaskEntity?>(null) }

    val userTaskByOfferId = remember(uiState.userTasks) {
        uiState.userTasks.associateBy { it.offerTaskId }
    }

    val filteredTasks = remember(uiState.offerTasks, selectedCategory) {
        if (selectedCategory == "All") uiState.offerTasks
        else uiState.offerTasks.filter { it.category == selectedCategory }
    }

    val user = uiState.user

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (user?.status == AccountStatus.FROZEN) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Your account is currently FROZEN by administration. Task submissions and withdrawals are paused.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(EmeraldDark, EmeraldPrimary)))
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${user?.username ?: "Member"} • ${Formatters.formatUid(user?.id ?: 0L)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = Formatters.formatPesoExact(user?.balanceCentavos ?: 0L),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Payout: ${uiState.paymentConfig.paymentName} (${Formatters.formatPesoSuffix(uiState.paymentConfig.tier1Centavos)} / ${Formatters.formatPesoSuffix(uiState.paymentConfig.tier2Centavos)} / ${Formatters.formatPesoSuffix(uiState.paymentConfig.tier3Centavos)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroActionPill(
                            label = "Offer task",
                            icon = Icons.Filled.TaskAlt,
                            active = true,
                            onClick = { onNavigateTab(UserTab.OFFER_TASK) },
                            modifier = Modifier.weight(1f).testTag("quick_offer_task")
                        )
                        HeroActionPill(
                            label = "Pending (${uiState.activePendingCount})",
                            icon = Icons.Filled.PendingActions,
                            active = false,
                            onClick = { onNavigateTab(UserTab.PENDING_TASK) },
                            modifier = Modifier.weight(1f).testTag("quick_pending_task")
                        )
                        HeroActionPill(
                            label = "Referrals",
                            icon = Icons.Filled.CardGiftcard,
                            active = false,
                            onClick = { onNavigateTab(UserTab.REFERRAL) },
                            modifier = Modifier.weight(1f).testTag("quick_referral")
                        )
                        HeroActionPill(
                            label = "Account",
                            icon = Icons.Filled.AccountBalanceWallet,
                            active = false,
                            onClick = { onNavigateTab(UserTab.ACCOUNT_CASHOUT) },
                            modifier = Modifier.weight(1f).testTag("quick_account")
                        )
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Offer Tasks",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }
        }

        val chunked = filteredTasks.chunked(2)
        if (chunked.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No offer tasks published yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tasks published by administration will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(chunked) { rowTasks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTasks.forEach { task ->
                        OfferCubeCard(
                            task = task,
                            userTask = userTaskByOfferId[task.id],
                            onEarnClick = { activeOfferModal = task },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowTasks.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    activeOfferModal?.let { offer ->
        val matchingUserTask = userTaskByOfferId[offer.id]
        OfferTaskFullDetailModal(
            offerTask = offer,
            userTask = matchingUserTask,
            onDismiss = { activeOfferModal = null },
            onStartAndRedirect = onStartTask,
            onSubmitScreenshot = { task, path ->
                onSubmitScreenshot(task, path) {
                    activeOfferModal = null
                    onNavigateTab(UserTab.PENDING_TASK)
                }
            },
            onExpired = onExpired
        )
    }
}

@Composable
private fun OfferCubeCard(
    task: OfferTaskEntity,
    userTask: UserTaskEntity?,
    onEarnClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = userTask?.status == TaskStatus.APPROVED
    val isSubmitted = userTask?.status == TaskStatus.SUBMITTED
    val isExpired = userTask?.status == TaskStatus.EXPIRED

    // Round-like-cube card
    Card(
        modifier = modifier.height(214.dp),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LocalImageOrFallback(
                    path = task.logoPath,
                    contentDescription = task.title,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "+${Formatters.formatPesoSuffix(task.rewardCentavos)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${Formatters.formatCountdown(task.timerSeconds * 1000L)} • ${task.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Left button: Green "Earn" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onEarnClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF16A34A),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("earn_task_${task.id}")
                ) {
                    Text(
                        text = when {
                            isCompleted -> "Done"
                            isSubmitted -> "View"
                            isExpired -> "Expired"
                            else -> "Earn"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = when (userTask?.status) {
                        TaskStatus.STARTED -> "Active"
                        TaskStatus.SUBMITTED -> "Reviewing"
                        TaskStatus.APPROVED -> "Paid"
                        TaskStatus.EXPIRED -> "Closed"
                        else -> "Open"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color.White else Color.White.copy(alpha = 0.14f),
        modifier = modifier.height(54.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) EmeraldPrimary else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) EmeraldPrimary else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
