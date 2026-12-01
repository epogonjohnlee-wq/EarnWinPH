package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OfferTaskEntity
import com.example.data.TaskStatus
import com.example.data.UserTaskEntity
import kotlinx.coroutines.delay

@Composable
fun PendingTaskTab(
    uiState: UserDashboardUiState,
    onStartTask: (OfferTaskEntity) -> Unit,
    onSubmitScreenshot: (OfferTaskEntity, String, () -> Unit) -> Unit,
    onExpired: (UserTaskEntity) -> Unit,
    onBrowseOffers: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var activeTaskModal by remember { mutableStateOf<UserTaskEntity?>(null) }

    LaunchedEffect(uiState.userTasks) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            uiState.userTasks.forEach { userTask ->
                if (userTask.status == TaskStatus.STARTED && nowMillis >= userTask.expiresAt) {
                    onExpired(userTask)
                }
            }
            delay(1000L)
        }
    }

    val offerById = remember(uiState.offerTasks) {
        uiState.offerTasks.associateBy { it.id }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pending Tasks",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Submit your screenshot before the countdown timer reaches 00:00. Expired tasks stay visible but cannot be submitted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.userTasks.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PendingActions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No pending tasks yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Earn on any Offer task and press Start and Earn now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        FilledTonalButton(
                            onClick = onBrowseOffers,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Browse Offer Tasks")
                        }
                    }
                }
            }
        } else {
            val chunked = uiState.userTasks.chunked(2)
            items(chunked) { rowTasks ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTasks.forEach { userTask ->
                        PendingCubeCard(
                            userTask = userTask,
                            nowMillis = nowMillis,
                            onOpenTask = { activeTaskModal = userTask },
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

    activeTaskModal?.let { currentTask ->
        val latestUserTask = uiState.userTasks.firstOrNull { it.id == currentTask.id } ?: currentTask
        val isActuallyExpired = latestUserTask.status == TaskStatus.EXPIRED ||
            (latestUserTask.status == TaskStatus.STARTED && nowMillis >= latestUserTask.expiresAt)

        if (!isActuallyExpired) {
            val offerEntity = offerById[latestUserTask.offerTaskId] ?: OfferTaskEntity(
                id = latestUserTask.offerTaskId,
                title = latestUserTask.title,
                description = latestUserTask.description,
                category = latestUserTask.category,
                rewardCentavos = latestUserTask.rewardCentavos,
                timerSeconds = ((latestUserTask.expiresAt - latestUserTask.startedAt) / 1000L).toInt().coerceAtLeast(30),
                taskUrl = latestUserTask.taskUrl,
                logoPath = latestUserTask.logoPath,
                proofSamplePath = latestUserTask.proofSamplePath
            )

            OfferTaskFullDetailModal(
                offerTask = offerEntity,
                userTask = latestUserTask,
                onDismiss = { activeTaskModal = null },
                onStartAndRedirect = onStartTask,
                onSubmitScreenshot = { task, path ->
                    onSubmitScreenshot(task, path) {
                        activeTaskModal = null
                    }
                },
                onExpired = onExpired
            )
        } else {
            activeTaskModal = null
        }
    }
}

@Composable
private fun PendingCubeCard(
    userTask: UserTaskEntity,
    nowMillis: Long,
    onOpenTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isExpired = userTask.status == TaskStatus.EXPIRED ||
        (userTask.status == TaskStatus.STARTED && nowMillis >= userTask.expiresAt)
    val remainingMillis = (userTask.expiresAt - nowMillis).coerceAtLeast(0L)

    // Same square-round cube card with timer in the middle
    Card(
        modifier = modifier
            .height(232.dp)
            .testTag("pending_cube_${userTask.id}"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpired) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpired) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top row: logo + reward
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LocalImageOrFallback(
                    path = userTask.logoPath,
                    contentDescription = userTask.title,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "+${Formatters.formatPesoSuffix(userTask.rewardCentavos)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = userTask.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            // Middle of the square-round card: Admin timer / status
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isExpired -> MaterialTheme.colorScheme.errorContainer
                        userTask.status == TaskStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
                        userTask.status == TaskStatus.SUBMITTED -> MaterialTheme.colorScheme.secondaryContainer
                        userTask.status == TaskStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isExpired) Icons.Filled.LockClock else Icons.Filled.Timer,
                            contentDescription = null,
                            tint = if (isExpired || userTask.status == TaskStatus.REJECTED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isExpired -> "EXPIRED"
                                userTask.status == TaskStatus.STARTED -> Formatters.formatCountdown(remainingMillis)
                                userTask.status == TaskStatus.SUBMITTED -> "Reviewing"
                                userTask.status == TaskStatus.APPROVED -> "Approved"
                                userTask.status == TaskStatus.REJECTED -> "Rejected"
                                else -> Formatters.formatCountdown(remainingMillis)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpired || userTask.status == TaskStatus.REJECTED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            }

            // Bottom action: disabled & inaccessible once expired
            when {
                isExpired -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Closed (Expired)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                userTask.status == TaskStatus.STARTED -> {
                    Button(
                        onClick = onOpenTask,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("pending_open_${userTask.id}")
                    ) {
                        Text("Submit Proof", style = MaterialTheme.typography.labelLarge)
                    }
                }
                userTask.status == TaskStatus.SUBMITTED -> {
                    FilledTonalButton(
                        onClick = onOpenTask,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text("View Proof", style = MaterialTheme.typography.labelMedium)
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userTask.status,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
