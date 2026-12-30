package com.truecamhd.myapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SmsStep {
    REQUEST_OLD_OTP,
    VERIFY_OLD_OTP,
    ENTER_NEW_PHONE,
    VERIFY_NEW_OTP,
    COMPLETE
}

@Composable
fun SmsVerifyScreen(
    token: String,
    activeAccountId: String?,
    onBack: (didChange: Boolean) -> Unit,
    onUnauthorized: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(SmsStep.REQUEST_OLD_OTP) }
    var isInitializing by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }

    var maskedOldPhone by remember { mutableStateOf<String?>(null) }
    var attemptsLeft by remember { mutableStateOf<Int?>(null) }
    var verificationToken by remember { mutableStateOf<String?>(null) }
    var verifiedNewPhone by remember { mutableStateOf<String?>(null) }

    var oldOtp by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newOtp by remember { mutableStateOf("") }
    var resendSeconds by remember { mutableIntStateOf(0) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = true) {
        onBack(step == SmsStep.COMPLETE)
    }

    // Smooth countdown ticker for OTP resend timer
    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    // Load initial eSMS status
    LaunchedEffect(token, activeAccountId) {
        isInitializing = true
        errorMessage = null
        try {
            val res = ApiClient.smsVerify(
                token = token,
                account = activeAccountId,
                extra = mapOf("action" to "status")
            )
            maskedOldPhone = res.resolvedMaskedOldPhone ?: res.phone
            attemptsLeft = res.attemptsLeft
            if (!res.verificationToken.isNullOrBlank()) {
                verificationToken = res.verificationToken
            }
            if (maskedOldPhone.isNullOrBlank()) {
                // No existing phone on file — move directly to adding a new phone
                step = SmsStep.ENTER_NEW_PHONE
            }
        } catch (_: UnauthorizedException) {
            onUnauthorized()
            return@LaunchedEffect
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to fetch verification status."
        } finally {
            isInitializing = false
        }
    }

    fun sendOldOtp() {
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            try {
                val res = ApiClient.smsVerify(
                    token = token,
                    account = activeAccountId,
                    extra = mapOf("action" to "send_old_otp")
                )
                maskedOldPhone = res.resolvedMaskedOldPhone ?: maskedOldPhone
                attemptsLeft = res.attemptsLeft ?: attemptsLeft
                if (res.isSuccess) {
                    infoMessage = res.message ?: "Verification OTP sent to your registered number."
                    resendSeconds = res.resolvedCooldownSeconds
                    step = SmsStep.VERIFY_OLD_OTP
                } else {
                    errorMessage = res.message ?: "Could not send OTP right now."
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to send OTP."
            } finally {
                isLoading = false
            }
        }
    }

    fun verifyOldOtp() {
        val code = oldOtp.trim()
        if (code.length < 4) {
            errorMessage = "Please enter the OTP code received via SMS."
            return
        }
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            try {
                val res = ApiClient.smsVerify(
                    token = token,
                    account = activeAccountId,
                    extra = mapOf(
                        "action" to "verify_old_otp",
                        "otp" to code
                    )
                )
                attemptsLeft = res.attemptsLeft ?: attemptsLeft
                if (res.isSuccess) {
                    verificationToken = res.verificationToken ?: verificationToken
                    infoMessage = res.message ?: "Current number verified. Enter your new mobile number."
                    step = SmsStep.ENTER_NEW_PHONE
                    resendSeconds = 0
                } else {
                    errorMessage = res.message ?: "Invalid OTP code. Please try again."
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "OTP verification failed."
            } finally {
                isLoading = false
            }
        }
    }

    fun sendNewOtp() {
        val cleanedPhone = newPhone.filter { it.isDigit() }
        if (cleanedPhone.length < 9) {
            errorMessage = "Please enter a valid mobile number (e.g. 0771234567)."
            return
        }
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            try {
                val res = ApiClient.smsVerify(
                    token = token,
                    account = activeAccountId,
                    extra = mapOf(
                        "action" to "send_new_otp",
                        "phone" to cleanedPhone,
                        "new_phone" to cleanedPhone,
                        "verification_token" to verificationToken
                    )
                )
                attemptsLeft = res.attemptsLeft ?: attemptsLeft
                if (res.isSuccess) {
                    infoMessage = res.message ?: "OTP sent to $cleanedPhone."
                    resendSeconds = res.resolvedCooldownSeconds
                    step = SmsStep.VERIFY_NEW_OTP
                } else {
                    errorMessage = res.message ?: "Could not send OTP to this number."
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to send OTP."
            } finally {
                isLoading = false
            }
        }
    }

    fun verifyNewOtp() {
        val code = newOtp.trim()
        val cleanedPhone = newPhone.filter { it.isDigit() }
        if (code.length < 4) {
            errorMessage = "Please enter the OTP sent to your new mobile number."
            return
        }
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            try {
                val res = ApiClient.smsVerify(
                    token = token,
                    account = activeAccountId,
                    extra = mapOf(
                        "action" to "verify_new_otp",
                        "otp" to code,
                        "phone" to cleanedPhone,
                        "new_phone" to cleanedPhone,
                        "verification_token" to verificationToken
                    )
                )
                attemptsLeft = res.attemptsLeft ?: attemptsLeft
                if (res.isSuccess) {
                    verifiedNewPhone = res.verifiedPhone ?: res.phone ?: cleanedPhone
                    step = SmsStep.COMPLETE
                } else {
                    errorMessage = res.message ?: "Invalid OTP code. Please try again."
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to verify new mobile number."
            } finally {
                isLoading = false
            }
        }
    }

    val progressFraction = when (step) {
        SmsStep.REQUEST_OLD_OTP -> 0.25f
        SmsStep.VERIFY_OLD_OTP -> 0.50f
        SmsStep.ENTER_NEW_PHONE -> 0.72f
        SmsStep.VERIFY_NEW_OTP -> 0.88f
        SmsStep.COMPLETE -> 1f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(BrandNavy, BrandBlue)))
                .statusBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onBack(step == SmsStep.COMPLETE) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = "eSMS Phone Verification",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (!activeAccountId.isNullOrBlank()) {
                            "Account: $activeAccountId"
                        } else {
                            "Secure identity & mobile number update"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(6.dp)
                    .clip(CircleShape),
                color = BrandCyan,
                trackColor = Color.White.copy(alpha = 0.22f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isInitializing) {
                PremiumCard(contentPadding = PaddingValues(28.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = BrandBlue)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Checking mobile verification status...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                return@Column
            }

            // Attempts left chip
            if (attemptsLeft != null && step != SmsStep.COMPLETE) {
                StatusPill(
                    text = "${attemptsLeft} OTP attempt${if (attemptsLeft == 1) "" else "s"} remaining",
                    containerColor = if ((attemptsLeft ?: 3) <= 1) DangerRedSoft else BrandBlueSoft,
                    contentColor = if ((attemptsLeft ?: 3) <= 1) DangerRed else BrandBlue,
                    showDot = true
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedVisibility(visible = !infoMessage.isNullOrBlank() && step != SmsStep.COMPLETE) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = BrandBlueSoft,
                    border = BorderStroke(1.dp, BrandBlueTint)
                ) {
                    Text(
                        text = infoMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank() && step != SmsStep.COMPLETE) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRedSoft,
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B))
                        )
                    }
                }
            }

            PremiumCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(24.dp)
            ) {
                when (step) {
                    SmsStep.REQUEST_OLD_OTP -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StepIconCircle(icon = Icons.Rounded.Lock, color = BrandBlue, bg = BrandBlueSoft)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Verify Existing Number",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "For your security, we will send a one-time passcode (eSMS OTP) to your currently registered number before making any change.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            if (!maskedOldPhone.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceBg,
                                    border = BorderStroke(1.dp, BorderSoft)
                                ) {
                                    Text(
                                        text = maskedOldPhone.orEmpty(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = BrandNavy,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = { sendOldOtp() },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Send OTP Code",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    SmsStep.VERIFY_OLD_OTP -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StepIconCircle(icon = Icons.Rounded.Sms, color = BrandBlue, bg = BrandBlueSoft)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Enter Verification Code",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter the SMS OTP sent to ${maskedOldPhone ?: "your registered number"}.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            OutlinedTextField(
                                value = oldOtp,
                                onValueChange = { oldOtp = it.filter { ch -> ch.isDigit() }.take(8) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Enter OTP code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BorderSoft
                                )
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { verifyOldOtp() },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text("Verify OTP", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                enabled = resendSeconds == 0 && !isLoading,
                                onClick = { sendOldOtp() }
                            ) {
                                Text(
                                    text = if (resendSeconds > 0) {
                                        "Resend code in ${resendSeconds}s"
                                    } else {
                                        "Resend OTP Code"
                                    },
                                    color = if (resendSeconds > 0) TextTertiary else BrandBlue
                                )
                            }
                        }
                    }

                    SmsStep.ENTER_NEW_PHONE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StepIconCircle(
                                icon = Icons.Rounded.PhoneAndroid,
                                color = BrandBlue,
                                bg = BrandBlueSoft
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "New Mobile Number",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter the new mobile number you want to verify and link with your account.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            OutlinedTextField(
                                value = newPhone,
                                onValueChange = { newPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(14) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("07X XXX XXXX") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        tint = BrandBlue
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BorderSoft
                                )
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { sendNewOtp() },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Send Verification OTP",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    SmsStep.VERIFY_NEW_OTP -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StepIconCircle(
                                icon = Icons.Rounded.VerifiedUser,
                                color = BrandBlue,
                                bg = BrandBlueSoft
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Confirm New Number",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter the OTP sent to $newPhone.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            OutlinedTextField(
                                value = newOtp,
                                onValueChange = { newOtp = it.filter { ch -> ch.isDigit() }.take(8) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Enter OTP code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.titleLarge.copy(
                                    textAlign = TextAlign.Center,
                                    letterSpacing = 6.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = BorderSoft
                                )
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { verifyNewOtp() },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text("Confirm & Save Number", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                enabled = resendSeconds == 0 && !isLoading,
                                onClick = { sendNewOtp() }
                            ) {
                                Text(
                                    text = if (resendSeconds > 0) {
                                        "Resend code in ${resendSeconds}s"
                                    } else {
                                        "Resend OTP Code"
                                    },
                                    color = if (resendSeconds > 0) TextTertiary else BrandBlue
                                )
                            }
                        }
                    }

                    SmsStep.COMPLETE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            StepIconCircle(
                                icon = Icons.Rounded.CheckCircle,
                                color = SuccessGreen,
                                bg = SuccessGreenSoft
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Phone Verified!",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Your mobile number ${verifiedNewPhone ?: newPhone} has been securely verified and linked to your TrueCamHD account.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = { onBack(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Text("Back to Profile", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIconCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(34.dp)
        )
    }
}
