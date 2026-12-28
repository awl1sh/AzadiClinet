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
    val logoScale = remember { Animatable(0.72f) }
    val contentAlpha = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "azadi_globe")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "globe_rotation"
    )
    val progress by infinite.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
        logoScale.animateTo(1.05f, tween(650, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(220))
        delay(1900L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFA9BBDD))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.39f)
            val radius = 108.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF424B5E), Color(0xFF090A0D), Color(0xFF030405)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.32f),
                    radius = radius * 1.65f
                ),
                radius = radius,
                center = center
            )
            for (latStep in -6..6) {
                val lat = latStep * (Math.PI / 14.0)
                for (lonStep in 0..34) {
                    val lon = lonStep * (Math.PI * 2.0 / 35.0) + orbitAngle * Math.PI / 180.0
                    val z = kotlin.math.cos(lat) * kotlin.math.cos(lon)
                    if (z > -0.18) {
                        val x = kotlin.math.cos(lat) * kotlin.math.sin(lon)
                        val y = kotlin.math.sin(lat)
                        val point = Offset(
                            center.x + (x * radius.toDouble() * 0.94).toFloat(),
                            center.y + (y * radius.toDouble() * 0.94).toFloat()
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = (0.25 + ((z + 1.0) * 0.34)).toFloat().coerceIn(0.2f, 0.92f)),
                            radius = (1.0 + ((z + 1.0) * 1.25)).toFloat().coerceIn(1f, 2.8f),
                            center = point
                        )
                    }
                }
            }
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = radius * 1.35f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, Color.White, Color(0xFF1E4F91), Color.Transparent)
                ),
                startAngle = orbitAngle,
                sweepAngle = 235f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 1.28f, center.y - radius * 1.28f),
                size = androidx.compose.ui.geometry.Size(radius * 2.56f, radius * 2.56f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha.value)
                .padding(horizontal = 24.dp)
                .padding(bottom = 78.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(logoScale.value)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF07080B)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "لوگوی AzadiClinet",
                    modifier = Modifier.size(92.dp)
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "در حال بررسی اتصال",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF080B13),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = "در حال بررسی مسیر شبکه و آماده‌سازی تونل امن…",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF394966),
                textAlign = TextAlign.Center
            )
        }

        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = Color(0xFF1B1C22),
            shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(9.dp)
                        .clip(CircleShape).background(Color(0xFF30323A))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(progress).height(9.dp)
                            .clip(CircleShape).background(Color(0xFFA9BBDD))
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${(progress * 100).toInt()}%", color = Color(0xFFA9BBDD), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("لطفاً صبر کنید…", color = Color.White.copy(alpha = 0.72f))
                }
            }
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
