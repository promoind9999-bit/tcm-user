package com.truecamhd.myapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.launch

private val ISSUE_CATEGORIES = listOf(
    "No Signal",
    "Billing / Recharge",
    "Decoder Error",
    "Channel Missing",
    "Freezing / Slow",
    "Other"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    token: String,
    activeAccountId: String?,
    defaultPhone: String?,
    onUnauthorized: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf(ISSUE_CATEGORIES.first()) }
    var description by remember { mutableStateOf("") }
    var callbackPhone by remember(defaultPhone) { mutableStateOf(defaultPhone.orEmpty()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var submittedRef by remember { mutableStateOf<String?>(null) }

    fun submitReport() {
        val trimmedDesc = description.trim()
        if (trimmedDesc.length < 10) {
            errorMessage = "Please describe your issue in at least 10 characters."
            return
        }

        errorMessage = null
        successMessage = null
        submittedRef = null
        isSubmitting = true

        scope.launch {
            try {
                val res = ApiClient.performAction(
                    token = token,
                    action = "report_issue",
                    account = activeAccountId,
                    extra = mapOf(
                        "category" to selectedCategory,
                        "issue_type" to selectedCategory,
                        "message" to trimmedDesc,
                        "description" to trimmedDesc,
                        "phone" to callbackPhone.trim().ifBlank { null }
                    )
                )
                if (res.isSuccess) {
                    successMessage = res.message?.takeIf { it.isNotBlank() }
                        ?: "Your issue report has been submitted. Our support team will assist you shortly."
                    submittedRef = res.ticketId ?: res.reference
                    description = ""
                } else {
                    errorMessage = res.message?.takeIf { it.isNotBlank() }
                        ?: "Could not submit your report. Please try again."
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unable to submit report right now."
            } finally {
                isSubmitting = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(BrandNavy, BrandBlue)))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = "Report an Issue",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (!activeAccountId.isNullOrBlank()) {
                            "Account: $activeAccountId"
                        } else {
                            "Direct support ticket • Technical Help"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Confirmation card
            AnimatedVisibility(
                visible = !successMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PremiumCard(
                    containerColor = SuccessGreenSoft.copy(alpha = 0.45f),
                    borderColor = SuccessGreen.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Report Submitted",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color(0xFF065F46),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = successMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF065F46))
                            )
                            if (!submittedRef.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                StatusPill(
                                    text = "Ticket: $submittedRef",
                                    containerColor = CardWhite,
                                    contentColor = SuccessGreen
                                )
                            }
                        }
                    }
                }
            }

            // Form card
            PremiumCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Issue Category",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ISSUE_CATEGORIES.forEach { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = category },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else TextPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            shape = RoundedCornerShape(100.dp),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSoft,
                                selectedBorderColor = BrandBlue
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceBg,
                                selectedContainerColor = BrandBlue
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Describe the Problem",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${description.length}/500",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        if (it.length <= 500) {
                            description = it
                            if (errorMessage != null) errorMessage = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    placeholder = {
                        Text("Example: Decoder shows E16 error after recharging today...")
                    },
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = BorderSoft,
                        focusedContainerColor = Color(0xFFF9FBFF),
                        unfocusedContainerColor = Color(0xFFF9FBFF)
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Callback Number (optional)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = callbackPhone,
                    onValueChange = { callbackPhone = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("07X XXX XXXX") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = BrandBlue
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = BorderSoft,
                        focusedContainerColor = Color(0xFFF9FBFF),
                        unfocusedContainerColor = Color(0xFFF9FBFF)
                    )
                )

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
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

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { submitReport() },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Submitting...")
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Submit Report",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Quick checks card
            PremiumCard(
                containerColor = BrandBlueSoft.copy(alpha = 0.55f),
                borderColor = BrandBlueTint,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Quick Checks Before Reporting",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Restart your decoder by unplugging for 30 seconds.\n• Confirm your active package balance on the Home tab.\n• Check HDMI / coaxial cables are securely connected.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
