package ir.co.azadi.clinet.diagnostics

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import ir.co.azadi.clinet.AzadiVpn
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.UUID

data class DeviceAndNetworkScanResult(
    val appDeviceId: String = "",
    val deviceModel: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val supportedAbis: String = "",
    val connectionType: String = "",
    val vpnActive: Boolean = false,
    val localIp: String = "",
    val systemDnsServers: List<String> = emptyList(),
    val linkDownstreamKbps: Int = 0,
    val linkUpstreamKbps: Int = 0,
    val publicIp: String = "",
    val ispName: String = "",
    val countryName: String = "",
    val countryCode: String = "",
    val cityName: String = "",
    val dohReachable: Boolean = false,
    val dohLatencyMs: Long = -1L,
    val dohProviderUsed: String = "",
    val scannedAtMillis: Long = 0L,
    val scanError: String? = null
)

data class LiveSpeedTestResult(
    val isRunning: Boolean = false,
    val delayMs: Long = -1L,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val testedViaVpn: Boolean = false,
    val delayTargetUrl: String = "https://cp.cloudflare.com/generate_204",
    val downloadTargetUrl: String = "https://speed.cloudflare.com/__down?bytes=2000000",
    val errorMessage: String? = null,
    val measuredAtMillis: Long = 0L
)

data class TorStatusSnapshot(
    val torPortOpen: Boolean = false,
    val torSocksPort: Int = 9050,
    val activeTorMode: Boolean = false,
    val exitIp: String = "",
    val exitCountry: String = "",
    val latencyMs: Long = -1L,
    val checkedAtMillis: Long = 0L
)

class NetworkAndDeviceInspector(private val context: Context) {
    private val prefs = context.getSharedPreferences("azadi_device_meta", Context.MODE_PRIVATE)

    fun getOrCreateAppDeviceId(): String {
        val existing = prefs.getString("app_device_id", null)
        if (!existing.isNullOrBlank()) return existing
        val raw = UUID.randomUUID().toString().replace("-", "").uppercase()
        val formatted = "AZD-${raw.substring(0, 4)}-${raw.substring(4, 8)}-${raw.substring(8, 12)}"
        prefs.edit().putString("app_device_id", formatted).apply()
        return formatted
    }

    fun collectLocalDeviceSnapshot(): DeviceAndNetworkScanResult {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        val transportLabels = mutableListOf<String>()
        if (caps != null) {
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) transportLabels.add("VPN")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) transportLabels.add("Wi-Fi")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) transportLabels.add("داده موبایل")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) transportLabels.add("اترنت")
        }
        val connectionType = if (transportLabels.isEmpty()) "آفلاین / نامشخص" else transportLabels.joinToString(" + ")

        val systemDns = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        return DeviceAndNetworkScanResult(
            appDeviceId = getOrCreateAppDeviceId(),
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            manufacturer = Build.MANUFACTURER,
            androidVersion = Build.VERSION.RELEASE ?: "",
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS.joinToString(", "),
            connectionType = connectionType,
            vpnActive = AzadiVpn.running || (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true),
            localIp = readLocalIpv4Address(),
            systemDnsServers = systemDns,
            linkDownstreamKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
            linkUpstreamKbps = caps?.linkUpstreamBandwidthKbps ?: 0
        )
    }

    fun performFullLiveScan(
        dohUrl: String,
        connectionInfoUrl: String = "https://ipwho.is/"
    ): DeviceAndNetworkScanResult {
        val base = collectLocalDeviceSnapshot()
        var publicIp = ""
        var ispName = ""
        var countryName = ""
        var countryCode = ""
        var cityName = ""
        var errorMsg: String? = null

        val primaryGeoUrl = connectionInfoUrl.trim().takeIf { it.startsWith("https://") } ?: "https://ipwho.is/"
        try {
            val geoJson = JSONObject(fetchUrl(primaryGeoUrl, 7000))
            if (geoJson.optBoolean("success", true)) {
                publicIp = geoJson.optString("ip", geoJson.optString("query", ""))
                countryName = geoJson.optString("country", geoJson.optString("country_name", ""))
                countryCode = geoJson.optString("country_code", geoJson.optString("countryCode", ""))
                cityName = geoJson.optString("city", "")
                ispName = geoJson.optJSONObject("connection")?.optString("isp", "")
                    ?: geoJson.optString("isp", geoJson.optString("org", ""))
            }
        } catch (e: Exception) {
            errorMsg = e.message
        }

        if (publicIp.isBlank()) {
            try {
                val ipJson = JSONObject(fetchUrl("https://api.ipify.org?format=json", 6000))
                publicIp = ipJson.optString("ip", "")
                errorMsg = null
            } catch (e: Exception) {
                if (errorMsg == null) errorMsg = e.message
            }
        }

        val probeTarget = dohUrl.takeIf { it.startsWith("https://") } ?: "https://1.1.1.1/dns-query"
        val dohStart = System.nanoTime()
        var dohOk = false
        var dohMs = -1L
        try {
            val separator = if (probeTarget.contains("?")) "&" else "?"
            val queryUrl = "${probeTarget}${separator}name=example.com&type=A"
            val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("Accept", "application/dns-json")
            }
            try {
                val code = conn.responseCode
                if (code in 200..299) {
                    dohOk = true
                    dohMs = (System.nanoTime() - dohStart) / 1_000_000L
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            dohOk = false
        }

        return base.copy(
            publicIp = publicIp,
            ispName = ispName,
            countryName = countryName,
            countryCode = countryCode,
            cityName = cityName,
            dohReachable = dohOk,
            dohLatencyMs = dohMs,
            dohProviderUsed = probeTarget,
            scannedAtMillis = System.currentTimeMillis(),
            scanError = errorMsg
        )
    }

    fun probeTorStatus(activeConfig: String): TorStatusSnapshot {
        val started = System.nanoTime()
        val torReachable = runCatching {
            java.net.Socket().use { sock ->
                sock.connect(java.net.InetSocketAddress("127.0.0.1", 9050), 1200)
                true
            }
        }.getOrDefault(false)
        val latency = if (torReachable) ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L) else -1L
        val lower = activeConfig.trim().lowercase()
        val isTorMode = lower == "tor" || lower.contains("tor") || lower.startsWith("chain://")
        return TorStatusSnapshot(
            torPortOpen = torReachable,
            torSocksPort = 9050,
            activeTorMode = isTorMode && AzadiVpn.running,
            latencyMs = latency,
            checkedAtMillis = System.currentTimeMillis()
        )
    }

    fun measureLiveSpeedAndDelay(
        delayUrl: String = "https://cp.cloudflare.com/generate_204",
        downloadUrl: String = "https://speed.cloudflare.com/__down?bytes=2000000"
    ): LiveSpeedTestResult {
        val safeDelayUrl = delayUrl.trim().takeIf { it.startsWith("https://") } ?: "https://cp.cloudflare.com/generate_204"
        val safeDownloadUrl = downloadUrl.trim().takeIf { it.startsWith("https://") } ?: "https://speed.cloudflare.com/__down?bytes=2000000"

        var delayMs = -1L
        var downloadMbps = 0.0
        var uploadMbps = 0.0
        var errMsg: String? = null

        // 1. Real RTT Delay Probe
        try {
            val t0 = System.nanoTime()
            val conn = (URL(safeDelayUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AzadiVPN-SpeedTest/1.0")
            }
            try {
                conn.responseCode
                delayMs = ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            errMsg = e.message
        }

        // 2. Real Download Throughput Test
        try {
            val conn = (URL(safeDownloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 15000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AzadiVPN-SpeedTest/1.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val buf = ByteArray(16 * 1024)
                    var totalBytes = 0L
                    val started = System.nanoTime()
                    conn.inputStream.use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n == -1) break
                            totalBytes += n
                            val elapsedNs = System.nanoTime() - started
                            if (elapsedNs > 10_000_000_000L || totalBytes >= 8 * 1024 * 1024L) break
                        }
                    }
                    val elapsedSec = ((System.nanoTime() - started) / 1_000_000_000.0).coerceAtLeast(0.05)
                    downloadMbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            if (errMsg == null) errMsg = e.message
        }

        // 3. Real Upload Throughput Test
        try {
            val uploadPayload = ByteArray(512 * 1024) { 0x41 }
            val conn = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 12000
                requestMethod = "POST"
                doOutput = true
                setFixedLengthStreamingMode(uploadPayload.size)
                setRequestProperty("Content-Type", "application/octet-stream")
                setRequestProperty("User-Agent", "AzadiVPN-SpeedTest/1.0")
            }
            try {
                val started = System.nanoTime()
                conn.outputStream.use { out ->
                    out.write(uploadPayload)
                    out.flush()
                }
                conn.responseCode
                val elapsedSec = ((System.nanoTime() - started) / 1_000_000_000.0).coerceAtLeast(0.05)
                uploadMbps = (uploadPayload.size * 8.0) / (elapsedSec * 1_000_000.0)
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            // Keep measured delay and download if upload endpoint is blocked/unreachable
        }

        return LiveSpeedTestResult(
            isRunning = false,
            delayMs = delayMs,
            downloadMbps = downloadMbps,
            uploadMbps = uploadMbps,
            testedViaVpn = AzadiVpn.running,
            delayTargetUrl = safeDelayUrl,
            downloadTargetUrl = safeDownloadUrl,
            errorMessage = errMsg,
            measuredAtMillis = System.currentTimeMillis()
        )
    }

    private fun readLocalIpv4Address(): String {
        return runCatching {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in Collections.list(intf.inetAddresses)) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return@runCatching addr.hostAddress.orEmpty()
                    }
                }
            }
            ""
        }.getOrDefault("")
    }

    private fun fetchUrl(address: String, timeoutMs: Int): String {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AzadiVPN/0.1.6 Android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n == -1) break
                    total += n
                    if (total > 64 * 1024) break
                    out.write(buf, 0, n)
                }
                return out.toString(StandardCharsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }
}
