package ir.co.azadi.clinet

import ir.co.azadi.clinet.online.OnlineConfigsClient
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config as RoboConfig

@RunWith(RobolectricTestRunner::class)
@RoboConfig(sdk = [34])
class NetworkAndOnlineConfigTest {

    @Test
    fun configBuildWithOptions_appliesDnsRoutingAndIpv6Block() {
        val vless = "vless://11111111-1111-1111-1111-111111111111@vpn.example.com:443?type=ws&security=tls#TestNode"
        val jsonStr = Config.buildWithOptions(
            vless,
            "9.9.9.9",
            "1.1.1.1",
            setOf("geosite:ir"),
            setOf("geosite:google"),
            true
        )
        val root = JSONObject(jsonStr)
        val dnsServers = root.getJSONObject("dns").getJSONArray("servers")
        assertEquals("9.9.9.9", dnsServers.getString(0))
        assertEquals("1.1.1.1", dnsServers.getString(1))

        val rules = root.getJSONObject("routing").getJSONArray("rules")
        assertEquals(3, rules.length())
        assertEquals("block", rules.getJSONObject(0).getString("outboundTag"))
        assertEquals("direct", rules.getJSONObject(1).getString("outboundTag"))
        assertEquals("proxy", rules.getJSONObject(2).getString("outboundTag"))
    }

    @Test
    fun configCatalogDefaultSources_excludesInsecHttpAndVelaBox() {
        assertTrue(ConfigCatalog.DEFAULT_SOURCES.isNotEmpty())
        for (source in ConfigCatalog.DEFAULT_SOURCES) {
            assertTrue("Source must be HTTPS: $source", source.startsWith("https://"))
            assertFalse(source.lowercase().contains("velabox"))
            assertFalse(source.lowercase().contains("valabox"))
        }
    }

    @Test
    fun vpnPreferencesRepository_validatesDnsAndSplitTunnel() {
        val context = RuntimeEnvironment.getApplication()
        val repo = VpnPreferencesRepository(context)

        assertTrue(repo.setDns("invalid-ip", "").isFailure)
        assertTrue(repo.setDns("1.1.1.1", "8.8.8.8").isSuccess)

        val updated = repo.setSplitTunnel("exclude", setOf("com.whatsapp", context.packageName))
        assertEquals("exclude", updated.splitTunnelMode)
        assertTrue(updated.splitTunnelPackages.contains("com.whatsapp"))
        assertFalse(updated.splitTunnelPackages.contains(context.packageName))
    }

    @Test
    fun onlineConfigsClient_parsesApiPayloadAndRespectsHttps() {
        assertNull(OnlineConfigsClient.normalizeBaseUrl("http://example.com"))
        assertNotNull(OnlineConfigsClient.normalizeBaseUrl("https://api.example.com/"))
        assertNotNull(OnlineConfigsClient.normalizeBaseUrl("http://127.0.0.1:4000"))

        val sampleJson = """
            {
              "total": 1,
              "items": [
                {
                  "id": 42,
                  "raw_config": "vless://22222222-2222-2222-2222-222222222222@de1.example.com:443?security=tls#DE-Node",
                  "protocol": "vless",
                  "name": "DE-Node",
                  "country": "DE",
                  "host": "de1.example.com",
                  "port": 443,
                  "source_name": "TestChannel",
                  "source_identifier": "testchannel"
                }
              ]
            }
        """.trimIndent()
        val parsed = OnlineConfigsClient.parseConfigsResponse(sampleJson)
        assertEquals(1, parsed.total)
        assertEquals(1, parsed.items.size)
        assertEquals("DE", parsed.items[0].country)
        assertTrue(parsed.items[0].isCompatible)
    }

    @Test
    fun onlineConfigsClient_parsesPhpPanelSchemasSplitsConcatenatedLinksAndDeduplicates() {
        val statusJson = """
            {
              "success": true,
              "worker_enabled": true,
              "worker": {
                "started_at": "2026-12-18 18:53:09",
                "finished_at": "2026-12-18 18:53:12",
                "status": "success",
                "message": "{\"channels\":2,\"new\":4,\"invalid\":0,\"errors\":0}"
              },
              "configs": { "total": 15, "approved": 13 }
            }
        """.trimIndent()
        val status = OnlineConfigsClient.parseSyncStatusResponse(statusJson)
        assertTrue(status.workerEnabled)
        assertEquals(13, status.approvedConfigs)
        assertEquals(15, status.totalConfigs)
        assertEquals(2, status.activeChannels)
        assertEquals("success", status.workerStatus)

        val sourcesJson = """
            {
              "success": true,
              "data": [
                {
                  "username": "v2rayngvpn",
                  "title": "V2RayNG Channel",
                  "last_checked_at": "2026-12-18 18:53:11",
                  "last_error": null
                }
              ]
            }
        """.trimIndent()
        val sources = OnlineConfigsClient.parseSourcesResponse(sourcesJson)
        assertEquals(1, sources.size)
        assertEquals("v2rayngvpn", sources[0].identifier)
        assertEquals("V2RayNG Channel", sources[0].name)
        assertEquals("", sources[0].lastError)

        val phpConfigsJson = """
            {
              "success": true,
              "data": [
                {
                  "id": "13",
                  "protocol": "ss",
                  "config": "ss://YWVzLTI1Ni1nY206cGFzcw==@198.51.100.1:8388#NodeA vless://11111111-1111-1111-1111-111111111111@198.51.100.2:443?security=tls#NodeB",
                  "name": null,
                  "source": "v2rayngvpn",
                  "updated_at": "2026-12-18 18:40:21"
                },
                {
                  "id": "14",
                  "protocol": "vless",
                  "config": "vless://11111111-1111-1111-1111-111111111111@198.51.100.2:443?security=tls#NodeB",
                  "name": "Duplicate NodeB",
                  "status": "approved",
                  "source": "v2rayngvpn"
                },
                {
                  "id": "15",
                  "protocol": "vless",
                  "config": "vless://33333333-3333-3333-3333-333333333333@198.51.100.3:443?security=tls#Pending",
                  "status": "pending"
                }
              ],
              "pagination": { "page": 1, "limit": 85, "total": 13, "since_id": 0 }
            }
        """.trimIndent()
        val parsedPhp = OnlineConfigsClient.parseConfigsResponse(phpConfigsJson)
        // Concatenated row split into SS + VLESS, duplicate NodeB deduplicated, pending excluded -> 2 items
        assertEquals(2, parsedPhp.items.size)
        assertTrue(parsedPhp.items.any { it.protocol == "VLESS" && it.id == 14L })
        assertTrue(parsedPhp.items.any { it.protocol == "SS" })
        assertFalse(parsedPhp.items.any { it.rawConfig.contains("33333333") })
        assertTrue(
            ConfigCatalog.DEFAULT_SOURCES.any {
                it.contains("gitverse.ru/api/repos/flaafix/AetrisVPN_Black_list/raw/branch/master/configs.txt")
            }
        )
        assertEquals(
            "https://hajirobot.ir/azadivpn/public/api/v1/configs.php",
            OnlineConfigsClient.buildPhpEndpointUrl("https://hajirobot.ir/azadivpn/public/api/v1", "configs.php")
        )
    }
}
