package com.mylaptopmarket.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mylaptopmarket.ui.components.indianStates
import com.mylaptopmarket.ui.theme.TextPrimary
import com.mylaptopmarket.util.SHOW_VENDOR_OTP
import com.mylaptopmarket.viewmodel.AuthViewModel
import mylaptopmarket.composeapp.generated.resources.Res
import mylaptopmarket.composeapp.generated.resources.mylaptoplogo
import org.jetbrains.compose.resources.painterResource

private val PageBg = Color(0xFFF5F7FA)
private val FieldFill = Color(0xFFF5F7FA)
private val FieldLine = Color(0xFFE2E8F0)
private val Brand = Color(0xFF0767D8)
private val Ink = Color(0xFF0F172A)
private val Muted = Color(0xFF64748B)
private val Success = Color(0xFF15803D)
private val SuccessSoft = Color(0xFFECFDF3)

@Composable
fun CompleteProfileScreen(
    vendorId: Int,
    email: String,
    signupToken: String = "",
    viewModel: AuthViewModel,
    onCompleted: (Int) -> Unit,
    onBackClick: () -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var usernameTouched by remember { mutableStateOf(false) }
    var mobile by remember { mutableStateOf("") }
    var mobileOtp by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var gstin by remember { mutableStateOf("") }

    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val infoMessage by viewModel.infoMessage.collectAsState()
    val otpMobile by viewModel.registerOtpMobile.collectAsState()
    val verifiedMobile by viewModel.verifiedMobile.collectAsState()
    val pending by viewModel.pendingVerification.collectAsState()
    val suggestedUsername by viewModel.suggestedUsername.collectAsState()
    val usernameStatus by viewModel.usernameStatus.collectAsState()
    val gstStatus by viewModel.gstStatus.collectAsState()
    val mobileMatches = otpMobile != null && otpMobile == mobile
    val mobileVerified = verifiedMobile != null && verifiedMobile == mobile
    val gstOk = gstin.isBlank() || (gstStatus?.ok == true && gstStatus?.verified == true)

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
        val id = pending?.vendorId
        if (id != null && id > 0) {
            onCompleted(id)
            viewModel.clearPending()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(PageBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(Res.drawable.mylaptoplogo),
                    contentDescription = "My Laptop Market",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("My Laptop Market", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                "Finish your business details",
                color = Ink,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                if (email.isNotBlank()) {
                    "Signed in as $email. Add your shop and mobile to join the marketplace."
                } else {
                    "Add your shop and mobile to join the marketplace."
                },
                color = Muted,
                fontSize = 16.sp,
                lineHeight = 24.sp
            )
            Spacer(modifier = Modifier.height(28.dp))

            ProfileField(
                value = shopName,
                onValueChange = { shopName = it },
                label = "Shop or company name"
            )
            ProfileField(
                value = city,
                onValueChange = { city = it },
                label = "City"
            )
            StatePicker(selected = state, onSelect = { state = it })
            ProfileField(
                value = gstin,
                onValueChange = { gstin = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(15) },
                label = "GSTIN (optional)",
                trailing = {
                    TextButton(onClick = { viewModel.checkGst(gstin) }, enabled = gstin.isNotBlank()) {
                        Text("Check", color = Brand, fontWeight = FontWeight.Medium)
                    }
                }
            )
            val gst = gstStatus
            if (gst != null && !gst.empty && gst.message.isNotBlank()) {
                Text(
                    gst.message,
                    color = if (gst.ok && gst.verified) Success else Color(0xFFB42318),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            ProfileField(
                value = mobile,
                onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(10) },
                label = "Mobile number",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                prefix = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("+91", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(Modifier.width(1.dp).height(24.dp).background(FieldLine))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                },
                trailing = if (SHOW_VENDOR_OTP) {
                    {
                        Button(
                            onClick = { viewModel.sendRegisterMobileOtp(mobile) },
                            enabled = !isLoading && mobile.length == 10 && !mobileVerified,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = ButtonDefaults.ContentPadding,
                            colors = ButtonDefaults.buttonColors(containerColor = Brand),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text(if (mobileMatches) "Resend" else "Send OTP", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                } else {
                    null
                }
            )
            if (SHOW_VENDOR_OTP && mobileMatches && !mobileVerified) {
                ProfileField(
                    value = mobileOtp,
                    onValueChange = { mobileOtp = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = "SMS code",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                TextButton(
                    onClick = { viewModel.verifyRegisterMobileOtp(mobile, mobileOtp) },
                    enabled = !isLoading && mobileOtp.length == 6
                ) {
                    Text("Verify mobile", color = Brand, fontWeight = FontWeight.SemiBold)
                }
            }
            if (mobileVerified) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 20.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SuccessSoft)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Success, modifier = Modifier.size(16.dp))
                    Text("Verified", color = Success, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            ProfileField(
                value = username,
                onValueChange = {
                    usernameTouched = true
                    username = it.trim()
                },
                label = "Username"
            )
            val suggestion = suggestedUsername
            val status = usernameStatus
            if (status != null && username.isNotBlank() && !status.available) {
                Text(
                    status.message,
                    color = Color(0xFFB42318),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                if (!status.suggestion.isNullOrBlank() && status.suggestion != username) {
                    TextButton(onClick = {
                        usernameTouched = true
                        username = status.suggestion
                    }) {
                        Text("Use ${status.suggestion}", color = Brand)
                    }
                }
            } else if (!suggestion.isNullOrBlank()) {
                Text(
                    "Suggested: $suggestion",
                    color = Success,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            ProfileField(
                value = password,
                onValueChange = { password = it },
                label = "Password (optional)",
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    TextButton(onClick = { passwordVisible = !passwordVisible }) {
                        Text(if (passwordVisible) "Hide" else "Show", color = Brand, fontWeight = FontWeight.Medium)
                    }
                }
            )
            Text(
                "Optional if you only sign in with Google. Min 6 characters if set.",
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )

            if (!infoMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(infoMessage!!, color = Brand, fontSize = 14.sp)
            }
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(errorMessage!!, color = Color(0xFFB42318), fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            val canSubmit = (vendorId > 0 || signupToken.isNotBlank()) &&
                shopName.isNotBlank() &&
                username.length >= 4 &&
                city.isNotBlank() &&
                state.isNotBlank() &&
                mobile.length == 10 &&
                (!SHOW_VENDOR_OTP || mobileVerified) &&
                (password.isEmpty() || password.length >= 6) &&
                gstOk &&
                !isLoading

            Button(
                onClick = {
                    viewModel.completeProfile(
                        vendorId = vendorId,
                        signupToken = signupToken,
                        shopName = shopName,
                        username = username,
                        city = city,
                        state = state,
                        mobile = mobile,
                        mobileOtp = mobileOtp,
                        password = password,
                        gstin = gstin
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = canSubmit,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand,
                    disabledContainerColor = Color(0xFFE2E8F0),
                    disabledContentColor = Muted
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Save and continue", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProfileField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    prefix: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        prefix = prefix,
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

@Composable
private fun StatePicker(selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (open) Color.White else FieldFill)
                .border(1.dp, if (open || selected.isNotBlank()) Brand else FieldLine, RoundedCornerShape(12.dp))
                .clickable { open = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (selected.isNotBlank()) {
                    Text("State", color = Brand, fontSize = 12.sp)
                    Text(selected, color = TextPrimary, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text("State", color = Muted, fontSize = 16.sp)
                }
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Ink)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            indianStates.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(name)
                        open = false
                    }
                )
            }
        }
    }
}
