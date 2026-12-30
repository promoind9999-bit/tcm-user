package com.truecamhd.myapp.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Redeem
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.data.AccountSummary
import com.truecamhd.myapp.data.AnnouncementItem
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.DashboardResponse
import com.truecamhd.myapp.data.FlashOffer
import com.truecamhd.myapp.data.PromoBanner
import com.truecamhd.myapp.data.RechargeInfo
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

    var showAccountSwitcher by remember { mutableStateOf(false) }
    var showRechargeSheet by remember { mutableStateOf(false) }

    fun loadDashboard(targetAccount: String? = activeAccountId) {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val res = ApiClient.getDashboard(token = token, account = targetAccount)
                dashboard = res
                val resolvedId = res.resolvedActiveAccount?.resolvedId?.takeIf { it.isNotBlank() }
                    ?: res.activeAccountId?.takeIf { it.isNotBlank() }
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
                errorMessage = e.message ?: "Unable to load your dashboard right now."
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(token, refreshSignal) {
        loadDashboard(activeAccountId)
    }

    fun redeemTPoints() {
        val pts = dashboard?.resolvedPoints ?: 0
        if (pts <= 0) {
            Toast.makeText(context, "No TPoints available to redeem yet.", Toast.LENGTH_SHORT).show()
            return
        }
        isRedeeming = true
        scope.launch {
            try {
                val res = ApiClient.performAction(
                    token = token,
                    action = "redeem_points",
                    account = activeAccountId,
                    extra = mapOf("points" to pts)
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
                        Box(modifier = Modifier.fillMaxSize()) {
                            HomeTabContent(
                                dashboard = dashboard,
                                activeAccountId = activeAccountId,
                                fallbackUsername = fallbackUsername,
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                isRedeeming = isRedeeming,
                                onRefresh = { loadDashboard(activeAccountId) },
                                onOpenAccountSwitcher = { showAccountSwitcher = true },
                                onOpenRecharge = { showRechargeSheet = true },
                                onRedeemPoints = { redeemTPoints() },
                                onNavigateTab = { currentTab = it }
                            )
                        }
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
                                defaultPhone = dashboard?.user?.phone,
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

    // Account Switcher Bottom Sheet
    if (showAccountSwitcher && dashboard != null) {
        AccountSwitcherSheet(
            accounts = dashboard!!.resolvedAccounts,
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
            recharge = dashboard?.recharge,
            supportWhatsapp = dashboard?.resolvedSupportWhatsapp,
            onSuccess = {
                loadDashboard(activeAccountId)
            },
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
    onRefresh: () -> Unit,
    onOpenAccountSwitcher: () -> Unit,
    onOpenRecharge: () -> Unit,
    onRedeemPoints: () -> Unit,
    onNavigateTab: (DashboardTab) -> Unit
) {
    val context = LocalContext.current
    val activeAccount = dashboard?.resolvedActiveAccount
    val accounts = dashboard?.resolvedAccounts.orEmpty()
    val displayName = dashboard?.user?.displayName ?: fallbackUsername ?: "Customer"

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
            // Subtle accent ring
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

                // Account switcher chip
                if (activeAccount != null || accounts.isNotEmpty()) {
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
                                text = activeAccount?.resolvedId?.ifBlank { activeAccountId.orEmpty() }
                                    ?: activeAccountId.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (accounts.size > 1) {
                                Text(
                                    text = "• Switch",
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

                else -> {
                    // Main Account Summary Hero Card
                    AccountHeroCard(
                        account = activeAccount,
                        fallbackId = activeAccountId,
                        points = dashboard?.resolvedPoints ?: 0,
                        isRedeeming = isRedeeming,
                        onCopyId = { id -> copyToClipboard(context, "Account ID", id) },
                        onRecharge = onOpenRecharge,
                        onRedeem = onRedeemPoints
                    )

                    // Quick Action Strip
                    QuickActionsGrid(
                        onRecharge = onOpenRecharge,
                        onLineup = { onNavigateTab(DashboardTab.LINEUP) },
                        onReport = { onNavigateTab(DashboardTab.REPORT) },
                        onOrders = { onNavigateTab(DashboardTab.ORDERS) }
                    )

                    // Dynamic Promo Banner
                    val promo = dashboard?.promoBanner
                    if (promo != null && (promo.enabled != false) && (!promo.title.isNullOrBlank() || !promo.message.isNullOrBlank())) {
                        PromoBannerCard(
                            promo = promo,
                            onAction = {
                                if (!promo.ctaUrl.isNullOrBlank()) {
                                    openUrl(context, promo.ctaUrl)
                                } else {
                                    onOpenRecharge()
                                }
                            }
                        )
                    }

                    // Flash Offer with Live Countdown Timer & WhatsApp Share
                    val flashOffer = dashboard?.flashOffer
                    if (flashOffer != null && (flashOffer.enabled != false) && !flashOffer.title.isNullOrBlank()) {
                        FlashOfferCard(
                            offer = flashOffer,
                            fallbackWhatsapp = dashboard.resolvedSupportWhatsapp,
                            activeAccountId = activeAccountId
                        )
                    }

                    // Announcements
                    val announcements = dashboard?.announcements.orEmpty()
                    if (announcements.isNotEmpty()) {
                        SectionHeader(title = "Announcements")
                        announcements.take(3).forEach { item ->
                            AnnouncementCard(item = item)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun AccountHeroCard(
    account: AccountSummary?,
    fallbackId: String?,
    points: Int,
    isRedeeming: Boolean,
    onCopyId: (String) -> Unit,
    onRecharge: () -> Unit,
    onRedeem: () -> Unit
) {
    val accountId = account?.resolvedId?.ifBlank { fallbackId.orEmpty() } ?: fallbackId.orEmpty()
    val statusText = account?.status?.takeIf { it.isNotBlank() } ?: "Active"
    val statusLower = statusText.lowercase()
    val (pillBg, pillFg) = when {
        statusLower.contains("active") || statusLower.contains("online") -> SuccessGreenSoft to SuccessGreen
        statusLower.contains("expir") || statusLower.contains("suspend") || statusLower.contains("disconnect") -> DangerRedSoft to DangerRed
        else -> WarningAmberSoft to WarningAmber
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
                    text = account?.resolvedTitle ?: "TrueCamHD Connection",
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
                text = statusText.uppercase(),
                containerColor = pillBg,
                contentColor = pillFg,
                showDot = true
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Key metrics strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricCell(
                label = "Expiry Date",
                value = account?.resolvedExpiry ?: "—",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Balance / Fee",
                value = account?.balance ?: account?.monthlyFee ?: "—",
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = "Days Left",
                value = account?.daysLeft?.toString() ?: "—",
                modifier = Modifier.weight(0.75f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Actions row: QR Recharge + TPoints Redeem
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

            OutlinedButton(
                onClick = onRedeem,
                enabled = !isRedeeming && points > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (points > 0) WarningAmber.copy(alpha = 0.5f) else BorderSoft),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (points > 0) WarningAmberSoft.copy(alpha = 0.45f) else SurfaceBg,
                    contentColor = if (points > 0) WarningAmber else TextTertiary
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
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$points pts",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (points > 0) WarningAmber else TextTertiary,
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
private fun PromoBannerCard(
    promo: PromoBanner,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(listOf(BrandNavy, BrandBlue))
            )
            .clickable(onClick = onAction)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (!promo.badge.isNullOrBlank()) {
                    StatusPill(
                        text = promo.badge.uppercase(),
                        containerColor = BrandCyan.copy(alpha = 0.28f),
                        contentColor = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Text(
                    text = promo.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
                val subtitle = promo.subtitle ?: promo.message
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    )
                }
                if (!promo.ctaText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White
                    ) {
                        Text(
                            text = promo.ctaText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Redeem,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun FlashOfferCard(
    offer: FlashOffer,
    fallbackWhatsapp: String?,
    activeAccountId: String?
) {
    val context = LocalContext.current
    val initialSeconds = remember(offer.id, offer.endsAt, offer.expiresInSeconds) {
        computeRemainingSeconds(offer)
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
    val shareMessage = offer.shareText ?: offer.whatsappMessage ?: buildString {
        append("Flash Offer: ${offer.title.orEmpty()}")
        offer.price?.let { append(" - $it") }
        offer.description?.let { append("\n$it") }
        if (!activeAccountId.isNullOrBlank()) append("\nAccount: $activeAccountId")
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
            text = offer.title.orEmpty(),
            style = MaterialTheme.typography.titleMedium.copy(
                color = BrandNavy,
                fontWeight = FontWeight.Bold
            )
        )
        if (!offer.description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = offer.description,
                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary)
            )
        }

        if (!offer.price.isNullOrBlank() || !offer.discountLabel.isNullOrBlank() || !offer.discount.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                offer.price?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                offer.originalPrice?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = TextTertiary,
                            textDecoration = TextDecoration.LineThrough
                        )
                    )
                }
                val badge = offer.discountLabel ?: offer.discount
                if (!badge.isNullOrBlank()) {
                    StatusPill(
                        text = badge,
                        containerColor = DangerRedSoft,
                        contentColor = DangerRed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val targetWhatsapp = offer.whatsapp?.takeIf { it.isNotBlank() } ?: fallbackWhatsapp
            Button(
                onClick = {
                    if (!targetWhatsapp.isNullOrBlank()) {
                        openWhatsApp(context, targetWhatsapp, shareMessage)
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
                    text = "Claim on WhatsApp",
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

@Composable
private fun AnnouncementCard(item: AnnouncementItem) {
    PremiumCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = BrandBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title?.takeIf { it.isNotBlank() } ?: "Notice",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                item.message?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
                item.date?.takeIf { it.isNotBlank() }?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSwitcherSheet(
    accounts: List<AccountSummary>,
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

            accounts.forEach { acc ->
                val isSelected = acc.resolvedId == activeAccountId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(acc.resolvedId) },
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
                                text = acc.resolvedTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = buildString {
                                    append(acc.resolvedId)
                                    acc.status?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                                },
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
    recharge: RechargeInfo?,
    supportWhatsapp: String?,
    onSuccess: () -> Unit,
    onUnauthorized: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val presets = remember(recharge?.suggestedAmounts) {
        recharge?.suggestedAmounts?.takeIf { it.isNotEmpty() } ?: listOf(500, 1000, 1500, 2500)
    }
    var selectedAmount by remember { mutableStateOf(presets.first().toString()) }
    var paymentRef by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val qrBitmap: Bitmap? = remember(recharge?.qrBase64) {
        decodeBase64Bitmap(recharge?.qrBase64)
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

            // QR Image or Bank Details Card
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
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderSoft)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Payment QR Code",
                                modifier = Modifier
                                    .size(196.dp)
                                    .padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Scan with any banking app to pay",
                            style = MaterialTheme.typography.labelMedium.copy(color = BrandNavy)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = recharge?.bankName?.takeIf { it.isNotBlank() }
                                ?: "Bank Transfer / LankaQR Recharge",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        recharge?.instructions?.takeIf { it.isNotBlank() }?.let {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    val hasBankInfo = !recharge?.bankAccountNo.isNullOrBlank() ||
                        !recharge?.accountName.isNullOrBlank() ||
                        !recharge?.reference.isNullOrBlank()
                    if (hasBankInfo) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = BorderSoft)
                        Spacer(modifier = Modifier.height(10.dp))
                        recharge?.accountName?.takeIf { it.isNotBlank() }?.let {
                            CopyableDetailRow("Account Name", it) {
                                copyToClipboard(context, "Account Name", it)
                            }
                        }
                        recharge?.bankAccountNo?.takeIf { it.isNotBlank() }?.let {
                            CopyableDetailRow("Account No", it) {
                                copyToClipboard(context, "Bank Account No", it)
                            }
                        }
                        recharge?.branch?.takeIf { it.isNotBlank() }?.let {
                            CopyableDetailRow("Branch", it) {
                                copyToClipboard(context, "Branch", it)
                            }
                        }
                        recharge?.reference?.takeIf { it.isNotBlank() }?.let {
                            CopyableDetailRow("Reference", it) {
                                copyToClipboard(context, "Reference", it)
                            }
                        }
                    }

                    if (!recharge?.qrUrl.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { openUrl(context, recharge!!.qrUrl!!) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrandBlue)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Payment QR", color = BrandBlue)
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

            val whatsapp = recharge?.whatsapp?.takeIf { it.isNotBlank() } ?: supportWhatsapp
            if (!whatsapp.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        val msg = buildString {
                            append("Hello TrueCamHD, I completed a recharge.\n")
                            append("Account: ${activeAccountId ?: "—"}\n")
                            append("Amount: Rs. $selectedAmount")
                            if (paymentRef.isNotBlank()) append("\nReference: ${paymentRef.trim()}")
                        }
                        openWhatsApp(context, whatsapp, msg)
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

private fun decodeBase64Bitmap(raw: String?): Bitmap? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val cleaned = raw.substringAfter("base64,", raw).trim()
        val bytes = Base64.decode(cleaned, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private fun computeRemainingSeconds(offer: FlashOffer): Long {
    offer.expiresInSeconds?.takeIf { it > 0L }?.let { return it }
    val endStr = offer.endsAt?.trim().orEmpty()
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
