package ir.co.azadi.clinet.online

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import ir.co.azadi.clinet.Config
import ir.co.azadi.clinet.ConfigCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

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
    val sourceIdentifier: String,
    val contentHash: String = "",
    val categoryName: String = ""
) {
    val isCompatible: Boolean
        get() = runCatching { Config.build(rawConfig); true }.getOrDefault(false)
}

data class OnlineSourceItem(
    val id: Long,
    val name: String,
    val sourceType: String,
    val identifier: String,
    val approvedCount: Int,
    val lastCheckedAt: String = "",
    val lastError: String = ""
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
    val totalConfigs: Int = 0,
    val pendingConfigs: Int = 0,
    val lastSyncedAt: String = "",
    val workerStatus: String = "",
    val workerMessage: String = ""
)

data class OnlineCatalogPayload(
    val items: List<OnlineConfigItem>,
    val total: Int,
    val sources: List<OnlineSourceItem>,
    val protocols: List<OnlineCategoryFacet>,
    val countries: List<OnlineCategoryFacet>,
    val syncStatus: OnlineSyncStatus?,
    val fetchedAtMillis: Long,
    val fromCache: Boolean,
    val lastSinceId: Long = 0L,
    val lastHttpStatus: Int = 200,
    val incrementalAdded: Int = 0
)

class OnlineApiException(
    val httpCode: Int,
    override val message: String
) : IOException(message)

class OnlineConfigsClient(private val context: Context) {
    private val apiPrefs = context.getSharedPreferences("azadi_online_api", Context.MODE_PRIVATE)
    private val cachePrefs = context.getSharedPreferences("azadi_online_cache", Context.MODE_PRIVATE)

    fun getServerUrl(): String {
        val saved = apiPrefs.getString("base_url", "").orEmpty().trim()
        return saved.ifBlank { DEFAULT_PANEL_API_BASE_URL }
    }

    fun getApiKey(): String {
        val encrypted = apiPrefs.getString("api_key_enc", null)
        if (!encrypted.isNullOrBlank()) {
            val decrypted = decryptToken(encrypted)
            if (decrypted != null) return decrypted
        }
        return apiPrefs.getString("api_key", "").orEmpty()
    }

    fun saveConnectionSettings(baseUrl: String, apiKey: String): Result<String> {
        val normalized = normalizeBaseUrl(baseUrl) ?: return Result.failure(
            IllegalArgumentException("نشانی سرور نامعتبر است (از https:// استفاده کنید)")
        )
        val trimmedKey = apiKey.trim()
        val editor = apiPrefs.edit().putString("base_url", normalized)
        if (trimmedKey.isEmpty()) {
            editor.remove("api_key_enc").remove("api_key")
        } else {
            val encrypted = encryptToken(trimmedKey)
            if (encrypted != null) {
                editor.putString("api_key_enc", encrypted).remove("api_key")
            } else {
                // Fallback only if AndroidKeyStore is unavailable (e.g., Robolectric JVM test)
                editor.putString("api_key", trimmedKey)
            }
        }
        editor.apply()
        return Result.success(normalized)
    }

    fun getLastSinceId(): Long = cachePrefs.getLong("last_since_id", 0L)

    fun resetIncrementalCursor() {
        cachePrefs.edit().putLong("last_since_id", 0L).apply()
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
        val filtered = filterAndDeduplicate(
            items = parsed.items,
            removedIds = removed,
            protocol = protocol,
            country = country,
            source = source,
            query = query
        )
        val sources = cachePrefs.getString("sources_json", null)
            ?.let { runCatching { parseSourcesResponse(it) }.getOrNull() } ?: emptyList()
        val syncStatus = cachePrefs.getString("sync_status_json", null)
            ?.let { runCatching { parseSyncStatusResponse(it) }.getOrNull() }
        val (protoFacets, countryFacets) = buildFacets(filtered)
        return OnlineCatalogPayload(
            items = filtered,
            total = filtered.size,
            sources = sources,
            protocols = protoFacets,
            countries = countryFacets,
            syncStatus = syncStatus,
            fetchedAtMillis = cachePrefs.getLong("last_fetch_ms", 0L),
            fromCache = true,
            lastSinceId = cachePrefs.getLong("last_since_id", 0L),
            lastHttpStatus = cachePrefs.getInt("last_http_status", 0)
        )
    }

    fun fetchOnline(
        protocol: String = "",
        country: String = "",
        source: String = "",
        query: String = "",
        limit: Int = 85,
        incremental: Boolean = false
    ): OnlineCatalogPayload {
        val baseUrl = normalizeBaseUrl(getServerUrl())
            ?: throw IllegalStateException("نشانی سرور API آنلاین تنظیم نشده است")
        val apiKey = getApiKey()
        if (isAdminPanelBridgeBaseUrl(baseUrl)) {
            return fetchAdminPanelCatalog(
                baseUrl = baseUrl,
                apiKey = apiKey,
                protocol = protocol,
                country = country,
                source = source,
                query = query,
                incremental = incremental
            )
        }
        val isPhpPanel = isPhpPanelBaseUrl(baseUrl)
        val safeLimit = limit.coerceIn(1, 100)
        val isUnfiltered = protocol.isBlank() && country.isBlank() && source.isBlank() && query.isBlank()
        val previousSinceId = if (incremental && isUnfiltered) getLastSinceId() else 0L

        val collectedItems = ArrayList<OnlineConfigItem>()
        var reportedTotal = 0
        var page = 1
        var maxPages = 10

        while (page <= maxPages) {
            val targetUrl = if (isPhpPanel) {
                val builder = Uri.parse(buildPhpEndpointUrl(baseUrl, "configs.php")).buildUpon()
                    .appendQueryParameter("limit", safeLimit.toString())
                    .appendQueryParameter("page", page.toString())
                if (previousSinceId > 0L) {
                    builder.appendQueryParameter("since_id", previousSinceId.toString())
                }
                if (protocol.isNotBlank()) {
                    builder.appendQueryParameter("protocol", protocol.trim().lowercase())
                }
                if (source.isNotBlank()) {
                    builder.appendQueryParameter("source", source.trim())
                }
                if (query.isNotBlank()) {
                    builder.appendQueryParameter("q", query.trim())
                }
                builder.build().toString()
            } else {
                val builder = Uri.parse("$baseUrl/api/v1/configs").buildUpon()
                    .appendQueryParameter("page", page.toString())
                    .appendQueryParameter("limit", safeLimit.toString())
                if (previousSinceId > 0L) builder.appendQueryParameter("since_id", previousSinceId.toString())
                if (protocol.isNotBlank()) builder.appendQueryParameter("protocol", protocol.trim())
                if (country.isNotBlank()) builder.appendQueryParameter("country", country.trim())
                if (source.isNotBlank()) builder.appendQueryParameter("source", source.trim())
                if (query.isNotBlank()) builder.appendQueryParameter("q", query.trim())
                builder.build().toString()
            }

            val pageBody = httpRequest("GET", targetUrl, apiKey, isPhpPanel)
            val parsed = parseConfigsResponse(pageBody)
            if (page == 1) {
                reportedTotal = parsed.total
                maxPages = if (reportedTotal > 0) {
                    ((reportedTotal + safeLimit - 1) / safeLimit).coerceIn(1, 10)
                } else {
                    1
                }
            }
            if (parsed.items.isEmpty()) break
            collectedItems.addAll(parsed.items)
            if (parsed.rawRowCount < safeLimit || collectedItems.size >= reportedTotal) break
            page++
        }

        val statusUrl = if (isPhpPanel) buildPhpEndpointUrl(baseUrl, "status.php") else "$baseUrl/api/v1/sync/status"
        val sourcesUrl = if (isPhpPanel) buildPhpEndpointUrl(baseUrl, "sources.php") else "$baseUrl/api/v1/sources"

        val statusBody = runCatching { httpRequest("GET", statusUrl, apiKey, isPhpPanel) }.getOrNull()
        val sourcesBody = runCatching { httpRequest("GET", sourcesUrl, apiKey, isPhpPanel) }.getOrNull()

        val existingCached = if (previousSinceId > 0L && isUnfiltered) {
            cachePrefs.getString("configs_json", null)
                ?.let { runCatching { parseConfigsResponse(it).items }.getOrNull() }
                ?: emptyList()
        } else {
            emptyList()
        }

        val mergedItems = deduplicateItems(collectedItems + existingCached)
        val incrementalNewCount = if (previousSinceId > 0L) collectedItems.size else mergedItems.size
        val highestId = mergedItems.maxOfOrNull { it.id } ?: previousSinceId
        val now = System.currentTimeMillis()

        cachePrefs.edit().apply {
            if (isUnfiltered) {
                putString("configs_json", serializeItemsToCacheJson(mergedItems))
                putLong("last_since_id", highestId)
            }
            if (sourcesBody != null) putString("sources_json", sourcesBody)
            if (statusBody != null) putString("sync_status_json", statusBody)
            putLong("last_fetch_ms", now)
            putInt("last_http_status", 200)
            apply()
        }

        val removed = getRemovedIds()
        val visibleItems = filterAndDeduplicate(
            items = mergedItems,
            removedIds = removed,
            protocol = protocol,
            country = country,
            source = source,
            query = query
        )
        val sources = sourcesBody?.let { runCatching { parseSourcesResponse(it) }.getOrNull() } ?: emptyList()
        val syncStatus = statusBody?.let { runCatching { parseSyncStatusResponse(it) }.getOrNull() }
        val (protoFacets, countryFacets) = buildFacets(visibleItems)

        return OnlineCatalogPayload(
            items = visibleItems,
            total = maxOf(reportedTotal, visibleItems.size),
            sources = sources,
            protocols = protoFacets,
            countries = countryFacets,
            syncStatus = syncStatus,
            fetchedAtMillis = now,
            fromCache = false,
            lastSinceId = highestId,
            lastHttpStatus = 200,
            incrementalAdded = incrementalNewCount
        )
    }


    /**
     * Reads the PHP 7.4 admin-panel API and converts its approved records into
     * the same catalog model used by the existing server UI. Pagination is
     * bounded, malformed links are skipped, and only Config.build()-valid
     * entries reach the active catalog.
     */
    private fun fetchAdminPanelCatalog(
        baseUrl: String,
        apiKey: String,
        protocol: String,
        country: String,
        source: String,
        query: String,
        incremental: Boolean
    ): OnlineCatalogPayload {
        val bridge = AdminPanelBridge(baseUrl, apiKey)
        val managedConfigs = ArrayList<ManagedConfig>()
        var offset = 0
        while (offset < 4000) {
            val page = bridge.configs(limit = 200, offset = offset)
            managedConfigs.addAll(page)
            if (page.size < 200) break
            offset += 200
        }

        val now = System.currentTimeMillis()
        val mapped = managedConfigs.mapNotNull { item ->
            val raw = item.uri.trim()
            if (raw.isBlank() || runCatching { Config.build(raw) }.isFailure) return@mapNotNull null
            val detectedProtocol = raw.substringBefore("://", item.protocol).uppercase()
            val safeName = ConfigCatalog.sanitizeBrandTerms(item.name.trim())
            val displayName = when {
                safeName.isBlank() -> ConfigCatalog.displayName(raw)
                safeName.startsWith("Azadi", ignoreCase = true) -> safeName
                else -> "AzadiClient • $safeName"
            }
            OnlineConfigItem(
                id = item.id,
                rawConfig = raw,
                protocol = detectedProtocol,
                name = displayName,
                country = ConfigCatalog.detectCountryCode(displayName, raw).uppercase(),
                host = item.host,
                port = item.port,
                updatedAt = "",
                approvedAt = "",
                sourceName = item.repository.ifBlank { "پنل مدیریت" },
                sourceIdentifier = item.repository.ifBlank { "admin-panel" },
                contentHash = sha256Hex(raw),
                categoryName = item.category
            )
        }
        // Keep the legacy AzadiVPN API active as a second catalog provider.
        // Failures from either provider are isolated so one unavailable service
        // does not prevent the other source from populating the server list.
        val legacyBase = "https://hajirobot.ir/azadivpn"
        val legacyItems = ArrayList<OnlineConfigItem>()
        val legacySources = ArrayList<OnlineSourceItem>()
        runCatching {
            val legacyLimit = 100
            var page = 1
            var pages = 1
            while (page <= pages.coerceAtMost(10)) {
                val url = Uri.parse("${legacyBase}/public/api/v1/configs.php").buildUpon()
                    .appendQueryParameter("page", page.toString())
                    .appendQueryParameter("limit", legacyLimit.toString())
                    .apply {
                        if (protocol.isNotBlank()) appendQueryParameter("protocol", protocol.trim())
                        if (country.isNotBlank()) appendQueryParameter("country", country.trim())
                        if (source.isNotBlank()) appendQueryParameter("source", source.trim())
                        if (query.isNotBlank()) appendQueryParameter("q", query.trim())
                    }.build().toString()
                val parsed = parseConfigsResponse(httpRequest("GET", url, apiKey, true))
                if (page == 1) pages = if (parsed.total > 0) {
                    ((parsed.total + legacyLimit - 1) / legacyLimit).coerceIn(1, 10)
                } else 1
                legacyItems.addAll(parsed.items)
                if (parsed.rawRowCount < legacyLimit || legacyItems.size >= parsed.total) break
                page++
            }
        }
        runCatching {
            val body = httpRequest("GET", "$legacyBase/public/api/v1/sources.php", apiKey, true)
            legacySources.addAll(parseSourcesResponse(body))
        }

        val merged = deduplicateItems(mapped + legacyItems)
        val visible = filterAndDeduplicate(
            items = merged,
            removedIds = getRemovedIds(),
            protocol = protocol,
            country = country,
            source = source,
            query = query
        )
        val repositories = bridge.repositories()
        val managedSources = repositories.map { repo ->
            OnlineSourceItem(
                id = repo.id,
                name = repo.name,
                sourceType = repo.format,
                identifier = repo.name,
                approvedCount = repo.importedCount,
                lastCheckedAt = repo.status
            )
        }
        val sources = (managedSources + legacySources).distinctBy {
            it.identifier.lowercase().ifBlank { it.name.lowercase() }
        }
        val oldIds = cachePrefs.getString("configs_json", null)
            ?.let { runCatching { parseConfigsResponse(it).items.map { item -> item.id }.toSet() }.getOrNull() }
            .orEmpty()
        val newCount = if (incremental) merged.count { it.id !in oldIds } else merged.size
        val highestId = merged.maxOfOrNull { it.id } ?: 0L
        val status = OnlineSyncStatus(
            workerEnabled = repositories.isNotEmpty(),
            activeChannels = repositories.size,
            approvedConfigs = merged.size,
            totalConfigs = merged.size,
            pendingConfigs = 0,
            lastSyncedAt = "",
            workerStatus = "admin-panel",
            workerMessage = "داده‌ها از پنل مدیریت دریافت شدند"
        )
        cachePrefs.edit()
            .putString("configs_json", serializeItemsToCacheJson(merged))
            .putString("sources_json", JSONObject().put("ok", true).put("items", JSONArray().apply {
                sources.forEach { item ->
                    put(JSONObject()
                        .put("id", item.id)
                        .put("name", item.name)
                        .put("format", item.sourceType)
                        .put("repository", item.identifier)
                        .put("imported_count", item.approvedCount)
                        .put("last_status", item.lastCheckedAt))
                }
            }).toString())
            .putLong("last_since_id", highestId)
            .putLong("last_fetch_ms", now)
            .putInt("last_http_status", 200)
            .putString("sync_status_json", JSONObject().put("ok", true).toString())
            .apply()

        val (protocolFacets, countryFacets) = buildFacets(visible)
        return OnlineCatalogPayload(
            items = visible,
            total = merged.size,
            sources = sources,
            protocols = protocolFacets,
            countries = countryFacets,
            syncStatus = status,
            fetchedAtMillis = now,
            fromCache = false,
            lastSinceId = highestId,
            lastHttpStatus = 200,
            incrementalAdded = newCount
        )
    }

    fun checkServerStatusOnly(): Result<OnlineSyncStatus> {
        val baseUrl = normalizeBaseUrl(getServerUrl())
            ?: return Result.failure(IllegalStateException("نشانی سرور API آنلاین تنظیم نشده است"))
        if (isAdminPanelBridgeBaseUrl(baseUrl)) {
            return runCatching {
                val bridge = AdminPanelBridge(baseUrl, getApiKey())
                val repos = bridge.repositories()
                val configs = bridge.configs(limit = 200, offset = 0)
                OnlineSyncStatus(
                    workerEnabled = repos.isNotEmpty(),
                    activeChannels = repos.size,
                    approvedConfigs = configs.size,
                    totalConfigs = configs.size,
                    pendingConfigs = 0,
                    lastSyncedAt = "",
                    workerStatus = "admin-panel",
                    workerMessage = "وضعیت اتصال پنل مدیریت دریافت شد"
                )
            }
        }
        val isPhpPanel = isPhpPanelBaseUrl(baseUrl)
        val statusUrl = if (isPhpPanel) buildPhpEndpointUrl(baseUrl, "status.php") else "$baseUrl/api/v1/sync/status"
        return runCatching {
            val body = httpRequest("GET", statusUrl, getApiKey(), isPhpPanel)
            cachePrefs.edit().putString("sync_status_json", body).putInt("last_http_status", 200).apply()
            parseSyncStatusResponse(body)
        }
    }

    fun triggerServerSyncRefresh(): Result<String> {
        val baseUrl = normalizeBaseUrl(getServerUrl())
            ?: return Result.failure(IllegalStateException("نشانی سرور API آنلاین تنظیم نشده است"))
        if (isAdminPanelBridgeBaseUrl(baseUrl)) {
            return checkServerStatusOnly().map { status ->
                "اتصال پنل مدیریت برقرار است · ${status.approvedConfigs} کانفیگ در صفحه اول. بروزرسانی مخزن‌ها از پنل یا ربات تلگرام انجام می‌شود."
            }
        }
        if (isPhpPanelBaseUrl(baseUrl)) {
            return checkServerStatusOnly().map { status ->
                "وضعیت پنل بررسی شد · ${status.approvedConfigs} کانفیگ تاییدشده (وضعیت کارگر: ${status.workerStatus.ifBlank { "فعال" }})"
            }
        }
        return runCatching {
            val body = httpRequest("POST", "$baseUrl/api/v1/sync/refresh", getApiKey(), false)
            val json = JSONObject(body)
            val queued = json.optBoolean("queued", false)
            if (queued) "درخواست همگام‌سازی فوری ثبت شد" else "درخواست همگام‌سازی در صف است"
        }
    }

    private fun httpRequest(method: String, targetUrl: String, apiKey: String, isPhpPanel: Boolean): String {
        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 9000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AzadiVPN-Android/0.1.6")
            if (apiKey.isNotBlank()) {
                setRequestProperty("X-API-Key", apiKey)
                if (!isPhpPanel) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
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
                cachePrefs.edit().putInt("last_http_status", code).apply()
                val errMsg = runCatching { JSONObject(body).optString("error", "") }.getOrNull().orEmpty()
                val message = when (code) {
                    401 -> "احراز هویت ناموفق (401): کلید X-API-Key نامعتبر است یا وارد نشده."
                    403 -> "عدم دسترسی به پنل (403): مجوز کلید API یا درخواست مسدود است."
                    429 -> "محدودیت نرخ درخواست (429): کمی بعد دوباره تلاش کنید."
                    in 500..599 -> "خطای داخلی سرور پنل ($code): ${errMsg.ifBlank { "مشکل موقت سرور" }}"
                    else -> if (errMsg.isNotBlank()) "خطای سرور ($code): $errMsg" else "خطای HTTP $code"
                }
                throw OnlineApiException(code, message)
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

    private fun encryptToken(plainText: String): String? {
        return runCatching {
            val key = getOrCreateAesKey() ?: return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val enc = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(enc, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        }.getOrNull()
    }

    private fun decryptToken(payload: String): String? {
        return runCatching {
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val key = getOrCreateAesKey() ?: return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val enc = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(enc), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance("AndroidKeyStore")
            ks.load(null)
            (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey) ?: run {
                val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                gen.init(
                    KeyGenParameterSpec.Builder(
                        KEYSTORE_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                gen.generateKey()
            }
        }.getOrNull()
    }

    data class ParsedConfigsResult(
        val items: List<OnlineConfigItem>,
        val total: Int,
        val rawRowCount: Int = 0
    )

    companion object {
        const val DEFAULT_PANEL_API_BASE_URL = "https://hajirobot.ir/admin-panel-php74/mobile-api.php"
        private const val KEYSTORE_ALIAS = "azadi_api_key_aes_v1"

        private val SCHEME_REGEX = Regex(
            "(?i)(vless|vmess|trojan|socks5|socks|masque|aether|chain|ss)://"
        )

        fun isAdminPanelBridgeBaseUrl(baseUrl: String): Boolean {
            val lower = baseUrl.lowercase()
            return lower.endsWith("/mobile-api.php") || lower.contains("/admin-panel-php74/")
        }

        fun isPhpPanelBaseUrl(baseUrl: String): Boolean {
            val lower = baseUrl.lowercase()
            return lower.contains("/api/v1") || lower.contains("/public") || lower.contains("hajirobot.ir/azadivpn")
        }

        fun buildPhpEndpointUrl(baseUrl: String, fileName: String): String {
            val clean = baseUrl.trimEnd('/')
            return when {
                clean.endsWith("/api/v1") -> "$clean/$fileName"
                clean.endsWith("/public") -> "$clean/api/v1/$fileName"
                else -> "$clean/public/api/v1/$fileName"
            }
        }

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

        private fun optNullableString(obj: JSONObject, key: String): String {
            if (!obj.has(key) || obj.isNull(key)) return ""
            val v = obj.optString(key, "").trim()
            return if (v.equals("null", ignoreCase = true)) "" else v
        }

        fun extractIndividualLinks(rawField: String): List<String> {
            val trimmed = rawField.trim()
            if (trimmed.isEmpty()) return emptyList()
            if (trimmed.startsWith("{")) return listOf(trimmed)
            val result = ArrayList<String>()
            trimmed.split(Regex("[\\r\\n]+")).forEach { line ->
                val cleanLine = line.trim()
                if (cleanLine.isEmpty()) return@forEach
                val matches = SCHEME_REGEX.findAll(cleanLine).toList()
                if (matches.isEmpty()) return@forEach
                for (i in matches.indices) {
                    val start = matches[i].range.first
                    val end = if (i + 1 < matches.size) matches[i + 1].range.first else cleanLine.length
                    val candidate = cleanLine.substring(start, end).trim()
                    if (candidate.isNotEmpty()) {
                        result.add(candidate)
                    }
                }
            }
            return result.distinct()
        }

        fun sha256Hex(text: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest(text.toByteArray(StandardCharsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun deduplicateItems(items: List<OnlineConfigItem>): List<OnlineConfigItem> {
            val byHash = LinkedHashMap<String, OnlineConfigItem>()
            for (item in items) {
                val hashKey = item.contentHash.ifBlank { sha256Hex(item.rawConfig.trim()) }
                val existing = byHash[hashKey]
                if (existing == null || item.id > existing.id) {
                    byHash[hashKey] = item.copy(contentHash = hashKey)
                }
            }
            return byHash.values.sortedByDescending { it.id }
        }

        fun filterAndDeduplicate(
            items: List<OnlineConfigItem>,
            removedIds: Set<String>,
            protocol: String,
            country: String,
            source: String,
            query: String
        ): List<OnlineConfigItem> {
            return deduplicateItems(items).filter { item ->
                !removedIds.contains(item.id.toString()) &&
                    (protocol.isBlank() || item.protocol.equals(protocol, ignoreCase = true)) &&
                    (country.isBlank() || item.country.equals(country, ignoreCase = true)) &&
                    (source.isBlank() || item.sourceIdentifier.equals(source, ignoreCase = true) ||
                        item.sourceName.equals(source, ignoreCase = true)) &&
                    (query.isBlank() || item.name.contains(query, ignoreCase = true) ||
                        item.host.contains(query, ignoreCase = true) ||
                        item.protocol.contains(query, ignoreCase = true) ||
                        item.sourceIdentifier.contains(query, ignoreCase = true))
            }
        }

        fun buildFacets(items: List<OnlineConfigItem>): Pair<List<OnlineCategoryFacet>, List<OnlineCategoryFacet>> {
            val protoCounts = items.groupingBy { it.protocol.ifBlank { "OTHER" }.uppercase() }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { OnlineCategoryFacet(it.key, it.value) }
            val countryCounts = items.groupingBy { it.country.ifBlank { "GLOBAL" }.uppercase() }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { OnlineCategoryFacet(it.key, it.value) }
            return protoCounts to countryCounts
        }

        private fun serializeItemsToCacheJson(items: List<OnlineConfigItem>): String {
            val arr = JSONArray()
            for (item in items) {
                arr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("config", item.rawConfig)
                        .put("protocol", item.protocol)
                        .put("name", item.name)
                        .put("country", item.country)
                        .put("host", item.host)
                        .put("port", item.port)
                        .put("updated_at", item.updatedAt)
                        .put("approved_at", item.approvedAt)
                        .put("source", item.sourceIdentifier)
                        .put("source_name", item.sourceName)
                        .put("hash", item.contentHash)
                )
            }
            return JSONObject()
                .put("success", true)
                .put("total", items.size)
                .put("data", arr)
                .toString()
        }

        fun parseConfigsResponse(jsonText: String): ParsedConfigsResult {
            val root = JSONObject(jsonText)
            val pagination = root.optJSONObject("pagination")
            val total = pagination?.optInt("total", 0) ?: root.optInt("total", 0)
            val arr = root.optJSONArray("data") ?: root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<OnlineConfigItem>(arr.length())

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                // Only keep approved configs when status field is provided
                val statusStr = optNullableString(obj, "status")
                if (statusStr.isNotEmpty() && !statusStr.equals("approved", ignoreCase = true)) {
                    continue
                }
                val rawField = optNullableString(obj, "config").ifBlank {
                    optNullableString(obj, "raw_config")
                }
                if (rawField.isEmpty()) continue

                val rowId = obj.optString("id", "").toLongOrNull() ?: obj.optLong("id", 0L)
                val rowProtocol = optNullableString(obj, "protocol").uppercase()
                val rawTitle = optNullableString(obj, "name")
                val sourceIdent = optNullableString(obj, "source").ifBlank {
                    optNullableString(obj, "source_identifier")
                }
                val sourceTitle = optNullableString(obj, "source_name").ifBlank { sourceIdent }
                val updatedAt = optNullableString(obj, "updated_at")
                val approvedAt = optNullableString(obj, "approved_at").ifBlank { updatedAt }

                val links = extractIndividualLinks(rawField)
                for (link in links) {
                    val endpointArr = runCatching { Config.endpoint(link) }.getOrNull()
                    val host = optNullableString(obj, "host").ifBlank {
                        endpointArr?.getOrNull(0).orEmpty()
                    }
                    val port = obj.optInt("port", 0).let { p ->
                        if (p > 0) p else endpointArr?.getOrNull(1)?.toIntOrNull() ?: 0
                    }
                    val detectedProto = link.substringBefore("://", rowProtocol).uppercase().ifBlank { rowProtocol }
                    val cleanTitle = ConfigCatalog.sanitizeBrandTerms(rawTitle)
                    val brandedName = when {
                        cleanTitle.isNotBlank() && cleanTitle.startsWith("Azadi", ignoreCase = true) -> cleanTitle
                        cleanTitle.isNotBlank() -> "AzadiVPN • $cleanTitle"
                        else -> ConfigCatalog.displayName(link)
                    }
                    val country = optNullableString(obj, "country")
                        .ifBlank { ConfigCatalog.detectCountryCode(brandedName, link) }
                        .uppercase()
                    val hash = optNullableString(obj, "hash").ifBlank { sha256Hex(link) }

                    list.add(
                        OnlineConfigItem(
                            id = rowId,
                            rawConfig = link,
                            protocol = detectedProto,
                            name = brandedName,
                            country = country,
                            host = host,
                            port = port,
                            updatedAt = updatedAt,
                            approvedAt = approvedAt,
                            sourceName = sourceTitle,
                            sourceIdentifier = sourceIdent,
                            contentHash = hash,
                            categoryName = optNullableString(obj, "category_name")
                        )
                    )
                }
            }
            val deduped = deduplicateItems(list)
            return ParsedConfigsResult(
                items = deduped,
                total = maxOf(total, deduped.size),
                rawRowCount = arr.length()
            )
        }

        fun parseSourcesResponse(jsonText: String): List<OnlineSourceItem> {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("data") ?: root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<OnlineSourceItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val username = optNullableString(obj, "username").ifBlank {
                    optNullableString(obj, "identifier")
                }
                val title = optNullableString(obj, "title").ifBlank {
                    optNullableString(obj, "name").ifBlank { username }
                }
                list.add(
                    OnlineSourceItem(
                        id = obj.optString("id", "").toLongOrNull() ?: obj.optLong("id", (i + 1).toLong()),
                        name = title,
                        sourceType = optNullableString(obj, "source_type").ifBlank { "telegram" },
                        identifier = username,
                        approvedCount = obj.optInt("approved_count", 0),
                        lastCheckedAt = optNullableString(obj, "last_checked_at"),
                        lastError = optNullableString(obj, "last_error")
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
            val worker = root.optJSONObject("worker")
            val configs = root.optJSONObject("configs")
            val stats = root.optJSONObject("stats")

            val workerEnabled = if (root.has("worker_enabled")) {
                root.optBoolean("worker_enabled", true)
            } else {
                root.optBoolean("workerEnabled", true)
            }

            val approved = configs?.optInt("approved", 0)
                ?: stats?.optInt("approved_configs", 0)
                ?: 0
            val total = configs?.optInt("total", approved)
                ?: approved
            val lastSynced = worker?.let { optNullableString(it, "finished_at") }?.ifBlank {
                optNullableString(worker, "started_at")
            } ?: stats?.let { optNullableString(it, "last_synced_at") }.orEmpty()

            var channelsCount = stats?.optInt("active_channels", 0) ?: 0
            val rawMsg = worker?.let { optNullableString(it, "message") }.orEmpty()
            if (channelsCount == 0 && rawMsg.startsWith("{")) {
                channelsCount = runCatching { JSONObject(rawMsg).optInt("channels", 0) }.getOrDefault(0)
            }

            return OnlineSyncStatus(
                workerEnabled = workerEnabled,
                pollIntervalSeconds = root.optInt("pollIntervalSeconds", 120),
                activeChannels = channelsCount,
                approvedConfigs = approved,
                totalConfigs = total,
                pendingConfigs = (total - approved).coerceAtLeast(0),
                lastSyncedAt = lastSynced,
                workerStatus = worker?.let { optNullableString(it, "status") }.orEmpty(),
                workerMessage = rawMsg
            )
        }
    }
}
