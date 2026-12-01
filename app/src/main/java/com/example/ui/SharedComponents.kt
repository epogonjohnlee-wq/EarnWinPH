package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.MediaStorageUtil
import com.example.data.OfferTaskEntity
import com.example.data.SecurityUtil
import com.example.data.TaskStatus
import com.example.data.UserTaskEntity
import kotlinx.coroutines.delay
import java.io.File

fun openExternalUrl(context: Context, rawUrl: String) {
    val safeUrl = SecurityUtil.normalizeUrl(rawUrl)
    if (safeUrl.isBlank()) {
        Toast.makeText(context, "No link provided for this item.", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No browser found to open $safeUrl", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun LocalImageOrFallback(
    path: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackIcon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Filled.TaskAlt,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp)
        )
    }
) {
    val file = remember(path) { path?.let { File(it) }?.takeIf { it.exists() } }
    if (file != null) {
        AsyncImage(
            model = file,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            fallbackIcon()
        }
    }
}

@Composable
fun RainbowGlowButton(
    text: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rainbow_glow")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rainbow_shift"
    )

    val rainbowColors = listOf(
        Color(0xFFFF3B30),
        Color(0xFFFF9500),
        Color(0xFFFFCC00),
        Color(0xFF10B981),
        Color(0xFF06B6D4),
        Color(0xFF6366F1),
        Color(0xFFEC4899)
    )

    val brush = Brush.linearGradient(
        colors = rainbowColors,
        start = Offset(shift, 0f),
        end = Offset(shift + 550f, 220f)
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 16.dp else 2.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color(0xFF10B981),
                spotColor = Color(0xFFEC4899)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = if (enabled) brush else Brush.linearGradient(
                    listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.5f))
                )
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.RocketLaunch,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.95f),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OfferTaskFullDetailModal(
    offerTask: OfferTaskEntity,
    userTask: UserTaskEntity?,
    onDismiss: () -> Unit,
    onStartAndRedirect: (OfferTaskEntity) -> Unit,
    onSubmitScreenshot: (OfferTaskEntity, String) -> Unit,
    onExpired: (UserTaskEntity) -> Unit
) {
    val context = LocalContext.current
    var pickedScreenshotPath by remember(userTask?.id) {
        mutableStateOf(userTask?.screenshotPath)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(userTask?.id, userTask?.status, userTask?.expiresAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            if (userTask != null && userTask.status == TaskStatus.STARTED && nowMillis >= userTask.expiresAt) {
                onExpired(userTask)
                break
            }
            delay(1000L)
        }
    }

    val isExpired = userTask != null &&
        (userTask.status == TaskStatus.EXPIRED ||
            (userTask.status == TaskStatus.STARTED && nowMillis >= userTask.expiresAt))
    val isSubmittedOrDone = userTask?.status == TaskStatus.SUBMITTED ||
        userTask?.status == TaskStatus.APPROVED ||
        userTask?.status == TaskStatus.REJECTED

    val remainingMillis = if (userTask != null && userTask.status == TaskStatus.STARTED) {
        (userTask.expiresAt - nowMillis).coerceAtLeast(0L)
    } else {
        offerTask.timerSeconds * 1000L
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val saved = MediaStorageUtil.copyUriToInternalStorage(context, uri, "proof")
                if (saved != null) {
                    pickedScreenshotPath = saved
                }
            }
        }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        LocalImageOrFallback(
                            path = offerTask.logoPath,
                            contentDescription = offerTask.title,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = offerTask.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "+${Formatters.formatPesoSuffix(offerTask.rewardCentavos)} • ${offerTask.category}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Description & Timer Strip
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = offerTask.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isExpired -> "EXPIRED — Screenshot submission closed"
                                    userTask?.status == TaskStatus.STARTED ->
                                        "Timer running: ${Formatters.formatCountdown(remainingMillis)} remaining"
                                    userTask?.status == TaskStatus.SUBMITTED -> "Submitted • Under Admin Review"
                                    userTask?.status == TaskStatus.APPROVED -> "Approved • Reward Credited"
                                    else -> "Offer Timer: ${Formatters.formatCountdown(offerTask.timerSeconds * 1000L)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Left: Upload Real Screenshot | Right: Admin Proof Example
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left box: Upload image (real screenshot)
                    Card(
                        onClick = {
                            if (!isExpired && !isSubmittedOrDone) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = !isExpired && !isSubmittedOrDone,
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp)
                            .testTag("upload_screenshot_box")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (!pickedScreenshotPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(pickedScreenshotPath!!),
                                    contentDescription = "Uploaded screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isSubmittedOrDone) "Uploaded Proof" else "Tap to Change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Upload screenshot image",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Upload Image",
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Add your real screenshot proof",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Right box: Admin Proof of Screenshot
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(190.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val proofFile = offerTask.proofSamplePath?.let { File(it) }?.takeIf { it.exists() }
                            if (proofFile != null) {
                                AsyncImage(
                                    model = proofFile,
                                    contentDescription = "Admin proof sample",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Admin Proof Sample",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Proof Guide",
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Show completed page at the link below",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Big Rainbow Glowing Button: "Start and Earn now" (stays clickable with live timer)
                if (!isExpired && !isSubmittedOrDone) {
                    val timerText = if (userTask?.status == TaskStatus.STARTED) {
                        "Timer: ${Formatters.formatCountdown(remainingMillis)} • Tap to open link again"
                    } else {
                        "Opens offer link & starts ${Formatters.formatCountdown(offerTask.timerSeconds * 1000L)} timer"
                    }
                    RainbowGlowButton(
                        text = "Start and Earn now",
                        subtitle = timerText,
                        enabled = true,
                        onClick = {
                            onStartAndRedirect(offerTask)
                            openExternalUrl(context, offerTask.taskUrl)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_and_earn_rainbow_button")
                    )
                }

                // After uploading real screenshot, button becomes "Submit Screenshot"
                if (!isExpired && !isSubmittedOrDone && !pickedScreenshotPath.isNullOrBlank()) {
                    Button(
                        onClick = {
                            pickedScreenshotPath?.let { path ->
                                onSubmitScreenshot(offerTask, path)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("submit_screenshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Submit Screenshot",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
