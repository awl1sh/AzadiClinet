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

    fun performFullLiveScan(dohUrl: String): DeviceAndNetworkScanResult {
        val base = collectLocalDeviceSnapshot()
        var publicIp = ""
        var ispName = ""
        var countryName = ""
        var countryCode = ""
        var cityName = ""
        var errorMsg: String? = null

        // Real IP & Geo lookup (try ipwho.is then fallback to api.ipify.org)
        try {
            val geoJson = JSONObject(fetchUrl("https://ipwho.is/", 7000))
            if (geoJson.optBoolean("success", true)) {
                publicIp = geoJson.optString("ip", "")
                countryName = geoJson.optString("country", "")
                countryCode = geoJson.optString("country_code", "")
                cityName = geoJson.optString("city", "")
                ispName = geoJson.optJSONObject("connection")?.optString("isp", "").orEmpty()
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

        // Real Encrypted DNS (DoH) reachability & resolution probe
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
            setRequestProperty("User-Agent", "AzadiClient/0.1.6 Android")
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
