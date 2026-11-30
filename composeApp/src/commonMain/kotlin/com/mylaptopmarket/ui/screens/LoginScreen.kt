package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.tour.tourTarget
import com.mylaptopmarket.util.openUrl
import com.mylaptopmarket.viewmodel.AuthViewModel
import com.mylaptopmarket.viewmodel.SignInNotice
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.mylaptoplogo
import org.jetbrains.compose.resources.painterResource

private val PageBg = Color(0xFFF5F7FA)
private val FieldFill = Color(0xFFF5F7FA)
private val FieldLine = Color(0xFFE2E8F0)
private val Brand = Color(0xFF0767D8)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Danger = Color(0xFFB42318)
private val DangerSoft = Color(0xFFFEF3F2)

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
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onPendingVerification: (Int) -> Unit,
    onNeedsProfile: (vendorId: Int, email: String, signupToken: String) -> Unit,
    onBackClick: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val signInNotice by SignInNotice.message.collectAsState()
    val loginSuccess by viewModel.loginSuccess.collectAsState()
    val pending by viewModel.pendingVerification.collectAsState()
    val needsProfile by viewModel.needsProfile.collectAsState()

    LaunchedEffect(loginSuccess) {
        if (loginSuccess) onLoginSuccess()
    }

    LaunchedEffect(pending) {
        val vendorId = pending?.vendorId
        if (vendorId != null && vendorId > 0) {
            onPendingVerification(vendorId)
            viewModel.clearPending()
        }
    }

    LaunchedEffect(needsProfile) {
        val pendingProfile = needsProfile
        if (pendingProfile != null && (pendingProfile.vendorId > 0 || pendingProfile.signupToken.isNotBlank())) {
            onNeedsProfile(pendingProfile.vendorId, pendingProfile.email, pendingProfile.signupToken)
            viewModel.clearNeedsProfile()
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
            IconButton(onClick = onBackClick, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
            }
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(Res.drawable.mylaptoplogo),
                        contentDescription = "My Laptop Market",
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("My Laptop Market", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(40.dp))
                Text(
                    "Welcome back",
                    modifier = Modifier.tourTarget("page-login"),
                    color = Ink,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Log in to manage your listings and leads.",
                    color = Muted,
                    fontSize = 16.sp,
                    lineHeight = 24.sp
                )
                val notice = signInNotice ?: errorMessage
                if (notice != null) {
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
                Spacer(modifier = Modifier.height(32.dp))
                LoginField(
                    value = username,
                    onValueChange = { username = it },
                    label = "Username, email or mobile",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                )
                LoginField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        TextButton(onClick = { passwordVisible = !passwordVisible }) {
                            Text(
                                if (passwordVisible) "Hide" else "Show",
                                color = Brand,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onForgotPasswordClick) {
                        Text("Forgot password?", color = Brand, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { viewModel.login(username, password) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brand,
                        disabledContainerColor = FieldLine,
                        disabledContentColor = Muted
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Log in", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(FieldLine))
                    Text("or", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 16.dp))
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(FieldLine))
                }
                Spacer(modifier = Modifier.height(32.dp))
                OutlinedButton(
                    onClick = {
                        SignInNotice.clear()
                        openUrl("https://mylaptopmarket-app.firebaseapp.com/google-auth.html")
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FieldLine),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Ink)
                ) {
                    Icon(GoogleLogo, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Continue with Google", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("New vendor? ", color = Muted, fontSize = 14.sp)
                    Text(
                        "Create account",
                        color = Brand,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onRegisterClick)
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        trailingIcon = trailing,
        colors = OutlinedTextFieldDefaults.colors(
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
    )
}
