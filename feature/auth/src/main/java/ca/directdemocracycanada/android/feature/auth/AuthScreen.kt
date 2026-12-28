package ca.directdemocracycanada.android.feature.auth

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.directdemocracycanada.android.core.designsystem.DDBrandLogoTile
import ca.directdemocracycanada.android.core.designsystem.DDBrandWatermarkBackground
import ca.directdemocracycanada.android.core.designsystem.DDBrandWordmark
import ca.directdemocracycanada.android.core.designsystem.DDCard
import ca.directdemocracycanada.android.core.designsystem.DDChunkyButton
import ca.directdemocracycanada.android.core.designsystem.DDChunkyStyle
import ca.directdemocracycanada.android.core.designsystem.DDLedgerCapsuleSwitch
import ca.directdemocracycanada.android.core.designsystem.DDPillBadge
import ca.directdemocracycanada.android.core.designsystem.DDTheme

@Composable
fun AuthScreen(
    startAtSignIn: Boolean = false,
    onInitialStageConsumed: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = DDTheme.colors

    LaunchedEffect(startAtSignIn) {
        if (startAtSignIn) {
            viewModel.applyInitialSignInIfRequested(true)
            onInitialStageConsumed()
        }
    }
    val isLightSurface = state.stage != AuthScreenStage.WELCOME && !colors.isDark
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLightSurface
        }
    }

    BackHandler(enabled = state.stage != AuthScreenStage.WELCOME || state.mfaChallenge != null) {
        viewModel.stepBack()
    }

    when (state.stage) {
        AuthScreenStage.WELCOME -> {
            WelcomeHeroStage(
                onGetStarted = viewModel::startFirstVoteFlow,
                onHaveAccount = { viewModel.goToStage(AuthScreenStage.SIGN_IN) },
                onLookAround = viewModel::continueAsGuest,
            )
        }

        AuthScreenStage.FIRST_VOTE -> {
            FirstVoteStage(
                bill = state.sampleBill,
                isLoading = state.isLoadingSampleBill,
                selectedChoice = state.heldChoice,
                showSummary = state.showSampleBillSummary,
                onBack = { viewModel.goToStage(AuthScreenStage.WELCOME) },
                onRetry = viewModel::loadSampleBill,
                onToggleSummary = viewModel::toggleSampleBillSummary,
                onSelectChoice = viewModel::selectHeldChoice,
                onCast = viewModel::commitHeldFirstVote,
                onSkip = { viewModel.goToStage(AuthScreenStage.REGISTER) },
            )
        }

        AuthScreenStage.FIRST_VOTE_CELEBRATE -> {
            FirstVoteCelebrateStage(
                choice = state.heldChoice ?: "yes",
                onSaveMyVote = { viewModel.goToStage(AuthScreenStage.REGISTER) },
                onLater = viewModel::continueAsGuestAfterVote,
            )
        }

        AuthScreenStage.SIGN_IN,
        AuthScreenStage.REGISTER,
        AuthScreenStage.MP_EMAIL_VERIFY,
        AuthScreenStage.RESET_PASSWORD,
        -> {
            BrandedAuthFormScreen(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun BrandedAuthFormScreen(
    state: AuthUiState,
    viewModel: AuthViewModel,
) {
    val colors = DDTheme.colors
    val uriHandler = LocalUriHandler.current
    var showPassword by remember(state.stage) { mutableStateOf(false) }

    DDBrandWatermarkBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding() // edge-to-edge: without this the keyboard covers the lower fields
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { viewModel.stepBack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                    )
                }
            }

            // Centered AuthBrandHeader matching iOS AuthChrome.swift
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DDBrandLogoTile(
                    size = 76.dp,
                    modifier = Modifier.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.16f),
                    ),
                )
                DDBrandWordmark(nameSize = 17.sp, alignment = Alignment.CenterHorizontally)

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = when {
                        state.mfaChallenge != null -> "Verify your sign-in"
                        state.stage == AuthScreenStage.MP_EMAIL_VERIFY -> "Check your official email"
                        state.stage == AuthScreenStage.SIGN_IN -> "Welcome back"
                        state.stage == AuthScreenStage.REGISTER -> "Create your account"
                        else -> "Reset password"
                    },
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.navy,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = when {
                        state.mfaChallenge != null -> "Enter the 6-digit code sent to your device."
                        state.stage == AuthScreenStage.MP_EMAIL_VERIFY ->
                            "We sent a 6-digit code to ${state.pendingMpEmail.ifBlank { "your inbox" }}. Enter it below to finish creating your account."
                        state.stage == AuthScreenStage.SIGN_IN -> "Your votes and streak stay synced across web, iOS, and Android."
                        state.stage == AuthScreenStage.REGISTER -> "Free civic account — one person, one riding voice."
                        else -> "Verify your account via email or SMS to choose a new password."
                    },
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            DDCard(
                cornerRadius = 22.dp,
                elevation = if (colors.isDark) 0.dp else 10.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    state.infoMessage?.let { msg ->
                        Text(text = msg, style = DDTheme.typography.bodySecondary, color = colors.green)
                    }
                    state.errorMessage?.let { err ->
                        Text(text = err, style = DDTheme.typography.bodySecondary, color = colors.red)
                    }

                    when {
                        state.mfaChallenge != null -> {
                            OTPOrbitInput(
                                value = state.mfaCode,
                                onValueChange = viewModel::onMfaCodeChanged,
                            )
                            DDChunkyButton(
                                text = "Verify & Sign In",
                                onClick = viewModel::submitMfa,
                                isLoading = state.isLoading,
                                enabled = state.mfaCode.length >= 4,
                            )
                        }

                        state.stage == AuthScreenStage.MP_EMAIL_VERIFY -> {
                            OTPOrbitInput(
                                value = state.mpVerifyCode,
                                onValueChange = viewModel::onMpVerifyCodeChanged,
                            )
                            DDChunkyButton(
                                text = "Verify Email",
                                onClick = viewModel::submitMpSignupConfirm,
                                isLoading = state.isLoading,
                                enabled = state.mpVerifyCode.length >= 4,
                            )
                            TextButton(
                                onClick = viewModel::resendMpSignupCode,
                                enabled = !state.isResendingMpCode && !state.isLoading,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text(
                                    text = if (state.isResendingMpCode) "Sending…" else "Resend code",
                                    color = colors.brandPurple,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        state.stage == AuthScreenStage.SIGN_IN -> {
                            OutlinedTextField(
                                value = state.identifier,
                                onValueChange = viewModel::onIdentifierChanged,
                                label = { Text("Email or username") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next,
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.password,
                                onValueChange = viewModel::onPasswordChanged,
                                label = { Text("Password") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showPassword) "Hide password" else "Show password",
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { viewModel.submitSignIn() }),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            DDChunkyButton(
                                text = "Sign In",
                                onClick = viewModel::submitSignIn,
                                isLoading = state.isLoading,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(onClick = { viewModel.goToStage(AuthScreenStage.REGISTER) }) {
                                    Text("Create account", color = colors.brandPurple, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = { viewModel.goToStage(AuthScreenStage.RESET_PASSWORD) }) {
                                    Text("Forgot password?", color = colors.textSecondary)
                                }
                            }
                        }

                        state.stage == AuthScreenStage.REGISTER -> {
                            OutlinedTextField(
                                value = state.displayName,
                                onValueChange = viewModel::onDisplayNameChanged,
                                label = { Text("Display name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.username,
                                onValueChange = viewModel::onUsernameChanged,
                                label = { Text("Username") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.identifier,
                                onValueChange = viewModel::onIdentifierChanged,
                                label = { Text("Email") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.password,
                                onValueChange = viewModel::onPasswordChanged,
                                label = { Text("Password (8+ characters)") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showPassword) "Hide password" else "Show password",
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next,
                                ),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = state.postalCode,
                                    onValueChange = viewModel::onPostalCodeChanged,
                                    label = { Text("Postal code (optional)") },
                                    placeholder = { Text("K1A 0A9") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = viewModel::lookupPostalCode,
                                    enabled = !state.isLookingUpDistrict && state.postalCode.isNotBlank(),
                                ) {
                                    Text(
                                        text = if (state.isLookingUpDistrict) "…" else "Find riding",
                                        color = colors.brandPurple,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            state.resolvedDistrict?.let { district ->
                                DDPillBadge(
                                    text = "Riding: ${district.name}${district.province?.let { ", $it" }.orEmpty()}",
                                    backgroundColor = colors.green.copy(alpha = 0.14f),
                                    contentColor = colors.green,
                                )
                            }
                            DDChunkyButton(
                                text = "Create Account",
                                onClick = viewModel::submitRegister,
                                isLoading = state.isLoading,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("By continuing you agree to our ", fontSize = 11.sp, color = colors.textSecondary)
                                Text(
                                    text = "Terms",
                                    fontSize = 11.sp,
                                    color = colors.brandPurple,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable {
                                        runCatching { uriHandler.openUri("https://www.directdemocracycanada.ca/terms") }
                                    },
                                )
                                Text(" & ", fontSize = 11.sp, color = colors.textSecondary)
                                Text(
                                    text = "Privacy",
                                    fontSize = 11.sp,
                                    color = colors.brandPurple,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier.clickable {
                                        runCatching { uriHandler.openUri("https://www.directdemocracycanada.ca/privacy") }
                                    },
                                )
                            }
                            TextButton(
                                onClick = { viewModel.goToStage(AuthScreenStage.SIGN_IN) },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text("Already have an account? Sign in", color = colors.brandPurple, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        else -> {
                            DDLedgerCapsuleSwitch(
                                options = listOf("email" to "Email", "sms" to "SMS"),
                                selected = state.resetMethod,
                                onSelect = viewModel::onResetMethodChanged,
                                onDarkBand = false,
                            )
                            OutlinedTextField(
                                value = state.identifier,
                                onValueChange = viewModel::onIdentifierChanged,
                                label = {
                                    Text(if (state.resetMethod == "sms") "Account email (for SMS lookup)" else "Account email")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (state.resetStep >= 2) {
                                OTPOrbitInput(
                                    value = state.resetCode,
                                    onValueChange = viewModel::onResetCodeChanged,
                                )
                            }
                            if (state.resetStep >= 3) {
                                OutlinedTextField(
                                    value = state.newPassword,
                                    onValueChange = viewModel::onNewPasswordChanged,
                                    label = { Text("New password (8+ characters)") },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                            )
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { viewModel.submitPasswordResetStep() }),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            DDChunkyButton(
                                text = when (state.resetStep) {
                                    1 -> "Send Reset Code"
                                    2 -> "Verify Code"
                                    else -> "Update Password"
                                },
                                onClick = viewModel::submitPasswordResetStep,
                                isLoading = state.isLoading,
                            )
                            TextButton(
                                onClick = { viewModel.goToStage(AuthScreenStage.SIGN_IN) },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text("Back to Sign In", color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            DDChunkyButton(
                text = "Explore as Guest",
                onClick = viewModel::continueAsGuest,
                style = DDChunkyStyle.OUTLINE,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
