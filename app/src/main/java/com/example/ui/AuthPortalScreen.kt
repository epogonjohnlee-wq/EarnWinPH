package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import kotlinx.coroutines.delay

@Composable
fun AuthPortalScreen(
    authState: AuthUiState,
    onSwitchMode: (AuthMode) -> Unit,
    onLogin: (name: String, password: String) -> Unit,
    onRegister: (name: String, password: String, confirm: String, referralCode: String) -> Unit,
    onClearError: () -> Unit
) {
    var isLogoShrunk by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!isLogoShrunk) {
            delay(900L)
            isLogoShrunk = true
        }
    }

    val logoSize by animateDpAsState(
        targetValue = if (isLogoShrunk) 68.dp else 140.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logo_size"
    )

    val logoCorner by animateDpAsState(
        targetValue = if (isLogoShrunk) 20.dp else 36.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "logo_corner"
    )

    var loginName by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var loginPasswordVisible by rememberSaveable { mutableStateOf(false) }

    var registerName by rememberSaveable { mutableStateOf("") }
    var registerPassword by rememberSaveable { mutableStateOf("") }
    var registerPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var registerConfirm by rememberSaveable { mutableStateOf("") }
    var registerConfirmVisible by rememberSaveable { mutableStateOf(false) }
    var registerReferral by rememberSaveable { mutableStateOf(authState.prefilledReferralCode) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(authState.prefilledReferralCode) {
        if (authState.prefilledReferralCode.isNotEmpty()) {
            registerReferral = authState.prefilledReferralCode
        }
    }

    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        EmeraldDark,
                        EmeraldPrimary,
                        Color(0xFF0A3D2E)
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    color = GoldBright.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.9f, size.height * 0.12f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.minDimension * 0.4f,
                    center = Offset(size.width * 0.1f, size.height * 0.85f)
                )
            }
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Box-round logo that starts large at opening and shrinks smoothly
            Surface(
                modifier = Modifier
                    .size(logoSize)
                    .testTag("opening_box_round_logo"),
                shape = RoundedCornerShape(logoCorner),
                shadowElevation = if (isLogoShrunk) 10.dp else 20.dp,
                border = BorderStroke(
                    width = if (isLogoShrunk) 2.dp else 3.dp,
                    color = GoldBright.copy(alpha = 0.85f)
                ),
                color = EmeraldPrimary
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_brand_logo),
                    contentDescription = "EARNWINPH box-round logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(logoCorner))
                )
            }

            Spacer(modifier = Modifier.height(if (isLogoShrunk) 12.dp else 20.dp))

            Text(
                text = stringResource(id = R.string.app_name),
                style = if (isLogoShrunk) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.displaySmall
                },
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(id = R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(
                visible = isLogoShrunk,
                enter = fadeIn(tween(380)) +
                    scaleIn(
                        initialScale = 0.92f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) +
                    slideInVertically(initialOffsetY = { it / 5 })
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_popup_panel"),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            // Segmented Login / Register Switcher
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AuthSegmentButton(
                                        label = stringResource(id = R.string.login_tab),
                                        selected = authState.mode == AuthMode.LOGIN,
                                        onClick = { onSwitchMode(AuthMode.LOGIN) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("auth_tab_login")
                                    )
                                    AuthSegmentButton(
                                        label = stringResource(id = R.string.register_tab),
                                        selected = authState.mode == AuthMode.REGISTER,
                                        onClick = { onSwitchMode(AuthMode.REGISTER) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("auth_tab_register")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            if (authState.errorMessage != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = "Error",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = authState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            if (authState.mode == AuthMode.LOGIN) {
                                OutlinedTextField(
                                    value = loginName,
                                    onValueChange = {
                                        loginName = it
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.username_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_username_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = loginPassword,
                                    onValueChange = {
                                        loginPassword = it
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.password_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { loginPasswordVisible = !loginPasswordVisible },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("login_password_seek_button")
                                        ) {
                                            Icon(
                                                imageVector = if (loginPasswordVisible) {
                                                    Icons.Filled.VisibilityOff
                                                } else {
                                                    Icons.Filled.Visibility
                                                },
                                                contentDescription = stringResource(
                                                    id = if (loginPasswordVisible) {
                                                        R.string.hide_password_desc
                                                    } else {
                                                        R.string.show_password_desc
                                                    }
                                                )
                                            )
                                        }
                                    },
                                    visualTransformation = if (loginPasswordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            onLogin(loginName, loginPassword)
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_password_input")
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onLogin(loginName, loginPassword)
                                    },
                                    enabled = !authState.isSubmitting,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("login_submit_button")
                                ) {
                                    if (authState.isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text(
                                            text = "Log In",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = registerName,
                                    onValueChange = {
                                        registerName = it
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.username_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_username_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = registerPassword,
                                    onValueChange = {
                                        registerPassword = it
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.password_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { registerPasswordVisible = !registerPasswordVisible },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("register_password_seek_button")
                                        ) {
                                            Icon(
                                                imageVector = if (registerPasswordVisible) {
                                                    Icons.Filled.VisibilityOff
                                                } else {
                                                    Icons.Filled.Visibility
                                                },
                                                contentDescription = stringResource(
                                                    id = if (registerPasswordVisible) {
                                                        R.string.hide_password_desc
                                                    } else {
                                                        R.string.show_password_desc
                                                    }
                                                )
                                            )
                                        }
                                    },
                                    visualTransformation = if (registerPasswordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_password_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = registerConfirm,
                                    onValueChange = {
                                        registerConfirm = it
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.confirm_password_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { registerConfirmVisible = !registerConfirmVisible },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("register_confirm_password_seek_button")
                                        ) {
                                            Icon(
                                                imageVector = if (registerConfirmVisible) {
                                                    Icons.Filled.VisibilityOff
                                                } else {
                                                    Icons.Filled.Visibility
                                                },
                                                contentDescription = stringResource(
                                                    id = if (registerConfirmVisible) {
                                                        R.string.hide_password_desc
                                                    } else {
                                                        R.string.show_password_desc
                                                    }
                                                )
                                            )
                                        }
                                    },
                                    visualTransformation = if (registerConfirmVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_confirm_password_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = registerReferral,
                                    onValueChange = {
                                        registerReferral = it.trim()
                                        onClearError()
                                    },
                                    label = { Text(stringResource(id = R.string.referral_optional_label)) },
                                    placeholder = { Text("AbC01765") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.CardGiftcard,
                                            contentDescription = null
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            onRegister(
                                                registerName,
                                                registerPassword,
                                                registerConfirm,
                                                registerReferral
                                            )
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_referral_input")
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onRegister(
                                            registerName,
                                            registerPassword,
                                            registerConfirm,
                                            registerReferral
                                        )
                                    },
                                    enabled = !authState.isSubmitting,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("register_submit_button")
                                ) {
                                    if (authState.isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text(
                                            text = "Create Account",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CyanRedGlowPrivacyButton(onClick = { showPrivacyPolicy = true })
                    }
                }
            }
        }

        if (showPrivacyPolicy) {
            PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
        }
    }
}

@Composable
private fun AuthSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
