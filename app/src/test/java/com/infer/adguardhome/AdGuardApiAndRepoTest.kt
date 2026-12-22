package com.infer.adguardhome

import com.infer.adguardhome.core.network.AdGuardClientFactory
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.DomainRuleHelper
import com.infer.adguardhome.data.repository.LiveAdGuardRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AdGuardApiAndRepoTest {

    private lateinit var mockServer: MockWebServer
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
    }

    @Test
    fun `server config builds normalized base url with reverse proxy path`() {
        val cfg = ServerConfig(
            name = "Home",
            protocol = "https",
            host = "https://dns.example.com/",
            port = 443,
            basePath = "/adguard/",
        )
        assertEquals("https://dns.example.com/adguard/", cfg.buildBaseUrl())

        val cfgPort = ServerConfig(
            name = "LAN",
            protocol = "http",
            host = "192.168.1.2",
            port = 3000,
        )
        assertEquals("http://192.168.1.2:3000/", cfgPort.buildBaseUrl())
    }

    @Test
    fun `domain rule helper toggles block and allow cleanly without duplicates`() {
        val initial = listOf("||ads.test^", "@@||good.test^")
        val blocked = DomainRuleHelper.buildUpdatedRules(initial, "good.test.", block = true)
        assertEquals(listOf("||ads.test^", "||good.test^"), blocked)

        val allowed = DomainRuleHelper.buildUpdatedRules(blocked, "ads.test", block = false)
        assertEquals(listOf("||good.test^", "@@||ads.test^"), allowed)
    }

    @Test
    fun `live repository sends basic auth header and parses status`() = runTest {
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"version":"v0.107.56","protection_enabled":true,"dns_port":53,"running":true}""")
        )

        val cfg = ServerConfig(
            name = "Test",
            protocol = "http",
            host = mockServer.hostName,
            port = mockServer.port,
            basePath = "/agh",
            username = "admin",
            password = "secret",
        )
        val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(cfg))
        val result = repo.getStatus()

        assertTrue(result.isSuccess)
        assertEquals("v0.107.56", result.getOrNull()?.version)
        assertEquals(true, result.getOrNull()?.protectionEnabled)

        val recorded = mockServer.takeRequest()
        assertEquals("/agh/control/status", recorded.path)
        assertTrue(recorded.getHeader("Authorization")?.startsWith("Basic ") == true)
    }

    @Test
    fun `blocked services falls back to legacy endpoint on 404`() = runTest {
        mockServer.enqueue(MockResponse().setResponseCode(404))
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""["youtube","tiktok"]""")
        )

        val cfg = ServerConfig(
            name = "Legacy",
            protocol = "http",
            host = mockServer.hostName,
            port = mockServer.port,
        )
        val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(cfg))
        val res = repo.getBlockedServicesConfig()

        assertTrue(res.isSuccess)
        assertEquals(listOf("youtube", "tiktok"), res.getOrNull()?.ids)
    }

    @Test
    fun `setUserRules sends exact application json content type without charset`() = runTest {
        mockServer.enqueue(MockResponse().setResponseCode(200))

        val cfg = ServerConfig(
            name = "StrictAGH",
            protocol = "http",
            host = mockServer.hostName,
            port = mockServer.port,
        )
        val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(cfg))
        val res = repo.setUserRules(listOf("||chatgpt.com^\$dnsrewrite=185.58.204.40"))

        assertTrue(res.isSuccess)
        val recorded = mockServer.takeRequest()
        assertEquals("/control/filtering/set_rules", recorded.path)
        assertEquals("application/json", recorded.getHeader("Content-Type"))
    }
    @Test
    fun `retry is discovered through dns info and saves only the retry object`() = runTest {
        val cfg = ServerConfig(name = "Fork", protocol = "http", host = mockServer.hostName, port = mockServer.port)
        val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(cfg))
        mockServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"dnssec_enabled":true,"upstream_dns":["1.1.1.1"],"nxdomain_retry":{"enabled":true,"domains":["x.com"],"upstreams":["https://dns.example.com/dns-query"]}}"""))
        val info = repo.getDnsInfo().getOrThrow()
        assertEquals(true, info.nxdomainRetry?.enabled)
        assertEquals(listOf("x.com"), info.nxdomainRetry?.domains)
        assertTrue(info.dnssecEnabled)
        assertEquals("/control/dns_info", mockServer.takeRequest().path)
        mockServer.enqueue(MockResponse().setResponseCode(200))
        val retry = requireNotNull(info.nxdomainRetry).copy(enabled = false)
        assertTrue(repo.setNxdomainRetry(retry).isSuccess)
        val req = mockServer.takeRequest()
        assertEquals("/control/dns_config", req.path)
        assertEquals("application/json", req.getHeader("Content-Type"))
        assertEquals(json.parseToJsonElement("""{"nxdomain_retry":{"enabled":false,"domains":["x.com"],"upstreams":["https://dns.example.com/dns-query"]}}"""), json.parseToJsonElement(req.body.readUtf8()))
        mockServer.enqueue(MockResponse().setResponseCode(200))
        assertTrue(repo.setDnsConfig(info.copy(ratelimit = 100)).isSuccess)
        val ordinary = mockServer.takeRequest().body.readUtf8()
        assertTrue(!ordinary.contains("nxdomain_retry"))
        assertTrue(ordinary.contains("\"ratelimit\":100"))
    }

    @Test
    fun `stock server has no retry and standard dns saves omit the extension`() = runTest {
        val cfg = ServerConfig(name = "Stock", protocol = "http", host = mockServer.hostName, port = mockServer.port)
        val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(cfg))
        mockServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"upstream_dns":["1.1.1.1"]}"""))
        val info = repo.getDnsInfo().getOrThrow()
        assertEquals(null, info.nxdomainRetry)
        mockServer.takeRequest()
        mockServer.enqueue(MockResponse().setResponseCode(200))
        assertTrue(repo.setDnsConfig(info).isSuccess)
        assertTrue(!mockServer.takeRequest().body.readUtf8().contains("nxdomain_retry"))
    }

}
