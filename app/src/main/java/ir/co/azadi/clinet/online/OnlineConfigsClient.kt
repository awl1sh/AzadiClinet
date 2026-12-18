package ir.co.azadi.clinet.online

import android.content.Context
import android.net.Uri
import ir.co.azadi.clinet.Config
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

data class OnlineConfigItem(
    val id: Long,
    val rawConfig: String,
    val protocol: String,
    val name: String,
    val country: String,
    val host: String,
    val port: Int,
    val updatedAt: String,
    val approvedAt: String,
    val sourceName: String,
    val sourceIdentifier: String
) {
    val isCompatible: Boolean
        get() = runCatching { Config.build(rawConfig); true }.getOrDefault(false)
}

data class OnlineSourceItem(
    val id: Long,
    val name: String,
    val sourceType: String,
    val identifier: String,
    val approvedCount: Int
)

data class OnlineCategoryFacet(
    val key: String,
    val count: Int
)

data class OnlineSyncStatus(
    val workerEnabled: Boolean = true,
    val pollIntervalSeconds: Int = 120,
    val activeChannels: Int = 0,
    val approvedConfigs: Int = 0,
    val pendingConfigs: Int = 0,
    val lastSyncedAt: String = ""
)

data class OnlineCatalogPayload(
    val items: List<OnlineConfigItem>,
    val total: Int,
    val sources: List<OnlineSourceItem>,
    val protocols: List<OnlineCategoryFacet>,
    val countries: List<OnlineCategoryFacet>,
    val syncStatus: OnlineSyncStatus?,
    val fetchedAtMillis: Long,
    val fromCache: Boolean
)

class OnlineConfigsClient(private val context: Context) {
    private val apiPrefs = context.getSharedPreferences("azadi_online_api", Context.MODE_PRIVATE)
    private val cachePrefs = context.getSharedPreferences("azadi_online_cache", Context.MODE_PRIVATE)

    fun getServerUrl(): String = apiPrefs.getString("base_url", "").orEmpty()
    fun getApiKey(): String = apiPrefs.getString("api_key", "").orEmpty()

    fun saveConnectionSettings(baseUrl: String, apiKey: String): Result<String> {
        val normalized = normalizeBaseUrl(baseUrl) ?: return Result.failure(
            IllegalArgumentException("نشانی سرور نامعتبر است (برای سرور آنلاین از https:// استفاده کنید)")
        )
        apiPrefs.edit()
            .putString("base_url", normalized)
            .putString("api_key", apiKey.trim())
            .apply()
        return Result.success(normalized)
    }

    fun hideConfigLocally(id: Long) {
        val current = getRemovedIds().toMutableSet()
        current.add(id.toString())
        cachePrefs.edit().putStringSet("removed_ids", current).apply()
    }

    fun clearLocalHiddenConfigs() {
        cachePrefs.edit().remove("removed_ids").apply()
    }

    fun getRemovedIds(): Set<String> =
        HashSet(cachePrefs.getStringSet("removed_ids", emptySet()) ?: emptySet())

    fun loadCached(
        protocol: String = "",
        country: String = "",
        source: String = "",
        query: String = ""
    ): OnlineCatalogPayload? {
        val rawConfigs = cachePrefs.getString("configs_json", null) ?: return null
        val removed = getRemovedIds()
        val parsed = runCatching { parseConfigsResponse(rawConfigs) }.getOrNull() ?: return null
        val filtered = parsed.first.filter { item ->
            !removed.contains(item.id.toString()) &&
                (protocol.isBlank() || item.protocol.equals(protocol, ignoreCase = true)) &&
                (country.isBlank() || item.country.equals(country, ignoreCase = true)) &&
                (source.isBlank() || item.sourceIdentifier.equals(source, ignoreCase = true)) &&
                (query.isBlank() || item.name.contains(query, ignoreCase = true) ||
                    item.host.contains(query, ignoreCase = true) ||
                    item.protocol.contains(query, ignoreCase = true))
        }
        val sources = cachePrefs.getString("sources_json", null)
            ?.let { runCatching { parseSourcesResponse(it) }.getOrNull() } ?: emptyList()
        val categories = cachePrefs.getString("categories_json", null)
            ?.let { runCatching { parseCategoriesResponse(it) }.getOrNull() } ?: (emptyList<OnlineCategoryFacet>() to emptyList())
        val syncStatus = cachePrefs.getString("sync_status_json", null)
            ?.let { runCatching { parseSyncStatusResponse(it) }.getOrNull() }
        return OnlineCatalogPayload(
            items = filtered,
            total = filtered.size,
            sources = sources,
            protocols = categories.first,
            countries = categories.second,
            syncStatus = syncStatus,
            fetchedAtMillis = cachePrefs.getLong("last_fetch_ms", 0L),
            fromCache = true
        )
    }

    fun fetchOnline(
        protocol: String = "",
        country: String = "",
        source: String = "",
        query: String = "",
        limit: Int = 80
    ): OnlineCatalogPayload {
        val baseUrl = normalizeBaseUrl(getServerUrl())
            ?: throw IllegalStateException("نشانی سرور API آنلاین تنظیم نشده است")
        val apiKey = getApiKey()

        val uriBuilder = Uri.parse("$baseUrl/api/v1/configs").buildUpon()
            .appendQueryParameter("page", "1")
            .appendQueryParameter("limit", limit.coerceIn(1, 100).toString())
        if (protocol.isNotBlank()) uriBuilder.appendQueryParameter("protocol", protocol.trim())
        if (country.isNotBlank()) uriBuilder.appendQueryParameter("country", country.trim())
        if (source.isNotBlank()) uriBuilder.appendQueryParameter("source", source.trim())
        if (query.isNotBlank()) uriBuilder.appendQueryParameter("q", query.trim())

        val configsBody = httpRequest("GET", uriBuilder.build().toString(), apiKey)
        val (items, total) = parseConfigsResponse(configsBody)

        val sourcesBody = runCatching { httpRequest("GET", "$baseUrl/api/v1/sources", apiKey) }.getOrNull()
        val categoriesBody = runCatching { httpRequest("GET", "$baseUrl/api/v1/categories", apiKey) }.getOrNull()
        val statusBody = runCatching { httpRequest("GET", "$baseUrl/api/v1/sync/status", apiKey) }.getOrNull()

        val isUnfiltered = protocol.isBlank() && country.isBlank() && source.isBlank() && query.isBlank()
        val now = System.currentTimeMillis()
        cachePrefs.edit().apply {
            if (isUnfiltered) putString("configs_json", configsBody)
            if (sourcesBody != null) putString("sources_json", sourcesBody)
            if (categoriesBody != null) putString("categories_json", categoriesBody)
            if (statusBody != null) putString("sync_status_json", statusBody)
            putLong("last_fetch_ms", now)
            apply()
        }

        val removed = getRemovedIds()
        val visibleItems = items.filter { !removed.contains(it.id.toString()) }
        val sources = sourcesBody?.let { runCatching { parseSourcesResponse(it) }.getOrNull() } ?: emptyList()
        val categories = categoriesBody?.let { runCatching { parseCategoriesResponse(it) }.getOrNull() }
            ?: (emptyList<OnlineCategoryFacet>() to emptyList())
        val syncStatus = statusBody?.let { runCatching { parseSyncStatusResponse(it) }.getOrNull() }

        return OnlineCatalogPayload(
            items = visibleItems,
            total = total,
            sources = sources,
            protocols = categories.first,
            countries = categories.second,
            syncStatus = syncStatus,
            fetchedAtMillis = now,
            fromCache = false
        )
    }

    fun triggerServerSyncRefresh(): Result<String> {
        val baseUrl = normalizeBaseUrl(getServerUrl())
            ?: return Result.failure(IllegalStateException("نشانی سرور API آنلاین تنظیم نشده است"))
        return runCatching {
            val body = httpRequest("POST", "$baseUrl/api/v1/sync/refresh", getApiKey())
            val json = JSONObject(body)
            val queued = json.optBoolean("queued", false)
            if (queued) "درخواست همگام‌سازی فوری برای کارگر تلگرام ثبت شد"
            else "یک درخواست همگام‌سازی در صف وجود دارد"
        }
    }

    private fun httpRequest(method: String, targetUrl: String, apiKey: String): String {
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AzadiClient-OnlineConfigs/1.0")
            if (apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            if (method == "POST") {
                doOutput = true
                setFixedLengthStreamingMode(0)
            }
        }
        try {
            val code = conn.responseCode
            val stream: InputStream? = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { readLimited(it, 2 * 1024 * 1024) }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching { JSONObject(body).optString("error") }.getOrNull()
                throw IOException(if (!errMsg.isNullOrBlank()) "خطای سرور ($code): $errMsg" else "خطای HTTP $code")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    private fun readLimited(input: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buf)
            if (count == -1) break
            total += count
            if (total > maxBytes) throw IOException("حجم پاسخ سرور بیش از حد مجاز است")
            out.write(buf, 0, count)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    companion object {
        fun normalizeBaseUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return null
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            if (host.isEmpty()) return null
            val isLocalDev = host == "127.0.0.1" || host == "localhost" || host == "10.0.2.2"
            if (scheme != "https" && !(scheme == "http" && isLocalDev)) {
                return null
            }
            return trimmed
        }

        fun parseConfigsResponse(jsonText: String): Pair<List<OnlineConfigItem>, Int> {
            val root = JSONObject(jsonText)
            val total = root.optInt("total", 0)
            val arr = root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<OnlineConfigItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val raw = obj.optString("raw_config", "").trim()
                if (raw.isEmpty()) continue
                val rawTitle = obj.optString("name", "")
                    .replace(Regex("@[A-Za-z0-9_]+"), "")
                    .replace(Regex("https?://\\S+"), "")
                    .trim()
                val brandedName = when {
                    rawTitle.isBlank() -> ir.co.azadi.clinet.ConfigCatalog.displayName(raw)
                    rawTitle.startsWith("Azadi", ignoreCase = true) -> rawTitle
                    else -> "AzadiClinet • $rawTitle"
                }
                list.add(
                    OnlineConfigItem(
                        id = obj.optLong("id", 0L),
                        rawConfig = raw,
                        protocol = obj.optString("protocol", "").uppercase(),
                        name = brandedName,
                        country = obj.optString("country", "UNKNOWN").uppercase(),
                        host = obj.optString("host", ""),
                        port = obj.optInt("port", 0),
                        updatedAt = obj.optString("updated_at", ""),
                        approvedAt = obj.optString("approved_at", ""),
                        sourceName = obj.optString("source_name", ""),
                        sourceIdentifier = obj.optString("source_identifier", "")
                    )
                )
            }
            return list to total
        }

        fun parseSourcesResponse(jsonText: String): List<OnlineSourceItem> {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<OnlineSourceItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    OnlineSourceItem(
                        id = obj.optLong("id", 0L),
                        name = obj.optString("name", ""),
                        sourceType = obj.optString("source_type", ""),
                        identifier = obj.optString("identifier", ""),
                        approvedCount = obj.optInt("approved_count", 0)
                    )
                )
            }
            return list
        }

        fun parseCategoriesResponse(jsonText: String): Pair<List<OnlineCategoryFacet>, List<OnlineCategoryFacet>> {
            val root = JSONObject(jsonText)
            val protocolsArr = root.optJSONArray("protocols") ?: JSONArray()
            val countriesArr = root.optJSONArray("countries") ?: JSONArray()
            val protocols = ArrayList<OnlineCategoryFacet>(protocolsArr.length())
            for (i in 0 until protocolsArr.length()) {
                val o = protocolsArr.optJSONObject(i) ?: continue
                val key = o.optString("protocol", "").trim()
                if (key.isNotEmpty()) protocols.add(OnlineCategoryFacet(key.uppercase(), o.optInt("count", 0)))
            }
            val countries = ArrayList<OnlineCategoryFacet>(countriesArr.length())
            for (i in 0 until countriesArr.length()) {
                val o = countriesArr.optJSONObject(i) ?: continue
                val key = o.optString("country", "").trim()
                if (key.isNotEmpty()) countries.add(OnlineCategoryFacet(key.uppercase(), o.optInt("count", 0)))
            }
            return protocols to countries
        }

        fun parseSyncStatusResponse(jsonText: String): OnlineSyncStatus {
            val root = JSONObject(jsonText)
            val stats = root.optJSONObject("stats")
            return OnlineSyncStatus(
                workerEnabled = root.optBoolean("workerEnabled", true),
                pollIntervalSeconds = root.optInt("pollIntervalSeconds", 120),
                activeChannels = stats?.optInt("active_channels", 0) ?: 0,
                approvedConfigs = stats?.optInt("approved_configs", 0) ?: 0,
                pendingConfigs = stats?.optInt("pending_configs", 0) ?: 0,
                lastSyncedAt = stats?.optString("last_synced_at", "").orEmpty()
            )
        }
    }
}
