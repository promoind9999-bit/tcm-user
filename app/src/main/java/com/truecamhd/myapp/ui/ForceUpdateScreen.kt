package com.truecamhd.myapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.truecamhd.myapp.BuildConfig
import com.truecamhd.myapp.data.UpdateInfo
import com.truecamhd.myapp.updater.AppUpdater
import com.truecamhd.myapp.updater.DownloadProgress

enum class ForceUpdateState {
    IDLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    ERROR
}

@Composable
fun ForceUpdateScreen(
    update: UpdateInfo,
    state: ForceUpdateState,
    progress: DownloadProgress,
    errorMessage: String?,
    needsPermissionHint: Boolean,
    onStartDownload: () -> Unit,
    onInstallNow: () -> Unit
) {
    // Hard lock: users must install the mandatory update before continuing
    BackHandler(enabled = true) {}

    val isReady = state == ForceUpdateState.READY_TO_INSTALL
    val isDownloading = state == ForceUpdateState.DOWNLOADING
    val isError = state == ForceUpdateState.ERROR

    val pulseTransition = rememberInfiniteTransition(label = "updatePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "updatePulseScale"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (progress.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "downloadProgressAnim"
    )

    val displaySize = update.apkSize?.let { AppUpdater.formatApkSize(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandNavy, BrandBlue, SurfaceBg),
                    startY = 0f,
                    endY = 980f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top brand bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrueCamLogoMark(size = 38.dp, onDarkBackground = true)
                Text(
                    text = "My truecamhd",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Main mandatory update card
            PremiumCard(
                cornerRadius = 28.dp,
                elevation = 8.dp,
                borderColor = Color.White.copy(alpha = 0.65f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated shield / update icon halo
                    val haloColor = if (isReady) SuccessGreenSoft else BrandBlueSoft
                    val iconTint = if (isReady) SuccessGreen else BrandBlue

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(92.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .scale(if (isDownloading || isReady) pulseScale else 1.03f)
                                .clip(CircleShape)
                                .background(haloColor.copy(alpha = 0.8f))
                        )
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(haloColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isReady) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.SystemUpdate
                                },
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Verified release badge (no technical labels like "via cPanel")
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = if (isReady) SuccessGreenSoft else BrandBlueSoft,
                        border = BorderStroke(
                            1.dp,
                            if (isReady) SuccessGreen.copy(alpha = 0.35f) else BrandBlueTint
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = if (isReady) SuccessGreen else BrandBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Official • Verified Release",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isReady) SuccessGreen else BrandNavy,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isReady) "Ready to Install" else "Update Required",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isReady) {
                            "The latest version has finished downloading. Tap Update Now to complete installation."
                        } else {
                            "A newer version of My truecamhd is available. Please update to continue using the app."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Version comparison & human-readable APK size chip
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceBg,
                        border = BorderStroke(1.dp, BorderSoft)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = TextSecondary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            StatusPill(
                                text = "v${update.version}",
                                containerColor = if (isReady) SuccessGreenSoft else BrandBlueSoft,
                                contentColor = if (isReady) SuccessGreen else BrandBlue
                            )
                            if (!displaySize.isNullOrBlank()) {
                                Text(
                                    text = "• $displaySize",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Release notes card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceBg,
                        border = BorderStroke(1.dp, BorderSoft)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 170.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "What's New",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = BrandNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = update.releaseNotes?.takeIf { it.isNotBlank() }
                                    ?: "Bug fixes, stability updates, and performance improvements.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                            )
                        }
                    }

                    // Download progress / Ready bar
                    AnimatedVisibility(
                        visible = isDownloading || isReady,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                        ) {
                            val totalLabel = when {
                                progress.totalBytes > 0L -> AppUpdater.formatBytes(progress.totalBytes)
                                !displaySize.isNullOrBlank() -> displaySize
                                else -> null
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isReady) "Ready to install" else "Downloading update...",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (isReady) SuccessGreen else BrandBlue,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "${progress.percent}%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (isReady) SuccessGreen else BrandNavy,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (isDownloading && progress.totalBytes <= 0L) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                        .clip(CircleShape),
                                    color = BrandBlue,
                                    trackColor = BrandBlueSoft
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { if (isReady) 1f else animatedProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                        .clip(CircleShape),
                                    color = if (isReady) SuccessGreen else BrandBlue,
                                    trackColor = if (isReady) SuccessGreenSoft else BrandBlueSoft
                                )
                            }

                            if (progress.bytesRead > 0L || totalLabel != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = buildString {
                                        append(AppUpdater.formatBytes(progress.bytesRead))
                                        if (totalLabel != null) {
                                            append(" / $totalLabel")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }

                    // Unknown sources permission guidance (Android 8+)
                    AnimatedVisibility(visible = needsPermissionHint) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = WarningAmberSoft,
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Please enable \"Install unknown apps\" for My truecamhd in Settings, then return and tap Update Now.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    // Download / install error banner
                    AnimatedVisibility(visible = isError && !errorMessage.isNullOrBlank()) {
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(20.dp)
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF991B1B),
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Primary mandatory action button — no "Later" / dismiss option
                    when (state) {
                        ForceUpdateState.IDLE -> {
                            Button(
                                onClick = onStartDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Download Update",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        ForceUpdateState.ERROR -> {
                            Button(
                                onClick = onStartDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Retry Download",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        ForceUpdateState.DOWNLOADING -> {
                            Button(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    disabledContainerColor = BrandBlueSoft,
                                    disabledContentColor = BrandBlue
                                )
                            ) {
                                CircularProgressIndicator(
                                    color = BrandBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Downloading... ${progress.percent}%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = BrandBlue,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        ForceUpdateState.READY_TO_INSTALL -> {
                            Button(
                                onClick = onInstallNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Update Now",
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

                    Spacer(modifier = Modifier.height(16.dp))

                    // Trust assurance note
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Official signed update from TrueCamHD. Your account and data will remain safe.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Footer
            Text(
                text = "My truecamhd • v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
