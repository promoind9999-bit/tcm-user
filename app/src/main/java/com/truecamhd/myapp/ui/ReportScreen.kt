package com.truecamhd.myapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.ChannelItem
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.launch

private val ISSUE_CATEGORIES = listOf(
    "No Signal",
    "Channel Missing",
    "Freezing / Slow",
    "No Audio",
    "Black Screen",
    "Decoder Error",
    "Other"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    token: String,
    activeAccountId: String?,
    defaultPhone: String? = null,
    onTicketSubmitted: () -> Unit = {},
    onUnauthorized: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var selectedCategory by remember { mutableStateOf(ISSUE_CATEGORIES.first()) }
    var extraDetails by remember { mutableStateOf("") }
    var channels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var isLoadingChannels by remember { mutableStateOf(true) }
    var channelsError by remember { mutableStateOf<String?>(null) }
    var showChannelPicker by remember { mutableStateOf(false) }

    val selectedChannelNames = remember { mutableStateListOf<String>() }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var submittedRef by remember { mutableStateOf<String?>(null) }
    var submittedSummary by remember { mutableStateOf<String?>(null) }

    fun loadChannels() {
        isLoadingChannels = true
        channelsError = null
        scope.launch {
            try {
                val res = ApiClient.getChannels(token)
                channels = res.resolvedChannels.filter { !it.name.isNullOrBlank() }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                channelsError = e.message ?: "Unable to load channel list."
            } finally {
                isLoadingChannels = false
            }
        }
    }

    LaunchedEffect(token) {
        loadChannels()
    }

    // Build exact error_type accepted by actions.php (trimmed, single-line, max 200 chars)
    val computedErrorType = remember(selectedCategory, extraDetails) {
        val cleanNote = extraDetails
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .trim()
        val combined = if (cleanNote.isNotBlank()) {
            "$selectedCategory - $cleanNote"
        } else {
            selectedCategory
        }
        combined.take(200)
    }

    fun submitReport() {
        if (selectedChannelNames.isEmpty()) {
            errorMessage = "Please select at least one affected channel."
            return
        }
        if (computedErrorType.isBlank()) {
            errorMessage = "Please select an issue type."
            return
        }

        val pickedList = selectedChannelNames.toList()
        val summaryPreview = "$computedErrorType • ${pickedList.joinToString(", ")}"

        errorMessage = null
        successMessage = null
        submittedRef = null
        submittedSummary = null
        isSubmitting = true

        scope.launch {
            try {
                val res = ApiClient.submitReport(
                    token = token,
                    account = activeAccountId,
                    channels = pickedList,
                    errorType = computedErrorType
                )
                if (res.isSuccess) {
                    successMessage = res.message?.takeIf { it.isNotBlank() }
                        ?: "Diagnostic report submitted successfully!"
                    submittedRef = res.ticketId ?: res.reference
                    submittedSummary = summaryPreview
                    extraDetails = ""
                    selectedChannelNames.clear()
                    onTicketSubmitted()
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
                            "Diagnostic ticket • Account: $activeAccountId"
                        } else {
                            "Direct diagnostic ticket • Technical Help"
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
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Confirmation card
            AnimatedVisibility(
                visible = !successMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PremiumCard(
                    containerColor = SuccessGreenSoft.copy(alpha = 0.5f),
                    borderColor = SuccessGreen.copy(alpha = 0.45f),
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
                        Column(modifier = Modifier.weight(1f)) {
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
                            if (!submittedSummary.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = submittedSummary.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = BrandNavy,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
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
                // Step 1: Issue Category
                Text(
                    text = "1. Select Issue Type",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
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
                            onClick = {
                                selectedCategory = category
                                if (errorMessage != null) errorMessage = null
                            },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else TextPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    softWrap = false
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

                // Step 2: Multi-Channel Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. Affected Channels *",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (selectedChannelNames.isNotEmpty()) {
                        StatusPill(
                            text = "${selectedChannelNames.size} selected",
                            containerColor = BrandBlueSoft,
                            contentColor = BrandBlue
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose one or more channels experiencing this issue.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isLoadingChannels -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceBg)
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BrandBlue
                            )
                            Text(
                                text = "Loading channel lineup...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    channelsError != null -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DangerRedSoft,
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = channelsError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B)),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { loadChannels() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Retry loading channels",
                                        tint = DangerRed
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                showChannelPicker = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selectedChannelNames.isNotEmpty()) BrandBlue else BorderSoft
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFFF9FBFF),
                                contentColor = BrandBlue
                            )
                        ) {
                            Icon(
                                imageVector = if (selectedChannelNames.isEmpty()) Icons.Rounded.Add else Icons.Rounded.LiveTv,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedChannelNames.isEmpty()) {
                                    "Select Affected Channels (${channels.size})"
                                } else {
                                    "Add or Edit Channels (${selectedChannelNames.size} selected)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = BrandBlue,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (selectedChannelNames.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedChannelNames.forEach { name ->
                                    InputChip(
                                        selected = true,
                                        onClick = { selectedChannelNames.remove(name) },
                                        label = {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = BrandNavy,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                maxLines = 1
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove $name",
                                                tint = BrandNavy,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        shape = RoundedCornerShape(100.dp),
                                        colors = InputChipDefaults.inputChipColors(
                                            selectedContainerColor = BrandBlueSoft,
                                            selectedLabelColor = BrandNavy
                                        ),
                                        border = InputChipDefaults.inputChipBorder(
                                            enabled = true,
                                            selected = true,
                                            selectedBorderColor = BrandBlueTint
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Step 3: Optional Details
                val maxNoteLen = (200 - selectedCategory.length - 3).coerceAtLeast(40)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. Additional Details (optional)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${extraDetails.length}/$maxNoteLen",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = extraDetails,
                    onValueChange = {
                        if (it.length <= maxNoteLen) {
                            extraDetails = it
                            if (errorMessage != null) errorMessage = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    placeholder = {
                        Text("Example: Picture freezes every 2 minutes since morning...")
                    },
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlue,
                        unfocusedBorderColor = BorderSoft,
                        focusedContainerColor = Color(0xFFF9FBFF),
                        unfocusedContainerColor = Color(0xFFF9FBFF)
                    )
                )

                // Live summary preview matching server format
                if (selectedChannelNames.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = BrandBlueSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, BrandBlueTint)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = "Report Preview",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BrandBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$computedErrorType • ${selectedChannelNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }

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
                        Text(
                            text = "Submitting report...",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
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
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Quick checks card
            PremiumCard(
                containerColor = BrandBlueSoft.copy(alpha = 0.55f),
                borderColor = BrandBlueTint,
                elevation = 0.dp,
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
        }
    }

    if (showChannelPicker) {
        ChannelMultiPickerSheet(
            channels = channels,
            selectedNames = selectedChannelNames,
            onToggle = { name ->
                if (selectedChannelNames.contains(name)) {
                    selectedChannelNames.remove(name)
                } else {
                    selectedChannelNames.add(name)
                }
            },
            onClearAll = { selectedChannelNames.clear() },
            onDismiss = { showChannelPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelMultiPickerSheet(
    channels: List<ChannelItem>,
    selectedNames: List<String>,
    onToggle: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(channels, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            channels
        } else {
            channels.filter { item ->
                item.resolvedName.lowercase().contains(q) ||
                    item.resolvedNumber.lowercase().contains(q) ||
                    item.resolvedCategory.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Select Channels",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${selectedNames.size} selected of ${channels.size}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (selectedNames.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Clear", color = DangerRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search channel name or number...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = BrandBlue
                    )
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlue,
                    unfocusedBorderColor = BorderSoft,
                    focusedContainerColor = SurfaceBg,
                    unfocusedContainerColor = SurfaceBg
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtered, key = { "${it.resolvedNumber}-${it.resolvedName}" }) { channel ->
                    val exactName = channel.name?.trim().orEmpty()
                    if (exactName.isNotBlank()) {
                        val isChecked = selectedNames.contains(exactName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isChecked) BrandBlueSoft.copy(alpha = 0.6f) else Color.Transparent)
                                .clickable { onToggle(exactName) }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggle(exactName) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = BrandBlue,
                                    uncheckedColor = BorderSoft
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isChecked) CardWhite else SurfaceBg,
                                border = BorderStroke(1.dp, BorderSoft)
                            ) {
                                Text(
                                    text = channel.resolvedNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BrandNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exactName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = TextPrimary,
                                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = channel.resolvedCategory,
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                                    maxLines = 1
                                )
                            }
                            if (channel.isHdChannel) {
                                StatusPill(
                                    text = "HD",
                                    containerColor = BrandNavy,
                                    contentColor = Color.White
                                )
                            }
                        }
                        HorizontalDivider(color = BorderSoft.copy(alpha = 0.6f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 2.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) {
                Text(
                    text = if (selectedNames.isEmpty()) "Close" else "Done (${selectedNames.size} selected)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
