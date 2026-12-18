package ir.co.azadi.clinet.ui.screens

import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.Config
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

data class ManualConfigValidationResult(
    val isValid: Boolean,
    val addressError: String? = null,
    val portError: String? = null,
    val credentialError: String? = null,
    val methodError: String? = null,
    val realityError: String? = null,
    val generatedUri: String = ""
)

object ManualConfigValidator {
    private val hostRegex = Regex("^[A-Za-z0-9._:\\[\\]-]{1,253}$")
    private val ssMethods = setOf(
        "aes-256-gcm",
        "aes-128-gcm",
        "chacha20-ietf-poly1305",
        "xchacha20-ietf-poly1305",
        "2022-blake3-aes-128-gcm",
        "2022-blake3-aes-256-gcm",
        "2022-blake3-chacha20-poly1305",
        "none",
        "plain"
    )

    fun validateAndBuild(
        protocol: String,
        remark: String,
        address: String,
        portText: String,
        credential: String,
        ssMethod: String,
        socksUser: String,
        network: String,
        security: String,
        sni: String,
        hostHeader: String,
        path: String,
        fingerprint: String,
        cipherSuites: String,
        echEnabled: Boolean,
        realityPublicKey: String,
        realityShortId: String,
        flow: String
    ): ManualConfigValidationResult {
        val cleanAddr = address.trim()
        val addrErr = when {
            cleanAddr.isEmpty() -> "آدرس یا IP سرور الزامی است"
            cleanAddr.contains(' ') || !hostRegex.matches(cleanAddr) -> "فرمت نشانی سرور نامعتبر است"
            else -> null
        }

        val cleanPort = portText.trim().toIntOrNull()
        val portErr = when {
            portText.trim().isEmpty() -> "پورت الزامی است"
            cleanPort == null || cleanPort !in 1..65535 -> "پورت باید بین ۱ تا ۶۵۵۳۵ باشد"
            else -> null
        }

        val cleanCred = credential.trim()
        val credErr = when (protocol) {
            "vless", "vmess" -> when {
                cleanCred.isEmpty() -> "شناسه UUID الزامی است"
                cleanCred.length < 8 -> "UUID معتبر وارد کنید"
                else -> null
            }
            "trojan", "ss" -> if (cleanCred.isEmpty()) "گذرواژه الزامی است" else null
            else -> null
        }

        val cleanMethod = ssMethod.trim().lowercase()
        val methodErr = if (protocol == "ss" && cleanMethod !in ssMethods && cleanMethod.isEmpty()) {
            "روش رمزنگاری Shadowsocks الزامی است"
        } else null

        val realityErr = if (protocol == "vless" && security == "reality" && realityPublicKey.trim().length < 16) {
            "برای Reality کلید عمومی (pbk) معتبر لازم است"
        } else null

        if (addrErr != null || portErr != null || credErr != null || methodErr != null || realityErr != null) {
            return ManualConfigValidationResult(
                isValid = false,
                addressError = addrErr,
                portError = portErr,
                credentialError = credErr,
                methodError = methodErr,
                realityError = realityErr
            )
        }

        val cleanRemark = remark.trim().ifBlank { "Custom ${protocol.uppercase()}" }
        val brandedRemark = if (cleanRemark.startsWith("Azadi", ignoreCase = true)) cleanRemark else "AzadiVPN • $cleanRemark"
        val encodedRemark = Uri.encode(brandedRemark)

        val uri = when (protocol) {
            "vless", "trojan" -> {
                val builder = Uri.Builder()
                    .scheme(protocol)
                    .encodedAuthority("${Uri.encode(cleanCred)}@$cleanAddr:$cleanPort")
                    .appendQueryParameter("type", network)
                    .appendQueryParameter("security", security)
                if (protocol == "vless") {
                    builder.appendQueryParameter("encryption", "none")
                    if (flow.isNotBlank()) builder.appendQueryParameter("flow", flow.trim())
                }
                if (sni.isNotBlank()) builder.appendQueryParameter("sni", sni.trim())
                if (hostHeader.isNotBlank()) builder.appendQueryParameter("host", hostHeader.trim())
                if (network == "grpc") {
                    if (path.isNotBlank()) builder.appendQueryParameter("serviceName", path.trim())
                } else if (path.isNotBlank()) {
                    builder.appendQueryParameter("path", path.trim())
                }
                if (security != "none") {
                    if (fingerprint.isNotBlank()) builder.appendQueryParameter("fp", fingerprint.trim())
                    if (cipherSuites.isNotBlank()) builder.appendQueryParameter("cipherSuites", cipherSuites.trim())
                    if (echEnabled) builder.appendQueryParameter("ech", "auto")
                }
                if (security == "reality") {
                    builder.appendQueryParameter("pbk", realityPublicKey.trim())
                    if (realityShortId.isNotBlank()) builder.appendQueryParameter("sid", realityShortId.trim())
                }
                "${builder.build()}#$encodedRemark"
            }
            "vmess" -> {
                val vmessJson = JSONObject()
                    .put("v", "2")
                    .put("ps", brandedRemark)
                    .put("add", cleanAddr)
                    .put("port", cleanPort)
                    .put("id", cleanCred)
                    .put("aid", 0)
                    .put("scy", "auto")
                    .put("net", network)
                    .put("tls", if (security == "tls") "tls" else "")
                    .put("sni", sni.trim())
                    .put("host", hostHeader.trim())
                    .put("path", path.trim())
                if (security == "tls") {
                    if (fingerprint.isNotBlank()) vmessJson.put("fp", fingerprint.trim())
                    if (cipherSuites.isNotBlank()) vmessJson.put("cipherSuites", cipherSuites.trim())
                    if (echEnabled) vmessJson.put("ech", "auto")
                }
                val b64 = Base64.encodeToString(
                    vmessJson.toString().toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP
                )
                "vmess://$b64"
            }
            "ss" -> {
                val userInfo = Base64.encodeToString(
                    "${ssMethod.trim()}:$cleanCred".toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING
                )
                "ss://$userInfo@$cleanAddr:$cleanPort#$encodedRemark"
            }
            "socks5" -> {
                val authPrefix = if (socksUser.isNotBlank()) {
                    "${Uri.encode(socksUser.trim())}:${Uri.encode(cleanCred)}@"
                } else ""
                "socks5://$authPrefix$cleanAddr:$cleanPort#$encodedRemark"
            }
            else -> ""
        }

        val engineValidated = runCatching { Config.build(uri) }.isSuccess
        return ManualConfigValidationResult(
            isValid = engineValidated && uri.isNotBlank(),
            generatedUri = uri
        )
    }
}

@Composable
fun ManualConfigScreen(
    uiState: AzadiUiState,
    onSaveConfig: (raw: String, name: String) -> Unit,
    onConnectConfig: (raw: String) -> Unit,
    onCopyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    var protocol by remember { mutableStateOf("vless") }
    var remark by remember { mutableStateOf("سرور اختصاصی") }
    var address by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("443") }
    var credential by remember { mutableStateOf("") }
    var ssMethod by remember { mutableStateOf("aes-256-gcm") }
    var socksUser by remember { mutableStateOf("") }
    var network by remember { mutableStateOf("ws") }
    var security by remember { mutableStateOf("tls") }
    var sni by remember { mutableStateOf("") }
    var hostHeader by remember { mutableStateOf("") }
    var path by remember { mutableStateOf("/") }
    var fingerprint by remember(uiState.vpnSettings.defaultTlsFingerprint) {
        mutableStateOf(uiState.vpnSettings.defaultTlsFingerprint.ifBlank { "chrome" })
    }
    var cipherSuites by remember(uiState.vpnSettings.cipherSuites) {
        mutableStateOf(uiState.vpnSettings.cipherSuites)
    }
    var echEnabled by remember(uiState.vpnSettings.aether.echEnabled) {
        mutableStateOf(uiState.vpnSettings.aether.echEnabled)
    }
    var realityPublicKey by remember { mutableStateOf("") }
    var realityShortId by remember { mutableStateOf("") }
    var flow by remember { mutableStateOf("") }

    val validation = remember(
        protocol, remark, address, port, credential, ssMethod, socksUser,
        network, security, sni, hostHeader, path, fingerprint, cipherSuites,
        echEnabled, realityPublicKey, realityShortId, flow
    ) {
        ManualConfigValidator.validateAndBuild(
            protocol, remark, address, port, credential, ssMethod, socksUser,
            network, security, sni, hostHeader, path, fingerprint, cipherSuites,
            echEnabled, realityPublicKey, realityShortId, flow
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Validation Status
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.GlassSurfaceStrong
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.manualBuilderTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                    Text(
                        text = "ورود مستقیم پارامترهای VLESS، VMess، Trojan و Shadowsocks با اعتبارسنجی لحظه‌ای",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextSecondary
                    )
                }
                GlassPill(
                    text = if (validation.isValid) "آماده اتصال" else "ناقص",
                    background = if (validation.isValid) AzadiColors.PastelEmerald else AzadiColors.PastelAmber,
                    foreground = if (validation.isValid) AzadiColors.ConnectedEmerald else AzadiColors.WarningAmber,
                    icon = if (validation.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "vless" to "VLESS",
                    "vmess" to "VMess",
                    "trojan" to "Trojan",
                    "ss" to "Shadowsocks",
                    "socks5" to "SOCKS5"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = protocol == id,
                        onClick = {
                            protocol = id
                            if (id == "trojan" && security == "reality") security = "tls"
                            if (id == "vmess" && security == "reality") security = "tls"
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("manual_protocol_$id")
                    )
                }
            }
        }

        // Core Server Endpoint & Auth Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "مشخصات سرور و احراز هویت",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("نام نمایشی سرور (Remark)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AzadiColors.GlassSurfaceStrong,
                    unfocusedContainerColor = AzadiColors.GlassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("آدرس / IP / دامنه") },
                    placeholder = { Text("cdn.example.com") },
                    isError = address.isNotEmpty() && validation.addressError != null,
                    supportingText = validation.addressError?.takeIf { address.isNotEmpty() }?.let { err ->
                        { Text(err) }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(2f)
                        .testTag("manual_address_input")
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter(Char::isDigit).take(5) },
                    label = { Text("پورت") },
                    isError = validation.portError != null,
                    supportingText = validation.portError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_port_input")
                )
            }

            if (protocol == "socks5") {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = socksUser,
                    onValueChange = { socksUser = it },
                    label = { Text("نام کاربری SOCKS5 (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (protocol == "ss") {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "روش رمزنگاری Shadowsocks",
                    style = MaterialTheme.typography.labelMedium,
                    color = AzadiColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "aes-256-gcm",
                        "aes-128-gcm",
                        "chacha20-ietf-poly1305",
                        "2022-blake3-aes-128-gcm",
                        "2022-blake3-aes-256-gcm"
                    ).forEach { m ->
                        FilterChip(
                            selected = ssMethod == m,
                            onClick = { ssMethod = m },
                            label = { Text(m) }
                        )
                    }
                }
                OutlinedTextField(
                    value = ssMethod,
                    onValueChange = { ssMethod = it },
                    label = { Text("نام الگوریتم رمزنگاری") },
                    isError = validation.methodError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = credential,
                    onValueChange = { credential = it },
                    label = {
                        Text(
                            when (protocol) {
                                "vless", "vmess" -> "شناسه UUID"
                                "socks5" -> "گذرواژه (اختیاری)"
                                else -> "گذرواژه / کلید"
                            }
                        )
                    },
                    isError = credential.isNotEmpty() && validation.credentialError != null,
                    supportingText = validation.credentialError?.takeIf { credential.isNotEmpty() }?.let { err ->
                        { Text(err) }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_credential_input")
                )
                if (protocol == "vless" || protocol == "vmess") {
                    OutlinedButton(
                        onClick = { credential = UUID.randomUUID().toString() },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("UUID")
                    }
                }
            }
        }

        // Transport, Unencrypted Public Toggle, Security, cipherSuites & Fingerprints
        if (protocol in setOf("vless", "vmess", "trojan")) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = AzadiColors.PrimaryBlue)
                    Text(
                        text = "انتقال، امنیت، cipherSuites و فینگرپرینت",
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(8.dp))

                Text("نوع انتقال (Network)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("tcp", "ws", "grpc", "xhttp", "httpupgrade").forEach { net ->
                        FilterChip(
                            selected = network == net,
                            onClick = { network = net },
                            label = { Text(net.uppercase()) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text("امنیت (Security)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val secOptions = if (protocol == "vless") listOf("none", "tls", "reality") else listOf("none", "tls")
                    secOptions.forEach { sec ->
                        FilterChip(
                            selected = security == sec,
                            onClick = { security = sec },
                            label = {
                                Text(if (sec == "none") "NONE (بدون رمزنگاری)" else sec.uppercase())
                            },
                            modifier = Modifier.testTag("manual_security_$sec")
                        )
                    }
                }

                if (security == "none" && (protocol == "vless" || protocol == "trojan")) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AzadiColors.PastelCyan,
                        border = BorderStroke(1.dp, AzadiColors.SkyBlue.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = AzadiColors.SkyBlue, modifier = Modifier.size(18.dp))
                            Text(
                                text = "حالت غیررمزنگاری‌شده برای آدرس‌های عمومی در هسته Xray v26.12.15 فعال است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AzadiColors.TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sni,
                    onValueChange = { sni = it },
                    label = { Text("SNI (پیش‌فرض سیستم یا www.aparat.ir)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hostHeader,
                    onValueChange = { hostHeader = it },
                    label = { Text("Host Header") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = { Text(if (network == "grpc") "gRPC ServiceName" else "Path") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (security != "none") {
                    Spacer(Modifier.height(10.dp))
                    Text("اثر انگشت TLS (Fingerprint)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VpnPreferencesRepository.AVAILABLE_FINGERPRINTS.forEach { fp ->
                            FilterChip(
                                selected = fingerprint.equals(fp, ignoreCase = true),
                                onClick = { fingerprint = fp },
                                label = { Text(if (fp == "unsafe") "unsafe (ناامن/عبوری)" else fp) },
                                modifier = Modifier.testTag("manual_fp_$fp")
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text("مجموعه رمزنگاری (cipherSuites)", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VpnPreferencesRepository.AVAILABLE_CIPHER_SUITES.forEach { (suite, title) ->
                            FilterChip(
                                selected = cipherSuites == suite,
                                onClick = { cipherSuites = suite },
                                label = { Text(title) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cipherSuites,
                        onValueChange = { cipherSuites = it },
                        label = { Text("cipherSuites سفارشی (اختیاری)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(18.dp))
                            Text("فعال‌سازی ECH (Encrypted Client Hello)", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = echEnabled, onCheckedChange = { echEnabled = it })
                    }
                }

                if (security == "reality") {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = realityPublicKey,
                        onValueChange = { realityPublicKey = it },
                        label = { Text("Reality PublicKey (pbk)") },
                        isError = validation.realityError != null,
                        supportingText = validation.realityError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = realityShortId,
                        onValueChange = { realityShortId = it },
                        label = { Text("Reality ShortId (sid)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (protocol == "vless") {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = flow,
                        onValueChange = { flow = it },
                        label = { Text("Flow (مثال: xtls-rprx-vision)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Live Share Link Output & Actions
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "خروجی لینک اشتراک (Share Link)",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AzadiColors.GlassSurfaceStrong,
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
            ) {
                Text(
                    text = if (validation.isValid) validation.generatedUri else "اطلاعات ضروری را تکمیل کنید تا لینک معتبر ساخته شود…",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (validation.isValid) AzadiColors.TextPrimary else AzadiColors.TextMuted,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (validation.isValid) {
                            clipboard.setText(AnnotatedString(validation.generatedUri))
                            onCopyMessage("لینک کانفیگ در کلیپ‌بورد کپی شد")
                        }
                    },
                    enabled = validation.isValid,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("کپی لینک")
                }

                Button(
                    onClick = {
                        if (validation.isValid) {
                            onSaveConfig(validation.generatedUri, remark.trim())
                        }
                    },
                    enabled = validation.isValid,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_save_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.saveBtn)
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (validation.isValid) {
                        onSaveConfig(validation.generatedUri, remark.trim())
                        onConnectConfig(validation.generatedUri)
                    }
                },
                enabled = validation.isValid,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.ConnectedEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_connect_button")
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ذخیره و اتصال مستقیم")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
