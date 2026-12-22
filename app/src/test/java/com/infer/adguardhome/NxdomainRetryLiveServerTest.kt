package com.infer.adguardhome

import com.infer.adguardhome.core.network.AdGuardClientFactory
import com.infer.adguardhome.data.api.NxdomainRetryDto
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.LiveAdGuardRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Optional real-server check. Only set these variables for disposable loopback test servers. */
class NxdomainRetryLiveServerTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = true; explicitNulls = false }

    private fun repository(variable: String): LiveAdGuardRepository {
        val port = System.getenv(variable)?.toIntOrNull()
        assumeTrue("No disposable loopback server configured", port != null && port in 1024..65535)
        return LiveAdGuardRepository(AdGuardClientFactory(json).buildService(
            ServerConfig(name = "Disposable test server", protocol = "http", host = "127.0.0.1", port = requireNotNull(port))
        ))
    }

    @Test fun `real preview three updates only retry and round trips disable`() = runTest {
        val repo = repository("AGH_TEST_NXDOMAIN_PORT")
        val before = repo.getDnsInfo().getOrThrow()
        val original = requireNotNull(before.nxdomainRetry)
        val enabled = NxdomainRetryDto(true, listOf("x.com", "twimg.com"), listOf("https://dns.example.com/dns-query", "https://freedns.controld.com/p0"))
        try {
            repo.setNxdomainRetry(enabled).getOrThrow()
            val after = repo.getDnsInfo().getOrThrow()
            assertEquals(enabled, after.nxdomainRetry)
            assertEquals(before.copy(nxdomainRetry = enabled), after)
            repo.setNxdomainRetry(enabled.copy(enabled = false)).getOrThrow()
            assertEquals(enabled.copy(enabled = false), repo.getDnsInfo().getOrThrow().nxdomainRetry)
        } finally {
            repo.setNxdomainRetry(original).getOrThrow()
        }
    }

    @Test fun `real preview two does not expose retry settings`() = runTest {
        val repo = repository("AGH_TEST_OLD_PORT")
        assertNull(repo.getDnsInfo().getOrThrow().nxdomainRetry)
    }
}
