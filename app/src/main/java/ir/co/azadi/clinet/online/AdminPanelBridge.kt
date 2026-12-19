package ir.co.azadi.clinet.online

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Read-only bridge to the shared PHP 7.4 admin database.
 * The API key is supplied by the existing Online Configs settings screen.
 */
data class ManagedAppMessage(
    val id: String,
    val title: String,
    val body: String,
    val kind: String,
    val actionUrl: String
)

data class ManagedRepository(
    val id: Long,
    val name: String,
    val category: String,
    val format: String,
    val status: String,
    val importedCount: Int
)

data class ManagedConfig(
    val id: Long,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val uri: String,
    val category: String,
    val repository: String
)

data class AdminBootstrap(
    val maintenanceMode: Boolean,
    val telegramChannel: String
)

class AdminPanelBridge(
    private val endpoint: String,
    private val apiKey: String
) {
    private fun get(type: String, limit: Int = 100, offset: Int = 0): JSONObject {
        require(endpoint.startsWith("https://", ignoreCase = true)) { "Admin API must use HTTPS" }
        require(apiKey.length >= 32) { "Admin API key is not configured" }
        val separator = if (endpoint.contains("?")) "&" else "?"
        val url = URL(endpoint + separator + "type=" + type +
            if (type == "configs") "&limit=" + limit.coerceIn(1, 200) + "&offset=" + offset.coerceIn(0, 100000) else "")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-App-Key", apiKey)
            instanceFollowRedirects = false
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Admin API HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            require(body.length <= 1024 * 1024) { "Admin API response too large" }
            val json = JSONObject(body)
            if (!json.optBoolean("ok", false)) throw IllegalStateException("Admin API rejected request")
            return json
        } finally {
            connection.disconnect()
        }
    }

    fun messages(): List<ManagedAppMessage> {
        val items = get("messages").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val title = item.optString("title").trim()
                val body = item.optString("body").trim()
                if (id.isBlank() || title.isBlank() || body.isBlank()) continue
                add(ManagedAppMessage(id, title, body, item.optString("kind", "notice"), item.optString("action_url")))
            }
        }
    }

    fun repositories(): List<ManagedRepository> {
        val items = get("repositories").optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                add(ManagedRepository(
                    item.optLong("id"), item.optString("name"), item.optString("category", "عمومی"),
                    item.optString("format"), item.optString("last_status"),
                    item.optInt("imported_count")
                ))
            }
        }
    }

    fun configs(limit: Int = 100, offset: Int = 0): List<ManagedConfig> {
        val items = get("configs", limit, offset).optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val uri = item.optString("config_uri").trim()
                val protocol = item.optString("protocol").lowercase()
                if (uri.isBlank() || protocol !in setOf("vless", "vmess", "trojan", "ss", "ssr", "hysteria", "hysteria2", "wireguard")) continue
                add(ManagedConfig(
                    item.optLong("id"), item.optString("name"), protocol,
                    item.optString("server_host"), item.optInt("server_port"), uri,
                    item.optString("category", "عمومی"), item.optString("repository", "")
                ))
            }
        }
    }

    fun bootstrap(): AdminBootstrap {
        val settings = get("bootstrap").optJSONArray("settings") ?: JSONArray()
        var maintenance = false
        var channel = ""
        for (i in 0 until settings.length()) {
            val item = settings.optJSONObject(i) ?: continue
            when (item.optString("setting_key")) {
                "maintenance_mode" -> maintenance = item.optString("setting_value").equals("1", true) ||
                    item.optString("setting_value").equals("true", true) ||
                    item.optString("setting_value").equals("on", true)
                "telegram_channel" -> channel = item.optString("setting_value")
            }
        }
        return AdminBootstrap(maintenance, channel)
    }
}
