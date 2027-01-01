package com.truecamhd.myapp.ui

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.BuildConfig
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.DashboardResponse
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ProfileScreen(
    token: String,
    dashboard: DashboardResponse?,
    activeAccountId: String?,
    fallbackUsername: String?,
    isCheckingUpdate: Boolean,
    onSwitchAccount: (String) -> Unit,
    onOpenSmsVerify: () -> Unit,
    onCheckUpdates: () -> Unit,
    onRefreshDashboard: () -> Unit,
    onLogout: () -> Unit,
    onUnauthorized: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEmailDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf(dashboard?.profile?.resolvedEmail.orEmpty()) }
    var emailSaving by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val profile = dashboard?.profile
    val displayName = profile?.displayName ?: fallbackUsername ?: "Customer"
    val username = profile?.username?.takeIf { it.isNotBlank() }
        ?: dashboard?.activeUsername?.takeIf { it.isNotBlank() }
        ?: fallbackUsername
        ?: "—"
    val initials = remember(displayName) {
        displayName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "TC" }
    }
    val phoneDisplay = profile?.resolvedPhone ?: "Not Set"
    val phoneVerified = profile?.resolvedPhone != null
    val phoneLocked = true
    val emailDisplay = profile?.resolvedEmail ?: "Not Set"
    val accounts = dashboard?.resolvedLinkedAccounts.orEmpty()
    val supportWhatsapp = dashboard?.resolvedSupportWhatsapp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .verticalScroll(rememberScrollState())
    ) {
        // Profile Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(BrandNavy, BrandBlue)))
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "@$username",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    )
                    if (!activeAccountId.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        StatusPill(
                            text = "Account: $activeAccountId",
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            feedbackBanner?.let { (isOk, msg) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isOk) SuccessGreenSoft else DangerRedSoft,
                    border = BorderStroke(
                        1.dp,
                        (if (isOk) SuccessGreen else DangerRed).copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (isOk) Color(0xFF065F46) else Color(0xFF991B1B),
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Contact & Security card
            SectionHeader(title = "Contact & Verification")
            PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                // Locked Phone Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSmsVerify() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconBadge(
                        icon = if (phoneLocked) Icons.Rounded.Lock else Icons.Rounded.PhoneAndroid,
                        tint = if (phoneVerified) SuccessGreen else WarningAmber,
                        bg = if (phoneVerified) SuccessGreenSoft else WarningAmberSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Mobile Number",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            StatusPill(
                                text = when {
                                    phoneVerified -> "VERIFIED"
                                    phoneLocked -> "LOCKED"
                                    else -> "VERIFY"
                                },
                                containerColor = if (phoneVerified) SuccessGreenSoft else WarningAmberSoft,
                                contentColor = if (phoneVerified) SuccessGreen else WarningAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = phoneDisplay,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (phoneVerified) "Tap to change via SMS verification code" else "Tap to verify via SMS verification code",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = BrandBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextTertiary
                    )
                }

                HorizontalDivider(color = BorderSoft, modifier = Modifier.padding(horizontal = 16.dp))

                // Email row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            emailInput = profile?.resolvedEmail.orEmpty()
                            emailError = null
                            showEmailDialog = true
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconBadge(
                        icon = Icons.Rounded.Email,
                        tint = BrandBlue,
                        bg = BrandBlueSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Email Address",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = emailDisplay,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                        )
                    }
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = BrandBlue,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                if (dashboard != null && dashboard.tpoints.isEnabled) {
                    HorizontalDivider(color = BorderSoft, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.Stars,
                            tint = WarningAmber,
                            bg = WarningAmberSoft
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TPoints Balance",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Worth Rs. %.2f • Min redeem %.0f pts",
                                    dashboard.tpoints.valueLkr,
                                    dashboard.tpoints.minRedeemPoints
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.2f pts", dashboard.tpoints.balance),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Linked Connections
            if (accounts.isNotEmpty()) {
                SectionHeader(title = "Linked Connections (${accounts.size})")
                PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                    accounts.forEachIndexed { index, accountId ->
                        val isSelected = accountId == activeAccountId
                        val isPrimary = accountId == dashboard?.primaryUsername
                        LinkedAccountRow(
                            accountId = accountId,
                            isPrimary = isPrimary,
                            isSelected = isSelected,
                            onClick = { onSwitchAccount(accountId) }
                        )
                        if (index < accounts.lastIndex) {
                            HorizontalDivider(
                                color = BorderSoft,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            // App & Support
            SectionHeader(title = "App & Support")
            PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isCheckingUpdate) { onCheckUpdates() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconBadge(
                        icon = Icons.Rounded.SystemUpdate,
                        tint = BrandBlue,
                        bg = BrandBlueSoft
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Check for App Updates (v${BuildConfig.VERSION_NAME})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Verifies maintenance status & latest APK release",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = BrandBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextTertiary
                        )
                    }
                }

                if (!supportWhatsapp.isNullOrBlank()) {
                    HorizontalDivider(color = BorderSoft, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openWhatsApp(
                                    context,
                                    supportWhatsapp,
                                    "Hello TrueCamHD Support, Account: ${activeAccountId ?: username}"
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconBadge(
                            icon = Icons.AutoMirrored.Rounded.Chat,
                            tint = SuccessGreen,
                            bg = SuccessGreenSoft
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WhatsApp Support",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Chat with TrueCamHD customer care",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextTertiary
                        )
                    }
                }

                HorizontalDivider(color = BorderSoft, modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        tint = BrandNavy,
                        bg = SurfaceBg
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My truecamhd",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DangerRedSoft.copy(alpha = 0.35f),
                    contentColor = DangerRed
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Email update dialog
    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { if (!emailSaving) showEmailDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Update Email Address",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your email address to receive billing updates and notifications.",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            emailError = null
                        },
                        singleLine = true,
                        placeholder = { Text("you@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = BorderSoft
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!emailError.isNullOrBlank()) {
                        Text(
                            text = emailError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(color = DangerRed)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !emailSaving,
                    onClick = {
                        val cleaned = emailInput.trim()
                        if (!Patterns.EMAIL_ADDRESS.matcher(cleaned).matches()) {
                            emailError = "Please enter a valid email address."
                            return@Button
                        }
                        emailSaving = true
                        scope.launch {
                            try {
                                val currentName = profile?.name?.takeIf {
                                    it.isNotBlank() && !it.equals("Not Set", ignoreCase = true)
                                } ?: displayName
                                val res = ApiClient.updateProfile(
                                    token = token,
                                    account = activeAccountId,
                                    fullName = currentName,
                                    email = cleaned
                                )
                                if (res.isSuccess) {
                                    feedbackBanner = true to (res.message ?: "Profile updated successfully!")
                                    showEmailDialog = false
                                    onRefreshDashboard()
                                } else {
                                    emailError = res.message ?: "Could not update email address."
                                }
                            } catch (_: UnauthorizedException) {
                                showEmailDialog = false
                                onUnauthorized()
                            } catch (e: Exception) {
                                emailError = e.message ?: "Failed to update email."
                            } finally {
                                emailSaving = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    if (emailSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Save")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !emailSaving,
                    onClick = { showEmailDialog = false }
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Logout confirmation dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Sign Out",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to sign out of My truecamhd on this device?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Sign Out", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LinkedAccountRow(
    accountId: String,
    isPrimary: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconBadge(
            icon = Icons.Rounded.Devices,
            tint = if (isSelected) Color.White else BrandBlue,
            bg = if (isSelected) BrandBlue else BrandBlueSoft
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = accountId,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (isSelected) BrandNavy else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = when {
                    isSelected && isPrimary -> "Primary • Active"
                    isPrimary -> "Primary account"
                    isSelected -> "Active connection"
                    else -> "Linked account"
                },
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Active",
                tint = SuccessGreen,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = "Switch",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = BrandBlue,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun IconBadge(
    icon: ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
