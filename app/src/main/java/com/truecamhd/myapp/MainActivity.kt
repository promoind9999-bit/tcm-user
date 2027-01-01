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
import com.truecamhd.myapp.ui.ForceUpdateScreen
import com.truecamhd.myapp.ui.ForceUpdateState
import com.truecamhd.myapp.ui.LoginScreen
import com.truecamhd.myapp.ui.MaintenanceScreen
import com.truecamhd.myapp.ui.MyTrueCamHDTheme
import com.truecamhd.myapp.ui.SmsVerifyScreen
import com.truecamhd.myapp.ui.SplashGateScreen
import com.truecamhd.myapp.ui.TrackingScreen
import com.truecamhd.myapp.updater.AppUpdater
import com.truecamhd.myapp.updater.DownloadProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

private const val STARTUP_CHECK_TIMEOUT_MS = 5500L
private const val MAINTENANCE_POLL_INTERVAL_MS = 25_000L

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
    SPLASH,
    MAINTENANCE,
    FORCE_UPDATE,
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

    // Block initial navigation until maintenance & update checks finish (no 1s flash)
    var isStartupCheckComplete by remember { mutableStateOf(false) }
    var isAppInForeground by remember { mutableStateOf(true) }

    var maintenance by remember { mutableStateOf(MaintenanceStatus(enabled = false)) }
    var isCheckingMaintenance by remember { mutableStateOf(false) }

    // Hoisted mandatory update state so background downloads & installer cancellations stay seamless
    var availableUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf(ForceUpdateState.IDLE) }
    var updateProgress by remember { mutableStateOf(DownloadProgress(0L, -1L, 0)) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var updateNeedsPermissionHint by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var checkJob by remember { mutableStateOf<Job?>(null) }

    var showSmsVerify by remember { mutableStateOf(false) }
    var showLoginTracking by remember { mutableStateOf(false) }
    var dashboardRefreshSignal by remember { mutableIntStateOf(0) }

    fun startUpdateDownload(update: UpdateInfo) {
        if (downloadJob?.isActive == true) return
        updateState = ForceUpdateState.DOWNLOADING
        updateError = null
        updateNeedsPermissionHint = false
        updateProgress = DownloadProgress(
            bytesRead = 0L,
            totalBytes = update.apkSizeBytes ?: -1L,
            percent = 0
        )

        downloadJob = scope.launch {
            try {
                val file = AppUpdater.downloadApk(
                    context = context,
                    apkUrl = update.apkUrl,
                    expectedTotalBytes = update.apkSizeBytes,
                    onProgress = { p -> updateProgress = p }
                )
                downloadedApkFile = file
                updateState = ForceUpdateState.READY_TO_INSTALL
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                downloadedApkFile = null
                updateError = e.message?.takeIf { it.isNotBlank() }
                    ?: "Download failed. Please check your connection and try again."
                updateState = ForceUpdateState.ERROR
            } finally {
                downloadJob = null
            }
        }
    }

    fun triggerUpdateInstall() {
        val file = downloadedApkFile ?: AppUpdater.getCachedApkFile(context)
        try {
            val launched = AppUpdater.installApk(context, file)
            updateNeedsPermissionHint = !launched
            if (launched) {
                updateError = null
            }
        } catch (e: Exception) {
            downloadedApkFile = null
            updateError = e.message?.takeIf { it.isNotBlank() }
                ?: "Unable to launch package installer."
            updateState = ForceUpdateState.ERROR
        }
    }

    fun applyUpdateResult(update: UpdateInfo?, manualUpdateCheck: Boolean) {
        if (update != null) {
            val isDifferentUpdate = availableUpdate?.version != update.version ||
                availableUpdate?.apkUrl != update.apkUrl
            if (isDifferentUpdate) {
                downloadJob?.cancel()
                downloadJob = null
                availableUpdate = update
                updateState = ForceUpdateState.IDLE
                updateProgress = DownloadProgress(0L, update.apkSizeBytes ?: -1L, 0)
                downloadedApkFile = null
                updateError = null
                updateNeedsPermissionHint = false
            }
        } else {
            if (downloadJob?.isActive != true) {
                availableUpdate = null
            }
            if (manualUpdateCheck) {
                Toast.makeText(
                    context,
                    "You're on the latest version (v${BuildConfig.VERSION_NAME}).",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun runChecks(
        manualUpdateCheck: Boolean = false,
        silent: Boolean = false,
        isStartup: Boolean = false
    ) {
        if (checkJob?.isActive == true && !manualUpdateCheck) return

        if (manualUpdateCheck) {
            checkJob?.cancel()
            isCheckingUpdate = true
        } else if (!silent) {
            isCheckingMaintenance = true
        }

        checkJob = scope.launch {
            try {
                if (isStartup) {
                    // Run both checks concurrently within a strict timeout so offline users never hang
                    withTimeoutOrNull(STARTUP_CHECK_TIMEOUT_MS) {
                        coroutineScope {
                            val maintenanceDeferred = async { ApiClient.checkMaintenance() }
                            val updateDeferred = async { AppUpdater.checkForUpdate() }

                            val mStatus = maintenanceDeferred.await()
                            maintenance = mStatus
                            if (mStatus.enabled) {
                                isStartupCheckComplete = true
                                updateDeferred.cancel()
                                return@coroutineScope
                            }

                            val update = updateDeferred.await()
                            applyUpdateResult(update, manualUpdateCheck = false)
                        }
                    }
                    return@launch
                }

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

                // 2. Check for mandatory app updates (cPanel primary -> GitHub Releases fallback)
                val update = AppUpdater.checkForUpdate()
                applyUpdateResult(update, manualUpdateCheck = manualUpdateCheck)
            } finally {
                isCheckingMaintenance = false
                isCheckingUpdate = false
                if (isStartup) {
                    isStartupCheckComplete = true
                }
                checkJob = null
            }
        }
    }

    fun pollMaintenanceSilently() {
        if (checkJob?.isActive == true) return
        checkJob = scope.launch {
            var shouldRecheckUpdates = false
            try {
                val wasEnabled = maintenance.enabled
                val mStatus = ApiClient.checkMaintenance()
                maintenance = mStatus
                if (wasEnabled && !mStatus.enabled) {
                    shouldRecheckUpdates = true
                }
            } finally {
                checkJob = null
            }
            // If maintenance just ended, verify no force update is pending before entering app
            if (shouldRecheckUpdates) {
                runChecks(manualUpdateCheck = false, silent = true, isStartup = false)
            }
        }
    }

    // Blocking startup check on initial launch
    LaunchedEffect(Unit) {
        runChecks(manualUpdateCheck = false, silent = false, isStartup = true)
    }

    // Lightweight periodic foreground polling (automatically stopped when backgrounded)
    LaunchedEffect(isAppInForeground, isStartupCheckComplete) {
        if (!isAppInForeground || !isStartupCheckComplete) return@LaunchedEffect
        while (isActive) {
            delay(MAINTENANCE_POLL_INTERVAL_MS)
            if (!isAppInForeground) break
            pollMaintenanceSilently()
        }
    }

    // Track foreground state and re-check maintenance & updates silently on resume
    DisposableEffect(lifecycleOwner) {
        var skipFirstResume = true
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isAppInForeground = true
                    if (skipFirstResume) {
                        skipFirstResume = false
                    } else {
                        if (updateNeedsPermissionHint && AppUpdater.canInstallPackages(context)) {
                            updateNeedsPermissionHint = false
                            // Auto-launch installer once the user returns after granting permission
                            if (updateState == ForceUpdateState.READY_TO_INSTALL) {
                                triggerUpdateInstall()
                            }
                        }
                        runChecks(manualUpdateCheck = false, silent = true, isStartup = false)
                    }
                }

                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    isAppInForeground = false
                }

                else -> Unit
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
    // 0. Blocking Splash Gate until initial checks finish
    // 1. Maintenance Mode lock
    // 2. Mandatory Full-Screen Force Update lock
    // 3. Login or Authenticated Dashboard
    val destination = when {
        !isStartupCheckComplete -> AppDestination.SPLASH
        maintenance.enabled -> AppDestination.MAINTENANCE
        availableUpdate != null -> AppDestination.FORCE_UPDATE
        token.isNullOrBlank() && showLoginTracking -> AppDestination.LOGIN_TRACKING
        token.isNullOrBlank() -> AppDestination.LOGIN
        showSmsVerify -> AppDestination.SMS_VERIFY
        else -> AppDestination.DASHBOARD
    }

    Crossfade(
        targetState = destination,
        animationSpec = tween(durationMillis = 220),
        label = "rootNavigation"
    ) { target ->
        when (target) {
            AppDestination.SPLASH -> {
                SplashGateScreen()
            }

            AppDestination.MAINTENANCE -> {
                MaintenanceScreen(
                    status = maintenance,
                    isChecking = isCheckingMaintenance,
                    onCheckAgain = { runChecks(manualUpdateCheck = false, silent = false) }
                )
            }

            AppDestination.FORCE_UPDATE -> {
                availableUpdate?.let { update ->
                    ForceUpdateScreen(
                        update = update,
                        state = updateState,
                        progress = updateProgress,
                        errorMessage = updateError,
                        needsPermissionHint = updateNeedsPermissionHint,
                        onStartDownload = { startUpdateDownload(update) },
                        onInstallNow = { triggerUpdateInstall() }
                    )
                }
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
}
