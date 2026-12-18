package ir.co.azadi.clinet.firefox

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Real Mozilla Remote Settings + Firefox Accounts OAuth PKCE + Guardian ProxyPass client
 * following the Arman VPN (github.com/armanlife/arman-vpn-client) open-source protocol.
 */
class FirefoxVpnClient(private val context: Context) {
    companion object {
        const val REPO_URL = "https://github.com/armanlife/arman-vpn-client"
        const val REMOTE_SETTINGS_URL =
            "https://firefox.settings.services.mozilla.com/v1/buckets/main/collections/vpn-serverlist/records"
        const val FXA_AUTHORIZE_URL = "https://accounts.firefox.com/authorization"
        const val FXA_OAUTH_TOKEN_URL = "https://oauth.accounts.firefox.com/v1/token"
        const val GUARDIAN_ENDPOINT = "https://vpn.mozilla.org"
        const val FIREFOX_CLIENT_ID = "5882386c6d801776"
        const val OAUTH_SCOPE = "profile https://identity.mozilla.com/apps/vpn"
        const val DEFAULT_REDIRECT_URI = "https://accounts.firefox.com/oauth/success/$FIREFOX_CLIENT_ID"
    }

    private val prefs = context.getSharedPreferences("azadi_firefox_vpn", Context.MODE_PRIVATE)

    fun loadSavedAccount(): ProxyPassAccountState {
        return ProxyPassAccountState(
            accessToken = prefs.getString("fxa_access_token", "").orEmpty(),
            proxyPassToken = prefs.getString("proxy_pass_jwt", "").orEmpty(),
            subject = prefs.getString("proxy_pass_sub", "").orEmpty(),
            expiresAtEpochSec = prefs.getLong("proxy_pass_exp", 0L),
            quotaMax = prefs.getString("quota_max", "").orEmpty(),
            quotaLeft = prefs.getString("quota_left", "").orEmpty()
        )
    }

    fun clearAccount() {
        prefs.edit()
            .remove("fxa_access_token")
            .remove("proxy_pass_jwt")
            .remove("proxy_pass_sub")
            .remove("proxy_pass_exp")
            .remove("quota_max")
            .remove("quota_left")
            .apply()
    }

    fun createPkceAuthorizeUrl(): String {
        val random = ByteArray(32)
        SecureRandom().nextBytes(random)
        val verifier = Base64.encodeToString(random, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val challengeBytes = MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(StandardCharsets.US_ASCII))
        val challenge = Base64.encodeToString(challengeBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val stateBytes = ByteArray(16)
        SecureRandom().nextBytes(stateBytes)
        val state = Base64.encodeToString(stateBytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        prefs.edit()
            .putString("pkce_verifier", verifier)
            .putString("pkce_state", state)
            .apply()

        return Uri.parse(FXA_AUTHORIZE_URL).buildUpon()
            .appendQueryParameter("client_id", FIREFOX_CLIENT_ID)
            .appendQueryParameter("scope", OAUTH_SCOPE)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("redirect_uri", DEFAULT_REDIRECT_URI)
            .build()
            .toString()
    }

    fun fetchMozillaServerList(): Result<List<MozillaVpnServer>> = runCatching {
        val raw = httpGet(REMOTE_SETTINGS_URL, emptyMap())
        parseServerListJson(raw)
    }

    fun pingServerMillis(server: MozillaVpnServer): Long? {
        return runCatching {
            val started = System.nanoTime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(server.hostname, server.port), 3200)
            }
            (System.nanoTime() - started) / 1_000_000L
        }.getOrNull()
    }

    /**
     * Accepts either:
     * 1) Full redirect URL containing `?code=...` (exchanges PKCE code at FxA OAuth endpoint then fetches Guardian ProxyPass)
     * 2) Direct ProxyPass JWT (`eyJ...`)
     * 3) FxA Access Token (fetches Guardian ProxyPass from vpn.mozilla.org/api/v1/fpn/token)
     */
    fun activateWithTokenOrRedirect(input: String): Result<ProxyPassAccountState> = runCatching {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("توکن یا لینک بازگشتی فایرفاکس خالی است")

        // Case 1: Redirect URL or code parameter
        if (trimmed.contains("code=") && (trimmed.startsWith("https://") || trimmed.startsWith("http://"))) {
            val uri = Uri.parse(trimmed)
            val code = uri.getQueryParameter("code")
                ?: throw IllegalArgumentException("کد OAuth در لینک پیدا نشد")
            val verifier = prefs.getString("pkce_verifier", "").orEmpty()
            if (verifier.isEmpty()) throw IllegalStateException("ابتدا صفحه ورود فایرفاکس را از دکمه باز کنید")

            val tokenReq = JSONObject()
                .put("client_id", FIREFOX_CLIENT_ID)
                .put("grant_type", "authorization_code")
                .put("code", code)
                .put("code_verifier", verifier)
                .toString()
            val oauthResp = JSONObject(httpPostJson(FXA_OAUTH_TOKEN_URL, tokenReq))
            val accessToken = oauthResp.optString("access_token")
            if (accessToken.isBlank()) throw IOException("توکن دسترسی از FxA دریافت نشد")
            return@runCatching fetchGuardianProxyPass(accessToken)
        }

        // Case 2: Raw ProxyPass JWT (has 3 JWT segments)
        val dotCount = trimmed.count { it == '.' }
        if (dotCount == 2 && trimmed.startsWith("eyJ")) {
            val claims = parseJwtClaims(trimmed)
            val state = ProxyPassAccountState(
                accessToken = prefs.getString("fxa_access_token", "").orEmpty(),
                proxyPassToken = trimmed,
                subject = claims.optString("sub", "Mozilla ProxyPass"),
                expiresAtEpochSec = claims.optLong("exp", 0L)
            )
            saveAccount(state)
            return@runCatching state
        }

        // Case 3: FxA OAuth Access Token
        fetchGuardianProxyPass(trimmed)
    }

    fun fetchGuardianProxyPass(fxaAccessToken: String): ProxyPassAccountState {
        val headers = mapOf(
            "Authorization" to "Bearer $fxaAccessToken",
            "Content-Type" to "application/json",
            "Cache-Control" to "max-age=0"
        )
        val conn = (URL("$GUARDIAN_ENDPOINT/api/v1/fpn/token").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { readLimited(it) }
                .orEmpty()
            if (code !in 200..299) {
                throw IOException("پاسخ Guardian ($code): ${body.take(180)}")
            }
            val json = JSONObject(body)
            val token = json.optString("token")
            if (token.isBlank()) throw IOException("توکن ProxyPass در پاسخ Guardian موجود نیست")
            val claims = parseJwtClaims(token)
            val quotaMax = conn.getHeaderField("X-Quota-Max").orEmpty()
            val quotaLeft = conn.getHeaderField("X-Quota-Left").orEmpty()
            val state = ProxyPassAccountState(
                accessToken = fxaAccessToken,
                proxyPassToken = token,
                subject = claims.optString("sub", "Firefox Account"),
                expiresAtEpochSec = claims.optLong("exp", 0L),
                quotaMax = quotaMax,
                quotaLeft = quotaLeft
            )
            saveAccount(state)
            return state
        } finally {
            conn.disconnect()
        }
    }

    private fun saveAccount(state: ProxyPassAccountState) {
        prefs.edit()
            .putString("fxa_access_token", state.accessToken)
            .putString("proxy_pass_jwt", state.proxyPassToken)
            .putString("proxy_pass_sub", state.subject)
            .putLong("proxy_pass_exp", state.expiresAtEpochSec)
            .putString("quota_max", state.quotaMax)
            .putString("quota_left", state.quotaLeft)
            .apply()
    }

    private fun httpGet(address: String, headers: Map<String, String>): String {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { readLimited(it) }
                .orEmpty()
            if (code !in 200..299) throw IOException("HTTP $code")
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(address: String, jsonBody: String): String {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0")
        }
        try {
            conn.outputStream.use { os ->
                os.write(jsonBody.toByteArray(StandardCharsets.UTF_8))
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.use { readLimited(it) }
                .orEmpty()
            if (code !in 200..299) throw IOException("FxA OAuth HTTP $code: ${body.take(180)}")
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun readLimited(input: java.io.InputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n == -1) break
            total += n
            if (total > 4 * 1024 * 1024) throw IOException("پاسخ بیش از حد بزرگ است")
            out.write(buf, 0, n)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    fun parseServerListJson(rawJson: String): List<MozillaVpnServer> {
        val root = JSONObject(rawJson)
        val data = root.optJSONArray("data") ?: return emptyList()
        val result = ArrayList<MozillaVpnServer>()
        val seen = HashSet<String>()

        for (i in 0 until data.length()) {
            val country = data.optJSONObject(i) ?: continue
            val countryName = country.optString("name", "").trim()
            val countryCode = country.optString("code", "").trim().uppercase()
            if (countryCode.isEmpty() || countryCode == "REC") continue

            val cities = country.optJSONArray("cities") ?: continue
            for (c in 0 until cities.length()) {
                val city = cities.optJSONObject(c) ?: continue
                val cityName = city.optString("name", "").trim()
                val servers = city.optJSONArray("servers") ?: continue
                for (s in 0 until servers.length()) {
                    val srv = servers.optJSONObject(s) ?: continue
                    if (srv.optBoolean("quarantined", false)) continue
                    val defaultPort = srv.optInt("port", 443).let { if (it > 0) it else 443 }
                    val rootHost = srv.optString("hostname", "").trim()
                    val protocols = srv.optJSONArray("protocols")

                    if (protocols != null && protocols.length() > 0) {
                        for (p in 0 until protocols.length()) {
                            val proto = protocols.optJSONObject(p) ?: continue
                            val host = proto.optString("host", rootHost).trim().ifEmpty { rootHost }
                            val port = proto.optInt("port", defaultPort).let { if (it > 0) it else defaultPort }
                            if (host.isNotEmpty() && seen.add("$host:$port")) {
                                result.add(
                                    MozillaVpnServer(
                                        countryName = countryName,
                                        countryCode = countryCode,
                                        cityName = cityName,
                                        hostname = host,
                                        port = port
                                    )
                                )
                            }
                        }
                    } else if (rootHost.isNotEmpty() && seen.add("$rootHost:$defaultPort")) {
                        result.add(
                            MozillaVpnServer(
                                countryName = countryName,
                                countryCode = countryCode,
                                cityName = cityName,
                                hostname = rootHost,
                                port = defaultPort
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    private fun parseJwtClaims(jwt: String): JSONObject {
        val parts = jwt.split('.')
        if (parts.size < 2) return JSONObject()
        val decoded = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return JSONObject(String(decoded, StandardCharsets.UTF_8))
    }
}
