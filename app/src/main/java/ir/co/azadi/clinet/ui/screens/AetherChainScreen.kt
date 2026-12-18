package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ConfigCatalog
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.vpn.AetherConfig
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository

@Composable
fun AetherChainScreen(
    uiState: AzadiUiState,
    onSaveAether: (AetherConfig) -> Unit,
    onConnectAether: () -> Unit,
    onTestMasqueSnis: () -> Unit,
    onToggleUniversalTorChain: (Boolean) -> Unit,
    onSaveAndConnectChain: (hops: List<String>, name: String, connectNow: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val initial = uiState.vpnSettings.aether

    var sni by remember(initial.sni) { mutableStateOf(initial.sni) }
    var opener by remember(initial.http3Opener) { mutableStateOf(initial.http3Opener) }
    var dialMode by remember(initial.dialMode) { mutableStateOf(initial.dialMode) }
    var tlsFp by remember(initial.tlsFingerprint) { mutableStateOf(initial.tlsFingerprint) }
    var echEnabled by remember(initial.echEnabled) { mutableStateOf(initial.echEnabled) }
    var psiphonChaining by remember(initial.psiphonChaining) { mutableStateOf(initial.psiphonChaining) }
    var carrierOutput by remember(initial.carrierOutput) { mutableStateOf(initial.carrierOutput) }
    var exitHost by remember(initial.carrierExitHost) { mutableStateOf(initial.carrierExitHost) }
    var exitPort by remember(initial.carrierExitPort) { mutableStateOf(initial.carrierExitPort.toString()) }
    var exitUser by remember(initial.carrierExitUsername) { mutableStateOf(initial.carrierExitUsername) }
    var exitPass by remember(initial.carrierExitPassword) { mutableStateOf(initial.carrierExitPassword) }

    // Chain state
    var chainName by remember { mutableStateOf("AzadiVPN • زنجیر امن") }
    val selectedHops = remember(uiState.vpnSettings.activeChainHops) {
        mutableStateListOf<String>().apply {
            if (uiState.vpnSettings.activeChainHops.isNotEmpty()) {
                addAll(uiState.vpnSettings.activeChainHops)
            } else {
                add("aether")
                add("tor")
            }
        }
    }

    fun buildCurrentAether(): AetherConfig = AetherConfig(
        protocol = "masque",
        transport = "http3",
        sni = sni.trim().ifBlank { AetherConfig.DEFAULT_MASQUE_SNI },
        http3Opener = opener,
        tlsFingerprint = tlsFp,
        dialMode = dialMode,
        echEnabled = echEnabled,
        echDohUrl = uiState.vpnSettings.dohUrl,
        psiphonChaining = psiphonChaining,
        carrierOutput = carrierOutput,
        carrierExitHost = exitHost.trim(),
        carrierExitPort = exitPort.toIntOrNull()?.coerceIn(1, 65535) ?: 1080,
        carrierExitUsername = exitUser.trim(),
        carrierExitPassword = exitPass,
        warpSynced = true
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Aether v2.5.2 (MASQUE + HTTP/3 + STUN + www.aparat.ir) Editor Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.GlassSurfaceStrong,
            borderColor = AzadiColors.PrimaryBlue.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.aetherEditorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                    Text(
                        text = "پروتکل MASQUE · ترنسپورت HTTP/3 · آغازگر STUN · فینگرپرینت Chrome · هسته aether v2.5.2",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextSecondary
                    )
                }
                GlassPill(
                    text = "MASQUE H3",
                    background = AzadiColors.PastelBlue,
                    foreground = AzadiColors.PrimaryBlue,
                    icon = Icons.Rounded.Bolt
                )
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = sni,
                onValueChange = { sni = it },
                label = { Text("MASQUE SNI (پیش‌فرض: www.aparat.ir)") },
                supportingText = {
                    Text("SNIهای بازنشسته (cloudflare / chatgpt / chess) خودکار به www.aparat.ir منتقل و با WARP همگام می‌شوند.")
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("aether_sni_input")
            )

            Spacer(Modifier.height(8.dp))

            // Multi-SNI list for Hamrah-e-Aval (همراه اول)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SNIهای متعدد MASQUE (همراه اول / اپراتورها)",
                    style = MaterialTheme.typography.labelLarge,
                    color = AzadiColors.TextPrimary
                )
                OutlinedButton(
                    onClick = onTestMasqueSnis,
                    enabled = !uiState.isTestingMasqueSnis,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("test_mci_snis_button")
                ) {
                    if (uiState.isTestingMasqueSnis) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("تست SNIها")
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AetherConfig.MCI_MASQUE_SNIS.forEach { presetSni ->
                    val pingLabel = uiState.sniPingResults[presetSni]
                    FilterChip(
                        selected = sni.equals(presetSni, ignoreCase = true),
                        onClick = { sni = presetSni },
                        label = {
                            Text(if (pingLabel != null) "$presetSni ($pingLabel)" else presetSni)
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("آغازگر HTTP/3 (Opener)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AetherConfig.OPENER_OPTIONS.forEach { opt ->
                    FilterChip(
                        selected = opener == opt,
                        onClick = { opener = opt },
                        label = { Text(opt.uppercase()) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("پریست‌های dialMode (Aether 2.5.x)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AetherConfig.DIAL_MODES.forEach { mode ->
                    FilterChip(
                        selected = dialMode == mode,
                        onClick = { dialMode = mode },
                        label = { Text(mode) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("فینگرپرینت TLS", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VpnPreferencesRepository.AVAILABLE_FINGERPRINTS.forEach { fp ->
                    FilterChip(
                        selected = tlsFp == fp,
                        onClick = { tlsFp = fp },
                        label = { Text(fp) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ECH (رمزنگاری ClientHello)", style = MaterialTheme.typography.bodyMedium, color = AzadiColors.TextPrimary)
                Switch(checked = echEnabled, onCheckedChange = { echEnabled = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("زنجیره Psiphon روی Aether", style = MaterialTheme.typography.bodyMedium, color = AzadiColors.TextPrimary)
                Switch(checked = psiphonChaining, onCheckedChange = { psiphonChaining = it })
            }
        }

        // 2. Aether Carrier Output: Direct / Windscribe / Proton
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.PastelPurple.copy(alpha = 0.35f),
            borderColor = AzadiColors.SoftPurple.copy(alpha = 0.35f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = AzadiColors.SoftPurple)
                Text(
                    text = "حامل موتور Aether با خروجی Windscribe و Proton",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "ترافیک ابتدا از تونل Aether MASQUE عبور می‌کند و سپس از مسیر خروجی Windscribe یا Proton خارج می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "direct" to "خروجی مستقیم Aether",
                    "windscribe" to "خروجی Windscribe",
                    "proton" to "خروجی Proton"
                ).forEach { (id, title) ->
                    FilterChip(
                        selected = carrierOutput == id,
                        onClick = { carrierOutput = id },
                        label = { Text(title) },
                        modifier = Modifier.testTag("carrier_output_$id")
                    )
                }
            }

            if (carrierOutput != "direct") {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = exitHost,
                        onValueChange = { exitHost = it },
                        label = { Text("آدرس SOCKS خروجی ${carrierOutput.replaceFirstChar { it.uppercase() }}") },
                        placeholder = { Text("socks.windscribe.com یا IP") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = exitPort,
                        onValueChange = { exitPort = it.filter(Char::isDigit).take(5) },
                        label = { Text("پورت") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = exitUser,
                        onValueChange = { exitUser = it },
                        label = { Text("نام کاربری (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = exitPass,
                        onValueChange = { exitPass = it },
                        label = { Text("گذرواژه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveAether(buildCurrentAether()) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_aether_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ذخیره و همگام‌سازی WARP")
                }
                Button(
                    onClick = {
                        onSaveAether(buildCurrentAether())
                        onConnectAether()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.ConnectedEmerald),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("connect_aether_button")
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اتصال با Aether")
                }
            }
        }

        // 3. Universal Chain (زنجیر اتصال چندگانه) + Psiphon / Tor Chaining
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.PastelCyan.copy(alpha = 0.35f),
            borderColor = AzadiColors.SkyBlue.copy(alpha = 0.35f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = AzadiColors.SkyBlue)
                Text(
                    text = strings.chainBuilderTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "مسیرها را پشت سر هم زنجیر کنید (Hop 1 → Hop 2 → Exit) تا پایداری و عبور از فیلترینگ افزایش یابد.",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(18.dp))
                    Text("زنجیر سراسری Tor / Psiphon روی همه سرورها", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(
                    checked = uiState.vpnSettings.universalTorPsiphonChain,
                    onCheckedChange = onToggleUniversalTorChain
                )
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = chainName,
                onValueChange = { chainName = it },
                label = { Text("نام زنجیر") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            Text("گره‌های زنجیر به ترتیب عبور (${selectedHops.size} گره):", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                selectedHops.forEachIndexed { idx, hop ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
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
                                text = "${idx + 1}. ${ConfigCatalog.displayName(hop)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = AzadiColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { selectedHops.removeAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "حذف گره", tint = AzadiColors.DangerRose)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("افزودن گره به زنجیر:", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = { selectedHops.add("aether") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Aether MASQUE")
                }
                OutlinedButton(onClick = { selectedHops.add("tor") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Tor")
                }
                OutlinedButton(onClick = { selectedHops.add("psiphon") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Psiphon")
                }
                OutlinedButton(onClick = {
                    val port = uiState.firefoxState.localPort
                    selectedHops.add("socks5://127.0.0.1:$port#AzadiVPN-LocalProxy")
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Local Proxy")
                }
                if (uiState.currentConfig.isNotBlank() && !uiState.currentConfig.startsWith("chain://")) {
                    OutlinedButton(onClick = { selectedHops.add(uiState.currentConfig) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("سرور انتخاب‌شده")
                    }
                }
            }

            if (uiState.entries.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.entries.take(10).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AzadiColors.GlassSurface,
                            border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                            modifier = Modifier.clickable { selectedHops.add(entry.config) }
                        ) {
                            Text(
                                text = "+ ${entry.name.take(26)}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveAndConnectChain(selectedHops.toList(), chainName, false) },
                    enabled = selectedHops.size >= 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ذخیره زنجیر")
                }
                Button(
                    onClick = { onSaveAndConnectChain(selectedHops.toList(), chainName, true) },
                    enabled = selectedHops.size >= 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("connect_chain_button")
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اتصال زنجیره‌ای")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
