package com.truecamhd.myapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.TrackApiResponse
import com.truecamhd.myapp.data.TrackHistoryItem
import com.truecamhd.myapp.data.TrackOrder
import kotlinx.coroutines.launch

@Composable
fun TrackingScreen(
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var trackingCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<TrackApiResponse?>(null) }

    fun lookup() {
        val code = trackingCode.trim().uppercase()
        if (code.length < 3) {
            errorMessage = "Please enter a valid tracking number."
            return
        }
        focusManager.clearFocus()
        isLoading = true
        errorMessage = null
        result = null

        scope.launch {
            try {
                val response = ApiClient.trackOrder(code)
                if (response.isSuccess && response.order != null) {
                    result = response
                } else {
                    val serverMsg = response.error?.takeIf { it.isNotBlank() }
                        ?: response.message?.takeIf {
                            it.isNotBlank() && !it.equals("Order found.", ignoreCase = true)
                        }
                    errorMessage = serverMsg
                        ?: "No order found for tracking number \"$code\"."
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unable to look up tracking number right now."
            } finally {
                isLoading = false
            }
        }
    }

    val headerModifier = if (onBack != null) {
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(BrandNavy, BrandBlue)))
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 14.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(BrandNavy, BrandBlue)))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .let { if (onBack != null) it.navigationBarsPadding() else it }
    ) {
        // Header
        Box(modifier = headerModifier) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column {
                    Text(
                        text = "Order Tracking",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Track decoder, dish & installation orders",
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search box card
            PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "Enter Tracking Number",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = trackingCode,
                        onValueChange = {
                            trackingCode = it.uppercase()
                            if (errorMessage != null) errorMessage = null
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("e.g. TCM-1024") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BrandBlue
                            )
                        },
                        trailingIcon = {
                            if (trackingCode.isNotBlank()) {
                                IconButton(onClick = {
                                    trackingCode = ""
                                    result = null
                                    errorMessage = null
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(onSearch = { lookup() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlue,
                            unfocusedBorderColor = BorderSoft,
                            focusedContainerColor = SurfaceBg,
                            unfocusedContainerColor = SurfaceBg
                        )
                    )

                    Button(
                        onClick = { lookup() },
                        enabled = !isLoading,
                        modifier = Modifier.height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Track",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    PremiumCard {
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(20.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(14.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        repeat(3) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShimmerBlock(modifier = Modifier.size(16.dp), cornerRadius = 100.dp)
                                ShimmerBlock(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                errorMessage != null -> {
                    ErrorStateCard(
                        title = if (errorMessage!!.startsWith("Order details format")) {
                            "Couldn't display order"
                        } else {
                            "Order not found"
                        },
                        message = errorMessage.orEmpty(),
                        onRetry = { lookup() }
                    )
                }

                result?.order != null -> {
                    val order = result!!.order!!
                    val history = result!!.history.orEmpty()

                    OrderSummaryCard(
                        order = order,
                        fallbackCode = trackingCode,
                        onCopyCode = { code ->
                            copyToClipboard(context, "Tracking number", code)
                        }
                    )

                    if (history.isNotEmpty()) {
                        OrderTimelineCard(history = history)
                    }
                }

                else -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "Ready to track",
                        message = "Enter the tracking code sent via SMS or WhatsApp to see live delivery and installation progress."
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OrderSummaryCard(
    order: TrackOrder,
    fallbackCode: String,
    onCopyCode: (String) -> Unit
) {
    val displayCode = order.trackingNumber?.takeIf { it.isNotBlank() } ?: fallbackCode
    val statusLower = order.resolvedStatus.lowercase()
    val (pillBg, pillFg) = when {
        statusLower.contains("deliver") || statusLower.contains("complet") -> SuccessGreenSoft to SuccessGreen
        statusLower.contains("cancel") || statusLower.contains("fail") -> DangerRedSoft to DangerRed
        statusLower.contains("pend") || statusLower.contains("wait") -> WarningAmberSoft to WarningAmber
        else -> BrandBlueSoft to BrandBlue
    }

    PremiumCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onCopyCode(displayCode) }
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = displayCode,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy tracking number",
                    tint = BrandBlue,
                    modifier = Modifier.size(16.dp)
                )
            }

            StatusPill(
                text = order.resolvedStatus.uppercase(),
                containerColor = pillBg,
                contentColor = pillFg,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = order.resolvedItem,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BorderSoft)
        Spacer(modifier = Modifier.height(12.dp))

        order.resolvedCustomer?.let {
            OrderInfoRow(label = "Customer", value = it)
        }
        order.resolvedAmount?.let {
            OrderInfoRow(label = "Amount", value = it)
        }
        order.courier?.takeIf { it.isNotBlank() }?.let {
            OrderInfoRow(label = "Courier / Team", value = it)
        }
        order.estimatedDelivery?.takeIf { it.isNotBlank() }?.let {
            OrderInfoRow(label = "Estimated Delivery", value = it)
        }
        val location = listOfNotNull(order.address, order.city)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        if (location.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Text(
                    text = location,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }
        order.notes?.takeIf { it.isNotBlank() }?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun OrderInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun OrderTimelineCard(history: List<TrackHistoryItem>) {
    PremiumCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
        Text(
            text = "Tracking History",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(14.dp))

        history.forEachIndexed { index, item ->
            val isFirst = index == 0
            val isLast = index == history.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Timeline rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isFirst) 16.dp else 12.dp)
                            .clip(CircleShape)
                            .background(if (isFirst) BrandBlue else BorderSoft)
                    )
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(BorderSoft)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (isLast) 0.dp else 18.dp)
                ) {
                    Text(
                        text = item.resolvedTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = if (isFirst) BrandNavy else TextPrimary,
                            fontWeight = if (isFirst) FontWeight.Bold else FontWeight.SemiBold
                        )
                    )
                    item.resolvedNote?.let {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                    }
                    val meta = listOfNotNull(item.location, item.resolvedTime)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
                        )
                    }
                }
            }
        }
    }
}
