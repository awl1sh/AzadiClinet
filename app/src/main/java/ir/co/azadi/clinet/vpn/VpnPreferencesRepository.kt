package ir.co.azadi.clinet.vpn

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.net.InetAddress

data class VpnNetworkSettings(
    val autoConnectOnLaunch: Boolean = false,
    val smartBestServer: Boolean = true,
    val primaryDns: String = "1.1.1.1",
    val secondaryDns: String = "1.0.0.1",
    val blockIpv6Leaks: Boolean = true,
    val killSwitchBlocking: Boolean = true,
    val splitTunnelMode: String = "all", // "all", "exclude", "include"
    val splitTunnelPackages: Set<String> = emptySet(),
    val bypassDomains: Set<String> = emptySet(),
    val proxyDomains: Set<String> = emptySet()
)

data class InstalledAppEntry(
    val packageName: String,
    val label: String
)

class VpnPreferencesRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("azadi_vpn_prefs", Context.MODE_PRIVATE)

    fun load(): VpnNetworkSettings {
        return VpnNetworkSettings(
            autoConnectOnLaunch = prefs.getBoolean("auto_connect_on_launch", false),
            smartBestServer = prefs.getBoolean("smart_best_server", true),
            primaryDns = prefs.getString("primary_dns", "1.1.1.1").orEmpty().ifBlank { "1.1.1.1" },
            secondaryDns = prefs.getString("secondary_dns", "").orEmpty(),
            blockIpv6Leaks = prefs.getBoolean("block_ipv6_leaks", true),
            killSwitchBlocking = prefs.getBoolean("kill_switch_blocking", true),
            splitTunnelMode = prefs.getString("split_tunnel_mode", "all").orEmpty().ifBlank { "all" },
            splitTunnelPackages = HashSet(prefs.getStringSet("split_tunnel_packages", emptySet()) ?: emptySet()),
            bypassDomains = HashSet(prefs.getStringSet("bypass_domains", emptySet()) ?: emptySet()),
            proxyDomains = HashSet(prefs.getStringSet("proxy_domains", emptySet()) ?: emptySet())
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

    fun setSplitTunnel(mode: String, packages: Set<String>): VpnNetworkSettings {
        val normalizedMode = when (mode) {
            "exclude", "include" -> mode
            else -> "all"
        }
        val safePackages = packages.filter { it.isNotBlank() && it != context.packageName }.toSet()
        prefs.edit()
            .putString("split_tunnel_mode", normalizedMode)
            .putStringSet("split_tunnel_packages", safePackages)
            .apply()
        return load()
    }

    fun setDomainRules(bypassRaw: String, proxyRaw: String): VpnNetworkSettings {
        val bypass = parseDomainLines(bypassRaw)
        val proxy = parseDomainLines(proxyRaw)
        prefs.edit()
            .putStringSet("bypass_domains", bypass)
            .putStringSet("proxy_domains", proxy)
            .apply()
        return load()
    }

    fun loadInstalledLaunchableApps(): List<InstalledAppEntry> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        return resolved
            .asSequence()
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                InstalledAppEntry(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    companion object {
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
