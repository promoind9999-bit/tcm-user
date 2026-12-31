package com.truecamhd.myapp.ui

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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
import java.util.Date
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

private enum class HomeSummaryTab(val label: String) {
    PLAN("PLAN"),
    TPOINTS("TPOINTS"),
    TICKET("TICKET")
}

private data class HomeBannerItem(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String?,
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val isFullTextAnnouncement: Boolean = false,
    val onClick: (() -> Unit)?
)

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
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(DashboardTab.HOME) }
    var activeAccountId by remember { mutableStateOf(initialAccountId) }
    var dashboard by remember { mutableStateOf<DashboardResponse?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastUpdatedTime by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isRedeeming by remember { mutableStateOf(false) }
    var isClaimingStreak by remember { mutableStateOf(false) }
    var claimingOfferId by remember { mutableStateOf<Int?>(null) }

    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showRechargeSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    // Keep status bar icons crisp dark on Home's slim white header, light on navy sub-tabs
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
            (currentTab == DashboardTab.HOME)
    }

    fun loadDashboard(targetAccount: String? = activeAccountId, silent: Boolean = false) {
        if (!silent) {
            isLoading = true
            isRefreshing = dashboard != null
            errorMessage = null
        }
        scope.launch {
            try {
                val res = ApiClient.getDashboard(token = token, account = targetAccount)
                dashboard = res
                lastUpdatedTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                errorMessage = null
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
                if (!silent || dashboard == null) {
                    errorMessage = e.message?.takeIf { it.isNotBlank() }
                        ?: "${e.javaClass.simpleName}: $e"
                }
            } finally {
                if (!silent) {
                    isLoading = false
                    isRefreshing = false
                }
            }
        }
    }

    LaunchedEffect(token, refreshSignal) {
        loadDashboard(activeAccountId, silent = dashboard != null)
    }

    // Gentle silent background refresh every 60 seconds while Home is active
    LaunchedEffect(token, activeAccountId, currentTab) {
        if (currentTab == DashboardTab.HOME && dashboard != null) {
            while (true) {
                delay(60_000L)
                loadDashboard(activeAccountId, silent = true)
            }
        }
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
                    loadDashboard(activeAccountId, silent = true)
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
                    loadDashboard(activeAccountId, silent = true)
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
        if (offerId <= 0 || claimingOfferId != null) return
        claimingOfferId = offerId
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
                    loadDashboard(activeAccountId, silent = true)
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
                claimingOfferId = null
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
                            isRefreshing = isRefreshing,
                            lastUpdatedTime = lastUpdatedTime,
                            errorMessage = errorMessage,
                            isRedeeming = isRedeeming,
                            isClaimingStreak = isClaimingStreak,
                            claimingOfferId = claimingOfferId,
                            onRefresh = { loadDashboard(activeAccountId, silent = false) },
                            onOpenAccountSwitcher = { showAccountSwitcher = true },
                            onOpenNotifications = { showNotificationsSheet = true },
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
                                latestTicket = dashboard?.latestTicket,
                                onTicketSubmitted = { loadDashboard(activeAccountId, silent = true) },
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
                                    loadDashboard(id, silent = false)
                                    currentTab = DashboardTab.HOME
                                },
                                onOpenSmsVerify = onOpenSmsVerify,
                                onCheckUpdates = onCheckUpdates,
                                onRefreshDashboard = { loadDashboard(activeAccountId, silent = true) },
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
                    loadDashboard(selectedId, silent = false)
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

    if (showNotificationsSheet && dashboard != null) {
        NotificationsSheet(
            globalMessage = dashboard!!.notifications.global,
            personalMessage = dashboard!!.notifications.personal,
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun HomeTabContent(
    dashboard: DashboardResponse?,
    activeAccountId: String?,
    fallbackUsername: String?,
    isLoading: Boolean,
    isRefreshing: Boolean,
    lastUpdatedTime: String?,
    errorMessage: String?,
    isRedeeming: Boolean,
    isClaimingStreak: Boolean,
    claimingOfferId: Int?,
    onRefresh: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onClaimStreak: () -> Unit,
    onClaimFlashOffer: (Int) -> Unit,
    onNavigateTab: (DashboardTab) -> Unit
) {
    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val accounts = dashboard?.resolvedLinkedAccounts.orEmpty()
    val displayName = dashboard?.profile?.displayName
        ?: fallbackUsername
        ?: "Customer"
    val shownAccountId = dashboard?.activeUsername?.takeIf { it.isNotBlank() }
        ?: activeAccountId.orEmpty()
    val hasNotifications = dashboard != null && (
        !dashboard.notifications.personal.isNullOrBlank() ||
            !dashboard.notifications.global.isNullOrBlank()
        )
    val isPlanActive = dashboard?.activePlan != null
    val hasUnclaimedStreak = dashboard != null &&
        dashboard.streak.settings.enabled &&
        !dashboard.streak.info.claimedToday

    var selectedSummaryTab by remember { mutableStateOf(HomeSummaryTab.PLAN) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg)
    ) {
        // 1. Compact Slim Header Bar (white surface with clean bottom hairline)
        SlimHomeHeaderBar(
            accountId = shownAccountId.ifBlank { accounts.firstOrNull().orEmpty() },
            displayName = displayName,
            hasMultipleAccounts = accounts.size > 1,
            isLoaded = dashboard != null,
            isPlanActive = isPlanActive,
            hasNotifications = hasNotifications,
            onSwitchAccount = onOpenAccountSwitcher,
            onOpenNotifications = onOpenNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                isLoading && dashboard == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(4) {
                                ShimmerBlock(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp),
                                    cornerRadius = 14.dp
                                )
                            }
                        }
                        ShimmerBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                            cornerRadius = 18.dp
                        )
                        PremiumCard(cornerRadius = 18.dp, elevation = 1.dp) {
                            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.55f).height(20.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.35f).height(14.dp))
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShimmerBlock(modifier = Modifier.weight(1f).height(44.dp))
                                ShimmerBlock(modifier = Modifier.weight(1f).height(44.dp))
                            }
                        }
                    }
                }

                errorMessage != null && dashboard == null -> {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ErrorStateCard(
                            title = "Couldn't load your account",
                            message = errorMessage,
                            onRetry = onRefresh
                        )
                    }
                }

                dashboard != null -> {
                    // 2. Quick Actions Row (compact white rounded tiles + unclaimed streak badge)
                    CompactQuickActionsRow(
                        hasUnclaimedStreak = hasUnclaimedStreak,
                        nextStreakDay = dashboard.streak.info.nextStreakDay,
                        onRecharge = onOpenRecharge,
                        onLineup = { onNavigateTab(DashboardTab.LINEUP) },
                        onSupport = { onNavigateTab(DashboardTab.REPORT) },
                        onOrders = { onNavigateTab(DashboardTab.ORDERS) },
                        onOpenStreak = { selectedSummaryTab = HomeSummaryTab.TPOINTS },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // 3. Horizontal Peeking Banner Carousel (full-text global announcements)
                    val banners = remember(dashboard) {
                        buildHomeBanners(
                            dashboard = dashboard,
                            onOpenRecharge = onOpenRecharge,
                            onRedeemPoints = onRedeemPoints,
                            onNavigateLineup = { onNavigateTab(DashboardTab.LINEUP) },
                            onOpenUrl = { url -> openUrl(context, url) }
                        )
                    }
                    if (banners.isNotEmpty()) {
                        val bannerCardWidth: Dp = if (banners.size > 1) {
                            (screenWidthDp - 32.dp) * 0.90f
                        } else {
                            screenWidthDp - 32.dp
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            items(banners, key = { it.key }) { item ->
                                HomeCarouselBannerCard(
                                    item = item,
                                    width = bannerCardWidth
                                )
                            }
                        }
                    }

                    // 4. Compact Tabbed Hero Card (PLAN | TPOINTS | TICKET)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeSummaryTabBar(
                            selectedTab = selectedSummaryTab,
                            showTPointsBadge = hasUnclaimedStreak || dashboard.tpoints.canRedeem,
                            showTicketBadge = dashboard.latestTicket != null,
                            onSelectTab = { selectedSummaryTab = it }
                        )

                        AnimatedContent(
                            targetState = selectedSummaryTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "homeSummaryTabTransition"
                        ) { tab ->
                            when (tab) {
                                HomeSummaryTab.PLAN -> {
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
                                }

                                HomeSummaryTab.TPOINTS -> {
                                    TPointsAndStreakTabCard(
                                        tpoints = dashboard.tpoints,
                                        streak = dashboard.streak,
                                        isRedeeming = isRedeeming,
                                        isClaimingStreak = isClaimingStreak,
                                        onRedeem = onRedeemPoints,
                                        onClaimStreak = onClaimStreak
                                    )
                                }

                                HomeSummaryTab.TICKET -> {
                                    TicketSummaryTabCard(
                                        ticket = dashboard.latestTicket,
                                        onReportIssue = { onNavigateTab(DashboardTab.REPORT) }
                                    )
                                }
                            }
                        }

                        // 5. Subtle Last-Updated Sync Strip
                        LastUpdatedSyncStrip(
                            lastUpdatedTime = lastUpdatedTime,
                            isRefreshing = isRefreshing,
                            onRefresh = onRefresh
                        )
                    }

                    // 6. Flash Offers Section (Executive Multi-Offer Snapping Carousel)
                    val flashOffers = remember(dashboard.flashOffer, dashboard.flashOffers) {
                        dashboard.resolvedFlashOffers
                    }
                    if (flashOffers.isNotEmpty()) {
                        FlashOffersSection(
                            offers = flashOffers,
                            screenWidthDp = screenWidthDp,
                            claimingOfferId = claimingOfferId,
                            supportPhone = dashboard.resolvedSupportWhatsapp,
                            activeAccountId = shownAccountId,
                            onClaimFlashOffer = onClaimFlashOffer
                        )
                    }

                    // 7. Collapsible Recent Payments Accordion (top 2 rows by default)
                    if (dashboard.recentPayments.isNotEmpty()) {
                        CollapsibleRecentPaymentsCard(
                            payments = dashboard.recentPayments,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact single-row white header bar inspired by modern Sri Lankan telecom apps.
 */
@Composable
private fun SlimHomeHeaderBar(
    accountId: String,
    displayName: String,
    hasMultipleAccounts: Boolean,
    isLoaded: Boolean,
    isPlanActive: Boolean,
    hasNotifications: Boolean,
    onSwitchAccount: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    Surface(
        color = CardWhite,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TrueCamLogoMark(size = 34.dp, onDarkBackground = false)

                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = hasMultipleAccounts) { onSwitchAccount() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = accountId.ifBlank { "My truecamhd" },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasMultipleAccounts) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "Switch account",
                                    tint = BrandNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isLoaded) {
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isPlanActive) SuccessGreen else DangerRed)
                                )
                                Text(
                                    text = if (isPlanActive) "Active" else "Expired",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        color = if (isPlanActive) SuccessGreen else DangerRed,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Text(
                            text = displayName,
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

                // Right: Notification / Announcement bell button with dot badge
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SurfaceBg)
                        .border(1.dp, BorderSoft, CircleShape)
                        .clickable(onClick = onOpenNotifications),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = "Notifications & announcements",
                        tint = BrandNavy,
                        modifier = Modifier.size(20.dp)
                    )
                    if (hasNotifications) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = (-7).dp, y = 7.dp)
                                .clip(CircleShape)
                                .background(DangerRed)
                                .border(1.dp, CardWhite, CircleShape)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = BorderSoft)
        }
    }
}

/**
 * Compact quick actions row with rounded white icon tiles and optional unclaimed Streak badge.
 */
@Composable
private fun CompactQuickActionsRow(
    hasUnclaimedStreak: Boolean,
    nextStreakDay: Int,
    onRecharge: () -> Unit,
    onLineup: () -> Unit,
    onSupport: () -> Unit,
    onOrders: () -> Unit,
    onOpenStreak: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactQuickActionTile(
                label = "Recharge",
                icon = Icons.Rounded.QrCode2,
                iconTint = BrandBlue,
                iconBg = BrandBlueSoft,
                onClick = onRecharge,
                modifier = Modifier.weight(1f)
            )
            CompactQuickActionTile(
                label = "Lineup",
                icon = Icons.Rounded.LiveTv,
                iconTint = BrandNavy,
                iconBg = Color(0xFFE8EEF7),
                onClick = onLineup,
                modifier = Modifier.weight(1f)
            )
            CompactQuickActionTile(
                label = "Support",
                icon = Icons.Rounded.SupportAgent,
                iconTint = SuccessGreen,
                iconBg = SuccessGreenSoft,
                onClick = onSupport,
                modifier = Modifier.weight(1f)
            )
            CompactQuickActionTile(
                label = "Orders",
                icon = Icons.Rounded.LocalShipping,
                iconTint = WarningAmber,
                iconBg = WarningAmberSoft,
                onClick = onOrders,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasUnclaimedStreak) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(onClick = onOpenStreak),
                shape = RoundedCornerShape(100.dp),
                color = WarningAmberSoft.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Daily Streak • Claim Day $nextStreakDay Reward",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF92400E),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactQuickActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderSoft),
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun buildHomeBanners(
    dashboard: DashboardResponse,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onNavigateLineup: () -> Unit,
    onOpenUrl: (String) -> Unit
): List<HomeBannerItem> {
    val list = mutableListOf<HomeBannerItem>()

    val serverPromo = dashboard.promoBanner?.takeIf {
        it.enabled && (it.title.isNotBlank() || !it.message.isNullOrBlank())
    }
    if (serverPromo != null) {
        list.add(
            HomeBannerItem(
                key = "server_promo",
                badge = serverPromo.badge?.takeIf { it.isNotBlank() }?.uppercase() ?: "FEATURED",
                title = serverPromo.title.ifBlank { "Special TrueCamHD Offer" },
                subtitle = serverPromo.subtitle?.takeIf { it.isNotBlank() }
                    ?: serverPromo.message.orEmpty(),
                ctaLabel = serverPromo.ctaText?.takeIf { it.isNotBlank() } ?: "Explore",
                icon = Icons.Rounded.AutoAwesome,
                gradientColors = listOf(BrandNavy, BrandBlue, Color(0xFF0099DC)),
                isFullTextAnnouncement = false,
                onClick = {
                    val url = serverPromo.ctaUrl?.takeIf { it.isNotBlank() }
                    if (url != null) onOpenUrl(url) else onOpenRecharge()
                }
            )
        )
    }

    // Global announcement: full text, no truncation, no stray Recharge button
    dashboard.notifications.global?.trim()?.takeIf { it.isNotBlank() }?.let { msg ->
        list.add(
            HomeBannerItem(
                key = "global_announcement",
                badge = "ANNOUNCEMENT",
                title = "Important Update",
                subtitle = msg,
                ctaLabel = null,
                icon = Icons.Rounded.Campaign,
                gradientColors = listOf(BrandNavy, Color(0xFF005BB5), Color(0xFF008AD8)),
                isFullTextAnnouncement = true,
                onClick = null
            )
        )
    }

    // Personal account notice if present
    dashboard.notifications.personal?.trim()?.takeIf { it.isNotBlank() }?.let { msg ->
        list.add(
            HomeBannerItem(
                key = "personal_notice",
                badge = "ACCOUNT NOTICE",
                title = "Message for You",
                subtitle = msg,
                ctaLabel = null,
                icon = Icons.Rounded.NotificationsActive,
                gradientColors = listOf(Color(0xFF78350F), Color(0xFFB45309), WarningAmber),
                isFullTextAnnouncement = true,
                onClick = null
            )
        )
    }

    // Contextual action banner
    when {
        dashboard.activePlan == null -> {
            list.add(
                HomeBannerItem(
                    key = "ctx_restore",
                    badge = "INSTANT RESTORE",
                    title = "Reconnect Your TrueCamHD",
                    subtitle = "Top up via bank transfer or LankaQR and get back online fast.",
                    ctaLabel = "Recharge Now",
                    icon = Icons.Rounded.Bolt,
                    gradientColors = listOf(Color(0xFF7F1D1D), Color(0xFFB91C1C), DangerRed),
                    onClick = onOpenRecharge
                )
            )
        }

        dashboard.activePlan.daysLeft <= 5 -> {
            list.add(
                HomeBannerItem(
                    key = "ctx_renew",
                    badge = "RENEW EARLY",
                    title = "${dashboard.activePlan.daysLeft} day${if (dashboard.activePlan.daysLeft == 1) "" else "s"} remaining",
                    subtitle = "Renew now for zero interruption to your HD channels.",
                    ctaLabel = "Renew",
                    icon = Icons.Rounded.Bolt,
                    gradientColors = listOf(BrandNavy, BrandBlue, BrandCyan),
                    onClick = onOpenRecharge
                )
            )
        }

        dashboard.tpoints.canRedeem -> {
            list.add(
                HomeBannerItem(
                    key = "ctx_tpoints",
                    badge = "TPOINTS READY",
                    title = String.format(Locale.US, "Redeem %.2f TPoints", dashboard.tpoints.balance),
                    subtitle = String.format(
                        Locale.US,
                        "Convert Rs. %.2f reward value into extra viewing days.",
                        dashboard.tpoints.valueLkr
                    ),
                    ctaLabel = "Redeem",
                    icon = Icons.Rounded.Stars,
                    gradientColors = listOf(BrandNavy, Color(0xFF0055AA), Color(0xFF0088D1)),
                    onClick = onRedeemPoints
                )
            )
        }

        list.isEmpty() -> {
            list.add(
                HomeBannerItem(
                    key = "ctx_prime",
                    badge = "TRUECAMHD PRIME",
                    title = "Explore Your HD Lineup",
                    subtitle = "Browse live channels, manage connections & earn daily streak rewards.",
                    ctaLabel = "Channels",
                    icon = Icons.Rounded.LiveTv,
                    gradientColors = listOf(BrandNavy, BrandBlue, BrandCyan),
                    onClick = onNavigateLineup
                )
            )
        }
    }

    return list
}

@Composable
private fun HomeCarouselBannerCard(
    item: HomeBannerItem,
    width: Dp
) {
    val modifier = if (item.onClick != null) {
        Modifier
            .width(width)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = item.onClick)
    } else {
        Modifier
            .width(width)
            .clip(RoundedCornerShape(18.dp))
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(item.gradientColors))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.CenterEnd)
                    .offset(x = 30.dp, y = (-10).dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = item.badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            ),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (item.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 18.sp
                            )
                        )
                    }
                    if (!item.ctaLabel.isNullOrBlank() && item.onClick != null) {
                        Spacer(modifier = Modifier.height(9.dp))
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.ctaLabel,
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
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Top)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact segmented/underline tab bar for PLAN | TPOINTS | TICKET hero summary widget.
 */
@Composable
private fun HomeSummaryTabBar(
    selectedTab: HomeSummaryTab,
    showTPointsBadge: Boolean,
    showTicketBadge: Boolean,
    onSelectTab: (HomeSummaryTab) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, BorderSoft),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HomeSummaryTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val showDot = when (tab) {
                    HomeSummaryTab.TPOINTS -> showTPointsBadge && !isSelected
                    HomeSummaryTab.TICKET -> showTicketBadge && !isSelected
                    HomeSummaryTab.PLAN -> false
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) BrandBlueSoft.copy(alpha = 0.7f) else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(top = 8.dp, bottom = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                color = if (isSelected) BrandBlue else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (showDot) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (tab == HomeSummaryTab.TPOINTS) WarningAmber else BrandBlue)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 28.dp else 0.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) BrandBlue else Color.Transparent)
                    )
                }
            }
        }
    }
}

/**
 * TPOINTS tab inside the tabbed hero card: balance, LKR value, Redeem CTA, and D1–D7 streak.
 */
@Composable
private fun TPointsAndStreakTabCard(
    tpoints: TPointsInfo,
    streak: DailyStreak,
    isRedeeming: Boolean,
    isClaimingStreak: Boolean,
    onRedeem: () -> Unit,
    onClaimStreak: () -> Unit
) {
    PremiumCard(
        cornerRadius = 18.dp,
        elevation = 1.dp,
        borderColor = BorderSoft,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TPoints Balance",
                    style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = String.format(Locale.US, "%.2f pts", tpoints.balance),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "Worth Rs. %.2f • Min redeem %.0f pts",
                        tpoints.valueLkr,
                        tpoints.minRedeemPoints
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextSecondary,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onRedeem,
                enabled = !isRedeeming && tpoints.canRedeem,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.height(40.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlue,
                    disabledContainerColor = SurfaceBg,
                    disabledContentColor = TextTertiary
                )
            ) {
                if (isRedeeming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "Redeem",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (tpoints.canRedeem) Color.White else TextTertiary
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (streak.settings.enabled) {
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = BorderSoft)
            Spacer(modifier = Modifier.height(12.dp))

            val info = streak.info
            val rewards = streak.settings.rewards.ifEmpty {
                listOf(0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40)
            }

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
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Daily Streak • Day ${info.currentStreak}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
                if (info.claimedToday) {
                    StatusPill(
                        text = "DONE",
                        containerColor = SuccessGreenSoft,
                        contentColor = SuccessGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                rewards.take(7).forEachIndexed { idx, reward ->
                    val day = idx + 1
                    val isCompleted = day <= info.currentStreak &&
                        (info.claimedToday || day < info.nextStreakDay)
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
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", reward),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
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
                    onClick = onClaimStreak,
                    enabled = !isClaimingStreak,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) {
                    if (isClaimingStreak) {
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
}

/**
 * TICKET tab inside the tabbed hero card: latest ticket details + Report Issue CTA.
 */
@Composable
private fun TicketSummaryTabCard(
    ticket: LatestTicket?,
    onReportIssue: () -> Unit
) {
    PremiumCard(
        cornerRadius = 18.dp,
        elevation = 1.dp,
        borderColor = BorderSoft,
        contentPadding = PaddingValues(16.dp)
    ) {
        if (ticket == null) {
            Row(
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
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No Recent Tickets",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Experiencing a signal or channel issue? Submit a quick diagnostic report.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            val statusLower = ticket.status.lowercase()
            val (pillBg, pillFg) = when {
                statusLower.contains("resolve") || statusLower.contains("close") || statusLower.contains("done") ->
                    SuccessGreenSoft to SuccessGreen
                statusLower.contains("reject") || statusLower.contains("cancel") ->
                    DangerRedSoft to DangerRed
                else -> WarningAmberSoft to WarningAmber
            }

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
                    Column {
                        Text(
                            text = ticket.formattedId.ifBlank { "Latest Ticket" },
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        if (ticket.createdAt.isNotBlank()) {
                            Text(
                                text = formatDisplayDate(ticket.createdAt),
                                style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                StatusPill(
                    text = ticket.status.uppercase(),
                    containerColor = pillBg,
                    contentColor = pillFg,
                    showDot = true
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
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
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(
            onClick = onReportIssue,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandBlue)
        ) {
            Icon(
                imageVector = Icons.Rounded.SupportAgent,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (ticket != null && ticket.isOpen) "View Active Ticket" else "Report Issue",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = BrandBlue,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Subtle centered sync strip right under the tabbed hero card.
 */
@Composable
private fun LastUpdatedSyncStrip(
    lastUpdatedTime: String?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = !isRefreshing, onClick = onRefresh)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.6.dp,
                color = BrandBlue
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh dashboard",
                tint = TextTertiary,
                modifier = Modifier.size(13.dp)
            )
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = when {
                isRefreshing -> "Refreshing..."
                !lastUpdatedTime.isNullOrBlank() -> "Updated at $lastUpdatedTime • Tap to refresh"
                else -> "Tap to refresh"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = TextTertiary,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Sleek expandable/collapsible Recent Payments accordion showing top 2 rows by default.
 */
@Composable
private fun CollapsibleRecentPaymentsCard(
    payments: List<RecentPayment>,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val hasMore = payments.size > 2
    val visiblePayments = if (expanded || !hasMore) payments else payments.take(2)

    PremiumCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing)),
        cornerRadius = 18.dp,
        elevation = 1.dp,
        borderColor = BorderSoft,
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = hasMore) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BrandBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "Recent Payments",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = BrandNavy,
                        fontWeight = FontWeight.Bold
                    )
                )
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = SurfaceBg,
                    border = BorderStroke(0.5.dp, BorderSoft)
                ) {
                    Text(
                        text = payments.size.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (hasMore) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = BorderSoft)

        visiblePayments.forEachIndexed { index, payment ->
            RecentPaymentRow(payment = payment)
            if (index < visiblePayments.lastIndex) {
                HorizontalDivider(
                    color = BorderSoft,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (hasMore) {
            HorizontalDivider(color = BorderSoft)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (expanded) "Show less" else "Show all (${payments.size})",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = BrandBlue,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsSheet(
    globalMessage: String?,
    personalMessage: String?,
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
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Notifications & Updates",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            val hasAny = !personalMessage.isNullOrBlank() || !globalMessage.isNullOrBlank()
            if (!hasAny) {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "All caught up",
                    message = "No new account notices or system announcements right now."
                )
            } else {
                personalMessage?.trim()?.takeIf { it.isNotBlank() }?.let { msg ->
                    NoticeBannerCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Account Notice",
                        message = msg,
                        containerColor = WarningAmberSoft.copy(alpha = 0.65f),
                        borderColor = WarningAmber.copy(alpha = 0.45f),
                        accentColor = WarningAmber
                    )
                }
                globalMessage?.trim()?.takeIf { it.isNotBlank() }?.let { msg ->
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
        elevation = 1.dp,
        borderColor = BorderSoft,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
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
                    Spacer(modifier = Modifier.height(3.dp))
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
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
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

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${plan.daysLeft} day${if (plan.daysLeft == 1) "" else "s"} left • ${formatCountdownCompact(remainingSeconds)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = BrandNavy,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${plan.progress.coerceIn(0, 100)}% used",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextTertiary,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (plan.progress / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape),
            color = if (plan.daysLeft <= 3) WarningAmber else BrandBlue,
            trackColor = BrandBlueSoft
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Note: ${plan.latestNote}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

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
        elevation = 1.dp,
        borderColor = if (expiredPlan != null) DangerRed.copy(alpha = 0.25f) else BorderSoft,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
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
                    Spacer(modifier = Modifier.height(3.dp))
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
                                fontFeatureSettings = "tnum"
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
                .height(44.dp),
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
                    .height(44.dp),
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
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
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
        cornerRadius = 16.dp,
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
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardWhite.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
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
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextPrimary,
                        lineHeight = 18.sp
                    )
                )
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
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FlashOffersSection(
    offers: List<FlashOffer>,
    screenWidthDp: Dp,
    claimingOfferId: Int?,
    supportPhone: String?,
    activeAccountId: String,
    onClaimFlashOffer: (Int) -> Unit
) {
    val listState = rememberLazyListState()
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)
    val currentIndex by remember(offers.size) {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, (offers.size - 1).coerceAtLeast(0))
        }
    }
    val offerWidth = if (offers.size > 1) {
        (screenWidthDp - 32.dp) * 0.90f
    } else {
        screenWidthDp - 32.dp
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(title = "Flash Offers")
            if (offers.size > 1) {
                Text(
                    text = "${currentIndex + 1} / ${offers.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        LazyRow(
            state = listState,
            flingBehavior = snapFling,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                count = offers.size,
                key = { index ->
                    val offer = offers[index]
                    if (offer.id != 0) "offer-${offer.id}" else "offer-idx-$index-${offer.title}"
                }
            ) { index ->
                val offer = offers[index]
                Box(modifier = Modifier.width(offerWidth)) {
                    FlashOfferCard(
                        offer = offer,
                        isClaiming = claimingOfferId == offer.id && offer.id > 0,
                        isClaimBusy = claimingOfferId != null,
                        supportPhone = supportPhone,
                        activeAccountId = activeAccountId,
                        onClaim = { onClaimFlashOffer(offer.id) }
                    )
                }
            }
        }

        if (offers.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(offers.size) { index ->
                    val isSelected = index == currentIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 6.dp,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "flashOfferDotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(dotWidth)
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (isSelected) BrandBlue else BorderSoft)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashOfferCard(
    offer: FlashOffer,
    isClaiming: Boolean,
    isClaimBusy: Boolean,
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

    val shareMessage = buildString {
        append("Flash Offer: ${offer.title}")
        if (offer.description.isNotBlank()) append("\n${offer.description}")
        if (!offer.claimCode.isNullOrBlank()) append("\nClaim Code: ${offer.claimCode}")
        if (activeAccountId.isNotBlank()) append("\nAccount: $activeAccountId")
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(BrandNavy, Color(0xFF0B3B73))
                    )
                )
                .padding(16.dp)
        ) {
            // Top bar: Restrained amber/gold accent pill + smart countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "LIMITED OFFER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = Color(0xFFFCD34D),
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (remainingSeconds > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.28f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatFlashCountdown(remainingSeconds),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = offer.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp
                )
            )
            if (offer.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = offer.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.80f),
                        lineHeight = 18.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = Color.White.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(12.dp))

            // CTA row: Primary Claim button (or Claimed badge + code) + compact WhatsApp & Share icon buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!offer.isClaimed) {
                    Button(
                        onClick = onClaim,
                        enabled = !isClaimBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = BrandNavy,
                            disabledContainerColor = Color.White.copy(alpha = 0.65f),
                            disabledContentColor = BrandNavy.copy(alpha = 0.7f)
                        )
                    ) {
                        if (isClaiming) {
                            CircularProgressIndicator(
                                color = BrandNavy,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Claiming...",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = BrandNavy,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Claim Offer",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = SuccessGreen.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF6EE7B7),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = offer.claimStatus?.uppercase()?.ifBlank { "CLAIMED" } ?: "CLAIMED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF6EE7B7),
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (!offer.claimCode.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier.clickable {
                                    copyToClipboard(context, "Claim Code", offer.claimCode)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = offer.claimCode,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy claim code",
                                        tint = Color(0xFF93C5FD),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact square WhatsApp button
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = "WhatsApp offer",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Compact square Share button
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareMessage)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Offer"))
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share offer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentPaymentRow(payment: RecentPayment) {
    val entryFormatted = formatDisplayDate(payment.entryDate)
    val expiryFormatted = formatDisplayDate(payment.expiredDate)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BrandBlueSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = payment.packageName.ifBlank { "Plan" },
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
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
                            color = TextSecondary,
                            fontFeatureSettings = "tnum"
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
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = TextTertiary,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = String.format(Locale.US, "Rs. %.2f", payment.amount),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 12.5.sp,
                color = BrandNavy,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            softWrap = false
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

private fun formatFlashCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val days = safe / 86400
    val hrs = (safe % 86400) / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return if (days > 0L) {
        String.format(Locale.US, "%dd %02d:%02d:%02d", days, hrs, mins, secs)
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
