package ir.co.azadi.clinet.ui.screens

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
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ConfigCatalog
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.AzadiViewModel
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun AddConfigScreen(
    uiState: AzadiUiState,
    onSaveConfig: (String, String) -> Unit,
    onConnectConfig: (String) -> Unit,
    onAddSubscription: (String) -> Unit,
    onRemoveSubscription: (String) -> Unit,
    onOpenManualScreen: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var configInput by remember(uiState.currentConfig) { mutableStateOf(uiState.currentConfig) }
    var configName by remember { mutableStateOf("") }
    var subInput by remember { mutableStateOf("") }
    var showManualBuilder by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Manual Server Builder Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.PastelPurple.copy(alpha = 0.45f),
            borderColor = AzadiColors.SoftPurple.copy(alpha = 0.35f)
        ) {
            Text(
                text = strings.manualBuilderTitle,
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "صفحه اختصاصی ورود دستی پارامترهای VLESS، VMess، Trojan و Shadowsocks با اعتبارسنجی لحظه‌ای، cipherSuites و حالت غیررمزنگاری.",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenManualScreen,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.SoftPurple),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_manual_server_builder_button")
                ) {
                    Icon(Icons.Rounded.BuildCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ورود دستی سرور", maxLines = 1)
                }
                Button(
                    onClick = onOpenQrScanner,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_qr_scanner_button")
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اسکن کد QR", maxLines = 1)
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "افزودن و مدیریت کانفیگ",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "لینک‌های VLESS، VMess، Trojan، Shadowsocks، JSON کامل Xray یا عبارت tor / aether را وارد کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = configName,
                onValueChange = { configName = it },
                label = { Text("نام دلخواه (اختیاری)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AzadiColors.GlassSurfaceStrong,
                    unfocusedContainerColor = AzadiColors.GlassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = configInput,
                onValueChange = { configInput = it },
                label = { Text("متن کانفیگ یا JSON") },
                placeholder = { Text("vless://... یا vmess://... یا {\"outbounds\":...}") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AzadiColors.GlassSurfaceStrong,
                    unfocusedContainerColor = AzadiColors.GlassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("config_input_field")
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotEmpty()) configInput = pasted
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("چسباندن")
                }
                Button(
                    onClick = { onSaveConfig(configInput, configName) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_config_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.saveBtn)
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onConnectConfig(configInput) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.ConnectedEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("connect_custom_config_button")
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("اتصال مستقیم با این کانفیگ")
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مدیریت اشتراک‌های HTTPS",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = "${uiState.userSources.size} / 20",
                    background = AzadiColors.PastelBlue,
                    foreground = AzadiColors.PrimaryBlue
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "علاوه بر ${ConfigCatalog.DEFAULT_SOURCES.size} منبع پیش‌فرض (شامل WARP/Psiphon و مخازن بهینه)، می‌توانید تا ۲۰ لینک اشتراک HTTPS خود را اضافه کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = subInput,
                onValueChange = { subInput = it },
                label = { Text("نشانی اشتراک HTTPS") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AzadiColors.GlassSurfaceStrong,
                    unfocusedContainerColor = AzadiColors.GlassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onAddSubscription(subInput)
                        subInput = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن لینک اشتراک")
                }
                OutlinedButton(
                    onClick = { onOpenUrl(AzadiViewModel.SUB_GENERATOR_URL) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ژنراتور")
                }
            }

            if (uiState.userSources.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.userSources.forEach { source ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AzadiColors.GlassSurfaceStrong,
                            border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = source,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AzadiColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveSubscription(source) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف اشتراک",
                                        tint = AzadiColors.DangerRose
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showManualBuilder) {
        ManualServerBuilderDialog(
            onDismiss = { showManualBuilder = false },
            onBuiltLink = { link, remark, connectNow ->
                configInput = link
                configName = if (remark.isNotBlank()) "AzadiClinet • $remark" else ""
                onSaveConfig(link, configName)
                showManualBuilder = false
                if (connectNow) {
                    onConnectConfig(link)
                }
            }
        )
    }
}
