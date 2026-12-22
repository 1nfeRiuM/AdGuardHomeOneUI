package com.infer.adguardhome

import com.infer.adguardhome.data.api.ClientDto
import com.infer.adguardhome.data.api.DhcpStaticLeaseDto
import com.infer.adguardhome.data.api.RewriteEntryDto
import com.infer.adguardhome.data.api.NxdomainRetryDto
import com.infer.adguardhome.data.demo.DemoAdGuardRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRepositoryTest {

    @Test
    fun `demo repository supports full protection, rules, rewrites, clients, and dhcp flows`() = runTest {
        val repo = DemoAdGuardRepository()

        // Protection pause
        assertTrue(repo.setProtection(enabled = false, durationMs = 60_000L).isSuccess)
        val status = repo.getStatus().getOrThrow()
        assertFalse(status.protectionEnabled)
        assertEquals(60_000L, status.protectionDisabledDuration)

        // Toggle domain block & checkHost
        repo.toggleDomainRule("tracker.demo.org", block = true)
        val hostCheck = repo.checkHost("tracker.demo.org").getOrThrow()
        assertEquals("FilteredBlackList", hostCheck.reason)

        // Rewrites CRUD
        val entry = RewriteEntryDto("media.lan", "192.168.1.99")
        repo.addRewrite(entry)
        assertTrue(repo.getRewrites().getOrThrow().any { it.domain == "media.lan" })
        repo.deleteRewrite(entry)
        assertFalse(repo.getRewrites().getOrThrow().any { it.domain == "media.lan" })

        // Clients CRUD
        repo.addClient(ClientDto(name = "Test Phone", ids = listOf("192.168.1.201")))
        assertTrue(repo.getClients().getOrThrow().clients.any { it.name == "Test Phone" })
        repo.deleteClient("Test Phone")
        assertFalse(repo.getClients().getOrThrow().clients.any { it.name == "Test Phone" })

        // DHCP static lease
        val lease = DhcpStaticLeaseDto("AA:11:22:33:44:55", "192.168.1.77", "printer")
        repo.addStaticLease(lease)
        assertTrue(repo.getDhcpStatus().getOrThrow().staticLeases.any { it.ip == "192.168.1.77" })
    }
    @Test
    fun `demo retry save is independent of ordinary dns settings`() = runTest {
        val repo = DemoAdGuardRepository()
        val before = repo.getDnsInfo().getOrThrow()
        val retry = NxdomainRetryDto(true, listOf("x.com"), listOf("https://dns.example.com/dns-query"))
        assertTrue(repo.setNxdomainRetry(retry).isSuccess)
        assertEquals(before.copy(nxdomainRetry = retry), repo.getDnsInfo().getOrThrow())
        assertTrue(repo.setDnsConfig(before.copy(ratelimit = 50)).isSuccess)
        assertEquals(retry, repo.getDnsInfo().getOrThrow().nxdomainRetry)
        assertEquals(50, repo.getDnsInfo().getOrThrow().ratelimit)
        assertTrue(repo.setNxdomainRetry(retry.copy(enabled = false)).isSuccess)
        assertFalse(requireNotNull(repo.getDnsInfo().getOrThrow().nxdomainRetry).enabled)
    }
}
