package com.infer.adguardhome

import com.infer.adguardhome.data.api.NxdomainRetryDto
import com.infer.adguardhome.ui.settings.NxdomainRetryError
import com.infer.adguardhome.ui.settings.NxdomainRetryForm
import org.junit.Assert.*
import org.junit.Test

class NxdomainRetryFormTest {
    private val valid = NxdomainRetryForm(true, " X.COM\n twimg.com \n", "https://dns.example.com/dns-query\nhttps://freedns.controld.com/p0")

    @Test fun `valid form is normalized without changing retry order`() {
        assertNull(valid.validate())
        assertEquals(listOf("x.com", "twimg.com"), valid.toConfig().domains)
        assertEquals("https://dns.example.com/dns-query", valid.toConfig().upstreams.first())
        assertEquals(valid.toConfig(), NxdomainRetryForm(valid.toConfig()).toConfig())
    }

    @Test fun `disabled empty form is valid and enabled form needs both lists`() {
        assertNull(NxdomainRetryForm(NxdomainRetryDto()).validate())
        assertEquals(NxdomainRetryError.DOMAIN_COUNT, valid.copy(domains = "").validate())
        assertEquals(NxdomainRetryError.UPSTREAM_COUNT, valid.copy(upstreams = "").validate())
        assertEquals(NxdomainRetryError.DOMAIN_COUNT, valid.copy(domains = (1..65).joinToString("\n") { "n$it.com" }).validate())
    }

    @Test fun `malformed names and URLs are rejected`() {
        listOf("*.x.com", "localhost", "a.local", "x.com.", "x..com", "-x.com").forEach {
            assertEquals(NxdomainRetryError.DOMAIN, valid.copy(domains = it).validate())
        }
        listOf("http://dns.example.com/dns-query", "https://dns.example.com", "https://u:p@dns.example.com/dns-query", "https://dns.example.com/dns-query?q=1", "https://dns.example.com/dns-query#fragment").forEach {
            assertEquals(NxdomainRetryError.UPSTREAM, valid.copy(upstreams = it).validate())
        }
        assertEquals(NxdomainRetryError.DUPLICATE_UPSTREAM, valid.copy(upstreams = "https://dns.example.com/dns-query\nhttps://dns.example.com/dns-query").validate())
        assertEquals(NxdomainRetryError.UPSTREAM_COUNT, valid.copy(upstreams = valid.upstreams + "\nhttps://third.example.com/dns-query").validate())
    }
}
