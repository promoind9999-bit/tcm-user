package com.truecamhd.myapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.truecamhd.myapp.data.ApiClient
import com.truecamhd.myapp.data.MaintenanceStatus
import com.truecamhd.myapp.data.SessionManager
import com.truecamhd.myapp.data.UpdateInfo
import com.truecamhd.myapp.ui.DashboardScreen
import com.truecamhd.myapp.ui.LoginScreen
import com.truecamhd.myapp.ui.MaintenanceScreen
import com.truecamhd.myapp.ui.MyTrueCamHDTheme
import com.truecamhd.myapp.ui.SmsVerifyScreen
import com.truecamhd.myapp.ui.TrackingScreen
import com.truecamhd.myapp.ui.UpdateBottomSheet
import com.truecamhd.myapp.updater.AppUpdater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )
        setContent {
            MyTrueCamHDTheme {
                MyTrueCamHDApp()
            }
        }
    }
}

private enum class AppDestination {
    MAINTENANCE,
    LOGIN,
    LOGIN_TRACKING,
    DASHBOARD,
    SMS_VERIFY
}

@Composable
private fun MyTrueCamHDApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val session = remember { SessionManager(context) }

    var token by remember { mutableStateOf(session.token) }
    var activeAccount by remember { mutableStateOf(session.activeAccount) }
    var username by remember { mutableStateOf(session.username) }

    var maintenance by remember { mutableStateOf(MaintenanceStatus(enabled = false)) }
    var isCheckingMaintenance by remember { mutableStateOf(false) }

    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    var showSmsVerify by remember { mutableStateOf(false) }
    var showLoginTracking by remember { mutableStateOf(false) }
    var dashboardRefreshSignal by remember { mutableIntStateOf(0) }

    fun runChecks(manualUpdateCheck: Boolean = false) {
        if (manualUpdateCheck) {
            isCheckingUpdate = true
        } else {
            isCheckingMaintenance = true
        }

        scope.launch {
            try {
                // 1. Always check Maintenance Mode first
                val mStatus = ApiClient.checkMaintenance()
                maintenance = mStatus

                if (mStatus.enabled) {
                    if (manualUpdateCheck) {
                        Toast.makeText(
                            context,
                            "System is currently under maintenance.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@launch
                }

                // 2. Check for app updates (cPanel primary -> GitHub Releases fallback)
                val update = AppUpdater.checkForUpdate()
                if (update != null) {
                    availableUpdate = update
                } else if (manualUpdateCheck) {
                    Toast.makeText(
                        context,
                        "You're on the latest version (v${BuildConfig.VERSION_NAME}).",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                isCheckingMaintenance = false
                isCheckingUpdate = false
            }
        }
    }

    // Run checks on initial launch
    LaunchedEffect(Unit) {
        runChecks(manualUpdateCheck = false)
    }

    // Re-check maintenance mode & updates every time app returns to foreground
    DisposableEffect(lifecycleOwner) {
        var skipFirstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skipFirstResume) {
                    skipFirstResume = false
                } else {
                    runChecks(manualUpdateCheck = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun clearSessionAndLogout(showExpiredNotice: Boolean = false) {
        session.clear()
        token = null
        activeAccount = null
        username = null
        showSmsVerify = false
        if (showExpiredNotice) {
            Toast.makeText(
                context,
                "Your session has expired. Please sign in again.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Strict priority order:
    // 1. Maintenance Mode lock
    // 2. Unauthenticated Login flow
    // 3. Authenticated Dashboard & sub-flows
    val destination = when {
        maintenance.enabled -> AppDestination.MAINTENANCE
        token.isNullOrBlank() && showLoginTracking -> AppDestination.LOGIN_TRACKING
        token.isNullOrBlank() -> AppDestination.LOGIN
        showSmsVerify -> AppDestination.SMS_VERIFY
        else -> AppDestination.DASHBOARD
    }

    Crossfade(
        targetState = destination,
        animationSpec = tween(durationMillis = 240),
        label = "rootNavigation"
    ) { target ->
        when (target) {
            AppDestination.MAINTENANCE -> {
                MaintenanceScreen(
                    status = maintenance,
                    isChecking = isCheckingMaintenance,
                    onCheckAgain = { runChecks(manualUpdateCheck = false) }
                )
            }

            AppDestination.LOGIN -> {
                LoginScreen(
                    onLoginSuccess = { newToken, response, enteredUser ->
                        val initialAcc = response.user?.activeAccount
                        val resolvedUser = response.user?.username ?: enteredUser
                        session.saveSession(
                            token = newToken,
                            activeAccount = initialAcc,
                            username = resolvedUser
                        )
                        token = newToken
                        activeAccount = initialAcc
                        username = resolvedUser
                        showLoginTracking = false
                        showSmsVerify = false
                    },
                    onOpenTracking = { showLoginTracking = true }
                )
            }

            AppDestination.LOGIN_TRACKING -> {
                TrackingScreen(onBack = { showLoginTracking = false })
            }

            AppDestination.DASHBOARD -> {
                DashboardScreen(
                    token = token.orEmpty(),
                    initialAccountId = activeAccount,
                    fallbackUsername = username,
                    refreshSignal = dashboardRefreshSignal,
                    isCheckingUpdate = isCheckingUpdate,
                    onAccountChanged = { newAccountId ->
                        activeAccount = newAccountId
                        session.activeAccount = newAccountId
                    },
                    onOpenSmsVerify = { showSmsVerify = true },
                    onCheckUpdates = { runChecks(manualUpdateCheck = true) },
                    onLogout = { clearSessionAndLogout(showExpiredNotice = false) },
                    onUnauthorized = { clearSessionAndLogout(showExpiredNotice = true) }
                )
            }

            AppDestination.SMS_VERIFY -> {
                SmsVerifyScreen(
                    token = token.orEmpty(),
                    activeAccountId = activeAccount,
                    onBack = { didChange ->
                        showSmsVerify = false
                        if (didChange) {
                            dashboardRefreshSignal += 1
                        }
                    },
                    onUnauthorized = { clearSessionAndLogout(showExpiredNotice = true) }
                )
            }
        }
    }

    // Show UpdateBottomSheet whenever an update is available (and not locked by maintenance)
    if (availableUpdate != null && !maintenance.enabled) {
        UpdateBottomSheet(
            update = availableUpdate!!,
            onDismiss = { availableUpdate = null }
        )
    }
}
