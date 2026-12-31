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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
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
    var isClaimingOffer by remember { mutableStateOf(false) }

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
            Toast.makeText(context, "TPoints redemption is currently paused.", Toast.LENGTH_SHORT).show()
            return
        }
        if (tp.balance < tp.minRedeemPoints) {
            Toast.makeText(
                context,
                String.format(Locale.US, "Minimum %.0f TPoints required to redeem.", tp.minRedeemPoints),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        isRedeeming = true
        scope.launch {
            try {
                val res = ApiClient.redeemTPoints(
                    token = token,
                    account = activeAccountId,
                    points = tp.balance
                )
                Toast.makeText(
                    context,
                    res.message ?: if (res.isSuccess) "TPoints redeemed!" else "Unable to redeem points.",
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
                val res = ApiClient.claimStreak(
                    token = token,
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

    fun claimFlashOffer(offerId: Int) {
        if (offerId <= 0) return
        isClaimingOffer = true
        scope.launch {
            try {
                val res = ApiClient.claimFlashOffer(
                    token = token,
                    account = activeAccountId,
                    offerId = offerId
                )
                Toast.makeText(
                    context,
                    res.message ?: if (res.isSuccess) "Flash offer claimed!" else "Could not claim offer.",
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
                    e.message ?: "Unable to claim flash offer right now.",
                    Toast.LENGTH_SHORT
                ).show()
            } finally {
                isClaimingOffer = false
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
                                    maxLines = 1,
                                    softWrap = false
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
                            isClaimingOffer = isClaimingOffer,
                            onRefresh = { loadDashboard(activeAccountId) },
                            onOpenAccountSwitcher = { showAccountSwitcher = true },
                            onOpenRecharge = { showRechargeSheet = true },
                            onRedeemPoints = { redeemTPoints() },
                            onClaimStreak = { claimDailyStreak() },
                            onClaimFlashOffer = { offerId -> claimFlashOffer(offerId) },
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
                                onTicketSubmitted = { loadDashboard(activeAccountId) },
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

    if (showRechargeSheet) {
        RechargeQrSheet(
            activeAccountId = activeAccountId,
            supportWhatsapp = dashboard?.resolvedSupportWhatsapp,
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
    isClaimingOffer: Boolean,
    onRefresh: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onClaimStreak: () -> Unit,
    onClaimFlashOffer: (Int) -> Unit,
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
        // Curved SLT Mobitel-inspired Hero Header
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
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 36.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 56.dp, y = (-34).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-28).dp, y = 24.dp)
                    .clip(CircleShape)
                    .background(BrandCyan.copy(alpha = 0.14f))
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TrueCamLogoMark(size = 42.dp, onDarkBackground = true)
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
                                text = "My truecamhd • Customer Portal",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.82f)
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isLoading,
                            modifier = Modifier.size(38.dp)
                        ) {
                            if (isLoading && dashboard != null) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh dashboard",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (shownAccountId.isNotBlank() || accounts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(enabled = accounts.size > 1) { onOpenAccountSwitcher() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BrandCyan)
                            )
                            Text(
                                text = shownAccountId.ifBlank { accounts.firstOrNull().orEmpty() },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (accounts.size > 1) {
                                Text(
                                    text = "• Switch (${accounts.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White.copy(alpha = 0.88f)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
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
                .offset(y = (-20).dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when {
                isLoading && dashboard == null -> {
                    ShimmerBlock(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 20.dp)
                    PremiumCard(cornerRadius = 24.dp, elevation = 4.dp) {
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.5f).height(20.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.35f).height(14.dp))
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ShimmerBlock(modifier = Modifier.weight(1f).height(48.dp))
                            ShimmerBlock(modifier = Modifier.weight(1f).height(48.dp))
                        }
                    }
                    ShimmerBlock(modifier = Modifier.fillMaxWidth().height(110.dp), cornerRadius = 20.dp)
                }

                errorMessage != null && dashboard == null -> {
                    ErrorStateCard(
                        title = "Couldn't load your account",
                        message = errorMessage,
                        onRetry = onRefresh
                    )
                }

                dashboard != null -> {
                    // 1. Dynamic Top Promo / Hero Banner (right under the header, above plan card)
                    HeroPromoBanner(
                        dashboard = dashboard,
                        onOpenRecharge = onOpenRecharge,
                        onRedeemPoints = onRedeemPoints,
                        onNavigateLineup = { onNavigateTab(DashboardTab.LINEUP) },
                        onOpenUrl = { url -> openUrl(context, url) }
                    )

                    // 2. Main Active / Expired Plan Hero Card (3D flippable to monthly calendar)
                    val planDateRange = remember(
                        dashboard.activePlan,
                        dashboard.lastExpiredPlan,
                        dashboard.recentPayments
                    ) {
                        resolvePlanDateRange(dashboard)
                    }
                    FlippablePlanCard(
                        entryDate = planDateRange.entryDate,
                        expiredDate = planDateRange.expiredDate,
                        isActive = planDateRange.isActive
                    ) { onFlip ->
                        if (dashboard.activePlan != null) {
                            ActivePlanHeroCard(
                                plan = dashboard.activePlan,
                                accountId = shownAccountId,
                                tpoints = dashboard.tpoints,
                                isRedeeming = isRedeeming,
                                onCopyId = { id -> copyToClipboard(context, "Account ID", id) },
                                onRecharge = onOpenRecharge,
                                onRedeem = onRedeemPoints,
                                onFlipCalendar = onFlip
                            )
                        } else {
                            InactivePlanHeroCard(
                                expiredPlan = dashboard.lastExpiredPlan,
                                accountId = shownAccountId,
                                tpoints = dashboard.tpoints,
                                isRedeeming = isRedeeming,
                                onCopyId = { id -> copyToClipboard(context, "Account ID", id) },
                                onRecharge = onOpenRecharge,
                                onRedeem = onRedeemPoints,
                                onFlipCalendar = onFlip
                            )
                        }
                    }

                    // 3. Quick Actions Row
                    QuickActionsGrid(
                        onRecharge = onOpenRecharge,
                        onLineup = { onNavigateTab(DashboardTab.LINEUP) },
                        onReport = { onNavigateTab(DashboardTab.REPORT) },
                        onOrders = { onNavigateTab(DashboardTab.ORDERS) }
                    )

                    // 4. Flash Offer Card — elevated high on Home, right below Quick Actions
                    dashboard.flashOffer?.let { offer ->
                        FlashOfferCard(
                            offer = offer,
                            isClaiming = isClaimingOffer,
                            supportPhone = dashboard.resolvedSupportWhatsapp,
                            activeAccountId = shownAccountId,
                            onClaim = { onClaimFlashOffer(offer.id) }
                        )
                    }

                    // 5. Personal Notice Banner (if present)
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

                    // 6. Global Announcement (shown if promoBanner already occupied the top slot)
                    val topUsedGlobal = dashboard.promoBanner == null && !dashboard.notifications.global.isNullOrBlank()
                    if (!topUsedGlobal) {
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
                    }

                    // 7. Daily Check-In Streak
                    if (dashboard.streak.settings.enabled) {
                        DailyStreakCard(
                            streak = dashboard.streak,
                            isClaiming = isClaimingStreak,
                            onClaim = onClaimStreak
                        )
                    }

                    // 8. Latest Support Ticket
                    dashboard.latestTicket?.let { ticket ->
                        LatestTicketCard(
                            ticket = ticket,
                            onViewReport = { onNavigateTab(DashboardTab.REPORT) }
                        )
                    }

                    // 9. Recent Payments (polished single-line dates & method pill)
                    if (dashboard.recentPayments.isNotEmpty()) {
                        SectionHeader(title = "Recent Payments")
                        PremiumCard(
                            cornerRadius = 20.dp,
                            elevation = 1.dp,
                            contentPadding = PaddingValues(0.dp)
                        ) {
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

/**
 * Dynamic top Hero / Promo Banner driven by server `promo_banner` when available,
 * or smartly synthesized from live account state (`notifications.global`, renewal urgency,
 * TPoints eligibility, or HD lineup discovery).
 */
@Composable
private fun HeroPromoBanner(
    dashboard: DashboardResponse,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onNavigateLineup: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val serverPromo = dashboard.promoBanner?.takeIf {
        it.enabled && (it.title.isNotBlank() || !it.message.isNullOrBlank())
    }

    val badge: String
    val title: String
    val subtitle: String
    val ctaLabel: String?
    val icon: ImageVector
    val gradientColors: List<Color>
    val onClick: (() -> Unit)?

    when {
        serverPromo != null -> {
            badge = serverPromo.badge?.takeIf { it.isNotBlank() }?.uppercase() ?: "FEATURED"
            title = serverPromo.title.ifBlank { "Special TrueCamHD Offer" }
            subtitle = serverPromo.subtitle?.takeIf { it.isNotBlank() }
                ?: serverPromo.message.orEmpty()
            ctaLabel = serverPromo.ctaText?.takeIf { it.isNotBlank() } ?: "Explore"
            icon = Icons.Rounded.AutoAwesome
            gradientColors = listOf(Color(0xFF002B5C), Color(0xFF0066CC), Color(0xFF0099DC))
            onClick = {
                val url = serverPromo.ctaUrl?.takeIf { it.isNotBlank() }
                if (url != null) onOpenUrl(url) else onOpenRecharge()
            }
        }

        !dashboard.notifications.global.isNullOrBlank() -> {
            badge = "ANNOUNCEMENT"
            title = "Important Update"
            subtitle = dashboard.notifications.global.trim()
            ctaLabel = null
            icon = Icons.Rounded.Campaign
            gradientColors = listOf(Color(0xFF002B5C), Color(0xFF005BB5), Color(0xFF008AD8))
            onClick = null
        }

        dashboard.activePlan == null -> {
            badge = "INSTANT RESTORE"
            title = "Reconnect Your TrueCamHD"
            subtitle = "Top up via bank transfer or LankaQR and get back online fast."
            ctaLabel = "Recharge Now"
            icon = Icons.Rounded.Bolt
            gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C), Color(0xFFDC2626))
            onClick = onOpenRecharge
        }

        dashboard.activePlan.daysLeft <= 5 -> {
            badge = "RENEW EARLY"
            title = "${dashboard.activePlan.daysLeft} day${if (dashboard.activePlan.daysLeft == 1) "" else "s"} remaining"
            subtitle = "Renew now for zero interruption to your HD channels."
            ctaLabel = "Renew"
            icon = Icons.Rounded.Bolt
            gradientColors = listOf(Color(0xFF002B5C), Color(0xFF0066CC), Color(0xFF00A8E8))
            onClick = onOpenRecharge
        }

        dashboard.tpoints.canRedeem -> {
            badge = "TPOINTS READY"
            title = String.format(Locale.US, "Redeem %.2f TPoints", dashboard.tpoints.balance)
            subtitle = String.format(
                Locale.US,
                "Convert Rs. %.2f reward value into extra viewing days.",
                dashboard.tpoints.valueLkr
            )
            ctaLabel = "Redeem"
            icon = Icons.Rounded.Stars
            gradientColors = listOf(Color(0xFF002B5C), Color(0xFF0055AA), Color(0xFF0088D1))
            onClick = onRedeemPoints
        }

        else -> {
            badge = "TRUECAMHD PRIME"
            title = "Explore Your HD Lineup"
            subtitle = "Browse live channels, manage connections & earn daily streak rewards."
            ctaLabel = "Channels"
            icon = Icons.Rounded.LiveTv
            gradientColors = listOf(Color(0xFF002B5C), Color(0xFF0066CC), Color(0xFF00A8E8))
            onClick = onNavigateLineup
        }
    }

    val bannerModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    } else {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
    }

    Surface(
        modifier = bannerModifier,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 34.dp, y = (-12).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    if (subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.88f),
                                lineHeight = 18.sp
                            )
                        )
                    }

                    if (!ctaLabel.isNullOrBlank() && onClick != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = BrandNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = BrandNavy,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Top)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(23.dp)
                    )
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
    onRedeem: () -> Unit,
    onFlipCalendar: () -> Unit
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
        cornerRadius = 18.dp,
        elevation = 3.dp,
        borderColor = Color.White,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp)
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
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account ID",
                            tint = BrandBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = "ACTIVE",
                containerColor = SuccessGreenSoft,
                contentColor = SuccessGreen,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${plan.progress.coerceIn(0, 100)}% used",
                style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
            HorizontalDivider(color = BorderSoft.copy(alpha = 0.8f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCell(
                    label = "Expires On",
                    value = plan.expiredDateFull,
                    modifier = Modifier.weight(1.3f)
                )
                MetricCell(
                    label = "Daily Cost",
                    value = String.format(Locale.US, "Rs. %.2f", plan.averageDailyCost),
                    modifier = Modifier.weight(0.7f)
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

        Spacer(modifier = Modifier.height(6.dp))

        FlipCalendarHint(
            onClick = onFlipCalendar,
            modifier = Modifier.align(Alignment.End)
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
    onRedeem: () -> Unit,
    onFlipCalendar: () -> Unit
) {
    PremiumCard(
        cornerRadius = 18.dp,
        elevation = 3.dp,
        borderColor = if (expiredPlan != null) DangerRed.copy(alpha = 0.25f) else Color.White,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp)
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
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy account ID",
                            tint = BrandBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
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

        Spacer(modifier = Modifier.height(6.dp))

        FlipCalendarHint(
            onClick = onFlipCalendar,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

/**
 * Action row tuned so "QR Recharge" NEVER wraps onto two lines or clips vertically,
 * even on compact 360dp Samsung Galaxy A-series screens.
 */
@Composable
private fun PlanActionsRow(
    tpoints: TPointsInfo,
    isRedeeming: Boolean,
    onRecharge: () -> Unit,
    onRedeem: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onRecharge,
            modifier = Modifier
                .weight(if (tpoints.isEnabled) 1.22f else 1f)
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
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
                    fontSize = 13.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (tpoints.isEnabled) {
            OutlinedButton(
                onClick = onRedeem,
                enabled = !isRedeeming && tpoints.canRedeem,
                modifier = Modifier
                    .weight(0.95f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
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
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f pts", tpoints.balance),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            color = if (tpoints.canRedeem) WarningAmber else TextSecondary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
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
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(WarningAmberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "D$day",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isCompleted) SuccessGreen else if (isNext) BrandBlue else TextTertiary,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = String.format(Locale.US, "%.2f", reward),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            softWrap = false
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
                    .height(44.dp),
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
                        ),
                        maxLines = 1,
                        softWrap = false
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
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            softWrap = false,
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
    PremiumCard(
        cornerRadius = 20.dp,
        elevation = 1.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
    ) {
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
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FlashOfferCard(
    offer: FlashOffer,
    isClaiming: Boolean,
    supportPhone: String?,
    activeAccountId: String,
    onClaim: () -> Unit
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
        borderColor = WarningAmber.copy(alpha = 0.5f),
        elevation = 2.dp,
        contentPadding = PaddingValues(16.dp)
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
                    ),
                    maxLines = 1,
                    softWrap = false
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
                                ),
                                maxLines = 1,
                                softWrap = false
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
            if (!offer.isClaimed) {
                Button(
                    onClick = onClaim,
                    enabled = !isClaiming,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    if (isClaiming) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Claim Offer",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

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
                contentPadding = PaddingValues(horizontal = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "WhatsApp",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    softWrap = false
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
                contentPadding = PaddingValues(horizontal = 12.dp),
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
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrandBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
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
                text = formatDisplayDate(ticket.createdAt),
                style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Polished single-line payment row eliminating awkward date wrapping
 * (e.g., BOC Bank • 2026-11-23 / 2027-01-03).
 */
@Composable
private fun RecentPaymentRow(payment: RecentPayment) {
    val entryFormatted = formatDisplayDate(payment.entryDate)
    val expiryFormatted = formatDisplayDate(payment.expiredDate)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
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

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = payment.packageName.ifBlank { "Plan" },
                style = MaterialTheme.typography.labelLarge.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (payment.method.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceBg,
                        border = BorderStroke(0.5.dp, BorderSoft)
                    ) {
                        Text(
                            text = payment.method.trim(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = BrandNavy,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (entryFormatted.isNotBlank()) {
                    Text(
                        text = entryFormatted,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            color = TextSecondary
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (expiryFormatted.isNotBlank()) {
                Text(
                    text = "Valid until $expiryFormatted",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = String.format(Locale.US, "Rs. %.2f", payment.amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                color = BrandNavy,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            softWrap = false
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
            maxLines = 1,
            softWrap = false,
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
    activeAccountId: String?,
    supportWhatsapp: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val presets = remember { listOf(500, 1000, 1500, 2500) }
    var selectedPreset by remember { mutableStateOf<Int?>(presets.first()) }
    var customAmountText by remember { mutableStateOf("") }
    var paymentRef by remember { mutableStateOf("") }

    val customAmountValue: Double? = remember(customAmountText) {
        val cleaned = customAmountText.replace(",", "").trim()
        if (cleaned.isBlank()) null else cleaned.toDoubleOrNull()
    }
    val hasCustomInput = customAmountText.isNotBlank()
    val effectiveAmountValue: Double? = if (hasCustomInput) {
        customAmountValue
    } else {
        selectedPreset?.toDouble()
    }
    val isAmountValid = effectiveAmountValue != null && effectiveAmountValue > 0.0
    val formattedAmount: String = remember(effectiveAmountValue) {
        val v = effectiveAmountValue ?: 0.0
        if (v % 1.0 == 0.0) {
            v.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", v)
        }
    }

    val receiptMessage = buildString {
        append("Hello TrueCamHD, I completed a recharge.\n")
        append("Account: ${activeAccountId ?: "—"}\n")
        append("Amount: Rs. $formattedAmount")
        if (paymentRef.isNotBlank()) append("\nReference: ${paymentRef.trim()}")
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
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
                        text = "Use your Account ID as the payment reference, then share your receipt on WhatsApp for quick activation.",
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
                    val selected = selectedPreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedPreset = preset
                            customAmountText = ""
                        },
                        label = {
                            Text(
                                text = "Rs. $preset",
                                color = if (selected) Color.White else TextPrimary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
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
                value = customAmountText,
                onValueChange = { raw ->
                    // Allow digits and at most one decimal point
                    val filtered = buildString {
                        var hasDot = false
                        for (ch in raw) {
                            when {
                                ch.isDigit() -> append(ch)
                                ch == '.' && !hasDot -> {
                                    hasDot = true
                                    append(ch)
                                }
                            }
                        }
                    }.take(9)
                    customAmountText = filtered
                    val parsed = filtered.toDoubleOrNull()
                    selectedPreset = if (filtered.isBlank()) {
                        presets.first()
                    } else {
                        presets.firstOrNull { parsed != null && parsed == it.toDouble() }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Or Enter Custom Amount (LKR)") },
                placeholder = { Text("e.g. 750") },
                prefix = {
                    Text(
                        text = "Rs. ",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                },
                isError = hasCustomInput && !isAmountValid,
                supportingText = if (hasCustomInput && !isAmountValid) {
                    { Text("Please enter a valid amount greater than 0.") }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlue,
                    unfocusedBorderColor = BorderSoft
                )
            )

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

            if (!supportWhatsapp.isNullOrBlank()) {
                Button(
                    onClick = {
                        openWhatsApp(context, supportWhatsapp, receiptMessage)
                    },
                    enabled = isAmountValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send Receipt on WhatsApp",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "Recharge details", receiptMessage)
                },
                enabled = isAmountValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isAmountValid) BrandBlue.copy(alpha = 0.5f) else BorderSoft
                ),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandBlue)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Copy Payment Details",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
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
                ),
                maxLines = 1,
                softWrap = false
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

/**
 * Formats YYYY-MM-DD (or YYYY-MM-DD HH:mm:ss) into crisp single-line "Nov 23, 2026".
 * Falls back cleanly to the trimmed date part if unparseable.
 */
private fun formatDisplayDate(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    val dateOnly = trimmed.substringBefore(" ").substringBefore("T")
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateOnly)
    }.getOrNull()
    return if (parsed != null) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed)
    } else {
        dateOnly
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
