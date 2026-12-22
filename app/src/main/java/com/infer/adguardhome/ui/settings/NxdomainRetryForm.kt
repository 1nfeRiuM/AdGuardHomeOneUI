package com.infer.adguardhome.ui.settings

import com.infer.adguardhome.data.api.NxdomainRetryDto
import java.net.URI
import java.util.Locale

/** Client-side checks for obvious mistakes. The server validates public suffixes. */
internal enum class NxdomainRetryError { DOMAIN_COUNT, UPSTREAM_COUNT, DOMAIN, UPSTREAM, DUPLICATE_UPSTREAM }

internal data class NxdomainRetryForm(
    val enabled: Boolean,
    val domains: String,
    val upstreams: String,
) {
    constructor(config: NxdomainRetryDto) : this(
        config.enabled, config.domains.joinToString("\n"), config.upstreams.joinToString("\n"),
    )

    fun toConfig() = NxdomainRetryDto(
        enabled = enabled,
        domains = domains.lines().map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() },
        upstreams = upstreams.lines().map { it.trim() }.filter { it.isNotEmpty() },
    )

    fun validate(): NxdomainRetryError? {
        val config = toConfig()
        if (config.domains.size > 64 || (enabled && config.domains.isEmpty())) return NxdomainRetryError.DOMAIN_COUNT
        if (config.upstreams.size > 2 || (enabled && config.upstreams.isEmpty())) return NxdomainRetryError.UPSTREAM_COUNT
        if (config.domains.any { !isDomain(it) }) return NxdomainRetryError.DOMAIN
        if (config.upstreams.any { !isHttpsUpstream(it) }) return NxdomainRetryError.UPSTREAM
        if (config.upstreams.distinct().size != config.upstreams.size) return NxdomainRetryError.DUPLICATE_UPSTREAM
        return null
    }

    companion object {
        val xDomains = listOf("x.com", "twitter.com", "twimg.com", "t.co")
        val recommendedUpstreams = listOf(
            "https://unfiltered.adguard-dns.com/dns-query",
            "https://freedns.controld.com/p0",
        )
        private val label = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")

        private fun isDomain(value: String): Boolean {
            val labels = value.split('.')
            return value.length <= 253 && labels.size >= 2 && labels.all(label::matches) &&
                labels.last().any { it in 'a'..'z' } && labels.last() !in setOf("local", "localhost", "arpa", "invalid", "test")
        }

        private fun isHttpsUpstream(value: String): Boolean = runCatching {
            val uri = URI(value)
            value.startsWith("https://") && uri.host?.isNotEmpty() == true &&
                !uri.rawAuthority.endsWith(":") && (uri.port == -1 || uri.port in 1..65535) &&
                uri.rawPath?.isNotEmpty() == true && uri.rawUserInfo == null &&
                uri.rawQuery == null && uri.rawFragment == null && value.none(Char::isWhitespace)
        }.getOrDefault(false)
    }
}
