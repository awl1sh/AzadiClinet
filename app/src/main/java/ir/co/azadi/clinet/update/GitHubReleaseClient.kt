package ir.co.azadi.clinet.update

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

sealed interface ReleaseFetchResult {
    data class Success(val release: GitHubReleaseInfo) : ReleaseFetchResult
    data class Offline(val cached: GitHubReleaseInfo?) : ReleaseFetchResult
    data class Error(val message: String, val cached: GitHubReleaseInfo?) : ReleaseFetchResult
}

class GitHubReleaseClient(private val context: Context) {
    companion object {
        const val LATEST_RELEASE_API = "https://api.github.com/repos/awl1sh/AzadiClinet/releases/latest"
        const val RELEASES_LIST_API = "https://api.github.com/repos/awl1sh/AzadiClinet/releases?per_page=10"
        const val REPO_HTML_URL = "https://github.com/awl1sh/AzadiClinet"
        private const val PREFS_NAME = "azadi_update_cache"
        private const val KEY_ETAG = "github_etag"
        private const val KEY_JSON = "github_release_json"
        private const val KEY_FETCHED_AT = "github_fetched_at"
        private const val KEY_SHA256 = "github_asset_sha256"
    }

    private val prefs: SharedPreferences
        get() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCachedRelease(): GitHubReleaseInfo? {
        val raw = prefs.getString(KEY_JSON, null) ?: return null
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        val cachedSha = prefs.getString(KEY_SHA256, null)
        return runCatching {
            parseReleaseObject(JSONObject(raw), fetchedAt, cachedSha, fromCache = true)
        }.getOrNull()
    }

    fun fetchLatestRelease(isOnline: Boolean): ReleaseFetchResult {
        val cached = loadCachedRelease()
        if (!isOnline) {
            return ReleaseFetchResult.Offline(cached)
        }

        return try {
            val response = requestJson(LATEST_RELEASE_API, prefs.getString(KEY_ETAG, null))
            val now = System.currentTimeMillis()
            val releaseJson: JSONObject
            val fromCache: Boolean

            when (response.code) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    val cachedRaw = prefs.getString(KEY_JSON, null)
                    if (cachedRaw == null) {
                        return fetchFromReleasesList(cached)
                    }
                    releaseJson = JSONObject(cachedRaw)
                    fromCache = true
                    prefs.edit().putLong(KEY_FETCHED_AT, now).apply()
                }
                in 200..299 -> {
                    val candidate = JSONObject(response.body)
                    if (candidate.optBoolean("draft", false) || candidate.optBoolean("prerelease", false)) {
                        return fetchFromReleasesList(cached)
                    }
                    releaseJson = candidate
                    fromCache = false
                    prefs.edit()
                        .putString(KEY_JSON, response.body)
                        .putLong(KEY_FETCHED_AT, now)
                        .apply {
                            if (!response.etag.isNullOrBlank()) putString(KEY_ETAG, response.etag)
                        }
                        .apply()
                }
                HttpURLConnection.HTTP_NOT_FOUND -> return fetchFromReleasesList(cached)
                else -> return ReleaseFetchResult.Error("خطای سرور GitHub (کد ${response.code})", cached)
            }

            val parsed = parseReleaseWithChecksum(releaseJson, now, fromCache)
            ReleaseFetchResult.Success(parsed)
        } catch (e: IOException) {
            ReleaseFetchResult.Offline(cached)
        } catch (e: Exception) {
            ReleaseFetchResult.Error(e.message ?: "خطا در پردازش اطلاعات نسخه", cached)
        }
    }

    private fun fetchFromReleasesList(cached: GitHubReleaseInfo?): ReleaseFetchResult {
        return try {
            val response = requestJson(RELEASES_LIST_API, null)
            if (response.code !in 200..299) {
                return ReleaseFetchResult.Error("انتشار پایداری در GitHub یافت نشد (کد ${response.code})", cached)
            }
            val array = JSONArray(response.body)
            var stable: JSONObject? = null
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                if (!item.optBoolean("draft", false) && !item.optBoolean("prerelease", false)) {
                    stable = item
                    break
                }
            }
            if (stable == null) {
                return ReleaseFetchResult.Error("هنوز نسخه پایدار منتشرشده‌ای وجود ندارد", cached)
            }
            val now = System.currentTimeMillis()
            prefs.edit()
                .putString(KEY_JSON, stable.toString())
                .putLong(KEY_FETCHED_AT, now)
                .apply()
            ReleaseFetchResult.Success(parseReleaseWithChecksum(stable, now, fromCache = false))
        } catch (e: IOException) {
            ReleaseFetchResult.Offline(cached)
        } catch (e: Exception) {
            ReleaseFetchResult.Error(e.message ?: "خطا در دریافت فهرست نسخه‌ها", cached)
        }
    }

    private fun parseReleaseWithChecksum(
        json: JSONObject,
        fetchedAtMillis: Long,
        fromCache: Boolean
    ): GitHubReleaseInfo {
        val prelim = parseReleaseObject(json, fetchedAtMillis, prefs.getString(KEY_SHA256, null), fromCache)
        if (!prelim.expectedSha256.isNullOrBlank()) {
            prefs.edit().putString(KEY_SHA256, prelim.expectedSha256).apply()
            return prelim
        }
        val shaAssetUrl = findChecksumAssetUrl(json.optJSONArray("assets"), prelim.apkAssetName)
        if (!shaAssetUrl.isNullOrBlank()) {
            val downloadedSha = runCatching { downloadSmallText(shaAssetUrl) }.getOrNull()
            val extracted = downloadedSha?.let {
                UpdateSecurityVerifier.extractSha256FromText(it, prelim.apkAssetName)
            }
            if (!extracted.isNullOrBlank()) {
                prefs.edit().putString(KEY_SHA256, extracted).apply()
                return prelim.copy(expectedSha256 = extracted)
            }
        }
        return prelim
    }

    private fun parseReleaseObject(
        json: JSONObject,
        fetchedAtMillis: Long,
        cachedSha256: String?,
        fromCache: Boolean
    ): GitHubReleaseInfo {
        val tagName = json.optString("tag_name", "").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank {
            json.optString("name", "").trim()
        }
        val releaseName = json.optString("name", tagName).trim().ifBlank { tagName }
        val body = json.optString("body", "").trim()
        val publishedAt = json.optString("published_at", "").trim()
        val htmlUrl = json.optString("html_url", "$REPO_HTML_URL/releases/latest").trim()
        val assets = json.optJSONArray("assets")

        val selectedApk = selectBestApkAsset(assets)
        val apkName = selectedApk?.optString("name", "")?.takeIf { it.isNotBlank() }
        val apkUrl = selectedApk?.optString("browser_download_url", "")?.takeIf { it.isNotBlank() }
        val apkSize = selectedApk?.optLong("size", 0L) ?: 0L

        val assetDigestRaw = selectedApk?.optString("digest", "")?.trim().orEmpty()
        val digestFromAsset = if (assetDigestRaw.startsWith("sha256:", ignoreCase = true)) {
            assetDigestRaw.substringAfter(":").trim().takeIf { it.length == 64 }
        } else null

        val shaFromBody = UpdateSecurityVerifier.extractSha256FromText(body, apkName)
        val expectedSha = digestFromAsset ?: shaFromBody ?: cachedSha256

        return GitHubReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            versionCode = UpdateSecurityVerifier.parseVersionCodeFromMetadata(body),
            releaseName = releaseName,
            body = body,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            apkAssetName = apkName,
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            expectedSha256 = expectedSha,
            isMandatory = UpdateSecurityVerifier.isMandatoryRelease(body, releaseName),
            fetchedAtMillis = fetchedAtMillis,
            fromCache = fromCache
        )
    }

    private fun selectBestApkAsset(assets: JSONArray?): JSONObject? {
        if (assets == null || assets.length() == 0) return null
        val candidates = mutableListOf<JSONObject>()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "").lowercase()
            val url = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk") && url.startsWith("https://")) {
                candidates.add(asset)
            }
        }
        if (candidates.isEmpty()) return null
        return candidates.maxByOrNull { asset ->
            val name = asset.optString("name", "").lowercase()
            var score = 0
            if (!name.contains("unsigned")) score += 50
            if (name.contains("azadi")) score += 20
            if (name.contains("arm64")) score += 15
            if (name.contains("release")) score += 10
            if (name.contains("debug")) score -= 30
            score
        }
    }

    private fun findChecksumAssetUrl(assets: JSONArray?, apkName: String?): String? {
        if (assets == null) return null
        val preferred = apkName?.let { "$it.sha256" }
        var fallback: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (!url.startsWith("https://")) continue
            if (preferred != null && name.equals(preferred, ignoreCase = true)) return url
            if (name.endsWith(".sha256", ignoreCase = true) || name.contains("sha256", ignoreCase = true)) {
                fallback = url
            }
        }
        return fallback
    }

    private data class HttpResult(val code: Int, val body: String, val etag: String?)

    private fun requestJson(urlString: String, etag: String?): HttpResult {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 10000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "AzadiClinet-Android")
            if (!etag.isNullOrBlank()) {
                setRequestProperty("If-None-Match", etag)
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            } else ""
            HttpResult(code, body, conn.getHeaderField("ETag"))
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadSmallText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 8000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AzadiClinet-Android")
        }
        return try {
            if (conn.responseCode !in 200..299) return ""
            BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(1024)
                var total = 0
                while (true) {
                    val read = reader.read(buf)
                    if (read < 0) break
                    total += read
                    if (total > 32 * 1024) break
                    sb.appendRange(buf, 0, read)
                }
                sb.toString()
            }
        } finally {
            conn.disconnect()
        }
    }
}
