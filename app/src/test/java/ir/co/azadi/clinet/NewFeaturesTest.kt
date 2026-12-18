package ir.co.azadi.clinet

import androidx.compose.ui.unit.LayoutDirection
import ir.co.azadi.clinet.diagnostics.NetworkAndDeviceInspector
import ir.co.azadi.clinet.firefox.FirefoxVpnClient
import ir.co.azadi.clinet.ui.i18n.layoutDirectionForLanguage
import ir.co.azadi.clinet.ui.i18n.stringsForLanguage
import ir.co.azadi.clinet.ui.screens.ManualConfigValidator
import ir.co.azadi.clinet.ui.theme.AzadiThemePreset
import ir.co.azadi.clinet.vpn.AetherConfig
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config as RoboConfig

@RunWith(RobolectricTestRunner::class)
@RoboConfig(sdk = [34])
class NewFeaturesTest {

    @Test
    fun configCatalog_brandsNamesStripsHandlesAndDetectsCountries() {
        val vless = "vless://11111111-1111-1111-1111-111111111111@de.example.com:443?security=tls#%F0%9F%87%A9%F0%9F%87%AA%20Germany%20Fast%20%40SomeChannel"
        val display = ConfigCatalog.displayName(vless)
        assertTrue(display.startsWith("AzadiVPN"))
        assertFalse(display.contains("@SomeChannel"))
        assertEquals("DE", ConfigCatalog.detectCountryCode(display, vless))

        val warpName = "AzadiVPN • WARP Endpoint"
        assertEquals("WARP", ConfigCatalog.detectCountryCode(warpName, "vless://1111@warp.example:443#WARP"))
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("test.configs/warp") })
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("hamedp-71/Masque-Warp/refs/heads/main/hp.txt") })
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("hamedp-71/Clash-hp/refs/heads/main/hp.txt") })
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("Serverless") })
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("MITM-DomainFronting") })
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.any { it.contains("Free-Configs") })

        val sanitized = ConfigCatalog.displayName("vless://11111111-1111-1111-1111-111111111111@us.example.com:443?security=tls#PattNG%20Node")
        assertFalse(sanitized.contains("PattNG", ignoreCase = true))
        assertTrue(sanitized.startsWith("AzadiVPN"))
    }

    @Test
    fun configBuildWithOptions_appliesIranDatGeoRulesWhenEnabled() {
        val vless = "vless://11111111-1111-1111-1111-111111111111@vpn.example.com:443?type=ws&security=tls#TestNode"
        val withDatJson = JSONObject(
            Config.buildWithOptions(
                vless,
                "1.1.1.1",
                "",
                null,
                null,
                true,
                true,
                true
            )
        )
        val rules = withDatJson.getJSONObject("routing").getJSONArray("rules")
        assertTrue(rules.length() >= 3)
        var hasAdsBlock = false
        var hasIrDirect = false
        for (i in 0 until rules.length()) {
            val r = rules.getJSONObject(i)
            val domains = r.optJSONArray("domain")?.toString().orEmpty()
            if (r.optString("outboundTag") == "block" && domains.contains("ext:iran.dat:ads")) {
                hasAdsBlock = true
            }
            if (r.optString("outboundTag") == "direct" && domains.contains("ext:iran.dat:ir")) {
                hasIrDirect = true
            }
        }
        assertTrue(hasAdsBlock)
        assertTrue(hasIrDirect)
    }

    @Test
    fun configBuildWithAdvancedOptions_supportsCipherSuitesUnsafeUnencryptedAndChains() {
        // 1. VLESS public unencrypted + cipherSuites + fp=unsafe
        val trojanTlsUnsafe = "trojan://secretpass@public.example.com:443?type=ws&security=tls&fp=unsafe&cipherSuites=TLS_AES_128_GCM_SHA256#UnsafeTest"
        val opts = Config.BuildOptions().apply {
            defaultFingerprint = "chrome"
            cipherSuites = "TLS_AES_256_GCM_SHA384"
            allowUnencryptedPublic = true
        }
        val tlsJson = JSONObject(Config.buildWithAdvancedOptions(trojanTlsUnsafe, opts))
        val proxyOut = tlsJson.getJSONArray("outbounds").getJSONObject(0)
        val tlsSettings = proxyOut.getJSONObject("streamSettings").getJSONObject("tlsSettings")
        assertEquals("unsafe", tlsSettings.getString("fingerprint"))
        assertTrue(tlsSettings.getBoolean("allowInsecure"))
        assertEquals("TLS_AES_128_GCM_SHA256", tlsSettings.getString("cipherSuites"))

        // 2. Unencrypted public VLESS and Trojan
        val vlessNone = "vless://11111111-1111-1111-1111-111111111111@203.0.113.10:80?type=tcp&security=none#PublicVlessNone"
        val trojanNone = "trojan://mypass@203.0.113.11:80?type=ws&security=none#PublicTrojanNone"
        val vlessNoneJson = JSONObject(Config.buildWithAdvancedOptions(vlessNone, opts))
        val trojanNoneJson = JSONObject(Config.buildWithAdvancedOptions(trojanNone, opts))
        assertEquals("none", vlessNoneJson.getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings").getString("security"))
        assertEquals("none", trojanNoneJson.getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings").getString("security"))

        // 3. Multi-hop Chain dialerProxy wiring
        val chainUri = Config.encodeChainUri(listOf("aether", vlessNone, "tor"), "Test Chain")
        assertTrue(Config.isChainConfig(chainUri))
        val chainJson = JSONObject(Config.buildWithAdvancedOptions(chainUri, opts))
        val outbounds = chainJson.getJSONArray("outbounds")
        assertEquals("proxy", outbounds.getJSONObject(0).getString("tag"))
        assertTrue(outbounds.getJSONObject(0).getJSONObject("streamSettings").getJSONObject("sockopt").has("dialerProxy"))

        // 4. Aether Windscribe/Proton Carrier outbound
        val carrierOpts = Config.BuildOptions().apply {
            aetherCarrierOutput = "windscribe"
            carrierExitHost = "socks.windscribe.example"
            carrierExitPort = 1080
        }
        val carrierJson = JSONObject(Config.buildWithAdvancedOptions("aether", carrierOpts))
        val carrierOutbounds = carrierJson.getJSONArray("outbounds")
        assertEquals("proxy", carrierOutbounds.getJSONObject(0).getString("tag"))
        assertEquals("aether_carrier", carrierOutbounds.getJSONObject(0).getJSONObject("streamSettings").getJSONObject("sockopt").getString("dialerProxy"))
        assertEquals("aether_carrier", carrierOutbounds.getJSONObject(1).getString("tag"))
    }

    @Test
    fun aetherConfig_migratesRetiredSnisAndSyncsWarpDefaults() {
        assertEquals("www.aparat.ir", AetherConfig.migrateSni("www.cloudflare.com"))
        assertEquals("www.aparat.ir", AetherConfig.migrateSni("chatgpt.com"))
        assertEquals("www.aparat.ir", AetherConfig.migrateSni("www.chess.com"))
        assertEquals("snapp.ir", AetherConfig.migrateSni("snapp.ir"))

        val context = RuntimeEnvironment.getApplication()
        val repo = VpnPreferencesRepository(context)
        val saved = repo.saveAetherConfig(
            AetherConfig(
                sni = "chatgpt.com",
                http3Opener = "stun",
                tlsFingerprint = "chrome",
                dialMode = "mobile_mci",
                carrierOutput = "proton"
            )
        )
        assertEquals("masque", saved.aether.protocol)
        assertEquals("http3", saved.aether.transport)
        assertEquals("www.aparat.ir", saved.aether.sni)
        assertEquals("stun", saved.aether.http3Opener)
        assertEquals("chrome", saved.aether.tlsFingerprint)
        assertTrue(saved.aether.warpSynced)
    }

    @Test
    fun manualConfigValidator_validatesVlessVmessTrojanAndShadowsocks() {
        val vlessOk = ManualConfigValidator.validateAndBuild(
            protocol = "vless",
            remark = "Node1",
            address = "vpn.example.com",
            portText = "443",
            credential = "11111111-1111-1111-1111-111111111111",
            ssMethod = "",
            socksUser = "",
            network = "ws",
            security = "tls",
            sni = "www.aparat.ir",
            hostHeader = "vpn.example.com",
            path = "/ws",
            fingerprint = "chrome",
            cipherSuites = "TLS_AES_128_GCM_SHA256",
            echEnabled = true,
            realityPublicKey = "",
            realityShortId = "",
            flow = ""
        )
        assertTrue(vlessOk.isValid)
        assertTrue(vlessOk.generatedUri.startsWith("vless://"))

        val trojanNoneOk = ManualConfigValidator.validateAndBuild(
            protocol = "trojan",
            remark = "TrojanOpen",
            address = "203.0.113.20",
            portText = "80",
            credential = "strongpass",
            ssMethod = "",
            socksUser = "",
            network = "tcp",
            security = "none",
            sni = "",
            hostHeader = "",
            path = "",
            fingerprint = "chrome",
            cipherSuites = "",
            echEnabled = false,
            realityPublicKey = "",
            realityShortId = "",
            flow = ""
        )
        assertTrue(trojanNoneOk.isValid)
        assertTrue(trojanNoneOk.generatedUri.contains("security=none"))

        val vmessOk = ManualConfigValidator.validateAndBuild(
            protocol = "vmess",
            remark = "VM1",
            address = "vm.example.com",
            portText = "443",
            credential = "11111111-1111-1111-1111-111111111111",
            ssMethod = "",
            socksUser = "",
            network = "ws",
            security = "tls",
            sni = "www.aparat.ir",
            hostHeader = "",
            path = "/",
            fingerprint = "chrome",
            cipherSuites = "",
            echEnabled = false,
            realityPublicKey = "",
            realityShortId = "",
            flow = ""
        )
        assertTrue(vmessOk.isValid)
        assertTrue(vmessOk.generatedUri.startsWith("vmess://"))

        val ssOk = ManualConfigValidator.validateAndBuild(
            protocol = "ss",
            remark = "SS1",
            address = "ss.example.com",
            portText = "8388",
            credential = "sspassword",
            ssMethod = "aes-256-gcm",
            socksUser = "",
            network = "tcp",
            security = "none",
            sni = "",
            hostHeader = "",
            path = "",
            fingerprint = "chrome",
            cipherSuites = "",
            echEnabled = false,
            realityPublicKey = "",
            realityShortId = "",
            flow = ""
        )
        assertTrue(ssOk.isValid)
        assertTrue(ssOk.generatedUri.startsWith("ss://"))

        val invalidPort = ManualConfigValidator.validateAndBuild(
            protocol = "vless",
            remark = "Bad",
            address = "vpn.example.com",
            portText = "99999",
            credential = "11111111-1111-1111-1111-111111111111",
            ssMethod = "",
            socksUser = "",
            network = "tcp",
            security = "none",
            sni = "",
            hostHeader = "",
            path = "",
            fingerprint = "chrome",
            cipherSuites = "",
            echEnabled = false,
            realityPublicKey = "",
            realityShortId = "",
            flow = ""
        )
        assertFalse(invalidPort.isValid)
    }

    @Test
    fun firefoxVpnClient_parsesMozillaServerListAndSkipsQuarantined() {
        val context = RuntimeEnvironment.getApplication()
        val client = FirefoxVpnClient(context)
        val sampleMozillaJson = """
            {
              "data": [
                {
                  "name": "Germany",
                  "code": "de",
                  "cities": [
                    {
                      "name": "Berlin",
                      "servers": [
                        {
                          "hostname": "de-ber-wg-001.mullvad.net",
                          "port": 443,
                          "quarantined": false,
                          "protocols": [
                            { "host": "de-ber-proxy-1.fastly.example", "port": 443 }
                          ]
                        },
                        {
                          "hostname": "de-ber-bad-002.mullvad.net",
                          "port": 443,
                          "quarantined": true
                        }
                      ]
                    }
                  ]
                },
                {
                  "name": "Recommended",
                  "code": "rec",
                  "cities": []
                }
              ]
            }
        """.trimIndent()

        val servers = client.parseServerListJson(sampleMozillaJson)
        assertEquals(1, servers.size)
        assertEquals("DE", servers[0].countryCode)
        assertEquals("Germany", servers[0].countryName)
        assertEquals("Berlin", servers[0].cityName)
        assertEquals("de-ber-proxy-1.fastly.example", servers[0].hostname)
        assertEquals(443, servers[0].port)
    }

    @Test
    fun appStringsAndLayoutDirection_switchAcrossLanguagesIncludingPashtoAndPtPt() {
        assertEquals(LayoutDirection.Rtl, layoutDirectionForLanguage("fa"))
        assertEquals(LayoutDirection.Rtl, layoutDirectionForLanguage("ar"))
        assertEquals(LayoutDirection.Rtl, layoutDirectionForLanguage("ps"))
        assertEquals(LayoutDirection.Ltr, layoutDirectionForLanguage("en"))
        assertEquals(LayoutDirection.Ltr, layoutDirectionForLanguage("de"))
        assertEquals(LayoutDirection.Ltr, layoutDirectionForLanguage("pt-pt"))

        val fa = stringsForLanguage("fa")
        val en = stringsForLanguage("en")
        val ps = stringsForLanguage("ps")
        val ptPt = stringsForLanguage("pt-pt")
        assertNotEquals(fa.connectBtn, en.connectBtn)
        assertEquals("Connect", en.connectBtn)
        assertEquals("اتصال", fa.connectBtn)
        assertEquals("نښلول", ps.connectBtn)
        assertEquals("Ligar", ptPt.connectBtn)
    }

    @Test
    fun vpnPrefsThemeAndDeviceId_behaveAsExpected() {
        val context = RuntimeEnvironment.getApplication()
        val repo = VpnPreferencesRepository(context)
        assertTrue(repo.setDohUrl("http://insecure.dns").isFailure)
        assertTrue(repo.setDohUrl("https://dns.google/dns-query").isSuccess)
        val afterIran = repo.setIranRoutingEnabled(true)
        assertTrue(afterIran.iranRoutingEnabled)

        assertEquals(AzadiThemePreset.MIDNIGHT_DARK, AzadiThemePreset.fromId("midnight_dark"))
        assertEquals(AzadiThemePreset.OCEAN_GLASS, AzadiThemePreset.fromId("unknown"))

        val inspector = NetworkAndDeviceInspector(context)
        val id1 = inspector.getOrCreateAppDeviceId()
        val id2 = inspector.getOrCreateAppDeviceId()
        assertTrue(id1.startsWith("AZD-"))
        assertEquals(id1, id2)

        val syncClampedHigh = repo.setAutoSyncIntervalHours(999)
        assertEquals(168, syncClampedHigh.autoSyncIntervalHours)
        val syncClampedLow = repo.setAutoSyncIntervalHours(0)
        assertEquals(1, syncClampedLow.autoSyncIntervalHours)

        val fontUpdated = repo.setFontPreset("google_sans")
        assertEquals("google_sans", fontUpdated.fontPreset)

        val brokenUpdated = repo.setAutoRemoveBrokenConfigs(true)
        assertTrue(brokenUpdated.autoRemoveBrokenConfigs)

        assertEquals(
            "https://example.com/sub.txt",
            QrScannerActivity.extractSupportedPayload("  https://example.com/sub.txt ")
        )
        assertEquals(
            "vless://11111111-1111-1111-1111-111111111111@vpn.example.com:443#Node",
            QrScannerActivity.extractSupportedPayload("vless://11111111-1111-1111-1111-111111111111@vpn.example.com:443#Node")
        )
        assertEquals(null, QrScannerActivity.extractSupportedPayload("not a valid link"))
    }
}
