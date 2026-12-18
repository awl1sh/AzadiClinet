package ir.co.azadi.clinet.firefox

enum class UpstreamTransportMode(val id: String, val labelFa: String, val labelEn: String) {
    MOZILLA_FASTLY("mozilla_fastly", "تونل موزیلا (Fastly HTTPS CONNECT)", "Mozilla Fastly HTTPS Tunnel"),
    DIRECT_TLS_FRAGMENT("tls_fragment", "مستقیم با فرگمنت TLS (دور زدن DPI)", "Direct + TLS Fragmentation"),
    UPSTREAM_SOCKS5("upstream_socks5", "رله پروکسی SOCKS5 بالادستی", "Upstream SOCKS5 Relay");

    companion object {
        fun fromId(id: String?): UpstreamTransportMode =
            entries.firstOrNull { it.id == id } ?: DIRECT_TLS_FRAGMENT
    }
}

data class MozillaVpnServer(
    val countryName: String,
    val countryCode: String,
    val cityName: String,
    val hostname: String,
    val port: Int,
    val pingMs: Long? = null
)

data class ProxyPassAccountState(
    val accessToken: String = "",
    val proxyPassToken: String = "",
    val subject: String = "",
    val expiresAtEpochSec: Long = 0L,
    val quotaMax: String = "",
    val quotaLeft: String = ""
) {
    val hasValidProxyPass: Boolean
        get() = proxyPassToken.isNotBlank() &&
            (expiresAtEpochSec == 0L || System.currentTimeMillis() / 1000L < expiresAtEpochSec - 30L)
}

data class LocalProxyRuntimeStats(
    val running: Boolean = false,
    val listenHost: String = "127.0.0.1",
    val listenPort: Int = 10808,
    val activeConnections: Int = 0,
    val totalConnections: Long = 0L,
    val bytesRelayed: Long = 0L,
    val mode: UpstreamTransportMode = UpstreamTransportMode.DIRECT_TLS_FRAGMENT,
    val activeServerLabel: String = "",
    val lastError: String? = null,
    val logs: List<String> = emptyList()
)
