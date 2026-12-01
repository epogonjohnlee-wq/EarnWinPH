package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun CyanRedGlowPrivacyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cyan_red_glow")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cyan_red_shift"
    )

    val cyan = Color(0xFF00E5FF)
    val deepCyan = Color(0xFF06B6D4)
    val crimsonRed = Color(0xFFFF1744)
    val warmRed = Color(0xFFEF4444)

    val glowBrush = Brush.linearGradient(
        colors = listOf(cyan, deepCyan, warmRed, crimsonRed, cyan),
        start = Offset(shift, 0f),
        end = Offset(shift + 220f, 90f)
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("privacy_policy_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = cyan,
                    spotColor = crimsonRed
                )
                .clip(RoundedCornerShape(999.dp))
                .background(glowBrush)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Privacy policy 🔏",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
                .testTag("privacy_policy_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EARNWIN Privacy Policy",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close privacy policy")
                    }
                }

                Text(
                    text = "Last Updated: December 1, 2026",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PolicySection(
                        title = "1. Introduction",
                        body = "Welcome to EARNWIN. Your privacy is important to us. This Privacy Policy explains how EARNWIN collects, uses, stores, and protects your information when you use our application and services."
                    )
                    PolicySection(
                        title = "2. Information We Collect",
                        body = "We may collect the following information:\n\n" +
                            "• Account Information: Username, password, and unique user ID (UID).\n" +
                            "• Profile Information: Information you choose to add to your profile.\n" +
                            "• Activity Information: Tasks completed, rewards claimed, referral activity, transaction history, and withdrawal requests.\n" +
                            "• Device Information: Basic device and technical information for security, troubleshooting, and app improvement.\n" +
                            "• Support Information: Messages and details you provide when contacting support."
                    )
                    PolicySection(
                        title = "3. How We Use Your Information",
                        body = "We may use collected information to:\n\n" +
                            "• Create and manage your account.\n" +
                            "• Provide app features and services.\n" +
                            "• Track task submissions and rewards.\n" +
                            "• Manage referrals and withdrawal requests.\n" +
                            "• Maintain transaction records.\n" +
                            "• Detect fraud, abuse, or unauthorized activity.\n" +
                            "• Improve application performance and user experience.\n" +
                            "• Respond to inquiries and support requests."
                    )
                    PolicySection(
                        title = "4. Data Protection and Security",
                        body = "We take reasonable measures to protect your personal information against unauthorized access, alteration, disclosure, or destruction. Access to personal information is limited to authorized personnel where necessary.\n\n" +
                            "However, no electronic storage system or internet transmission can be guaranteed to be completely secure."
                    )
                    PolicySection(
                        title = "5. Data Sharing",
                        body = "We do not sell your personal information. We may share limited information when necessary:\n\n" +
                            "• To operate and maintain our services.\n" +
                            "• With service providers supporting application operations.\n" +
                            "• To investigate fraud, abuse, or security incidents.\n" +
                            "• To comply with applicable laws, regulations, or lawful requests.\n" +
                            "• With your consent or at your direction."
                    )
                    PolicySection(
                        title = "6. Rewards, Transactions, and Withdrawals",
                        body = "Information related to tasks, rewards, referrals, transaction records, and withdrawal requests may be processed to maintain accurate account activity, verify requests, prevent abuse, and provide our services.\n\n" +
                            "Where payment services are supported, additional information may be required to process transactions."
                    )
                    PolicySection(
                        title = "7. Data Retention",
                        body = "We retain personal information only for as long as necessary to provide our services, maintain records, resolve disputes, prevent fraud, meet security requirements, and comply with applicable laws."
                    )
                    PolicySection(
                        title = "8. Your Privacy Rights",
                        body = "Depending on applicable laws, you may have the right to:\n\n" +
                            "• Request access to your personal information.\n" +
                            "• Request correction of inaccurate information.\n" +
                            "• Request deletion of your personal information.\n" +
                            "• Request restrictions on certain processing.\n" +
                            "• Withdraw consent where processing is based on consent.\n" +
                            "• Raise concerns regarding the handling of your information.\n\n" +
                            "You may contact our support team to make a privacy-related request."
                    )
                    PolicySection(
                        title = "9. Children's Privacy",
                        body = "EARNWIN is not intended for individuals who do not meet the minimum age required to use the service under applicable laws. We do not knowingly collect personal information from children in violation of applicable legal requirements."
                    )
                    PolicySection(
                        title = "10. Changes to This Privacy Policy",
                        body = "We may update this Privacy Policy from time to time to reflect changes in our application, services, practices, or legal requirements. Updated versions will be published within the application."
                    )
                    PolicySection(
                        title = "11. Contact Us",
                        body = "If you have questions, concerns, or requests regarding this Privacy Policy or your personal information, please contact EARNWIN through our official support channels.\n\n" +
                            "Telegram: t.me/earnwinph\n" +
                            "E-mail: norhanaabdullah512@gmail.com\n\n" +
                            "By using EARNWIN, you acknowledge that you have read and understood this Privacy Policy."
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { openExternalUrl(context, "https://t.me/earnwinph") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Telegram", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = {
                                val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:norhanaabdullah512@gmail.com")
                                }
                                try {
                                    context.startActivity(mailIntent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "E-mail: norhanaabdullah512@gmail.com", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("E-mail", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun PolicySection(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
