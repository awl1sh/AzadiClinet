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
        val (items, total) = OnlineConfigsClient.parseConfigsResponse(sampleJson)
        assertEquals(1, total)
        assertEquals(1, items.size)
        assertEquals("DE", items[0].country)
        assertTrue(items[0].isCompatible)
    }
}
