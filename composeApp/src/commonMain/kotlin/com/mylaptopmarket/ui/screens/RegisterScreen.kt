package com.mylaptopmarket.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.components.StateField
import com.mylaptopmarket.util.SHOW_VENDOR_OTP
import com.mylaptopmarket.util.openUrl
import com.mylaptopmarket.viewmodel.AuthViewModel
import com.mylaptopmarket.viewmodel.SignInNotice

private val PageBg = Color(0xFFF5F7FA)
private val FieldFill = Color(0xFFF5F7FA)
private val FieldLine = Color(0xFFE2E8F0)
private val Brand = Color(0xFF0767D8)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Danger = Color(0xFFB42318)
private val DangerSoft = Color(0xFFFEF3F2)
private val Success = Color(0xFF15803D)
private val SuccessSoft = Color(0xFFECFDF3)
private val TrustBg = Color(0xFFF8FAFC)
private const val POLICY_URL = "https://mylaptopmarket.com/privacy-policy.html"

private val GoogleLogo: ImageVector = ImageVector.Builder(
    name = "Google",
    defaultWidth = 20.dp,
    defaultHeight = 20.dp,
    viewportWidth = 48f,
    viewportHeight = 48f
).apply {
    fun add(path: String, color: Long) {
        addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color(color))
        )
    }
    add(
        "M43.611 20.083H42V20H24v8h11.303c-1.649 4.657-6.08 8-11.303 8-6.627 0-12-5.373-12-12s5.373-12 12-12c3.059 0 5.842 1.154 7.961 3.039l5.657-5.657C34.046 6.053 29.268 4 24 4 12.955 4 4 12.955 4 24s8.955 20 20 20 20-8.955 20-20c0-1.341-.138-2.65-.389-3.917z",
        0xFFFFC107
    )
    add(
        "M6.306 14.691l6.571 4.819C14.655 15.108 18.961 12 24 12c3.059 0 5.842 1.154 7.961 3.039l5.657-5.657C34.046 6.053 29.268 4 24 4 16.318 4 9.656 8.337 6.306 14.691z",
        0xFFFF3D00
    )
    add(
        "M24 44c5.166 0 9.86-1.977 13.409-5.192l-6.19-5.238C29.211 35.091 26.715 36 24 36c-5.202 0-9.619-3.317-11.283-7.946l-6.522 5.025C9.505 39.556 16.227 44 24 44z",
        0xFF4CAF50
    )
    add(
        "M43.611 20.083H42V20H24v8h11.303c-.792 2.237-2.231 4.166-4.087 5.571l.003-.002 6.19 5.238C36.971 39.205 44 34 44 24c0-1.341-.138-2.65-.389-3.917z",
        0xFF1976D2
    )
}.build()

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onRegistered: (Int) -> Unit,
    onLoginClick: () -> Unit,
    onBackClick: () -> Unit,
    googleEmail: String = "",
    googleVendorId: Int = 0,
    googleSignupToken: String = "",
) {
    var step by remember { mutableIntStateOf(1) }
    var stepError by remember { mutableStateOf<String?>(null) }
    var shopName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var mobileOtp by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var usernameTouched by remember { mutableStateOf(false) }
    val fromGoogle = googleVendorId > 0 || googleSignupToken.isNotBlank() || googleEmail.isNotBlank()
    var email by remember { mutableStateOf(googleEmail) }
    var emailOtp by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var gstin by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val infoMessage by viewModel.infoMessage.collectAsState()
    val otpEmail by viewModel.registerOtpEmail.collectAsState()
    val verifiedEmail by viewModel.verifiedEmail.collectAsState()
    val verifiedOtp by viewModel.verifiedOtp.collectAsState()
    val otpMobile by viewModel.registerOtpMobile.collectAsState()
    val verifiedMobile by viewModel.verifiedMobile.collectAsState()
    val pending by viewModel.pendingVerification.collectAsState()
    val suggestedUsername by viewModel.suggestedUsername.collectAsState()
    val usernameStatus by viewModel.usernameStatus.collectAsState()
    val gstStatus by viewModel.gstStatus.collectAsState()
    val otpMatchesEmail = otpEmail != null && otpEmail.equals(email.trim(), ignoreCase = true)
    val emailVerified = verifiedEmail != null &&
        verifiedEmail.equals(email.trim(), ignoreCase = true) &&
        verifiedOtp == emailOtp
    val mobileMatches = otpMobile != null && otpMobile == mobile
    val mobileVerified = verifiedMobile != null && verifiedMobile == mobile
    val gstOk = gstin.isBlank() || (gstStatus?.ok == true && gstStatus?.verified == true)
    val progress by animateFloatAsState(targetValue = step / 3f, animationSpec = tween(280), label = "register-progress")

    LaunchedEffect(shopName) {
        viewModel.suggestUsernameFromShop(shopName)
    }
    LaunchedEffect(suggestedUsername, usernameTouched) {
        val suggestion = suggestedUsername
        if (!usernameTouched && !suggestion.isNullOrBlank()) {
            username = suggestion
        }
    }
    LaunchedEffect(username) {
        if (username.isNotBlank()) viewModel.checkUsername(username)
    }
    LaunchedEffect(gstin) {
        viewModel.checkGst(gstin)
    }
    LaunchedEffect(pending) {
        val vendorId = pending?.vendorId
        if (vendorId != null && vendorId > 0) {
            onRegistered(vendorId)
            viewModel.clearPending()
        }
    }

    fun goBack() {
        stepError = null
        if (step > 1) step -= 1 else onBackClick()
    }

    fun continueStep() {
        stepError = null
        when (step) {
            1 -> {
                val problem = when {
                    shopName.trim().length < 2 -> "Enter your shop or company name."
                    city.trim().length < 2 -> "Enter your city."
                    state.isBlank() -> "Select your state."
                    gstin.isNotBlank() && gstin.length != 15 -> "GSTIN must be 15 characters, or leave it blank."
                    gstin.isNotBlank() && !gstOk -> gstStatus?.message ?: "Check the GSTIN before continuing."
                    else -> null
                }
                if (problem != null) stepError = problem else step = 2
            }
            2 -> {
                val problem = when {
                    mobile.length != 10 -> "Enter a 10-digit mobile number."
                    SHOW_VENDOR_OTP && !mobileVerified -> "Verify your mobile to continue."
                    !email.isValidEmail() -> "Enter a valid email address."
                    SHOW_VENDOR_OTP && !fromGoogle && !emailVerified -> "Verify your email to continue."
                    else -> null
                }
                if (problem != null) stepError = problem else step = 3
            }
            else -> {
                val usernameOk = username.matches(Regex("^[a-zA-Z0-9._]{4,20}$"))
                val problem = when {
                    !usernameOk -> "Use 4–20 letters, numbers, dots or underscores."
                    usernameStatus?.available == false -> usernameStatus?.message ?: "That username is taken."
                    !fromGoogle && password.length < 6 -> "Use at least 6 characters."
                    fromGoogle && password.isNotBlank() && password.length < 6 -> "Use at least 6 characters, or leave the password blank."
                    !termsAccepted -> "Accept the terms to create your account."
                    else -> null
                }
                if (problem != null) {
                    stepError = problem
                } else if (fromGoogle) {
                    viewModel.completeProfile(
                        vendorId = googleVendorId,
                        signupToken = googleSignupToken,
                        shopName = shopName,
                        username = username,
                        city = city,
                        state = state,
                        mobile = mobile,
                        mobileOtp = mobileOtp,
                        password = password,
                        gstin = gstin,
                    )
                } else {
                    viewModel.register(
                        shopName, username, city, state, mobile, email, password, emailOtp, mobileOtp, gstin
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(PageBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxSize()
                .background(Color.White)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { goBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
                }
                Text("Step $step of 3", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(FieldLine)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .background(Ink)
                )
            }
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
                if (!fromGoogle) {
                    GoogleContinue(enabled = !isLoading)
                    Spacer(modifier = Modifier.height(20.dp))
                    OrDivider()
                    Spacer(modifier = Modifier.height(20.dp))
                }
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "register-step"
                ) { current ->
                    Column {
                        when (current) {
                            1 -> BusinessStep(
                                shopName = shopName,
                                onShopName = { shopName = it; stepError = null },
                                city = city,
                                onCity = { city = it; stepError = null },
                                state = state,
                                onState = { state = it; stepError = null },
                                gstin = gstin,
                                onGstin = {
                                    gstin = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(15)
                                    stepError = null
                                },
                                gstMessage = gstStatus?.message?.takeIf { gstin.isNotBlank() && gstStatus?.empty != true },
                                gstVerified = gstStatus?.verified == true && gstin.isNotBlank(),
                                fromGoogle = fromGoogle,
                            )
                            2 -> ContactStep(
                                mobile = mobile,
                                onMobile = {
                                    mobile = it.filter { ch -> ch.isDigit() }.take(10)
                                    stepError = null
                                },
                                mobileOtp = mobileOtp,
                                onMobileOtp = { mobileOtp = it.filter { ch -> ch.isDigit() }.take(6) },
                                mobileMatches = mobileMatches,
                                mobileVerified = mobileVerified,
                                showEmail = !SHOW_VENDOR_OTP || mobileVerified,
                                email = email,
                                onEmail = { email = it.trim(); stepError = null },
                                emailOtp = emailOtp,
                                onEmailOtp = { emailOtp = it.filter { ch -> ch.isDigit() }.take(6) },
                                emailMatches = otpMatchesEmail,
                                emailVerified = emailVerified,
                                isLoading = isLoading,
                                onSendMobile = { viewModel.sendRegisterMobileOtp(mobile) },
                                onVerifyMobile = { viewModel.verifyRegisterMobileOtp(mobile, mobileOtp) },
                                onSendEmail = { viewModel.sendRegisterOtp(email) },
                                onVerifyEmail = { viewModel.verifyRegisterOtp(email, emailOtp) },
                                mobileChanged = otpMobile != null && !mobileMatches,
                                emailChanged = otpEmail != null && !otpMatchesEmail,
                                infoMessage = infoMessage,
                                emailLocked = fromGoogle,
                            )
                            else -> LoginStep(
                                username = username,
                                onUsername = {
                                    usernameTouched = true
                                    username = it.trim()
                                    stepError = null
                                },
                                usernameMessage = when {
                                    username.isBlank() -> "We'll suggest a username from your shop name."
                                    usernameStatus?.available == true -> "Suggested from your shop name · available"
                                    usernameStatus != null -> usernameStatus?.message ?: "Username is not available"
                                    else -> "Checking username…"
                                },
                                usernameOk = usernameStatus?.available == true,
                                suggestion = usernameStatus?.suggestion?.takeIf {
                                    usernameStatus?.available == false && it.isNotBlank() && it != username
                                },
                                onUseSuggestion = {
                                    usernameTouched = true
                                    username = it
                                    stepError = null
                                },
                                password = password,
                                onPassword = { password = it; stepError = null },
                                passwordVisible = passwordVisible,
                                onTogglePassword = { passwordVisible = !passwordVisible },
                                termsAccepted = termsAccepted,
                                onTerms = { termsAccepted = it; stepError = null },
                                passwordOptional = fromGoogle,
                            )
                        }
                    }
                }
                val notice = stepError ?: if (step == 3) errorMessage else null
                if (!notice.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = notice,
                        color = Danger,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DangerSoft, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { continueStep() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brand,
                        disabledContainerColor = FieldLine,
                        disabledContentColor = Muted
                    )
                ) {
                    if (isLoading && step == 3) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (step < 3) "Continue" else if (fromGoogle) "Save details" else "Create account",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }
                }
                if (step == 1) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Text("Already registered? ", color = Muted, fontSize = 14.sp)
                        Text(
                            "Log in",
                            color = Brand,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onLoginClick)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BusinessStep(
    shopName: String,
    onShopName: (String) -> Unit,
    city: String,
    onCity: (String) -> Unit,
    state: String,
    onState: (String) -> Unit,
    gstin: String,
    onGstin: (String) -> Unit,
    gstMessage: String?,
    gstVerified: Boolean,
    fromGoogle: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TrustBg, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("✓", color = Success, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "Join 1,200+ verified IT businesses across 85+ cities. Zero commission.",
            color = Muted,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
    Spacer(modifier = Modifier.height(20.dp))
    Text("Tell us about your business", color = Ink, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        if (fromGoogle) {
            "Your Google account is connected. Add the shop details to finish."
        } else {
            "Takes about 2 minutes. Or start with Google above — then add shop details."
        },
        color = Muted,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    Spacer(modifier = Modifier.height(20.dp))
    RegisterField(shopName, onShopName, "Shop or company name", KeyboardOptions(capitalization = KeyboardCapitalization.Words))
    RegisterField(city, onCity, "City", KeyboardOptions(capitalization = KeyboardCapitalization.Words))
    StateField(selected = state, onSelect = onState, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
    RegisterField(
        value = gstin,
        onValueChange = onGstin,
        label = "GSTIN (optional)",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
    )
    if (gstVerified) {
        VerifiedChip("GST verified — builds dealer trust")
    } else if (!gstMessage.isNullOrBlank()) {
        Text(gstMessage, color = if (gstVerified) Success else Muted, fontSize = 13.sp)
    }
}

@Composable
private fun ContactStep(
    mobile: String,
    onMobile: (String) -> Unit,
    mobileOtp: String,
    onMobileOtp: (String) -> Unit,
    mobileMatches: Boolean,
    mobileVerified: Boolean,
    showEmail: Boolean,
    email: String,
    onEmail: (String) -> Unit,
    emailOtp: String,
    onEmailOtp: (String) -> Unit,
    emailMatches: Boolean,
    emailVerified: Boolean,
    isLoading: Boolean,
    onSendMobile: () -> Unit,
    onVerifyMobile: () -> Unit,
    onSendEmail: () -> Unit,
    onVerifyEmail: () -> Unit,
    mobileChanged: Boolean,
    emailChanged: Boolean,
    infoMessage: String?,
    emailLocked: Boolean = false,
) {
    Text("Verify your contact", color = Ink, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        "We'll verify your mobile and email to keep the marketplace trusted.",
        color = Muted,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
    Spacer(modifier = Modifier.height(20.dp))
    OtpField(
        value = mobile,
        onValueChange = onMobile,
        label = "Mobile number",
        prefix = "+91",
        action = if (SHOW_VENDOR_OTP && !mobileVerified) (if (mobileMatches) "Resend" else "Send OTP") else null,
        actionEnabled = !isLoading && mobile.length == 10,
        onAction = onSendMobile,
        keyboardType = KeyboardType.Phone
    )
    if (SHOW_VENDOR_OTP && mobileMatches && !mobileVerified) {
        OtpField(
            value = mobileOtp,
            onValueChange = onMobileOtp,
            label = "SMS code",
            action = "Verify",
            actionEnabled = !isLoading && mobileOtp.length == 6,
            onAction = onVerifyMobile,
            keyboardType = KeyboardType.Number
        )
    }
    if (mobileVerified) VerifiedChip("Verified")
    if (SHOW_VENDOR_OTP && mobileChanged && !mobileVerified) {
        Text("Mobile number changed. Send a new OTP.", color = Danger, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
    }
    if (showEmail && emailLocked) {
        Spacer(modifier = Modifier.height(8.dp))
        RegisterField(email, {}, "Email", KeyboardOptions(keyboardType = KeyboardType.Email), readOnly = true)
        VerifiedChip("Verified with Google")
    } else if (showEmail) {
        Spacer(modifier = Modifier.height(8.dp))
        OtpField(
            value = email,
            onValueChange = onEmail,
            label = "Email",
            action = if (SHOW_VENDOR_OTP && !emailVerified) (if (emailMatches) "Resend" else "Send OTP") else null,
            actionEnabled = !isLoading && email.isValidEmail(),
            onAction = onSendEmail,
            keyboardType = KeyboardType.Email
        )
        if (SHOW_VENDOR_OTP && emailMatches && !emailVerified) {
            OtpField(
                value = emailOtp,
                onValueChange = onEmailOtp,
                label = "Email code",
                action = "Verify",
                actionEnabled = !isLoading && emailOtp.length == 6,
                onAction = onVerifyEmail,
                keyboardType = KeyboardType.Number
            )
        }
        if (emailVerified) VerifiedChip("Email verified")
        if (SHOW_VENDOR_OTP && emailChanged && !emailVerified) {
            Text("Email changed. Send a new OTP.", color = Danger, fontSize = 13.sp)
        }
    }
    if (!infoMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(infoMessage, color = Brand, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun LoginStep(
    username: String,
    onUsername: (String) -> Unit,
    usernameMessage: String,
    usernameOk: Boolean,
    suggestion: String?,
    onUseSuggestion: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePassword: () -> Unit,
    termsAccepted: Boolean,
    onTerms: (Boolean) -> Unit,
    passwordOptional: Boolean = false,
) {
    Text("Create your login", color = Ink, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        if (passwordOptional) "Add a username. A password is optional because Google can sign you in." else "You'll use this to sign in on any device.",
        color = Muted,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )
    Spacer(modifier = Modifier.height(20.dp))
    RegisterField(
        value = username,
        onValueChange = onUsername,
        label = "Username",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
    )
    Text(
        usernameMessage,
        color = if (usernameOk) Success else Muted,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    if (suggestion != null) {
        Text(
            "Use $suggestion",
            color = Brand,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onUseSuggestion(suggestion) }.padding(top = 4.dp)
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    RegisterField(
        value = password,
        onValueChange = onPassword,
        label = if (passwordOptional) "Password (optional)" else "Password",
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            TextButton(onClick = onTogglePassword) {
                Text(if (passwordVisible) "Hide" else "Show", color = Brand, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    )
    if (password.isNotEmpty()) {
        Text(passwordStrength(password), color = Muted, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = termsAccepted,
            onCheckedChange = onTerms,
            colors = CheckboxDefaults.colors(checkedColor = Brand, uncheckedColor = FieldLine)
        )
        val terms = buildAnnotatedString {
            append("I agree to the ")
            pushStringAnnotation("url", POLICY_URL)
            withStyle(SpanStyle(color = Brand, fontWeight = FontWeight.SemiBold)) { append("Terms of Use") }
            pop()
            append(" and ")
            pushStringAnnotation("url", POLICY_URL)
            withStyle(SpanStyle(color = Brand, fontWeight = FontWeight.SemiBold)) { append("Privacy Policy") }
            pop()
            append(".")
        }
        ClickableText(
            text = terms,
            style = androidx.compose.ui.text.TextStyle(color = Ink, fontSize = 14.sp, lineHeight = 20.sp),
            modifier = Modifier.weight(1f),
            onClick = { offset ->
                terms.getStringAnnotations("url", offset, offset).firstOrNull()?.let { openUrl(it.item) }
            }
        )
    }
}

@Composable
private fun GoogleContinue(enabled: Boolean) {
    OutlinedButton(
        onClick = {
            SignInNotice.clear()
            openUrl("https://auth.mylaptopmarket.com/google-auth.html")
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, FieldLine),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink)
    ) {
        Icon(GoogleLogo, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Continue with Google", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}

@Composable
private fun OrDivider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(FieldLine))
        Text("or", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp))
        Box(modifier = Modifier.weight(1f).height(1.dp).background(FieldLine))
    }
}

@Composable
private fun VerifiedChip(label: String) {
    Text(
        "✓  $label",
        color = Success,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .padding(bottom = 8.dp)
            .background(SuccessSoft, RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun OtpField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    action: String?,
    actionEnabled: Boolean,
    onAction: () -> Unit,
    keyboardType: KeyboardType,
    prefix: String? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = if (prefix == null) null else {
                { Text(prefix, color = Ink, fontWeight = FontWeight.Medium) }
            },
            modifier = Modifier.weight(1f),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = fieldColors()
        )
        if (action != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAction,
                enabled = actionEnabled,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand,
                    disabledContainerColor = FieldLine,
                    disabledContentColor = Muted
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(action, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun RegisterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        readOnly = readOnly,
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        colors = fieldColors()
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = FieldFill,
    focusedContainerColor = Color.White,
    unfocusedBorderColor = FieldLine,
    focusedBorderColor = Brand,
    focusedLabelColor = Brand,
    unfocusedLabelColor = Muted,
    cursorColor = Brand,
    focusedTextColor = Ink,
    unfocusedTextColor = Ink
)

private fun passwordStrength(value: String): String {
    var score = 0
    if (value.length >= 8) score++
    if (value.length >= 12) score++
    if (value.any { it.isDigit() } && value.any { it.isLetter() }) score++
    if (value.any { !it.isLetterOrDigit() } && value.any { it.isUpperCase() }) score++
    return when {
        score <= 1 -> "Strength: Weak"
        score == 2 -> "Strength: Fair"
        else -> "Strength: Strong"
    }
}

internal fun String.isValidEmail(): Boolean {
    val parts = lowercase().split("@")
    return parts.size == 2 &&
        parts[0].isNotBlank() &&
        parts[1].contains(".") &&
        !contains(" ")
}
