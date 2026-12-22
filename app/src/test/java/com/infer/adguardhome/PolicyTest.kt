package com.infer.adguardhome

import com.infer.adguardhome.core.network.AdGuardClientFactory
import com.infer.adguardhome.data.api.ClientDto
import com.infer.adguardhome.data.api.DnsPolicy
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.LiveAdGuardRepository
import com.infer.adguardhome.ui.clients.PolicyForm
import com.infer.adguardhome.ui.clients.randomId
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class PolicyTest {
    @Test
    fun rulesAndLimits() {
        val form = PolicyForm(DnsPolicy()).copy(
            records = "*.example.org A 192.0.2.1\n*.example.org AAAA ::1\na.test CNAME b.test\nc.test NXDOMAIN",
            expires = "2028-01-01T00:00:00Z", monthly = "1000000000000",
        )
        assertEquals(4, form.parse().rewrites.size)
        assertEquals(form.parse(), PolicyForm(form.parse()).parse())
        assertTrue(randomId().matches(Regex("[0-9a-f]{32}")))
        for (invalid in listOf(
            form.copy(burst = "1"), form.copy(rate = "-1"), form.copy(monthly = "1000000000001"),
            form.copy(expires = "2027-01-01"), form.copy(allowed = "https://example.org"),
            form.copy(records = "x.test AAAA 127.0.0.1"), form.copy(records = "x.test NXDOMAIN extra"),
            form.copy(records = "x.test CNAME y.test\nx.test A 192.0.2.1"),
        )) assertTrue(runCatching { invalid.parse() }.isFailure)
    }

    @Test
    fun readAndWriteClients() = runTest {
        MockWebServer().use { mock ->
            mock.start()
            val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false; encodeDefaults = true }
            val config = ServerConfig(name = "test", protocol = "http", host = mock.hostName, port = mock.port)
            val repo = LiveAdGuardRepository(AdGuardClientFactory(json).buildService(config))
            mock.enqueue(MockResponse().setBody("""{"clients":[{"name":"old","ids":["abc"],"tags":["device_phone"],"upstreams":null,"dns_policy":{"rate":7,"rewrites":null},"dns_policy_usage":{"today":42}}]}"""))
            val c = repo.getClients().getOrThrow().clients.single()
            assertEquals("/control/clients", mock.takeRequest().path)
            assertEquals(42L, c.usage?.today)
            assertEquals(7, c.policy?.rate)
            mock.enqueue(MockResponse().setBody("OK"))
            repo.updateClient(c.name, c.copy(policy = DnsPolicy())).getOrThrow()
            val update = mock.takeRequest()
            assertEquals("/control/clients/update", update.path)
            val body = update.body.readUtf8()
            assertTrue(body.contains("device_phone"))
            assertTrue(body.contains("\"rate\":0"))
            assertFalse(body.contains("dns_policy_usage"))
            mock.enqueue(MockResponse().setBody("OK"))
            repo.addClient(ClientDto(name = "stock", ids = listOf("abc"))).getOrThrow()
            assertFalse(mock.takeRequest().body.readUtf8().contains("dns_policy"))
        }
    }
}
