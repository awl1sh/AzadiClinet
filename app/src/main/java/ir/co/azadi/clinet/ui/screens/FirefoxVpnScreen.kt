package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.firefox.FirefoxVpnClient
import ir.co.azadi.clinet.firefox.LocalProxyRuntimeStats
import ir.co.azadi.clinet.firefox.MozillaVpnServer
import ir.co.azadi.clinet.firefox.ProxyPassAccountState
import ir.co.azadi.clinet.firefox.UpstreamTransportMode
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors

data class FirefoxVpnUiState(
    val account: ProxyPassAccountState = ProxyPassAccountState(),
    val servers: List<MozillaVpnServer> = emptyList(),
    val selectedCountryCode: String = "",
    val selectedServer: MozillaVpnServer? = null,
    val transportMode: UpstreamTransportMode = UpstreamTransportMode.DIRECT_TLS_FRAGMENT,
    val localPort: Int = 10808,
    val dohUrl: String = "https://1.1.1.1/dns-query",
    val fragmentSize: Int = 40,
    val upstreamSocksHost: String = "",
    val upstreamSocksPort: Int = 1080,
    val upstreamSocksUser: String = "",
    val upstreamSocksPass: String = "",
    val isFetchingServers: Boolean = false,
    val isPingingServers: Boolean = false,
    val isAuthenticating: Boolean = false,
    val proxyStats: LocalProxyRuntimeStats = LocalProxyRuntimeStats(),
    val statusMessage: String = ""
)

@Composable
fun FirefoxVpnScreen(
    state: FirefoxVpnUiState,
    onOpenFxASignIn: () -> Unit,
    onSubmitTokenOrRedirect: (String) -> Unit,
    onClearAccount: () -> Unit,
    onFetchServers: () -> Unit,
    onSelectCountry: (String) -> Unit,
    onPingAndPickBest: () -> Unit,
    onSelectServer: (MozillaVpnServer) -> Unit,
    onUpdateProxyConfig: (
        mode: UpstreamTransportMode,
        port: Int,
        dohUrl: String,
        fragmentSize: Int,
        upstreamHost: String,
        upstreamPort: Int,
        upstreamUser: String,
        upstreamPass: String
    ) -> Unit,
    onStartLocalProxy: () -> Unit,
    onStopLocalProxy: () -> Unit,
    onConnectVpnThroughProxy: () -> Unit,
    onOpenRepoUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    var tokenInput by remember { mutableStateOf("") }
    var portText by remember(state.localPort) { mutableStateOf(state.localPort.toString()) }
    var fragmentText by remember(state.fragmentSize) { mutableStateOf(state.fragmentSize.toString()) }
    var dohInput by remember(state.dohUrl) { mutableStateOf(state.dohUrl) }
    var selectedMode by remember(state.transportMode) { mutableStateOf(state.transportMode) }
    var upHost by remember(state.upstreamSocksHost) { mutableStateOf(state.upstreamSocksHost) }
    var upPort by remember(state.upstreamSocksPort) { mutableStateOf(state.upstreamSocksPort.toString()) }
    var upUser by remember(state.upstreamSocksUser) { mutableStateOf(state.upstreamSocksUser) }
    var upPass by remember(state.upstreamSocksPass) { mutableStateOf(state.upstreamSocksPass) }

    val countries = remember(state.servers) {
        state.servers
            .groupBy { it.countryCode to it.countryName }
            .keys
            .sortedBy { it.second }
    }
    val visibleServers = remember(state.servers, state.selectedCountryCode) {
        if (state.selectedCountryCode.isBlank()) state.servers
        else state.servers.filter { it.countryCode.equals(state.selectedCountryCode, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview & Local Proxy Engine Control Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), containerColor = AzadiColors.GlassSurfaceStrong) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.firefoxTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = AzadiColors.TextPrimary
                        )
                        Text(
                            text = "تونل Fastly HTTPS موزیلا · فرگمنت TLS · DoH · پروکسی SOCKS5/HTTP محلی",
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextSecondary
                        )
                    }
                    IconButton(onClick = { onOpenRepoUrl(FirefoxVpnClient.REPO_URL) }) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "صفحه سورس گیت‌هاب", tint = AzadiColors.PrimaryBlue)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPill(
                        text = if (state.proxyStats.running) {
                            "پروکسی فعال: ${state.proxyStats.listenHost}:${state.proxyStats.listenPort}"
                        } else {
                            "پروکسی محلی خاموش"
                        },
                        background = if (state.proxyStats.running) AzadiColors.PastelEmerald else AzadiColors.PastelAmber,
                        foreground = if (state.proxyStats.running) AzadiColors.ConnectedEmerald else AzadiColors.WarningAmber,
                        icon = Icons.Rounded.Shield
                    )
                    GlassPill(
                        text = "اتصال فعال: ${state.proxyStats.activeConnections} · کل: ${state.proxyStats.totalConnections}",
                        background = AzadiColors.PastelBlue,
                        foreground = AzadiColors.PrimaryBlue
                    )
                    GlassPill(
                        text = "حجم عبوری: ${formatBytes(state.proxyStats.bytesRelayed)}",
                        background = AzadiColors.PastelPurple,
                        foreground = AzadiColors.SoftPurple
                    )
                }

                if (state.statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(state.statusMessage, style = MaterialTheme.typography.bodySmall, color = AzadiColors.TextSecondary)
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onUpdateProxyConfig(
                                selectedMode,
                                portText.toIntOrNull() ?: 10808,
                                dohInput,
                                fragmentText.toIntOrNull() ?: 40,
                                upHost,
                                upPort.toIntOrNull() ?: 1080,
                                upUser,
                                upPass
                            )
                            if (state.proxyStats.running) onStopLocalProxy() else onStartLocalProxy()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.proxyStats.running) AzadiColors.DangerRose else AzadiColors.PrimaryBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_local_proxy_button")
                    ) {
                        Icon(
                            imageVector = if (state.proxyStats.running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.proxyStats.running) "توقف پروکسی محلی" else "شروع پروکسی محلی")
                    }

                    OutlinedButton(
                        onClick = onConnectVpnThroughProxy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("connect_vpn_over_local_proxy_button")
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اتصال کل گوشی (VPN)")
                    }
                }

                if (state.proxyStats.running) {
                    Spacer(Modifier.height(8.dp))
                    val socksUrl = "socks5://127.0.0.1:${state.proxyStats.listenPort}"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AzadiColors.PastelBlue.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آدرس پروکسی تلگرام/مرورگر: $socksUrl",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { clipboard.setText(AnnotatedString(socksUrl)) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پروکسی", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Transport Mode, TLS Fragment, Upstream SOCKS5 & Encrypted DoH Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("حالت انتقال، فرگمنت TLS و DoH رمزگذاری‌شده", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UpstreamTransportMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.labelFa) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter(Char::isDigit) },
                        label = { Text("پورت محلی") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fragmentText,
                        onValueChange = { fragmentText = it.filter(Char::isDigit) },
                        label = { Text("اندازه فرگمنت (بایت)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dohInput,
                    onValueChange = { dohInput = it },
                    label = { Text("DNS رمزگذاری‌شده (DoH)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Cloudflare" to "https://1.1.1.1/dns-query",
                        "Google" to "https://dns.google/dns-query",
                        "Quad9" to "https://dns.quad9.net/dns-query",
                        "AdGuard" to "https://dns.adguard-dns.com/dns-query"
                    ).forEach { (label, url) ->
                        FilterChip(
                            selected = dohInput == url,
                            onClick = { dohInput = url },
                            label = { Text(label) }
                        )
                    }
                }

                if (selectedMode == UpstreamTransportMode.UPSTREAM_SOCKS5) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = upHost,
                            onValueChange = { upHost = it },
                            label = { Text("هاست SOCKS5 بالادستی") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = upPort,
                            onValueChange = { upPort = it.filter(Char::isDigit) },
                            label = { Text("پورت") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = upUser,
                            onValueChange = { upUser = it },
                            label = { Text("نام کاربری (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = upPass,
                            onValueChange = { upPass = it },
                            label = { Text("رمز عبور (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onUpdateProxyConfig(
                            selectedMode,
                            portText.toIntOrNull() ?: 10808,
                            dohInput,
                            fragmentText.toIntOrNull() ?: 40,
                            upHost,
                            upPort.toIntOrNull() ?: 1080,
                            upUser,
                            upPass
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ذخیره تنظیمات پروکسی و DoH")
                }
            }
        }

        // Firefox Account (FxA) & Guardian ProxyPass Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = AzadiColors.PrimaryBlue)
                        Text("حساب فایرفاکس و توکن Guardian ProxyPass", style = MaterialTheme.typography.titleMedium)
                    }
                    if (state.account.proxyPassToken.isNotBlank()) {
                        TextButton(onClick = onClearAccount) { Text("خروج") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                GlassPill(
                    text = if (state.account.hasValidProxyPass) {
                        "توکن ProxyPass فعال (${state.account.subject})"
                    } else {
                        "حساب فایرفاکس متصل نشده (برای Fastly HTTPS لازم است)"
                    },
                    background = if (state.account.hasValidProxyPass) AzadiColors.PastelEmerald else AzadiColors.PastelAmber,
                    foreground = if (state.account.hasValidProxyPass) AzadiColors.ConnectedEmerald else AzadiColors.WarningAmber
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenFxASignIn,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ورود Firefox OAuth")
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("لینک بازگشتی OAuth (?code=...)، Access Token یا ProxyPass JWT") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onSubmitTokenOrRedirect(tokenInput)
                        tokenInput = ""
                    },
                    enabled = !state.isAuthenticating && tokenInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isAuthenticating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("تأیید و دریافت ProxyPass از Guardian موزیلا")
                }
            }
        }

        // Mozilla Remote Settings Server List + Country Selector + Auto-Pick
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("سرورهای رسمی موزیلا (${state.servers.size})", style = MaterialTheme.typography.titleMedium)
                        state.selectedServer?.let { sel ->
                            Text(
                                text = "انتخاب‌شده: ${sel.countryName} (${sel.cityName}) · ${sel.hostname}:${sel.port}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AzadiColors.PrimaryBlue
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onFetchServers,
                        enabled = !state.isFetchingServers,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("دریافت لیست موزیلا")
                    }
                    OutlinedButton(
                        onClick = onPingAndPickBest,
                        enabled = !state.isPingingServers && state.servers.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.isPingingServers) "در حال پینگ…" else "انتخاب خودکار بهترین")
                    }
                }

                if (countries.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedCountryCode.isBlank(),
                            onClick = { onSelectCountry("") },
                            label = { Text(strings.allCountries) }
                        )
                        countries.forEach { (code, name) ->
                            FilterChip(
                                selected = state.selectedCountryCode.equals(code, ignoreCase = true),
                                onClick = {
                                    onSelectCountry(if (state.selectedCountryCode == code) "" else code)
                                },
                                label = { Text("$code · $name") }
                            )
                        }
                    }
                }
            }
        }

        items(visibleServers.take(80), key = { "${it.hostname}:${it.port}" }) { srv ->
            val selected = state.selectedServer?.hostname == srv.hostname && state.selectedServer.port == srv.port
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (selected) AzadiColors.PastelBlue.copy(alpha = 0.8f) else AzadiColors.GlassSurface,
                borderColor = if (selected) AzadiColors.PrimaryBlue else AzadiColors.GlassBorder,
                padding = 12.dp,
                onClick = { onSelectServer(srv) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${srv.countryName} · ${srv.cityName}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${srv.hostname}:${srv.port}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassPill(
                            text = srv.countryCode,
                            background = AzadiColors.PastelPurple,
                            foreground = AzadiColors.SoftPurple
                        )
                        srv.pingMs?.let { ms ->
                            GlassPill(
                                text = "$ms ms",
                                background = AzadiColors.PastelEmerald,
                                foreground = AzadiColors.ConnectedEmerald,
                                icon = Icons.Rounded.Speed
                            )
                        }
                    }
                }
            }
        }

        if (state.proxyStats.logs.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), padding = 12.dp) {
                    Text("گزارش لحظه‌ای پروکسی محلی", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    state.proxyStats.logs.takeLast(8).forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
