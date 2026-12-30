package com.truecamhd.myapp.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.truecamhd.myapp.BuildConfig
import com.truecamhd.myapp.data.UpdateInfo
import com.truecamhd.myapp.updater.AppUpdater
import com.truecamhd.myapp.updater.DownloadProgress
import kotlinx.coroutines.launch
import java.io.File

private enum class UpdateDownloadState {
    IDLE,
    DOWNLOADING,
    DOWNLOADED,
    ERROR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBottomSheet(
    update: UpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var state by remember(update.apkUrl) { mutableStateOf(UpdateDownloadState.IDLE) }
    var progress by remember(update.apkUrl) { mutableStateOf(DownloadProgress(0L, -1L, 0)) }
    var downloadedFile by remember(update.apkUrl) { mutableStateOf<File?>(null) }
    var errorMessage by remember(update.apkUrl) { mutableStateOf<String?>(null) }
    var needsPermissionHint by remember(update.apkUrl) { mutableStateOf(false) }

    fun startDownload() {
        state = UpdateDownloadState.DOWNLOADING
        errorMessage = null
        needsPermissionHint = false
        progress = DownloadProgress(0L, -1L, 0)

        scope.launch {
            try {
                val file = AppUpdater.downloadApk(
                    context = context,
                    apkUrl = update.apkUrl,
                    onProgress = { p -> progress = p }
                )
                downloadedFile = file
                state = UpdateDownloadState.DOWNLOADED
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to download the update package."
                state = UpdateDownloadState.ERROR
            }
        }
    }

    fun triggerInstall() {
        val file = downloadedFile ?: AppUpdater.getCachedApkFile(context)
        try {
            val launched = AppUpdater.installApk(context, file)
            needsPermissionHint = !launched
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to launch installer."
            state = UpdateDownloadState.ERROR
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (state != UpdateDownloadState.DOWNLOADING) {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "New Update Available",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        StatusPill(
                            text = "v${update.version}",
                            containerColor = BrandBlueSoft,
                            contentColor = BrandBlue
                        )
                        if (!update.apkSize.isNullOrBlank()) {
                            Text(
                                text = "• ${update.apkSize}",
                                style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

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
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "What's New",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "via ${update.source}",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextTertiary)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = update.releaseNotes?.takeIf { it.isNotBlank() }
                            ?: "Bug fixes, stability updates, and performance improvements.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
                    )
                }
            }

            // Progress bar while downloading
            if (state == UpdateDownloadState.DOWNLOADING || state == UpdateDownloadState.DOWNLOADED) {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state == UpdateDownloadState.DOWNLOADED) {
                            "Download complete"
                        } else {
                            "Downloading update..."
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (state == UpdateDownloadState.DOWNLOADED) SuccessGreen else BrandBlue
                        )
                    )
                    Text(
                        text = buildString {
                            append("${progress.percent}%")
                            if (progress.totalBytes > 0L) {
                                append(" (${AppUpdater.formatBytes(progress.bytesRead)} / ${AppUpdater.formatBytes(progress.totalBytes)})")
                            } else if (progress.bytesRead > 0L) {
                                append(" (${AppUpdater.formatBytes(progress.bytesRead)})")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium.copy(color = TextSecondary)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (state == UpdateDownloadState.DOWNLOADING && progress.totalBytes <= 0L) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = BrandBlue,
                        trackColor = BrandBlueSoft
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { (progress.percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (state == UpdateDownloadState.DOWNLOADED) SuccessGreen else BrandBlue,
                        trackColor = BrandBlueSoft
                    )
                }
            }

            // Unknown sources permission hint
            if (needsPermissionHint) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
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
                            text = "Please allow \"Install unknown apps\" for My truecamhd, then return and tap Install.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF92400E),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // Error feedback
            if (state == UpdateDownloadState.ERROR && !errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRedSoft,
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF991B1B))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Primary action button
            when (state) {
                UpdateDownloadState.IDLE, UpdateDownloadState.ERROR -> {
                    Button(
                        onClick = { startDownload() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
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
                            text = if (state == UpdateDownloadState.ERROR) "Retry Download" else "Download Update",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                UpdateDownloadState.DOWNLOADING -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = BrandBlueSoft,
                            disabledContentColor = BrandBlue
                        )
                    ) {
                        Text(
                            text = "Downloading... ${progress.percent}%",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = BrandBlue,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                UpdateDownloadState.DOWNLOADED -> {
                    Button(
                        onClick = { triggerInstall() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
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
                            text = "Install Now",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (state != UpdateDownloadState.DOWNLOADING) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Later",
                        style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary)
                    )
                }
            }
        }
    }
}
