package ir.co.azadi.clinet.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.formatTimestamp
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.update.GitHubReleaseClient
import ir.co.azadi.clinet.update.UpdateUiState

@Composable
fun AboutScreen(
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
    onOpenUpdateScreen: () -> Unit,
    onComposeReportEmail: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val yearsCount by animateIntAsState(
        targetValue = if (visible) 5 else 0,
        animationSpec = tween(durationMillis = 800),
        label = "years_count"
    )
    val commitmentCount by animateIntAsState(
        targetValue = if (visible) 100 else 0,
        animationSpec = tween(durationMillis = 900),
        label = "commit_count"
    )

    val infinite = rememberInfiniteTransition(label = "avatar_glow")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_rot"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Glassmorphism Card
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(300)) + slideInVertically { it / 8 }
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AzadiColors.SoftPurple.copy(alpha = 0.28f),
                containerColor = AzadiColors.GlassSurfaceStrong,
                padding = 20.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(98.dp)) {
                        Box(
                            modifier = Modifier
                                .size(94.dp)
                                .rotate(ringRotation)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            AzadiColors.PrimaryBlue,
                                            AzadiColors.SoftPurple,
                                            AzadiColors.SkyBlue,
                                            AzadiColors.PrimaryBlue
                                        )
                                    )
                                )
                        )
                        Surface(
                            modifier = Modifier.size(84.dp),
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(2.dp, Color.White)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AzadiColors.PastelBlue, AzadiColors.PastelPurple)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "تصویر پروفایل علی احمدی",
                                    tint = AzadiColors.PrimaryBlue,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "علی احمدی",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AzadiColors.TextPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "تأییدشده",
                            tint = AzadiColors.PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "ایده‌پرداز، برنامه‌نویس و طراح UI/UX",
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.PrimaryBlue,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "علاقه‌مند به حل مسائل واقعی با استفاده از فناوری و طراحی تجربه‌های دیجیتال کاربرپسند. هدف من ساخت محصولات ساده، سریع و مفید برای همه کاربران است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AzadiColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AboutStatBadge(
                            icon = Icons.Rounded.WorkspacePremium,
                            title = "+$yearsCount سال تجربه",
                            subtitle = "سابقه ساخت محصول",
                            modifier = Modifier.weight(1f)
                        )
                        AboutStatBadge(
                            icon = Icons.Rounded.Code,
                            title = "توسعه‌دهنده ارشد",
                            subtitle = "اندروید، ربات، وب و UI/UX",
                            modifier = Modifier.weight(1f)
                        )
                        AboutStatBadge(
                            icon = Icons.Rounded.Star,
                            title = "$commitmentCount٪ تعهد",
                            subtitle = "به کاربران عزیز",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // App Version, Build, Last Check, GitHub & Release Notes Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AzadiColors.PastelBlue,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = AzadiColors.PrimaryBlue)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "درباره برنامه AzadiClinet",
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                    Text(
                        text = "این برنامه با هدف ارائه اتصال امن، سریع و ساده طراحی شده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            AboutInfoLine("نام برنامه", "AzadiClinet")
            AboutInfoLine("نسخه نصب‌شده", updateState.installedVersionName)
            AboutInfoLine("شماره ساخت", updateState.installedVersionCode.toString())
            AboutInfoLine("تاریخ آخرین بررسی", formatTimestamp(updateState.lastCheckedMillis))
            AboutInfoLine(
                "آخرین نسخه شناخته‌شده",
                updateState.releaseInfo?.versionName ?: updateState.installedVersionName
            )

            updateState.releaseInfo?.body?.takeIf { it.isNotBlank() }?.let { notes ->
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "توضیحات آخرین نسخه (${updateState.releaseInfo.versionName})",
                            style = MaterialTheme.typography.labelLarge,
                            color = AzadiColors.TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextSecondary,
                            maxLines = 5
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onCheckUpdate()
                        onOpenUpdateScreen()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_check_update_button")
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("بررسی به‌روزرسانی")
                }
                OutlinedButton(
                    onClick = { onOpenUrl(GitHubReleaseClient.REPO_HTML_URL) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مخزن GitHub")
                }
            }
        }

        // Contact Section
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "راه‌های ارتباطی و پشتیبانی",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))

            ContactCardRow(
                icon = Icons.Rounded.Email,
                title = "ارسال گزارش با ایمیل",
                subtitle = "ahmadiapps@outlook.com (همراه با مشخصات دستگاه)",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onComposeReportEmail()
                }
            )
            ContactCardRow(
                icon = Icons.Rounded.SupportAgent,
                title = "پشتیبانی آنلاین",
                subtitle = "hajirobot.ir/ahmadiapps/ticket",
                onClick = onOpenSupport
            )
            ContactCardRow(
                icon = Icons.Rounded.Language,
                title = "وب‌سایت hajirobot.ir",
                subtitle = "https://hajirobot.ir",
                onClick = { onOpenUrl("https://hajirobot.ir") }
            )
            ContactCardRow(
                icon = Icons.Rounded.Language,
                title = "وب‌سایت r1s.ir",
                subtitle = "https://r1s.ir",
                onClick = { onOpenUrl("https://r1s.ir") }
            )
            ContactCardRow(
                icon = Icons.AutoMirrored.Rounded.Send,
                title = "تلگرام رسمی",
                subtitle = "https://t.me/al1ahmadi",
                onClick = { onOpenUrl("https://t.me/al1ahmadi") }
            )
        }

        // Footer Gradient Button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(AzadiColors.PrimaryBlue, AzadiColors.SoftPurple)
                        )
                    )
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "از همراهی و اعتماد شما سپاسگزاریم ✨",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AboutStatBadge(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = AzadiColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = AzadiColors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AboutInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = AzadiColors.TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AzadiColors.TextPrimary
        )
    }
}

@Composable
private fun ContactCardRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(AzadiColors.PrimaryBlue, AzadiColors.SoftPurple))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, color = AzadiColors.TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = AzadiColors.TextSecondary)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = AzadiColors.TextMuted
            )
        }
    }
}
