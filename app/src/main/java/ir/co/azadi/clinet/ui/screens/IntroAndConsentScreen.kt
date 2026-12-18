package ir.co.azadi.clinet.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import ir.co.azadi.clinet.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.AzadiViewModel
import ir.co.azadi.clinet.ui.components.GlassCanvasBackground
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import kotlinx.coroutines.delay

@Composable
fun CinematicEntranceOverlay(
    onFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.62f) }
    val contentAlpha = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "cinema_orbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit_angle"
    )

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        logoScale.animateTo(1.04f, tween(650, easing = FastOutSlowInEasing))
        logoScale.animateTo(1.0f, tween(250))
        delay(850L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEAF4FF),
                        Color(0xFFDCEBFF),
                        Color(0xFFF5FAFF)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x5538BDF8), Color(0x228B5CF6), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = center
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, Color(0xFF38BDF8), Color(0xFFA78BFA), Color.Transparent)
                ),
                startAngle = orbitAngle,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - 150.dp.toPx(), center.y - 150.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(300.dp.toPx(), 300.dp.toPx()),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .alpha(contentAlpha.value)
                .padding(horizontal = 28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFF0EA5E9))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "AzadiClient logo",
                    modifier = Modifier.size(104.dp)
                )
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = "AzadiClient · آزادی وی‌پی‌ان",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = AzadiColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "اتصال امن، سریع و آزاد",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.PrimaryBlue,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Xray v26.12.15 · Aether v2.5.2 · Tor · MASQUE HTTP/3",
                style = MaterialTheme.typography.bodyMedium,
                color = AzadiColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "برای ورود سریع لمس کنید",
                style = MaterialTheme.typography.labelSmall,
                color = AzadiColors.TextMuted
            )
        }
    }
}

@Composable
fun FirstLaunchConsentScreen(
    onAccept: () -> Unit,
    onOpenPrivacyUrl: (String) -> Unit
) {
    val strings = LocalAppStrings.current

    GlassCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AzadiColors.PrimaryBlue, AzadiColors.SoftPurple))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = strings.termsTitle,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = strings.termsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = AzadiColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.termsSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AzadiColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 18.dp) {
                PolicyBullet(
                    icon = Icons.Rounded.Lock,
                    title = "سرویس VPN محلی و رمزنگاری‌شده",
                    body = "تونل VPN از سرویس استاندارد Android VpnService استفاده می‌کند و صرفاً با درخواست صریح شما فعال می‌شود."
                )
                Spacer(Modifier.height(12.dp))
                PolicyBullet(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "شفافیت کامل در نمایش مشخصات و IP/DNS",
                    body = "اطلاعات مدل دستگاه، نوع اتصال، DNS فعال و IP عمومی (فقط هنگام زدن دکمه اسکن) صرفاً روی دستگاه به خود شما نمایش داده می‌شود تا عدم نشت ترافیک و سلامت اتصال را بررسی کنید."
                )
                Spacer(Modifier.height(12.dp))
                PolicyBullet(
                    icon = Icons.Rounded.CheckCircle,
                    title = "قوانین استفاده و مسئولیت کاربر",
                    body = "مسئولیت استفاده قانونی از سرورها، اشتراک‌ها و پروکسی محلی بر عهده کاربر است و هیچ تاریخچه مرورگری در سرور ذخیره نمی‌شود."
                )
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = { onOpenPrivacyUrl(AzadiViewModel.PRIVACY_URL) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("مطالعه متن کامل قوانین (hajirobot.ir/terms)")
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onAccept,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("accept_terms_first_launch_button")
            ) {
                Text(strings.termsAcceptBtn, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PolicyBullet(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = CircleShape,
            color = AzadiColors.PastelBlue,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = AzadiColors.TextPrimary)
            Spacer(Modifier.height(2.dp))
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = AzadiColors.TextSecondary)
        }
    }
}
