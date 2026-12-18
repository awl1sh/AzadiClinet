package ir.co.azadi.clinet.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.components.formatIsoDate
import ir.co.azadi.clinet.ui.components.formatTimestamp
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.update.InstallSource
import ir.co.azadi.clinet.update.InstallSourceDetector
import ir.co.azadi.clinet.update.UpdatePhase
import ir.co.azadi.clinet.update.UpdateUiState

@Composable
fun UpdateScreen(
    updateState: UpdateUiState,
    onCheckAgain: () -> Unit,
    onStartUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onOpenReleasePage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChangelogDialog by remember { mutableStateOf(false) }
    val release = updateState.releaseInfo

    val phasePill = when (updateState.phase) {
        UpdatePhase.UP_TO_DATE -> Triple("برنامه به‌روز است", AzadiColors.PastelEmerald, AzadiColors.ConnectedEmerald)
        UpdatePhase.UPDATE_AVAILABLE -> Triple(
            if (updateState.isMandatoryUpdate) "نسخه جدید (اجباری)" else "نسخه جدید موجود است",
            if (updateState.isMandatoryUpdate) AzadiColors.PastelRose else AzadiColors.PastelBlue,
            if (updateState.isMandatoryUpdate) AzadiColors.DangerRose else AzadiColors.PrimaryBlue
        )
        UpdatePhase.CHECKING -> Triple("در حال بررسی نسخه جدید", AzadiColors.PastelCyan, AzadiColors.SkyBlue)
        UpdatePhase.DOWNLOADING -> Triple("در حال دانلود", AzadiColors.PastelBlue, AzadiColors.PrimaryBlue)
        UpdatePhase.DOWNLOADED_VERIFYING -> Triple("در حال بررسی امنیتی", AzadiColors.PastelPurple, AzadiColors.SoftPurple)
        UpdatePhase.READY_TO_INSTALL -> Triple("دانلود تکمیل شد", AzadiColors.PastelEmerald, AzadiColors.ConnectedEmerald)
        UpdatePhase.INVALID_PACKAGE -> Triple("فایل دانلودشده نامعتبر است", AzadiColors.PastelRose, AzadiColors.DangerRose)
        UpdatePhase.INSTALL_PERMISSION_REQUIRED -> Triple("نصب نیازمند تأیید کاربر است", AzadiColors.PastelAmber, AzadiColors.WarningAmber)
        UpdatePhase.INSTALLING -> Triple("در حال نصب", AzadiColors.PastelBlue, AzadiColors.PrimaryBlue)
        UpdatePhase.OFFLINE -> Triple("اتصال اینترنت برقرار نیست", AzadiColors.PastelAmber, AzadiColors.WarningAmber)
        UpdatePhase.ERROR -> Triple("خطا در دریافت اطلاعات نسخه", AzadiColors.PastelRose, AzadiColors.DangerRose)
        UpdatePhase.IDLE -> Triple("آماده بررسی", AzadiColors.PastelBlue, AzadiColors.PrimaryBlue)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Status Summary Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "به‌روزرسانی AzadiClinet",
                    style = MaterialTheme.typography.titleLarge,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = phasePill.first,
                    background = phasePill.second,
                    foreground = phasePill.third,
                    icon = when (updateState.phase) {
                        UpdatePhase.UP_TO_DATE, UpdatePhase.READY_TO_INSTALL -> Icons.Rounded.CheckCircle
                        UpdatePhase.OFFLINE -> Icons.Rounded.WifiOff
                        UpdatePhase.INVALID_PACKAGE, UpdatePhase.ERROR -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.SystemUpdate
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = updateState.statusMessage,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = AzadiColors.TextPrimary
            )
            if (!updateState.errorDetail.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = updateState.errorDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (updateState.phase == UpdatePhase.OFFLINE) AzadiColors.WarningAmber else AzadiColors.DangerRose
                )
            }

            AnimatedVisibility(visible = updateState.phase == UpdatePhase.CHECKING) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AzadiColors.PrimaryBlue,
                        trackColor = AzadiColors.PastelBlue
                    )
                }
            }

            AnimatedVisibility(visible = updateState.phase == UpdatePhase.DOWNLOADING) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    LinearProgressIndicator(
                        progress = { updateState.downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = AzadiColors.PrimaryBlue,
                        trackColor = AzadiColors.PastelBlue
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = updateState.downloadStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextSecondary
                        )
                        val bytesSummary = if (updateState.totalBytes > 0L) {
                            "${formatBytes(updateState.downloadedBytes)} / ${formatBytes(updateState.totalBytes)}"
                        } else {
                            formatBytes(updateState.downloadedBytes)
                        }
                        Text(
                            text = bytesSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextPrimary
                        )
                    }
                    if (updateState.installSource != InstallSource.GOOGLE_PLAY) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onCancelDownload,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AzadiColors.DangerRose.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = AzadiColors.DangerRose)
                            Spacer(Modifier.width(6.dp))
                            Text("لغو دانلود", color = AzadiColors.DangerRose)
                        }
                    }
                }
            }
        }

        // Version & Release Details Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "مشخصات نسخه و انتشار",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))

            UpdateDetailRow("نسخه نصب‌شده", updateState.installedVersionName)
            UpdateDetailRow(
                "شماره ساخت",
                "${updateState.installedVersionCode}" +
                    (release?.versionCode?.let { "  (جدید: $it)" }
                        ?: updateState.playAvailableVersionCode?.let { "  (Play: $it)" }.orEmpty())
            )
            UpdateDetailRow(
                "آخرین نسخه منتشرشده",
                release?.versionName ?: updateState.playAvailableVersionCode?.let { "کد ساخت $it" } ?: "—"
            )
            UpdateDetailRow(
                "تاریخ انتشار",
                release?.publishedAt?.let { formatIsoDate(it) } ?: "—"
            )
            UpdateDetailRow(
                "منبع آپدیت",
                InstallSourceDetector.persianLabel(updateState.installSource)
            )
            UpdateDetailRow(
                "حجم فایل",
                if (release != null && release.apkSizeBytes > 0L) formatBytes(release.apkSizeBytes) else "—"
            )
            UpdateDetailRow(
                "وضعیت بررسی",
                phasePill.first
            )
            UpdateDetailRow(
                "وضعیت دانلود",
                updateState.downloadStatusText.ifBlank {
                    when (updateState.phase) {
                        UpdatePhase.READY_TO_INSTALL -> "تکمیل و تأیید شده"
                        UpdatePhase.INVALID_PACKAGE -> "فایل رد شد"
                        else -> "در انتظار دستور کاربر"
                    }
                }
            )
            UpdateDetailRow(
                "آخرین بررسی",
                formatTimestamp(updateState.lastCheckedMillis)
            )

            if (updateState.installSource == InstallSource.UNKNOWN) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AzadiColors.PastelAmber.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, AzadiColors.WarningAmber.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "منبع نصب این نسخه مشخص نیست. برنامه مسیر نصب را به اشتباه Google Play یا GitHub فرض نمی‌کند و می‌توانید از لینک معتبر صفحه Release استفاده کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Security Verification Card
        if (updateState.installSource != InstallSource.GOOGLE_PLAY &&
            (release?.expectedSha256 != null || updateState.verifiedSha256 != null)
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (updateState.verifiedApkPath != null) Icons.Rounded.VerifiedUser else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (updateState.phase == UpdatePhase.INVALID_PACKAGE) AzadiColors.DangerRose else AzadiColors.ConnectedEmerald
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "اعتبارسنجی امنیتی فایل APK",
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "بسته دانلودشده پیش از نصب از نظر شناسه بسته (ir.co.azadi.clinet)، افزایش versionCode، گواهی امضای دیجیتال و هش SHA-256 بررسی می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary
                )
                release?.expectedSha256?.let { sha ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "SHA-256 مرجع: ${sha.take(16)}…${sha.takeLast(12)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AzadiColors.TextMuted
                    )
                }
                updateState.verifiedSha256?.let { actual ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SHA-256 فایل: ${actual.take(16)}…${actual.takeLast(12)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (updateState.phase == UpdatePhase.INVALID_PACKAGE) AzadiColors.DangerRose else AzadiColors.ConnectedEmerald
                    )
                }
            }
        }

        // Changelog Preview Card
        if (release != null && release.body.isNotBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "توضیحات تغییرات نسخه ${release.versionName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = release.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary,
                    maxLines = 6
                )
            }
        }

        // Action Buttons Card (All 5 required buttons + permission flow)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (updateState.phase == UpdatePhase.INSTALL_PERMISSION_REQUIRED) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AzadiColors.PastelAmber.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, AzadiColors.WarningAmber.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "مجوز نصب از منابع ناشناس برای AzadiClinet فعال نیست. این مجوز فقط برای نصب بسته تأییدشدهٔ همین برنامه لازم است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AzadiColors.TextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onRequestInstallPermission,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.WarningAmber),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("فعال‌سازی مجوز نصب در تنظیمات")
                            }
                        }
                    }
                }

                // 1. بررسی مجدد
                OutlinedButton(
                    onClick = onCheckAgain,
                    enabled = updateState.phase != UpdatePhase.CHECKING && updateState.phase != UpdatePhase.DOWNLOADING,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recheck_update_button")
                ) {
                    if (updateState.phase == UpdatePhase.CHECKING) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("بررسی مجدد")
                }

                // 2. دریافت به‌روزرسانی
                if (updateState.hasUpdate &&
                    updateState.phase != UpdatePhase.DOWNLOADING &&
                    updateState.phase != UpdatePhase.READY_TO_INSTALL &&
                    updateState.installSource != InstallSource.UNKNOWN
                ) {
                    Button(
                        onClick = onStartUpdate,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_update_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("دریافت به‌روزرسانی")
                    }
                }

                // 3. نصب نسخه جدید
                if (updateState.phase == UpdatePhase.READY_TO_INSTALL || updateState.playDownloadedReadyToInstall) {
                    Button(
                        onClick = onInstallUpdate,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.ConnectedEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("install_update_button")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نصب نسخه جدید")
                    }
                }

                // 4. مشاهده تغییرات نسخه + 5. بازکردن صفحه Release
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showChangelogDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مشاهده تغییرات نسخه", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenReleasePage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("بازکردن صفحه Release", maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showChangelogDialog) {
        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            title = {
                Text(
                    text = release?.let { "تغییرات نسخه ${it.versionName}" } ?: "تغییرات نسخه",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = release?.body?.ifBlank { "توضیحاتی برای این انتشار ثبت نشده است." }
                            ?: "اطلاعاتی دریافت نشده است.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangelogDialog = false }) {
                    Text("بستن")
                }
            }
        )
    }
}

@Composable
private fun UpdateDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AzadiColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AzadiColors.TextPrimary
        )
    }
}
