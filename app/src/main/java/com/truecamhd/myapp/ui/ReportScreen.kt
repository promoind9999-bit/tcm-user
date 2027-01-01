package com.truecamhd.myapp.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TvOff
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.ChannelItem
import com.truecamhd.myapp.data.LatestTicket
import com.truecamhd.myapp.data.TicketMessage
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class IssueCategoryOption(
    val label: String,
    val icon: ImageVector
)

private val ISSUE_CATEGORIES = listOf(
    IssueCategoryOption("No Signal", Icons.Rounded.WifiOff),
    IssueCategoryOption("Channel Missing", Icons.Rounded.TvOff),
    IssueCategoryOption("Freezing / Slow", Icons.Rounded.Speed),
    IssueCategoryOption("No Audio", Icons.AutoMirrored.Rounded.VolumeOff),
    IssueCategoryOption("Black Screen", Icons.Rounded.VisibilityOff),
    IssueCategoryOption("Decoder Error", Icons.Rounded.Router),
    IssueCategoryOption("Other", Icons.Rounded.MoreHoriz)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    token: String,
    activeAccountId: String?,
    defaultPhone: String? = null,
    latestTicket: LatestTicket? = null,
    onTicketSubmitted: () -> Unit = {},
    onUnauthorized: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasActiveTicket = latestTicket != null && latestTicket.isOpen

    var selectedCategory by remember { mutableStateOf(ISSUE_CATEGORIES.first().label) }
    var extraDetails by remember { mutableStateOf("") }
    var channels by remember { mutableStateOf<List<ChannelItem>>(emptyList()) }
    var isLoadingChannels by remember { mutableStateOf(true) }
    var channelsError by remember { mutableStateOf<String?>(null) }
    var showChannelPicker by remember { mutableStateOf(false) }
    var showQuickChecks by remember { mutableStateOf(false) }
    var showClosedHistory by remember { mutableStateOf(false) }

    val selectedChannelNames = remember { mutableStateListOf<String>() }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var submittedRef by remember { mutableStateOf<String?>(null) }
    var submittedSummary by remember { mutableStateOf<String?>(null) }

    // Two-way reply state for active ticket
    val localReplies = remember(latestTicket?.formattedId) { mutableStateListOf<TicketMessage>() }
    var replyDraft by remember(latestTicket?.formattedId) { mutableStateOf("") }
    var isSendingReply by remember { mutableStateOf(false) }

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

    LaunchedEffect(token, hasActiveTicket) {
        if (!hasActiveTicket && channels.isEmpty()) {
            loadChannels()
        }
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
        if (hasActiveTicket) {
            errorMessage = "You already have an active ticket in progress."
            return
        }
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

    fun sendTicketReply(ticket: LatestTicket) {
        val text = replyDraft.trim()
        if (text.isBlank() || isSendingReply || ticket.isClosed) return

        val ticketId = ticket.formattedId.trim()
        if (ticketId.isBlank()) {
            Toast.makeText(context, "Ticket reference is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }

        isSendingReply = true
        scope.launch {
            try {
                val res = ApiClient.replyTicket(
                    token = token,
                    account = activeAccountId,
                    ticketId = ticketId,
                    message = text
                )
                if (res.isSuccess) {
                    val nowStamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    localReplies.add(
                        TicketMessage(
                            sender = "You",
                            message = text,
                            isAdmin = false,
                            createdAt = nowStamp
                        )
                    )
                    replyDraft = ""
                    Toast.makeText(
                        context,
                        res.message?.takeIf { it.isNotBlank() } ?: "Reply sent to support.",
                        Toast.LENGTH_SHORT
                    ).show()
                    onTicketSubmitted()
                } else {
                    val msg = res.message?.takeIf { it.isNotBlank() }
                        ?: "Reply service is not available yet. Please try again shortly."
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                val friendly = e.message?.takeIf { it.isNotBlank() }
                    ?: "Could not send reply right now. Please try again."
                Toast.makeText(context, friendly, Toast.LENGTH_LONG).show()
            } finally {
                isSendingReply = false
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasActiveTicket) "Support Ticket" else "Report an Issue",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            hasActiveTicket && !activeAccountId.isNullOrBlank() ->
                                "Two-way conversation • Account: $activeAccountId"
                            hasActiveTicket ->
                                "Two-way conversation with TrueCamHD Support"
                            !activeAccountId.isNullOrBlank() ->
                                "Diagnostic ticket • Account: $activeAccountId"
                            else ->
                                "Direct diagnostic ticket • Technical Help"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.85f)
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (hasActiveTicket && latestTicket != null) {
            ActiveTicketThreadView(
                ticket = latestTicket,
                localReplies = localReplies,
                replyDraft = replyDraft,
                isSendingReply = isSendingReply,
                onReplyDraftChange = { replyDraft = it },
                onSendReply = { sendTicketReply(latestTicket) }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Confirmation card after new submission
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

                // Compact collapsible summary when the user has a previous closed/resolved ticket
                if (latestTicket != null && latestTicket.isClosed) {
                    ClosedTicketSummaryCard(
                        ticket = latestTicket,
                        expanded = showClosedHistory,
                        onToggle = { showClosedHistory = !showClosedHistory }
                    )
                }

                // Polished New Report Form
                PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                    // Step 1: 2-Column Compact Icon-Tile Grid
                    Text(
                        text = "1. Select Issue Type",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val rows = remember { ISSUE_CATEGORIES.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { option ->
                                    IssueCategoryTile(
                                        option = option,
                                        selected = selectedCategory == option.label,
                                        onClick = {
                                            selectedCategory = option.label
                                            if (errorMessage != null) errorMessage = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Step 2: Multi-Channel Selector styled as a clean tappable field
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
                            // Clean tappable selector field
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        errorMessage = null
                                        showChannelPicker = true
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF9FBFF),
                                border = BorderStroke(
                                    width = if (selectedChannelNames.isNotEmpty()) 1.5.dp else 1.dp,
                                    color = if (selectedChannelNames.isNotEmpty()) BrandBlue else BorderSoft
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(BrandBlueSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (selectedChannelNames.isEmpty()) {
                                                Icons.Rounded.Add
                                            } else {
                                                Icons.Rounded.LiveTv
                                            },
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (selectedChannelNames.isEmpty()) {
                                                "+ Select Affected Channels"
                                            } else {
                                                "${selectedChannelNames.size} channel${if (selectedChannelNames.size == 1) "" else "s"} selected"
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                color = BrandNavy,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (selectedChannelNames.isEmpty()) {
                                                "Tap to browse ${channels.size} available channels"
                                            } else {
                                                "Tap to add or edit affected channels"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = TextTertiary
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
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

                    // Step 3: Optional Details with character counter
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
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextTertiary,
                                fontFeatureSettings = "tnum"
                            )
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

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = { submitReport() },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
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

                // Collapsible Quick Checks card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(16.dp),
                    color = BrandBlueSoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, BrandBlueTint)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showQuickChecks = !showQuickChecks }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Quick Checks Before Reporting",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.sp,
                                        color = BrandNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (showQuickChecks) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = if (showQuickChecks) "Collapse" else "Expand",
                                tint = BrandBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (showQuickChecks) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = BrandBlueTint.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "• Restart your decoder by unplugging for 30 seconds.\n• Confirm your active package balance on the Home tab.\n• Check HDMI / coaxial cables are securely connected.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextPrimary,
                                    lineHeight = 19.sp
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChannelPicker && !hasActiveTicket) {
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

@Composable
private fun IssueCategoryTile(
    option: IssueCategoryOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = if (selected) BrandBlueSoft else SurfaceBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) BrandBlue else BorderSoft
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) BrandBlue else CardWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = option.icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    color = if (selected) BrandNavy else TextPrimary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveTicketThreadView(
    ticket: LatestTicket,
    localReplies: List<TicketMessage>,
    replyDraft: String,
    isSendingReply: Boolean,
    onReplyDraftChange: (String) -> Unit,
    onSendReply: () -> Unit
) {
    val threadMessages = remember(ticket, localReplies.size) {
        buildTicketThread(ticket, localReplies)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(threadMessages.size) {
        if (threadMessages.isNotEmpty()) {
            listState.animateScrollToItem(threadMessages.lastIndex)
        }
    }

    val (statusBg, statusFg) = ticketStatusColors(ticket.status)
    val channelList = remember(ticket.channels) { ticket.channelList }
    val createdFormatted = remember(ticket.createdAt) { formatTicketTimestamp(ticket.createdAt) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quiet info banner enforcing Single Active Ticket rule
            item(key = "pending_lock_banner") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BrandBlueSoft,
                    border = BorderStroke(1.dp, BrandBlueTint)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Ticket in progress — you can submit a new report once this ticket is closed.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BrandNavy,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // Top ticket header card
            item(key = "ticket_header_card") {
                PremiumCard(
                    cornerRadius = 18.dp,
                    elevation = 1.dp,
                    borderColor = BorderSoft,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = ticket.formattedId.ifBlank { "Active Ticket" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = ticket.status.ifBlank { "PENDING" }.uppercase(),
                            containerColor = statusBg,
                            contentColor = statusFg,
                            showDot = true
                        )
                    }

                    if (ticket.errorType.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = ticket.errorType,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    if (channelList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            channelList.forEach { ch ->
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = SurfaceBg,
                                    border = BorderStroke(1.dp, BorderSoft)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LiveTv,
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = ch,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = BrandNavy,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (createdFormatted.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(thickness = 1.dp, color = BorderSoft.copy(alpha = 0.7f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Opened $createdFormatted",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextSecondary,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Section divider label for conversation
            item(key = "thread_label") {
                Text(
                    text = "CONVERSATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextTertiary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            // Two-way message bubbles
            items(
                count = threadMessages.size,
                key = { idx -> "msg-$idx-${threadMessages[idx].resolvedIsAdmin}-${threadMessages[idx].message.hashCode()}" }
            ) { idx ->
                TicketMessageBubble(message = threadMessages[idx])
            }

            // Awaiting support hint if no admin reply yet
            if (threadMessages.none { it.resolvedIsAdmin }) {
                item(key = "awaiting_admin_hint") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, BorderSoft)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Our technical team is reviewing your report. You can add more details below.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextSecondary,
                                    lineHeight = 17.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Bottom pinned reply composer (only when ticket is open)
        if (ticket.isOpen) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardWhite,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = BorderSoft)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { if (it.length <= 500) onReplyDraftChange(it) },
                            modifier = Modifier.weight(1f),
                            placeholder = {
                                Text(
                                    text = "Write a reply to support...",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = TextTertiary
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            shape = RoundedCornerShape(22.dp),
                            maxLines = 3,
                            enabled = !isSendingReply,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlue,
                                unfocusedBorderColor = BorderSoft,
                                focusedContainerColor = SurfaceBg,
                                unfocusedContainerColor = SurfaceBg,
                                disabledContainerColor = SurfaceBg,
                                disabledBorderColor = BorderSoft
                            )
                        )
                        val canSend = replyDraft.trim().isNotEmpty() && !isSendingReply
                        Surface(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .size(46.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canSend, onClick = onSendReply),
                            shape = CircleShape,
                            color = if (canSend) BrandBlue else BorderSoft
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSendingReply) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send reply",
                                        tint = if (canSend) Color.White else TextTertiary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketMessageBubble(message: TicketMessage) {
    val timeLabel = remember(message.createdAt) { formatTicketTimestamp(message.createdAt) }
    val isAdmin = message.resolvedIsAdmin

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isAdmin) Alignment.Start else Alignment.End
    ) {
        if (isAdmin) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = BrandBlueSoft,
                    border = BorderStroke(0.5.dp, BrandBlueTint)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = message.resolvedSenderLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                color = BrandBlue,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.widthIn(max = 290.dp),
            shape = if (isAdmin) {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)
            } else {
                RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
            },
            color = if (isAdmin) CardWhite else BrandBlue,
            border = if (isAdmin) BorderStroke(1.dp, BorderSoft) else null,
            shadowElevation = if (isAdmin) 0.5.dp else 1.dp
        ) {
            Text(
                text = message.message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    color = if (isAdmin) TextPrimary else Color.White,
                    lineHeight = 19.sp
                ),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        if (timeLabel.isNotBlank()) {
            Text(
                text = if (isAdmin) timeLabel else "You • $timeLabel",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    color = TextTertiary,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ClosedTicketSummaryCard(
    ticket: LatestTicket,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val (statusBg, statusFg) = ticketStatusColors(ticket.status)
    val threadMessages = remember(ticket) { buildTicketThread(ticket, emptyList()) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderSoft)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Previous Ticket • ${ticket.formattedId.ifBlank { "Closed" }}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ticket.createdAt.isNotBlank()) {
                            Text(
                                text = formatTicketTimestamp(ticket.createdAt),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = TextTertiary,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = ticket.status.uppercase(),
                        containerColor = statusBg,
                        contentColor = statusFg
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(thickness = 1.dp, color = BorderSoft)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceBg.copy(alpha = 0.7f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    threadMessages.forEach { msg ->
                        TicketMessageBubble(message = msg)
                    }
                }
            }
        }
    }
}

private fun buildTicketThread(
    ticket: LatestTicket,
    localReplies: List<TicketMessage>
): List<TicketMessage> {
    val base = if (ticket.messages.isNotEmpty()) {
        ticket.messages
    } else {
        buildList {
            val initialBody = buildString {
                if (ticket.errorType.isNotBlank()) append(ticket.errorType.trim())
                if (ticket.channels.isNotBlank()) {
                    if (isNotEmpty()) append("\n")
                    append("Channels: ${ticket.channels.trim()}")
                }
            }.ifBlank { "Support diagnostic report submitted." }
            add(
                TicketMessage(
                    sender = "You",
                    message = initialBody,
                    isAdmin = false,
                    createdAt = ticket.createdAt
                )
            )
            if (!ticket.adminReply.isNullOrBlank()) {
                add(
                    TicketMessage(
                        sender = "TrueCamHD Support",
                        message = ticket.adminReply.trim(),
                        isAdmin = true,
                        createdAt = ""
                    )
                )
            }
        }
    }

    val existingCustomerTexts = base.filter { !it.resolvedIsAdmin }.map { it.message.trim() }.toSet()
    val pendingLocal = localReplies.filter { it.message.trim() !in existingCustomerTexts }
    return base + pendingLocal
}

private fun ticketStatusColors(status: String): Pair<Color, Color> {
    val lower = status.lowercase()
    return when {
        lower.contains("resolve") || lower.contains("close") || lower.contains("done") ->
            SuccessGreenSoft to SuccessGreen
        lower.contains("reject") || lower.contains("cancel") ->
            DangerRedSoft to DangerRed
        lower.contains("progress") || lower.contains("review") || lower.contains("open") ->
            BrandBlueSoft to BrandBlue
        else ->
            WarningAmberSoft to WarningAmber
    }
}

/**
 * Formats ticket timestamps safely on API 24+ (no java.time).
 */
private fun formatTicketTimestamp(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'" to true,
        "yyyy-MM-dd'T'HH:mm:ss" to true,
        "yyyy-MM-dd HH:mm:ss" to true,
        "yyyy-MM-dd" to false
    )
    for ((pattern, hasTime) in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                if (pattern.endsWith("'Z'")) {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) {
            val outPattern = if (hasTime) "MMM d, h:mm a" else "MMM d, yyyy"
            return SimpleDateFormat(outPattern, Locale.US).format(parsed)
        }
    }
    return trimmed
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
