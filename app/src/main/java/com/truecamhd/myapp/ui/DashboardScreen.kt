package com.truecamhd.myapp.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.data.ActivePlan
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.DailyStreak
import com.truecamhd.myapp.data.DashboardResponse
import com.truecamhd.myapp.data.FlashOffer
import com.truecamhd.myapp.data.LastExpiredPlan
import com.truecamhd.myapp.data.LatestTicket
import com.truecamhd.myapp.data.RecentPayment
import com.truecamhd.myapp.data.TPointsInfo
import com.truecamhd.myapp.data.UnauthorizedException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class DashboardTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home),
    LINEUP("Lineup", Icons.Rounded.LiveTv),
    REPORT("Report", Icons.Rounded.SupportAgent),
    ORDERS("Orders", Icons.Rounded.LocalShipping),
    PROFILE("Profile", Icons.Rounded.Person)
}

@Composable
fun DashboardScreen(
    token: String,
    initialAccountId: String?,
    fallbackUsername: String?,
    refreshSignal: Int,
    isCheckingUpdate: Boolean,
    onAccountChanged: (String) -> Unit,
    onOpenSmsVerify: () -> Unit,
    onCheckUpdates: () -> Unit,
    onLogout: () -> Unit,
    onUnauthorized: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(DashboardTab.HOME) }
    var activeAccountId by remember { mutableStateOf(initialAccountId) }
    var dashboard by remember { mutableStateOf<DashboardResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isRedeeming by remember { mutableStateOf(false) }
    var isClaimingStreak by remember { mutableStateOf(false) }

    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showRechargeSheet by remember { mutableStateOf(false) }

    fun loadDashboard(targetAccount: String? = activeAccountId) {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val res = ApiClient.getDashboard(token = token, account = targetAccount)
                dashboard = res
                val resolvedId = res.activeUsername.takeIf { it.isNotBlank() }
                    ?: res.primaryUsername.takeIf { it.isNotBlank() }
                if (resolvedId != null && resolvedId != activeAccountId) {
                    activeAccountId = resolvedId
                    onAccountChanged(resolvedId)
                } else if (!targetAccount.isNullOrBlank()) {
                    activeAccountId = targetAccount
                    onAccountChanged(targetAccount)
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                // Display the exact exception message so any unexpected issue is immediately visible
                errorMessage = e.message?.takeIf { it.isNotBlank() }
                    ?: "${e.javaClass.simpleName}: $e"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(token, refreshSignal) {
        loadDashboard(activeAccountId)
    }

    fun redeemTPoints() {
        val tp = dashboard?.tpoints ?: return
        if (!tp.isEnabled) {
            Toast.makeText(context, "TPoints redemption is currently disabled.", Toast.LENGTH_SHORT).show()
            return
        }
        if (tp.balance < tp.minRedeemPoints) {
            Toast.makeText(
                context,
                String.format(Locale.US, "Minimum %.0f pts required to redeem.", tp.minRedeemPoints),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        isRedeeming = true
        scope.launch {
            try {
                val res = ApiClient.performAction(
                    token = token,
                    action = "redeem_points",
                    account = activeAccountId,
                    extra = mapOf("points" to tp.balance)
                )
                Toast.makeText(
                    context,
                    res.message ?: if (res.isSuccess) "TPoints redemption submitted!" else "Unable to redeem points.",
                    Toast.LENGTH_LONG
                ).show()
                if (res.isSuccess) {
                    loadDashboard(activeAccountId)
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.message ?: "Unable to redeem points right now.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isRedeeming = false
            }
        }
    }

    fun claimDailyStreak() {
        isClaimingStreak = true
        scope.launch {
            try {
                val res = ApiClient.performAction(
                    token = token,
                    action = "claim_streak",
                    account = activeAccountId
                )
                Toast.makeText(
                    context,
                    res.message ?: if (res.isSuccess) "Daily streak reward claimed!" else "Could not claim streak.",
                    Toast.LENGTH_LONG
                ).show()
                if (res.isSuccess) {
                    loadDashboard(activeAccountId)
                }
            } catch (_: UnauthorizedException) {
                onUnauthorized()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    e.message ?: "Unable to claim streak reward right now.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isClaimingStreak = false
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        containerColor = SurfaceBg,
        bottomBar = {
            Surface(
                color = CardWhite,
                shadowElevation = 8.dp,
                border = BorderStroke(0.5.dp, BorderSoft)
            ) {
                NavigationBar(
                    containerColor = CardWhite,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    DashboardTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandBlue,
                                selectedTextColor = BrandBlue,
                                unselectedIconColor = TextTertiary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = BrandBlueSoft
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dashboardTabTransition"
            ) { tab ->
                when (tab) {
                    DashboardTab.HOME -> {
                        HomeTabContent(
                            dashboard = dashboard,
                            activeAccountId = activeAccountId,
                            fallbackUsername = fallbackUsername,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            isRedeeming = isRedeeming,
                            isClaimingStreak = isClaimingStreak,
                            onRefresh = { loadDashboard(activeAccountId) },
                            onOpenAccountSwitcher = { showAccountSwitcher = true },
                            onOpenRecharge = { showRechargeSheet = true },
                            onRedeemPoints = { redeemTPoints() },
                            onClaimStreak = { claimDailyStreak() },
                            onNavigateTab = { currentTab = it }
                        )
                    }

                    DashboardTab.LINEUP -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BrandNavy)
                                .statusBarsPadding()
                        ) {
                            LineupScreen(token = token, onUnauthorized = onUnauthorized)
                        }
                    }

                    DashboardTab.REPORT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BrandNavy)
                                .statusBarsPadding()
                        ) {
                            ReportScreen(
                                token = token,
                                activeAccountId = activeAccountId,
                                defaultPhone = dashboard?.profile?.resolvedPhone,
                                onUnauthorized = onUnauthorized
                            )
                        }
                    }

                    DashboardTab.ORDERS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BrandNavy)
                                .statusBarsPadding()
                        ) {
                            TrackingScreen(onBack = null)
                        }
                    }

                    DashboardTab.PROFILE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BrandNavy)
                                .statusBarsPadding()
                        ) {
                            ProfileScreen(
                                token = token,
                                dashboard = dashboard,
                                activeAccountId = activeAccountId,
                                fallbackUsername = fallbackUsername,
                                isCheckingUpdate = isCheckingUpdate,
                                onSwitchAccount = { id ->
                                    activeAccountId = id
                                    loadDashboard(id)
                                    currentTab = DashboardTab.HOME
                                },
                                onOpenSmsVerify = onOpenSmsVerify,
                                onCheckUpdates = onCheckUpdates,
                                onRefreshDashboard = { loadDashboard(activeAccountId) },
                                onLogout = onLogout,
                                onUnauthorized = onUnauthorized
                            )
                        }
                    }
                }
            }
        }
    }

    // Account Switcher Bottom Sheet (linked_accounts: List<String>)
    if (showAccountSwitcher && dashboard != null) {
        AccountSwitcherSheet(
            accounts = dashboard!!.resolvedLinkedAccounts,
            primaryUsername = dashboard!!.primaryUsername,
            activeAccountId = activeAccountId,
            onSelect = { selectedId ->
                showAccountSwitcher = false
                if (selectedId != activeAccountId) {
                    activeAccountId = selectedId
                    loadDashboard(selectedId)
                }
            },
            onDismiss = { showAccountSwitcher = false }
        )
    }

    // In-App QR Recharge Bottom Sheet
    if (showRechargeSheet) {
        RechargeQrSheet(
            token = token,
            activeAccountId = activeAccountId,
            supportWhatsapp = dashboard?.resolvedSupportWhatsapp,
            onSuccess = { loadDashboard(activeAccountId) },
            onUnauthorized = {
                showRechargeSheet = false
                onUnauthorized()
            },
            onDismiss = { showRechargeSheet = false }
        )
    }
}

@Composable
private fun HomeTabContent(
    dashboard: DashboardResponse?,
    activeAccountId: String?,
    fallbackUsername: String?,
    isLoading: Boolean,
    errorMessage: String?,
    isRedeeming: Boolean,
    isClaimingStreak: Boolean,
    onRefresh: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onClaimStreak: () -> Unit,
    onNavigateTab: (DashboardTab) -> Unit
) {
    val context = LocalContext.current
    val accounts = dashboard?.resolvedLinkedAccounts.orEmpty()
    val displayName = dashboard?.profile?.displayName
        ?: fallbackUsername
        ?: "Customer"
    val shownAccountId = dashboard?.activeUsername?.takeIf { it.isNotBlank() }
        ?: activeAccountId.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
            .verticalScroll(rememberScrollState())
    ) {
        // Curved SLT-inspired hero header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(BrandNavy, BrandBlue, BrandBlueBright)
                    ),
                    shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 36.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 50.dp, y = (-30).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TrueCamLogoMark(size = 40.dp, onDarkBackground = true)
                        Column {
                            Text(
                                text = "Ayubowan, $displayName",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "My truecamhd",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh dashboard",
                            tint = Color.White
                        )
                    }
                }

                if (shownAccountId.isNotBlank() || accounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(enabled = accounts.size > 1) { onOpenAccountSwitcher() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandCyan)
                            )
                            Text(
                                text = shownAccountId.ifBlank { accounts.firstOrNull().orEmpty() },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (accounts.size > 1) {
                                Text(
                                    text = "• Switch (${accounts.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "Switch account",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-22).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                isLoading && dashboard == null -> {
                    PremiumCard(cornerRadius = 24.dp, elevation = 4.dp) {
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.5f).height(20.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.35f).height(14.dp))
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerBlock(modifier = Modifier.weight(1f).height(52.dp))
                            ShimmerBlock(modifier = Modifier.weight(1f).height(52.dp))
                        }
                    }
                    ShimmerBlock(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 20.dp)
                    ShimmerBlock(modifier = Modifier.fillMaxWidth().height(120.dp), cornerRadius = 20.dp)
                }

                errorMessage != null && dashboard == null -> {
                    ErrorStateCard(
                        title = "Couldn't load your account",
                        message = errorMessage,
                        onRetry = onRefresh
                    )
                }

                dashboard != null -> {
                    // Main Active / Expired Plan Hero Card
                    if (dashboard.activePlan != null) {
                        ActivePlanHeroCard(
                            plan = dashboard.activePlan,
                            accountId = shownAccountId,
                            tpoints = dashboard.tpoints,
                            isRedeeming = isRedeeming,
                            onCopyId = { id -> copyToClipboard(context, "Account ID", id) },
                            onRecharge = onOpenRecharge,
                            onRedeem = onRedeemPoints
                        )
                    } else {
                        InactivePlanHeroCard(
                            expiredPlan = dashboard.lastExpiredPlan,
                            accountId = shownAccountId,
                            tpoints = dashboard.tpoints,
                            isRedeeming = isRedeeming,
                            onCopyId = { id -> copyToClipboard(context, "Account ID", id) },
                            onRecharge = onOpenRecharge,
                            onRedeem = onRedeemPoints
                        )
                    }

                    // Notifications (global / personal)
                    dashboard.notifications.personal?.takeIf { it.isNotBlank() }?.let { msg ->
                        NoticeBannerCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Account Notice",
                            message = msg,
                            containerColor = WarningAmberSoft.copy(alpha = 0.65f),
                            borderColor = WarningAmber.copy(alpha = 0.45f),
                            accentColor = WarningAmber
                        )
                    }
                    dashboard.notifications.global?.takeIf { it.isNotBlank() }?.let { msg ->
                        NoticeBannerCard(
                            icon = Icons.Rounded.Campaign,
                            title = "Announcement",
                            message = msg,
                            containerColor = BrandBlueSoft,
                            borderColor = BrandBlueTint,
                            accentColor = BrandBlue
                        )
                    }

                    // Quick Action Strip
                    QuickActionsGrid(
                        onRecharge = onOpenRecharge,
                        onLineup = { onNavigateTab(DashboardTab.LINEUP) },
                        onReport = { onNavigateTab(DashboardTab.REPORT) },
                        onOrders = { onNavigateTab(DashboardTab.ORDERS) }
                    )

                    // Daily Streak Card
                    if (dashboard.streak.settings.enabled) {
                        DailyStreakCard(
                            streak = dashboard.streak,
                            isClaiming = isClaimingStreak,
                            onClaim = onClaimStreak
                        )
                    }

                    // Flash Offer with Live Countdown Timer & WhatsApp Share
                    dashboard.flashOffer?.let { offer ->
                        FlashOfferCard(
                            offer = offer,
                            supportPhone = dashboard.resolvedSupportWhatsapp,
                            activeAccountId = shownAccountId
                        )
                    }

                    // Latest Support Ticket
                    dashboard.latestTicket?.let { ticket ->
                        LatestTicketCard(
                            ticket = ticket,
                            onViewReport = { onNavigateTab(DashboardTab.REPORT) }
                        )
                    }

                    // Recent Payments
                    if (dashboard.recentPayments.isNotEmpty()) {
                        SectionHeader(title = "Recent Payments")
                        PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(0.dp)) {
                            dashboard.recentPayments.forEachIndexed { index, payment ->
                                RecentPaymentRow(payment = payment)
                                if (index < dashboard.recentPayments.lastIndex) {
                                    HorizontalDivider(
                                        color = BorderSoft,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ActivePlanHeroCard(
    plan: ActivePlan,
    accountId: String,
    tpoints: TPointsInfo,
    isRedeeming: Boolean,
    onCopyId: (String) -> Unit,
    onRecharge: () -> Unit,
    onRedeem: () -> Unit
) {
    var remainingSeconds by remember(plan.remainingSeconds, plan.expiredDateFull) {
        mutableLongStateOf(plan.remainingSeconds.coerceAtLeast(0L))
    }

    LaunchedEffect(plan.remainingSeconds, plan.expiredDateFull) {
        while (remainingSeconds > 0L) {
            delay(1000L)
            remainingSeconds -= 1L
        }
    }

    PremiumCard(
        cornerRadius = 24.dp,
        elevation = 4.dp,
        borderColor = Color.White,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plan.packageName.ifBlank { "Active Plan" },
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (accountId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onCopyId(accountId) }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "ID: $accountId",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account ID",
                            tint = BrandBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            StatusPill(
                text = "ACTIVE",
                containerColor = SuccessGreenSoft,
                contentColor = SuccessGreen,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Plan cycle progress bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${plan.daysLeft} day${if (plan.daysLeft == 1) "" else "s"} left • ${formatCountdownCompact(remainingSeconds)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = BrandNavy,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = "${plan.progress.coerceIn(0, 100)}% used",
                style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (plan.progress / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = if (plan.daysLeft <= 3) WarningAmber else BrandBlue,
            trackColor = BrandBlueSoft
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Key metrics grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCell(
                    label = "Plan Total",
                    value = "Rs. ${plan.planAmount}",
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Remaining Value",
                    value = String.format(Locale.US, "Rs. %.2f", plan.remainingBalance),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCell(
                    label = "Expires",
                    value = plan.expiredDateFull,
                    modifier = Modifier.weight(1.25f)
                )
                MetricCell(
                    label = "Daily Cost",
                    value = String.format(Locale.US, "Rs. %.2f", plan.averageDailyCost),
                    modifier = Modifier.weight(0.75f)
                )
            }
        }

        if (plan.latestNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Note: ${plan.latestNote}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        PlanActionsRow(
            tpoints = tpoints,
            isRedeeming = isRedeeming,
            onRecharge = onRecharge,
            onRedeem = onRedeem
        )
    }
}

@Composable
private fun InactivePlanHeroCard(
    expiredPlan: LastExpiredPlan?,
    accountId: String,
    tpoints: TPointsInfo,
    isRedeeming: Boolean,
    onCopyId: (String) -> Unit,
    onRecharge: () -> Unit,
    onRedeem: () -> Unit
) {
    PremiumCard(
        cornerRadius = 24.dp,
        elevation = 4.dp,
        borderColor = if (expiredPlan != null) DangerRed.copy(alpha = 0.25f) else Color.White,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expiredPlan?.packageName ?: "No Active Plan",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (accountId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onCopyId(accountId) }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "ID: $accountId",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account ID",
                            tint = BrandBlue,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            StatusPill(
                text = if (expiredPlan != null) "EXPIRED" else "INACTIVE",
                containerColor = if (expiredPlan != null) DangerRedSoft else WarningAmberSoft,
                contentColor = if (expiredPlan != null) DangerRed else WarningAmber,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (expiredPlan != null) {
                "Your last plan expired on ${expiredPlan.expiredDateFull}. Recharge now to restore access."
            } else {
                "Recharge your account using QR or bank transfer to activate a package."
            },
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        PlanActionsRow(
            tpoints = tpoints,
            isRedeeming = isRedeeming,
            onRecharge = onRecharge,
            onRedeem = onRedeem
        )
    }
}

@Composable
private fun PlanActionsRow(
    tpoints: TPointsInfo,
    isRedeeming: Boolean,
    onRecharge: () -> Unit,
    onRedeem: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onRecharge,
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "QR Recharge",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        if (tpoints.isEnabled) {
            OutlinedButton(
                onClick = onRedeem,
                enabled = !isRedeeming && tpoints.canRedeem,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (tpoints.canRedeem) WarningAmber.copy(alpha = 0.55f) else BorderSoft
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (tpoints.balance > 0.0) WarningAmberSoft.copy(alpha = 0.45f) else SurfaceBg,
                    contentColor = if (tpoints.canRedeem) WarningAmber else TextSecondary
                )
            ) {
                if (isRedeeming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = WarningAmber
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Stars,
                        contentDescription = null,
                        tint = if (tpoints.balance > 0.0) WarningAmber else TextTertiary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f pts", tpoints.balance),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (tpoints.canRedeem) WarningAmber else TextSecondary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeBannerCard(
    icon: ImageVector,
    title: String,
    message: String,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color
) {
    PremiumCard(
        cornerRadius = 18.dp,
        containerColor = containerColor,
        borderColor = borderColor,
        elevation = 0.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardWhite.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
                )
            }
        }
    }
}

@Composable
private fun DailyStreakCard(
    streak: DailyStreak,
    isClaiming: Boolean,
    onClaim: () -> Unit
) {
    val info = streak.info
    val rewards = streak.settings.rewards.ifEmpty { listOf(0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40) }

    PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Daily Check-In Streak",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Day ${info.currentStreak} • ${if (info.claimedToday) "Claimed today" else "Claim Day ${info.nextStreakDay} reward"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (info.claimedToday) {
                StatusPill(
                    text = "DONE",
                    containerColor = SuccessGreenSoft,
                    contentColor = SuccessGreen
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            rewards.take(7).forEachIndexed { idx, reward ->
                val day = idx + 1
                val isCompleted = day <= info.currentStreak && (info.claimedToday || day < info.nextStreakDay)
                val isNext = !info.claimedToday && day == info.nextStreakDay
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isCompleted -> SuccessGreenSoft
                        isNext -> BrandBlueSoft
                        else -> SurfaceBg
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isCompleted -> SuccessGreen.copy(alpha = 0.4f)
                            isNext -> BrandBlue
                            else -> BorderSoft
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "D$day",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isCompleted) SuccessGreen else if (isNext) BrandBlue else TextTertiary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f", reward),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (!info.claimedToday) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClaim,
                enabled = !isClaiming,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) {
                if (isClaiming) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "Claim Day ${info.nextStreakDay} Reward",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionsGrid(
    onRecharge: () -> Unit,
    onLineup: () -> Unit,
    onReport: () -> Unit,
    onOrders: () -> Unit
) {
    PremiumCard(cornerRadius = 20.dp, contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickActionButton("Recharge", Icons.Rounded.QrCode2, BrandBlue, BrandBlueSoft, onRecharge)
            QuickActionButton("Lineup", Icons.Rounded.LiveTv, BrandNavy, Color(0xFFE8EEF7), onLineup)
            QuickActionButton("Support", Icons.Rounded.SupportAgent, SuccessGreen, SuccessGreenSoft, onReport)
            QuickActionButton("Orders", Icons.Rounded.LocalShipping, WarningAmber, WarningAmberSoft, onOrders)
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun FlashOfferCard(
    offer: FlashOffer,
    supportPhone: String?,
    activeAccountId: String
) {
    val context = LocalContext.current
    val initialSeconds = remember(offer.id, offer.remainingSeconds, offer.expiresAt) {
        computeOfferRemainingSeconds(offer)
    }
    var remainingSeconds by remember(offer.id, initialSeconds) {
        mutableLongStateOf(initialSeconds)
    }

    LaunchedEffect(offer.id, initialSeconds) {
        while (remainingSeconds > 0L) {
            delay(1000L)
            remainingSeconds -= 1L
        }
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val shareMessage = buildString {
        append("Flash Offer: ${offer.title}")
        if (offer.description.isNotBlank()) append("\n${offer.description}")
        if (!offer.claimCode.isNullOrBlank()) append("\nClaim Code: ${offer.claimCode}")
        if (activeAccountId.isNotBlank()) append("\nAccount: $activeAccountId")
    }

    PremiumCard(
        cornerRadius = 22.dp,
        containerColor = Color(0xFFFFFBEB),
        borderColor = WarningAmber.copy(alpha = 0.45f),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "FLASH OFFER",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = WarningAmber,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                )
            }

            if (remainingSeconds > 0L) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountdownBox(String.format(Locale.US, "%02d", hours))
                    Text(":", fontWeight = FontWeight.Bold, color = BrandNavy)
                    CountdownBox(String.format(Locale.US, "%02d", minutes))
                    Text(":", fontWeight = FontWeight.Bold, color = BrandNavy)
                    CountdownBox(String.format(Locale.US, "%02d", seconds))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = offer.title,
            style = MaterialTheme.typography.titleMedium.copy(
                color = BrandNavy,
                fontWeight = FontWeight.Bold
            )
        )
        if (offer.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = offer.description,
                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
            )
        }

        if (offer.isClaimed) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    text = offer.claimStatus?.uppercase() ?: "CLAIMED",
                    containerColor = SuccessGreenSoft,
                    contentColor = SuccessGreen,
                    showDot = true
                )
                if (!offer.claimCode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, BorderSoft),
                        modifier = Modifier.clickable {
                            copyToClipboard(context, "Claim Code", offer.claimCode)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = offer.claimCode,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy claim code",
                                tint = BrandBlue,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (!supportPhone.isNullOrBlank()) {
                        openWhatsApp(context, supportPhone, shareMessage)
                    } else {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareMessage)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Flash Offer"))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (offer.isClaimed) "Message on WhatsApp" else "Claim on WhatsApp",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareMessage)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Offer"))
                },
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share offer",
                    tint = BrandNavy,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LatestTicketCard(
    ticket: LatestTicket,
    onViewReport: () -> Unit
) {
    val statusLower = ticket.status.lowercase()
    val (pillBg, pillFg) = when {
        statusLower.contains("resolve") || statusLower.contains("close") || statusLower.contains("done") ->
            SuccessGreenSoft to SuccessGreen
        statusLower.contains("reject") || statusLower.contains("cancel") ->
            DangerRedSoft to DangerRed
        else -> WarningAmberSoft to WarningAmber
    }

    PremiumCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onViewReport
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = ticket.formattedId.ifBlank { "Latest Ticket" },
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            StatusPill(
                text = ticket.status.uppercase(),
                containerColor = pillBg,
                contentColor = pillFg,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = buildString {
                if (ticket.errorType.isNotBlank()) append(ticket.errorType)
                if (ticket.channels.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(ticket.channels)
                }
            }.ifBlank { "Support inquiry" },
            style = MaterialTheme.typography.bodySmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
        )

        if (!ticket.adminReply.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrandBlueSoft,
                border = BorderStroke(1.dp, BrandBlueTint)
            ) {
                Text(
                    text = "Reply: ${ticket.adminReply}",
                    style = MaterialTheme.typography.bodySmall.copy(color = BrandNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        if (ticket.createdAt.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ticket.createdAt,
                style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
            )
        }
    }
}

@Composable
private fun RecentPaymentRow(payment: RecentPayment) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BrandBlueSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = payment.packageName.ifBlank { "Plan" },
                style = MaterialTheme.typography.labelLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = listOfNotNull(
                payment.method.takeIf { it.isNotBlank() },
                payment.entryDate.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (payment.note.isNotBlank()) {
                Text(
                    text = payment.note,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = String.format(Locale.US, "Rs. %.2f", payment.amount),
            style = MaterialTheme.typography.titleSmall.copy(
                color = BrandNavy,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CountdownBox(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = BrandNavy
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSwitcherSheet(
    accounts: List<String>,
    primaryUsername: String,
    activeAccountId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Switch Account",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose which TrueCamHD connection to view",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(14.dp))

            accounts.forEach { accountId ->
                val isSelected = accountId == activeAccountId
                val isPrimary = accountId == primaryUsername
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(accountId) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) BrandBlueSoft else SurfaceBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) BrandBlue else BorderSoft
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = accountId,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (isPrimary) "Primary account" else "Linked account",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = BrandBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RechargeQrSheet(
    token: String,
    activeAccountId: String?,
    supportWhatsapp: String?,
    onSuccess: () -> Unit,
    onUnauthorized: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val presets = remember { listOf(500, 1000, 1500, 2500) }
    var selectedAmount by remember { mutableStateOf(presets.first().toString()) }
    var paymentRef by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrandBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = "In-App QR Recharge",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Account: ${activeAccountId ?: "Active"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceBg,
                border = BorderStroke(1.dp, BorderSoft)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bank Transfer / LankaQR Recharge",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Use your Account ID as the payment reference, then submit below or send your receipt on WhatsApp.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!activeAccountId.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = BorderSoft)
                        Spacer(modifier = Modifier.height(8.dp))
                        CopyableDetailRow("Reference / Account ID", activeAccountId) {
                            copyToClipboard(context, "Account ID", activeAccountId)
                        }
                    }
                }
            }

            Text(
                text = "Select Amount (LKR)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val valStr = preset.toString()
                    val selected = selectedAmount == valStr
                    FilterChip(
                        selected = selected,
                        onClick = { selectedAmount = valStr },
                        label = {
                            Text(
                                text = "Rs. $preset",
                                color = if (selected) Color.White else TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceBg,
                            selectedContainerColor = BrandBlue
                        )
                    )
                }
            }

            OutlinedTextField(
                value = paymentRef,
                onValueChange = { paymentRef = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Payment Reference / Slip No (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlue,
                    unfocusedBorderColor = BorderSoft
                )
            )

            Button(
                enabled = !isSubmitting,
                onClick = {
                    isSubmitting = true
                    scope.launch {
                        try {
                            val res = ApiClient.performAction(
                                token = token,
                                action = "submit_recharge",
                                account = activeAccountId,
                                extra = mapOf(
                                    "amount" to selectedAmount.trim(),
                                    "reference" to paymentRef.trim().ifBlank { null }
                                )
                            )
                            Toast.makeText(
                                context,
                                res.message ?: if (res.isSuccess) "Recharge notification submitted!" else "Could not submit recharge.",
                                Toast.LENGTH_LONG
                            ).show()
                            if (res.isSuccess) {
                                onSuccess()
                                onDismiss()
                            }
                        } catch (_: UnauthorizedException) {
                            onUnauthorized()
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                e.message ?: "Failed to submit recharge request.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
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
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = "Notify Recharge (Rs. $selectedAmount)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!supportWhatsapp.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        val msg = buildString {
                            append("Hello TrueCamHD, I completed a recharge.\n")
                            append("Account: ${activeAccountId ?: "—"}\n")
                            append("Amount: Rs. $selectedAmount")
                            if (paymentRef.isNotBlank()) append("\nReference: ${paymentRef.trim()}")
                        }
                        openWhatsApp(context, supportWhatsapp, msg)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SuccessGreenSoft.copy(alpha = 0.35f),
                        contentColor = SuccessGreen
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Receipt on WhatsApp", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CopyableDetailRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = BrandNavy,
                    fontWeight = FontWeight.Bold
                )
            )
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                tint = BrandBlue,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

private fun formatCountdownCompact(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val days = safe / 86400
    val hrs = (safe % 86400) / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (days > 0) {
        String.format(Locale.US, "%02dh %02dm %02ds", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }
}

private fun computeOfferRemainingSeconds(offer: FlashOffer): Long {
    if (offer.remainingSeconds > 0L) return offer.remainingSeconds
    val endStr = offer.expiresAt.trim()
    if (endStr.isBlank()) return 0L

    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                if (pattern.endsWith("'Z'")) {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }.parse(endStr)
        }.getOrNull()
        if (parsed != null) {
            val diff = (parsed.time - System.currentTimeMillis()) / 1000L
            return diff.coerceAtLeast(0L)
        }
    }
    return 0L
}
