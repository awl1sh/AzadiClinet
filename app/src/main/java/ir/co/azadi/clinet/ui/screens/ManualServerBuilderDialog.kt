package ir.co.azadi.clinet.ui.screens

import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import org.json.JSONObject
import java.nio.charset.StandardCharsets

@Composable
fun ManualServerBuilderDialog(
    onDismiss: () -> Unit,
    onBuiltLink: (link: String, remark: String, connectNow: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var protocol by remember { mutableStateOf("vless") }
    var remark by remember { mutableStateOf("AzadiClinet Custom") }
    var address by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("443") }
    var secretOrUuid by remember { mutableStateOf("") }
    var ssMethod by remember { mutableStateOf("aes-256-gcm") }
    var socksUser by remember { mutableStateOf("") }
    var network by remember { mutableStateOf("ws") }
    var security by remember { mutableStateOf("tls") }
    var sni by remember { mutableStateOf("") }
    var hostHeader by remember { mutableStateOf("") }
    var path by remember { mutableStateOf("/") }
    var fingerprint by remember { mutableStateOf("chrome") }
    var realityPublicKey by remember { mutableStateOf("") }
    var realityShortId by remember { mutableStateOf("") }
    var flow by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun buildConfigUri(): Result<String> = runCatching {
        val cleanAddr = address.trim()
        val cleanPort = port.trim().toIntOrNull()
        val cleanRemark = remark.trim().ifBlank { "AzadiClinet" }
        val encodedRemark = Uri.encode("AzadiClinet • $cleanRemark")
        if (cleanAddr.isEmpty()) throw IllegalArgumentException("آدرس سرور را وارد کنید")
        if (cleanPort == null || cleanPort !in 1..65535) throw IllegalArgumentException("شماره پورت نامعتبر است")

        when (protocol) {
            "vless", "trojan" -> {
                val credential = secretOrUuid.trim()
                if (credential.isEmpty()) {
                    throw IllegalArgumentException(
                        if (protocol == "vless") "شناسه UUID الزامی است" else "گذرواژه Trojan الزامی است"
                    )
                }
                val builder = Uri.Builder()
                    .scheme(protocol)
                    .encodedAuthority("${Uri.encode(credential)}@$cleanAddr:$cleanPort")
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
                if (security != "none" && fingerprint.isNotBlank()) {
                    builder.appendQueryParameter("fp", fingerprint.trim())
                }
                if (security == "reality") {
                    if (realityPublicKey.isBlank()) throw IllegalArgumentException("برای Reality کلید عمومی (pbk) لازم است")
                    builder.appendQueryParameter("pbk", realityPublicKey.trim())
                    if (realityShortId.isNotBlank()) builder.appendQueryParameter("sid", realityShortId.trim())
                }
                "${builder.build()}#$encodedRemark"
            }
            "vmess" -> {
                val uuid = secretOrUuid.trim()
                if (uuid.isEmpty()) throw IllegalArgumentException("شناسه UUID برای VMess الزامی است")
                val vmessJson = JSONObject()
                    .put("v", "2")
                    .put("ps", "AzadiClinet • $cleanRemark")
                    .put("add", cleanAddr)
                    .put("port", cleanPort)
                    .put("id", uuid)
                    .put("aid", 0)
                    .put("scy", "auto")
                    .put("net", network)
                    .put("tls", if (security == "tls") "tls" else "")
                    .put("sni", sni.trim())
                    .put("host", hostHeader.trim())
                    .put("path", path.trim())
                val b64 = Base64.encodeToString(
                    vmessJson.toString().toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP
                )
                "vmess://$b64"
            }
            "ss" -> {
                val password = secretOrUuid.trim()
                if (password.isEmpty()) throw IllegalArgumentException("گذرواژه Shadowsocks الزامی است")
                val userInfo = Base64.encodeToString(
                    "$ssMethod:$password".toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING
                )
                "ss://$userInfo@$cleanAddr:$cleanPort#$encodedRemark"
            }
            "socks5" -> {
                val pass = secretOrUuid.trim()
                val authPrefix = if (socksUser.isNotBlank()) {
                    "${Uri.encode(socksUser.trim())}:${Uri.encode(pass)}@"
                } else ""
                "socks5://$authPrefix$cleanAddr:$cleanPort#$encodedRemark"
            }
            else -> throw IllegalArgumentException("پروتکل پشتیبانی نمی‌شود")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.manualBuilderTitle) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("vless" to "VLESS", "vmess" to "VMess", "trojan" to "Trojan", "ss" to "Shadowsocks", "socks5" to "SOCKS5")
                        .forEach { (id, label) ->
                            FilterChip(
                                selected = protocol == id,
                                onClick = { protocol = id },
                                label = { Text(label) }
                            )
                        }
                }

                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = { Text("نام سرور (برچسب)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("آدرس / IP سرور") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit) },
                        label = { Text("پورت") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (protocol == "socks5") {
                    OutlinedTextField(
                        value = socksUser,
                        onValueChange = { socksUser = it },
                        label = { Text("نام کاربری SOCKS (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (protocol == "ss") {
                    OutlinedTextField(
                        value = ssMethod,
                        onValueChange = { ssMethod = it },
                        label = { Text("روش رمزنگاری (مثلاً aes-256-gcm یا chacha20-ietf-poly1305)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = secretOrUuid,
                    onValueChange = { secretOrUuid = it },
                    label = {
                        Text(
                            when (protocol) {
                                "vless", "vmess" -> "UUID کاربر"
                                "socks5" -> "گذرواژه (اختیاری)"
                                else -> "گذرواژه"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (protocol in setOf("vless", "vmess", "trojan")) {
                    Text("شبکه و امنیت", style = MaterialTheme.typography.labelMedium, color = AzadiColors.TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("tcp", "ws", "grpc", "xhttp", "httpupgrade").forEach { net ->
                            FilterChip(selected = network == net, onClick = { network = net }, label = { Text(net.uppercase()) })
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val secOptions = if (protocol == "vless") listOf("none", "tls", "reality") else listOf("none", "tls")
                        secOptions.forEach { sec ->
                            FilterChip(selected = security == sec, onClick = { security = sec }, label = { Text(sec.uppercase()) })
                        }
                    }

                    OutlinedTextField(
                        value = sni,
                        onValueChange = { sni = it },
                        label = { Text("SNI (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hostHeader,
                        onValueChange = { hostHeader = it },
                        label = { Text("Host Header") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = path,
                        onValueChange = { path = it },
                        label = { Text(if (network == "grpc") "ServiceName" else "Path") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (security != "none") {
                        OutlinedTextField(
                            value = fingerprint,
                            onValueChange = { fingerprint = it },
                            label = { Text("Fingerprint (chrome / firefox / ios)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (security == "reality") {
                        OutlinedTextField(
                            value = realityPublicKey,
                            onValueChange = { realityPublicKey = it },
                            label = { Text("Reality PublicKey (pbk)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = realityShortId,
                            onValueChange = { realityShortId = it },
                            label = { Text("Reality ShortId (sid)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (protocol == "vless") {
                        OutlinedTextField(
                            value = flow,
                            onValueChange = { flow = it },
                            label = { Text("Flow (مثال: xtls-rprx-vision)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = AzadiColors.DangerRose)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    buildConfigUri()
                        .onSuccess { link ->
                            errorMsg = null
                            onBuiltLink(link, remark.trim(), false)
                        }
                        .onFailure { errorMsg = it.message }
                }) { Text("ساخت و ذخیره") }

                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        buildConfigUri()
                            .onSuccess { link ->
                                errorMsg = null
                                onBuiltLink(link, remark.trim(), true)
                            }
                            .onFailure { errorMsg = it.message }
                    }
                ) { Text("ساخت و اتصال") }
            }
        }
    )
}
