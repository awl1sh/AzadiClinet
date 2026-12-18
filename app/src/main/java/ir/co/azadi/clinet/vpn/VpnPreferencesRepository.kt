package ir.co.azadi.clinet.vpn

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.net.InetAddress

data class AetherConfig(
    val protocol: String = "masque",
    val transport: String = "http3",
    val sni: String = DEFAULT_MASQUE_SNI,
    val http3Opener: String = "stun",
    val tlsFingerprint: String = "chrome",
    val dialMode: String = "balanced",
    val echEnabled: Boolean = true,
    val echDohUrl: String = "https://1.1.1.1/dns-query",
    val psiphonChaining: Boolean = false,
    val carrierOutput: String = "direct", // "direct", "windscribe", "proton"
    val carrierExitHost: String = "",
    val carrierExitPort: Int = 1080,
    val carrierExitUsername: String = "",
    val carrierExitPassword: String = "",
    val warpSynced: Boolean = true
) {
    companion object {
        const val DEFAULT_MASQUE_SNI = "www.aparat.ir"
        val RETIRED_MASQUE_SNIS = setOf(
            "www.cloudflare.com",
            "cloudflare.com",
            "chatgpt.com",
            "www.chatgpt.com",
            "www.chess.com",
            "chess.com"
        )
        val MCI_MASQUE_SNIS = listOf(
            "www.aparat.ir",
            "snapp.ir",
            "www.digikala.com",
            "telewebion.com",
            "rubika.ir",
            "www.varzesh3.com",
            "shaparak.ir",
            "www.filimo.com"
        )
        val OPENER_OPTIONS = listOf("stun", "dns", "quic", "direct")
        val DIAL_MODES = listOf("balanced", "mobile_mci", "aggressive", "conservative", "low_mtu")
        val CARRIER_OUTPUTS = listOf("direct", "windscribe", "proton")

        fun migrateSni(rawSni: String?): String {
            val clean = rawSni?.trim().orEmpty()
            if (clean.isEmpty()) return DEFAULT_MASQUE_SNI
            return if (clean.lowercase() in RETIRED_MASQUE_SNIS) DEFAULT_MASQUE_SNI else clean
        }
    }
}

data class VpnNetworkSettings(
    val autoConnectOnLaunch: Boolean = false,
    val smartBestServer: Boolean = true,
    val primaryDns: String = "1.1.1.1",
    val secondaryDns: String = "1.0.0.1",
    val dohUrl: String = "https://1.1.1.1/dns-query",
    val blockIpv6Leaks: Boolean = true,
    val killSwitchBlocking: Boolean = true,
    val iranRoutingEnabled: Boolean = false,
    val splitTunnelMode: String = "all", // "all", "exclude", "include"
    val splitTunnelPackages: Set<String> = emptySet(),
    val bypassDomains: Set<String> = emptySet(),
    val proxyDomains: Set<String> = emptySet(),
    val defaultTlsFingerprint: String = "chrome",
    val cipherSuites: String = "",
    val allowUnencryptedPublicLinks: Boolean = true,
    val universalTorPsiphonChain: Boolean = false,
    val tvModeEnabled: Boolean = false,
    val autoSyncIntervalHours: Int = 6,
    val lastAutoSyncMillis: Long = 0L,
    val autoRemoveBrokenConfigs: Boolean = false,
    val delayTestUrl: String = "https://cp.cloudflare.com/generate_204",
    val speedTestDownloadUrl: String = "https://speed.cloudflare.com/__down?bytes=2000000",
    val connectionInfoUrl: String = "https://ipwho.is/",
    val fontPreset: String = "vazirmatn",
    val aether: AetherConfig = AetherConfig(),
    val activeChainHops: List<String> = emptyList()
)

data class InstalledAppEntry(
    val packageName: String,
    val label: String
)

class VpnPreferencesRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("azadi_vpn_prefs", Context.MODE_PRIVATE)

    fun load(): VpnNetworkSettings {
        val rawSni = prefs.getString("aether_sni", AetherConfig.DEFAULT_MASQUE_SNI)
        val migratedSni = AetherConfig.migrateSni(rawSni)
        if (rawSni != null && rawSni.trim() != migratedSni) {
            prefs.edit()
                .putString("aether_sni", migratedSni)
                .putString("warp_default_sni", migratedSni)
                .apply()
        }

        val chainRaw = prefs.getString("active_chain_hops", "").orEmpty()
        val chainHops = if (chainRaw.isBlank()) {
            emptyList()
        } else {
            chainRaw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        }

        val aether = AetherConfig(
            protocol = prefs.getString("aether_protocol", "masque").orEmpty().ifBlank { "masque" },
            transport = prefs.getString("aether_transport", "http3").orEmpty().ifBlank { "http3" },
            sni = migratedSni,
            http3Opener = prefs.getString("aether_opener", "stun").orEmpty().ifBlank { "stun" },
            tlsFingerprint = prefs.getString("aether_fp", "chrome").orEmpty().ifBlank { "chrome" },
            dialMode = prefs.getString("aether_dial_mode", "balanced").orEmpty().ifBlank { "balanced" },
            echEnabled = prefs.getBoolean("aether_ech_enabled", true),
            echDohUrl = prefs.getString("aether_ech_doh", "https://1.1.1.1/dns-query").orEmpty()
                .ifBlank { "https://1.1.1.1/dns-query" },
            psiphonChaining = prefs.getBoolean("aether_psiphon_chaining", false),
            carrierOutput = prefs.getString("aether_carrier_output", "direct").orEmpty().ifBlank { "direct" },
            carrierExitHost = prefs.getString("aether_carrier_host", "").orEmpty(),
            carrierExitPort = prefs.getInt("aether_carrier_port", 1080).coerceIn(1, 65535),
            carrierExitUsername = prefs.getString("aether_carrier_user", "").orEmpty(),
            carrierExitPassword = prefs.getString("aether_carrier_pass", "").orEmpty(),
            warpSynced = prefs.getBoolean("warp_defaults_synced_v246", true)
        )

        return VpnNetworkSettings(
            autoConnectOnLaunch = prefs.getBoolean("auto_connect_on_launch", false),
            smartBestServer = prefs.getBoolean("smart_best_server", true),
            primaryDns = prefs.getString("primary_dns", "1.1.1.1").orEmpty().ifBlank { "1.1.1.1" },
            secondaryDns = prefs.getString("secondary_dns", "").orEmpty(),
            dohUrl = prefs.getString("doh_url", "https://1.1.1.1/dns-query").orEmpty().ifBlank { "https://1.1.1.1/dns-query" },
            blockIpv6Leaks = prefs.getBoolean("block_ipv6_leaks", true),
            killSwitchBlocking = prefs.getBoolean("kill_switch_blocking", true),
            iranRoutingEnabled = prefs.getBoolean("iran_routing_enabled", false),
            splitTunnelMode = prefs.getString("split_tunnel_mode", "all").orEmpty().ifBlank { "all" },
            splitTunnelPackages = HashSet(prefs.getStringSet("split_tunnel_packages", emptySet()) ?: emptySet()),
            bypassDomains = HashSet(prefs.getStringSet("bypass_domains", emptySet()) ?: emptySet()),
            proxyDomains = HashSet(prefs.getStringSet("proxy_domains", emptySet()) ?: emptySet()),
            defaultTlsFingerprint = prefs.getString("default_tls_fp", "chrome").orEmpty().ifBlank { "chrome" },
            cipherSuites = prefs.getString("tls_cipher_suites", "").orEmpty(),
            allowUnencryptedPublicLinks = prefs.getBoolean("allow_unencrypted_public_links", true),
            universalTorPsiphonChain = prefs.getBoolean("universal_tor_psiphon_chain", false),
            tvModeEnabled = prefs.getBoolean("tv_mode_enabled", false),
            autoSyncIntervalHours = prefs.getInt("auto_sync_interval_hours", 6).coerceIn(1, 168),
            lastAutoSyncMillis = prefs.getLong("last_auto_sync_ms", 0L),
            autoRemoveBrokenConfigs = prefs.getBoolean("auto_remove_broken_configs", false),
            delayTestUrl = prefs.getString("delay_test_url", "https://cp.cloudflare.com/generate_204")
                .orEmpty().ifBlank { "https://cp.cloudflare.com/generate_204" },
            speedTestDownloadUrl = prefs.getString("speed_test_download_url", "https://speed.cloudflare.com/__down?bytes=2000000")
                .orEmpty().ifBlank { "https://speed.cloudflare.com/__down?bytes=2000000" },
            connectionInfoUrl = prefs.getString("connection_info_url", "https://ipwho.is/")
                .orEmpty().ifBlank { "https://ipwho.is/" },
            fontPreset = prefs.getString("font_preset", "vazirmatn").orEmpty().ifBlank { "vazirmatn" },
            aether = aether,
            activeChainHops = chainHops
        )
    }

    fun setAutoConnectOnLaunch(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("auto_connect_on_launch", enabled).apply()
        return load()
    }

    fun setSmartBestServer(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("smart_best_server", enabled).apply()
        return load()
    }

    fun setIranRoutingEnabled(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("iran_routing_enabled", enabled).apply()
        return load()
    }

    fun setDohUrl(url: String): Result<VpnNetworkSettings> {
        val clean = url.trim()
        if (!clean.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("نشانی DNS رمزگذاری‌شده باید با https:// شروع شود"))
        }
        prefs.edit().putString("doh_url", clean).apply()
        return Result.success(load())
    }

    fun setDns(primary: String, secondary: String): Result<VpnNetworkSettings> {
        val cleanPrimary = primary.trim()
        val cleanSecondary = secondary.trim()
        if (!isValidIpAddress(cleanPrimary)) {
            return Result.failure(IllegalArgumentException("نشانی DNS اول معتبر نیست"))
        }
        if (cleanSecondary.isNotEmpty() && !isValidIpAddress(cleanSecondary)) {
            return Result.failure(IllegalArgumentException("نشانی DNS دوم معتبر نیست"))
        }
        prefs.edit()
            .putString("primary_dns", cleanPrimary)
            .putString("secondary_dns", cleanSecondary)
            .apply()
        return Result.success(load())
    }

    fun setBlockIpv6Leaks(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("block_ipv6_leaks", enabled).apply()
        return load()
    }

    fun setKillSwitchBlocking(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("kill_switch_blocking", enabled).apply()
        return load()
    }

    fun setTlsSecurityOptions(fingerprint: String, cipherSuites: String, allowUnencryptedPublic: Boolean): VpnNetworkSettings {
        val fp = fingerprint.trim().ifBlank { "chrome" }
        prefs.edit()
            .putString("default_tls_fp", fp)
            .putString("tls_cipher_suites", cipherSuites.trim())
            .putBoolean("allow_unencrypted_public_links", allowUnencryptedPublic)
            .apply()
        return load()
    }

    fun setUniversalTorPsiphonChain(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("universal_tor_psiphon_chain", enabled).apply()
        return load()
    }

    fun setTvModeEnabled(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("tv_mode_enabled", enabled).apply()
        return load()
    }

    fun setAutoSyncIntervalHours(hours: Int): VpnNetworkSettings {
        prefs.edit().putInt("auto_sync_interval_hours", hours.coerceIn(1, 168)).apply()
        return load()
    }

    fun markAutoSyncCompleted(timestampMs: Long = System.currentTimeMillis()): VpnNetworkSettings {
        prefs.edit().putLong("last_auto_sync_ms", timestampMs).apply()
        return load()
    }

    fun setAutoRemoveBrokenConfigs(enabled: Boolean): VpnNetworkSettings {
        prefs.edit().putBoolean("auto_remove_broken_configs", enabled).apply()
        return load()
    }

    fun setDiagnosticProbeUrls(delayUrl: String, speedUrl: String, infoUrl: String): VpnNetworkSettings {
        val safeDelay = delayUrl.trim().takeIf { it.startsWith("https://") } ?: "https://cp.cloudflare.com/generate_204"
        val safeSpeed = speedUrl.trim().takeIf { it.startsWith("https://") } ?: "https://speed.cloudflare.com/__down?bytes=2000000"
        val safeInfo = infoUrl.trim().takeIf { it.startsWith("https://") } ?: "https://ipwho.is/"
        prefs.edit()
            .putString("delay_test_url", safeDelay)
            .putString("speed_test_download_url", safeSpeed)
            .putString("connection_info_url", safeInfo)
            .apply()
        return load()
    }

    fun setFontPreset(preset: String): VpnNetworkSettings {
        val safe = when (preset.trim().lowercase()) {
            "google_sans", "inter", "vazirmatn" -> preset.trim().lowercase()
            else -> "vazirmatn"
        }
        prefs.edit().putString("font_preset", safe).apply()
        return load()
    }

    fun saveAetherConfig(config: AetherConfig): VpnNetworkSettings {
        val safeSni = AetherConfig.migrateSni(config.sni)
        val safeProtocol = config.protocol.trim().ifBlank { "masque" }
        val safeTransport = config.transport.trim().ifBlank { "http3" }
        val safeOpener = config.http3Opener.trim().ifBlank { "stun" }
        val safeFp = config.tlsFingerprint.trim().ifBlank { "chrome" }
        val safeDialMode = config.dialMode.trim().ifBlank { "balanced" }
        val safeCarrier = config.carrierOutput.trim().ifBlank { "direct" }
        val safeDoh = config.echDohUrl.trim().takeIf { it.startsWith("https://") } ?: "https://1.1.1.1/dns-query"

        // Persist synchronously and mirror defaults to WARP (WireGuard / MASQUE) profile preferences
        prefs.edit()
            .putString("aether_protocol", safeProtocol)
            .putString("aether_transport", safeTransport)
            .putString("aether_sni", safeSni)
            .putString("aether_opener", safeOpener)
            .putString("aether_fp", safeFp)
            .putString("aether_dial_mode", safeDialMode)
            .putBoolean("aether_ech_enabled", config.echEnabled)
            .putString("aether_ech_doh", safeDoh)
            .putBoolean("aether_psiphon_chaining", config.psiphonChaining)
            .putString("aether_carrier_output", safeCarrier)
            .putString("aether_carrier_host", config.carrierExitHost.trim())
            .putInt("aether_carrier_port", config.carrierExitPort.coerceIn(1, 65535))
            .putString("aether_carrier_user", config.carrierExitUsername.trim())
            .putString("aether_carrier_pass", config.carrierExitPassword)
            .putString("warp_default_protocol", safeProtocol)
            .putString("warp_default_transport", safeTransport)
            .putString("warp_default_sni", safeSni)
            .putString("warp_default_opener", safeOpener)
            .putString("warp_default_fp", safeFp)
            .putBoolean("warp_defaults_synced_v246", true)
            .commit()
        return load()
    }

    fun saveActiveChainHops(hops: List<String>): VpnNetworkSettings {
        val clean = hops.map { it.trim() }.filter { it.isNotEmpty() }
        prefs.edit().putString("active_chain_hops", clean.joinToString("\n")).commit()
        return load()
    }

    fun setSplitTunnel(mode: String, packages: Set<String>): VpnNetworkSettings {
        val normalizedMode = when (mode) {
            "exclude", "include" -> mode
            else -> "all"
        }
        val safePackages = packages
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && it != context.packageName && it.contains('.') }
            .toSet()
        prefs.edit()
            .putString("split_tunnel_mode", normalizedMode)
            .putStringSet("split_tunnel_packages", safePackages)
            .commit()
        return load()
    }

    fun setDomainRules(bypassRaw: String, proxyRaw: String): VpnNetworkSettings {
        val bypass = parseDomainLines(bypassRaw)
        val proxy = parseDomainLines(proxyRaw)
        prefs.edit()
            .putStringSet("bypass_domains", bypass)
            .putStringSet("proxy_domains", proxy)
            .commit()
        return load()
    }

    fun loadInstalledLaunchableApps(): List<InstalledAppEntry> {
        val pm = context.packageManager
        val entries = LinkedHashMap<String, InstalledAppEntry>()

        // 1. Query launchable apps cleanly (Play-compliant via <queries> MAIN/LAUNCHER)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        resolved.forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (pkg == context.packageName) return@forEach
            val label = info.loadLabel(pm).toString().trim().ifBlank { pkg }
            entries.putIfAbsent(pkg, InstalledAppEntry(packageName = pkg, label = label))
        }

        // 2. Also include already-saved packages so stored exclusions/inclusions never disappear on storage reload
        val saved = prefs.getStringSet("split_tunnel_packages", emptySet()) ?: emptySet()
        saved.forEach { pkg ->
            if (pkg != context.packageName && !entries.containsKey(pkg)) {
                val appLabel = runCatching {
                    val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getApplicationInfo(pkg, 0)
                    }
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg)
                entries[pkg] = InstalledAppEntry(packageName = pkg, label = appLabel)
            }
        }

        return entries.values.sortedBy { it.label.lowercase() }
    }

    companion object {
        val AVAILABLE_FINGERPRINTS = listOf(
            "chrome",
            "firefox",
            "safari",
            "ios",
            "android",
            "edge",
            "random",
            "randomized",
            "unsafe"
        )

        val AVAILABLE_CIPHER_SUITES = listOf(
            "" to "خودکار (پیش‌فرض هسته)",
            "TLS_AES_128_GCM_SHA256:TLS_AES_256_GCM_SHA384:TLS_CHACHA20_POLY1305_SHA256" to "TLS 1.3 استاندارد",
            "TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256:TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256:TLS_AES_128_GCM_SHA256" to "موبایل بهینه (GCM)",
            "TLS_ECDHE_ECDSA_WITH_CHACHA20_POLY1305_SHA256:TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256:TLS_CHACHA20_POLY1305_SHA256" to "ChaCha20 (سریع روی موبایل)",
            "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384:TLS_AES_256_GCM_SHA384" to "امنیت بالا (AES-256)"
        )

        fun parseDomainLines(raw: String): Set<String> {
            return raw.split(',', '\n', '\r', ';', ' ')
                .asSequence()
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() && !it.contains("..") && it.length <= 253 }
                .toSet()
        }

        fun isValidIpAddress(value: String): Boolean {
            if (value.isBlank()) return false
            val ipOnly = value.trim()
            if (!ipOnly.matches(Regex("^[0-9a-fA-F:.]+$"))) return false
            return runCatching {
                InetAddress.getByName(ipOnly)
                true
            }.getOrDefault(false)
        }
    }
}
