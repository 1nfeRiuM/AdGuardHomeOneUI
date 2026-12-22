package com.infer.adguardhome.data.demo

import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.DashboardBundle
import com.infer.adguardhome.data.repository.DomainRuleHelper
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Full stateful in-memory AdGuard Home mock server so users can explore and test
 * every single screen, chart, filter, client, DHCP lease, and TLS setting immediately.
 */
@Singleton
class DemoAdGuardRepository @Inject constructor() : AdGuardRepository {

    private var status = ServerStatusDto(
        dnsAddresses = listOf("192.168.1.2", "fe80::1"),
        dnsPort = 53,
        httpPort = 3000,
        protectionEnabled = true,
        dhcpAvailable = true,
        running = true,
        version = "v0.107.56",
        language = "ru",
    )

    private var safeBrowsing = true
    private var parental = false
    private var safeSearch = SafeSearchConfigDto(enabled = false)

    private var statsConfig = StatsConfigDto(enabled = true, interval = 86_400_000L, ignored = listOf("home.lan"))
    private var queryLogConfig = QueryLogConfigDto(enabled = true, interval = 604_800_000L, anonymizeClientIp = false)

    private var stats = StatsDto(
        timeUnits = "hours",
        numDnsQueries = 48_920,
        numBlockedFiltering = 12_718,
        numReplacedSafeBrowsing = 43,
        numReplacedSafeSearch = 18,
        numReplacedParental = 0,
        avgProcessingTime = 0.0142,
        topQueriedDomains = listOf(
            mapOf("api.samsungcloud.com" to 3420L),
            mapOf("mtalk.google.com" to 2890L),
            mapOf("connectivitycheck.gstatic.com" to 2140L),
            mapOf("api.telegram.org" to 1960L),
            mapOf("youtubei.googleapis.com" to 1640L),
            mapOf("github.com" to 1210L),
        ),
        topBlockedDomains = listOf(
            mapOf("pagead2.googlesyndication.com" to 2640L),
            mapOf("metrics.icloud.com" to 1890L),
            mapOf("mc.yandex.ru" to 1710L),
            mapOf("ads.tiktok.com" to 1320L),
            mapOf("graph.instagram.com" to 980L),
            mapOf("telemetry.samsung.com" to 815L),
        ),
        topClients = listOf(
            mapOf("192.168.1.14" to 16_420L),
            mapOf("192.168.1.21" to 11_880L),
            mapOf("192.168.1.35" to 9_340L),
            mapOf("192.168.1.50" to 6_110L),
            mapOf("192.168.1.88" to 5_170L),
        ),
        topUpstreamsResponses = listOf(
            mapOf("quic://dns.adguard-dns.com" to 29_400L),
            mapOf("https://cloudflare-dns.com/dns-query" to 14_820L),
            mapOf("tls://dns.quad9.net" to 4_700L),
        ),
        topUpstreamsAvgTime = listOf(
            mapOf("quic://dns.adguard-dns.com" to 0.0124),
            mapOf("https://cloudflare-dns.com/dns-query" to 0.0158),
            mapOf("tls://dns.quad9.net" to 0.0211),
        ),
        dnsQueries = listOf(1420, 1210, 980, 840, 790, 910, 1340, 1890, 2410, 2680, 2540, 2320, 2190, 2480, 2610, 2750, 2940, 3120, 2890, 2640, 2380, 2110, 1840, 1640),
        blockedFiltering = listOf(380, 310, 240, 195, 180, 220, 340, 520, 680, 740, 690, 610, 560, 640, 710, 730, 790, 845, 760, 680, 610, 520, 440, 398),
        replacedSafeBrowsing = listOf(1, 0, 0, 0, 1, 0, 2, 3, 4, 2, 1, 3, 2, 1, 4, 2, 3, 4, 2, 3, 2, 1, 1, 1),
        replacedParental = List(24) { 0L },
    )

    private var filtering = FilteringStatusDto(
        enabled = true,
        interval = 24,
        filters = listOf(
            FilterListDto(1, true, "https://adguardteam.github.io/HostlistsRegistry/assets/filter_1.txt", "AdGuard DNS filter", 64_128, "2026-11-28T14:00:00Z"),
            FilterListDto(2, true, "https://adguardteam.github.io/HostlistsRegistry/assets/filter_2.txt", "AdAway Default Blocklist", 7_420, "2026-11-28T14:00:00Z"),
            FilterListDto(3, true, "https://big.oisd.nl", "OISD Big Blocklist", 218_540, "2026-11-28T12:30:00Z"),
            FilterListDto(4, false, "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/adblock/pro.txt", "HaGeZi Multi PRO", 184_300, "2026-11-27T18:00:00Z"),
        ),
        whitelistFilters = listOf(
            FilterListDto(101, true, "https://raw.githubusercontent.com/anudeepND/whitelist/master/domains/whitelist.txt", "Anudeep Whitelist", 342, "2026-11-28T14:00:00Z"),
        ),
        userRules = listOf(
            "||telemetry.samsung.com^",
            "||ads.tiktok.com^",
            "@@||api.github.com^",
        ),
    )

    private val allServices = BlockedServicesAllDto(
        groups = listOf(
            BlockedServiceGroupDto("social_network"),
            BlockedServiceGroupDto("streaming"),
            BlockedServiceGroupDto("messenger"),
            BlockedServiceGroupDto("gaming"),
            BlockedServiceGroupDto("ai"),
        ),
        blockedServices = listOf(
            BlockedServiceDto("youtube", "YouTube", "streaming"),
            BlockedServiceDto("tiktok", "TikTok", "social_network"),
            BlockedServiceDto("instagram", "Instagram", "social_network"),
            BlockedServiceDto("facebook", "Facebook", "social_network"),
            BlockedServiceDto("vk", "VK", "social_network"),
            BlockedServiceDto("twitter", "X (Twitter)", "social_network"),
            BlockedServiceDto("reddit", "Reddit", "social_network"),
            BlockedServiceDto("netflix", "Netflix", "streaming"),
            BlockedServiceDto("twitch", "Twitch", "streaming"),
            BlockedServiceDto("spotify", "Spotify", "streaming"),
            BlockedServiceDto("telegram", "Telegram", "messenger"),
            BlockedServiceDto("whatsapp", "WhatsApp", "messenger"),
            BlockedServiceDto("discord", "Discord", "messenger"),
            BlockedServiceDto("viber", "Viber", "messenger"),
            BlockedServiceDto("steam", "Steam", "gaming"),
            BlockedServiceDto("epic_games", "Epic Games", "gaming"),
            BlockedServiceDto("roblox", "Roblox", "gaming"),
            BlockedServiceDto("minecraft", "Minecraft", "gaming"),
            BlockedServiceDto("playstation", "PlayStation", "gaming"),
            BlockedServiceDto("openai", "ChatGPT / OpenAI", "ai"),
        ),
    )

    private var blockedServicesConfig = BlockedServicesConfigDto(
        ids = listOf("tiktok"),
        schedule = BlockedServicesScheduleDto(timeZone = "Europe/Moscow"),
    )

    private var rewrites = mutableListOf(
        RewriteEntryDto("home.lan", "192.168.1.2"),
        RewriteEntryDto("nas.local", "192.168.1.10"),
        RewriteEntryDto("*.dev.local", "192.168.1.14"),
        RewriteEntryDto("router.home", "192.168.1.1"),
    )

    private var clients = mutableListOf(
        ClientDto(
            name = "Galaxy S25 Ultra",
            policy = DnsPolicy(rate = 25, daily = 10000),
            usage = PolicyUsage(123, 2, 45, 123),
            ids = listOf("galaxy", "192.168.1.14", "AA:BB:CC:11:22:33"),
            tags = listOf("device_phone", "os_android"),
            useGlobalSettings = true,
            useGlobalBlockedServices = true,
        ),
        ClientDto(
            name = "Workstation PC",
            ids = listOf("192.168.1.21", "AA:BB:CC:44:55:66"),
            tags = listOf("device_pc", "os_windows"),
            useGlobalSettings = false,
            filteringEnabled = true,
            safeBrowsingEnabled = true,
            useGlobalBlockedServices = true,
            upstreams = listOf("https://cloudflare-dns.com/dns-query"),
        ),
        ClientDto(
            name = "Samsung Smart TV",
            ids = listOf("192.168.1.35"),
            tags = listOf("device_tv"),
            useGlobalSettings = true,
            useGlobalBlockedServices = false,
            blockedServices = listOf("tiktok"),
        ),
        ClientDto(
            name = "Kids Tablet",
            ids = listOf("192.168.1.50"),
            tags = listOf("device_tablet", "user_child"),
            useGlobalSettings = false,
            filteringEnabled = true,
            parentalEnabled = true,
            safeBrowsingEnabled = true,
            safeSearchEnabled = true,
            safeSearch = SafeSearchConfigDto(enabled = true),
            useGlobalBlockedServices = false,
            blockedServices = listOf("tiktok", "roblox", "reddit"),
        ),
    )

    private val autoClients = listOf(
        AutoClientDto("192.168.1.88", "Roborock S8", "dhcp"),
        AutoClientDto("192.168.1.94", "HomePod Mini", "arp"),
        AutoClientDto("192.168.1.102", "ESP32-Sensor", "rdns"),
    )

    private val supportedTags = listOf(
        "device_audio", "device_camera", "device_gameconsole", "device_laptop",
        "device_nas", "device_other", "device_pc", "device_phone",
        "device_printer", "device_securityalarm", "device_tablet", "device_tv",
        "os_android", "os_ios", "os_linux", "os_macos", "os_windows",
        "user_admin", "user_child", "user_regular",
    )

    private var dnsInfo = DnsInfoDto(
        upstreamDns = listOf(
            "quic://dns.adguard-dns.com",
            "https://cloudflare-dns.com/dns-query",
            "tls://dns.quad9.net",
        ),
        bootstrapDns = listOf("9.9.9.10", "149.112.112.10", "1.1.1.1"),
        fallbackDns = listOf("1.1.1.1", "8.8.8.8"),
        upstreamMode = "parallel",
        protectionEnabled = true,
        ratelimit = 30,
        blockingMode = "default",
        blockedResponseTtl = 10,
        ednsCsEnabled = true,
        dnssecEnabled = true,
        cacheSize = 8_388_608,
        cacheOptimistic = true,
        resolveClients = true,
        nxdomainRetry = NxdomainRetryDto(),
    )

    private var accessList = AccessListDto(
        allowedClients = emptyList(),
        disallowedClients = listOf("192.168.1.250"),
        blockedHosts = listOf("version.bind", "id.server", "hostname.bind"),
    )

    private var dhcpStatus = DhcpStatusDto(
        enabled = true,
        interfaceName = "eth0",
        v4 = DhcpV4ConfigDto(
            gatewayIp = "192.168.1.1",
            subnetMask = "255.255.255.0",
            rangeStart = "192.168.1.100",
            rangeEnd = "192.168.1.240",
            leaseDuration = 86400,
        ),
        leases = listOf(
            DhcpLeaseDto("AA:BB:CC:11:22:33", "192.168.1.14", "Galaxy-S25-Ultra", "2026-11-29T18:00:00Z"),
            DhcpLeaseDto("DE:AD:BE:EF:10:01", "192.168.1.102", "ESP32-Sensor", "2026-11-29T12:15:00Z"),
            DhcpLeaseDto("DE:AD:BE:EF:10:02", "192.168.1.115", "Smart-Lamp", "2026-11-29T14:40:00Z"),
        ),
        staticLeases = listOf(
            DhcpStaticLeaseDto("AA:BB:CC:11:22:33", "192.168.1.14", "Galaxy-S25-Ultra"),
            DhcpStaticLeaseDto("AA:BB:CC:44:55:66", "192.168.1.21", "Workstation-PC"),
            DhcpStaticLeaseDto("11:22:33:44:55:66", "192.168.1.10", "Synology-NAS"),
        ),
    )

    private val dhcpInterfaces = mapOf(
        "eth0" to DhcpInterfaceDto("eth0", "DC:A6:32:12:34:56", "up|broadcast|multicast", "192.168.1.1", listOf("192.168.1.2")),
        "wlan0" to DhcpInterfaceDto("wlan0", "DC:A6:32:12:34:57", "up|broadcast|multicast", "192.168.1.1", listOf("192.168.1.3")),
    )

    private var tlsConfig = TlsConfigDto(
        enabled = false,
        serverName = "dns.home.lan",
        forceHttps = false,
        portHttps = 443,
        portDnsOverTls = 853,
        portDnsOverQuic = 853,
        validCert = true,
        validChain = true,
        validKey = true,
        validPair = true,
        subject = "CN=dns.home.lan",
        issuer = "CN=Let's Encrypt R10",
        notAfter = "2027-02-20T00:00:00Z",
        dnsNames = listOf("dns.home.lan"),
    )

    private var queryLogs = buildSeedQueryLogs()

    private fun buildSeedQueryLogs(): MutableList<QueryLogItemDto> {
        val now = Instant.now()
        val entries = listOf(
            Triple("pagead2.googlesyndication.com", "FilteredBlackList", "||googlesyndication.com^"),
            Triple("api.samsungcloud.com", "NotFilteredNotFound", null),
            Triple("mc.yandex.ru", "FilteredBlackList", "||mc.yandex.ru^"),
            Triple("api.telegram.org", "NotFilteredNotFound", null),
            Triple("telemetry.samsung.com", "FilteredBlackList", "||telemetry.samsung.com^"),
            Triple("home.lan", "Rewrite", null),
            Triple("github.com", "NotFilteredNotFound", null),
            Triple("ads.tiktok.com", "FilteredBlockedService", null),
            Triple("api.github.com", "NotFilteredWhiteList", "@@||api.github.com^"),
            Triple("metrics.icloud.com", "FilteredBlackList", "||metrics.icloud.com^"),
            Triple("phishing-test.example.org", "FilteredSafeBrowsing", null),
            Triple("youtubei.googleapis.com", "NotFilteredNotFound", null),
            Triple("graph.instagram.com", "FilteredBlackList", "||graph.instagram.com^"),
            Triple("nas.local", "Rewrite", null),
            Triple("play.googleapis.com", "NotFilteredNotFound", null),
            Triple("pixel.facebook.com", "FilteredBlackList", "||pixel.facebook.com^"),
            Triple("connectivitycheck.gstatic.com", "NotFilteredNotFound", null),
            Triple("doubleclick.net", "FilteredBlackList", "||doubleclick.net^"),
        )
        val clientPairs = listOf(
            "192.168.1.14" to "Galaxy S25 Ultra",
            "192.168.1.21" to "Workstation PC",
            "192.168.1.35" to "Samsung Smart TV",
            "192.168.1.50" to "Kids Tablet",
            "192.168.1.88" to "Roborock S8",
        )
        return entries.mapIndexed { idx, (domain, reason, rule) ->
            val (ip, cname) = clientPairs[idx % clientPairs.size]
            val isBlocked = reason.startsWith("Filtered")
            QueryLogItemDto(
                time = now.minusSeconds((idx * 42L) + 5).toString(),
                question = QueryLogQuestionDto(domain, if (idx % 4 == 0) "HTTPS" else "A", "IN"),
                client = ip,
                clientProto = if (idx % 3 == 0) "doh" else "",
                clientInfo = QueryLogClientInfoDto(name = cname),
                upstream = if (isBlocked || reason == "Rewrite") "" else "quic://dns.adguard-dns.com",
                status = "NOERROR",
                reason = reason,
                rule = rule,
                filterId = if (rule != null) 1L else null,
                rules = if (rule != null) listOf(QueryLogRuleDto(1L, rule)) else emptyList(),
                elapsedMs = String.format("%.2f", if (isBlocked) 0.18 else 11.4 + (idx % 9)),
                cached = idx % 5 == 0,
                serviceName = if (reason == "FilteredBlockedService") "tiktok" else null,
                answer = listOf(
                    QueryLogAnswerDto(
                        type = "A",
                        value = when {
                            isBlocked -> "0.0.0.0"
                            domain == "home.lan" -> "192.168.1.2"
                            domain == "nas.local" -> "192.168.1.10"
                            else -> "142.250.74.${10 + idx}"
                        },
                        ttl = if (isBlocked) 10 else 300,
                    )
                ),
            )
        }.toMutableList()
    }

    override suspend fun getDashboardBundle(recheckVersion: Boolean): Result<DashboardBundle> = Result.success(
        DashboardBundle(
            status = status,
            stats = stats,
            filtering = filtering,
            safeBrowsingEnabled = safeBrowsing,
            parentalEnabled = parental,
            safeSearch = safeSearch,
            versionInfo = VersionInfoDto(
                newVersion = "v0.107.57",
                announcement = "Доступно обновление AdGuard Home v0.107.57 (Demo)",
                canAutoUpdate = true,
            ),
        )
    )

    override suspend fun getVersionInfo(recheckNow: Boolean): Result<VersionInfoDto> = Result.success(
        VersionInfoDto(
            newVersion = "v0.107.57",
            announcement = "Доступно обновление AdGuard Home v0.107.57 (Demo)",
            canAutoUpdate = true,
        )
    )

    override suspend fun getStatus() = Result.success(status)

    override suspend fun setProtection(enabled: Boolean, durationMs: Long?): Result<Unit> {
        status = status.copy(
            protectionEnabled = enabled,
            protectionDisabledDuration = if (enabled) 0L else (durationMs ?: 0L),
            protectionDisabledUntil = if (!enabled && durationMs != null && durationMs > 0) {
                Instant.now().plusMillis(durationMs).toString()
            } else null,
        )
        return Result.success(Unit)
    }

    override suspend fun triggerUpdate(): Result<Unit> {
        status = status.copy(version = "v0.107.57")
        return Result.success(Unit)
    }

    override suspend fun getSafeBrowsing() = Result.success(safeBrowsing)

    override suspend fun setSafeBrowsing(enabled: Boolean): Result<Unit> {
        safeBrowsing = enabled
        return Result.success(Unit)
    }

    override suspend fun getParental() = Result.success(parental)

    override suspend fun setParental(enabled: Boolean): Result<Unit> {
        parental = enabled
        return Result.success(Unit)
    }

    override suspend fun getSafeSearch() = Result.success(safeSearch)

    override suspend fun setSafeSearch(config: SafeSearchConfigDto): Result<Unit> {
        safeSearch = config
        return Result.success(Unit)
    }

    override suspend fun getStats() = Result.success(stats)

    override suspend fun resetStats(): Result<Unit> {
        stats = stats.copy(
            numDnsQueries = 0,
            numBlockedFiltering = 0,
            numReplacedSafeBrowsing = 0,
            numReplacedSafeSearch = 0,
            numReplacedParental = 0,
            topQueriedDomains = emptyList(),
            topBlockedDomains = emptyList(),
            topClients = emptyList(),
            dnsQueries = List(24) { 0L },
            blockedFiltering = List(24) { 0L },
        )
        return Result.success(Unit)
    }

    override suspend fun getStatsConfig() = Result.success(statsConfig)
    override suspend fun updateStatsConfig(config: StatsConfigDto): Result<Unit> {
        statsConfig = config
        return Result.success(Unit)
    }

    override suspend fun getQueryLog(
        olderThan: String?,
        limit: Int,
        search: String?,
        responseStatus: String?,
    ): Result<QueryLogResponseDto> {
        var list = queryLogs.toList()
        if (!olderThan.isNullOrBlank()) {
            val idx = list.indexOfFirst { it.time == olderThan }
            list = if (idx >= 0) list.drop(idx + 1) else emptyList()
        }
        if (!search.isNullOrBlank()) {
            val q = search.trim().lowercase()
            list = list.filter {
                it.question.name.lowercase().contains(q) ||
                    it.client.lowercase().contains(q) ||
                    (it.clientInfo?.name?.lowercase()?.contains(q) == true)
            }
        }
        if (!responseStatus.isNullOrBlank() && responseStatus != "all") {
            list = list.filter { item ->
                when (responseStatus) {
                    "filtered" -> item.reason != "NotFilteredNotFound"
                    "blocked" -> item.reason.startsWith("Filtered")
                    "blocked_safebrowsing" -> item.reason == "FilteredSafeBrowsing"
                    "blocked_parental" -> item.reason == "FilteredParental"
                    "whitelisted" -> item.reason == "NotFilteredWhiteList"
                    "rewritten" -> item.reason.startsWith("Rewrite")
                    "safe_search" -> item.reason == "FilteredSafeSearch"
                    "processed" -> item.reason == "NotFilteredNotFound"
                    else -> true
                }
            }
        }
        val page = list.take(limit)
        return Result.success(QueryLogResponseDto(data = page, oldest = page.lastOrNull()?.time.orEmpty()))
    }

    override suspend fun clearQueryLog(): Result<Unit> {
        queryLogs.clear()
        return Result.success(Unit)
    }

    override suspend fun getQueryLogConfig() = Result.success(queryLogConfig)
    override suspend fun updateQueryLogConfig(config: QueryLogConfigDto): Result<Unit> {
        queryLogConfig = config
        return Result.success(Unit)
    }

    override suspend fun getFilteringStatus() = Result.success(filtering)

    override suspend fun setFilteringConfig(enabled: Boolean, intervalHours: Int): Result<Unit> {
        filtering = filtering.copy(enabled = enabled, interval = intervalHours)
        return Result.success(Unit)
    }

    override suspend fun addFilterList(name: String, url: String, whitelist: Boolean): Result<Unit> {
        val item = FilterListDto(
            id = System.currentTimeMillis(),
            enabled = true,
            url = url,
            name = name,
            rulesCount = 12_400,
            lastUpdated = Instant.now().toString(),
        )
        filtering = if (whitelist) {
            filtering.copy(whitelistFilters = filtering.whitelistFilters + item)
        } else {
            filtering.copy(filters = filtering.filters + item)
        }
        return Result.success(Unit)
    }

    override suspend fun removeFilterList(url: String, whitelist: Boolean): Result<Unit> {
        filtering = if (whitelist) {
            filtering.copy(whitelistFilters = filtering.whitelistFilters.filterNot { it.url == url })
        } else {
            filtering.copy(filters = filtering.filters.filterNot { it.url == url })
        }
        return Result.success(Unit)
    }

    override suspend fun updateFilterList(
        originalUrl: String,
        newName: String,
        newUrl: String,
        enabled: Boolean,
        whitelist: Boolean,
    ): Result<Unit> {
        fun List<FilterListDto>.patch() = map {
            if (it.url == originalUrl) it.copy(name = newName, url = newUrl, enabled = enabled) else it
        }
        filtering = if (whitelist) {
            filtering.copy(whitelistFilters = filtering.whitelistFilters.patch())
        } else {
            filtering.copy(filters = filtering.filters.patch())
        }
        return Result.success(Unit)
    }

    override suspend fun refreshFilters(whitelist: Boolean): Result<Int> {
        val now = Instant.now().toString()
        filtering = if (whitelist) {
            filtering.copy(whitelistFilters = filtering.whitelistFilters.map { it.copy(lastUpdated = now) })
        } else {
            filtering.copy(filters = filtering.filters.map { it.copy(lastUpdated = now) })
        }
        return Result.success(if (whitelist) filtering.whitelistFilters.size else filtering.filters.size)
    }

    override suspend fun setUserRules(rules: List<String>): Result<Unit> {
        filtering = filtering.copy(userRules = rules)
        return Result.success(Unit)
    }

    override suspend fun toggleDomainRule(domain: String, block: Boolean): Result<List<String>> {
        val updated = DomainRuleHelper.buildUpdatedRules(filtering.userRules, domain, block)
        filtering = filtering.copy(userRules = updated)
        return Result.success(updated)
    }

    override suspend fun checkHost(name: String, client: String?): Result<CheckHostResponseDto> {
        val clean = name.trim().lowercase()
        val rewrite = rewrites.firstOrNull { it.domain.equals(clean, true) }
        if (rewrite != null) {
            return Result.success(CheckHostResponseDto(reason = "Rewrite", ipAddrs = listOf(rewrite.answer)))
        }
        val allowRule = filtering.userRules.firstOrNull { it.startsWith("@@") && it.contains(clean, true) }
        if (allowRule != null) {
            return Result.success(CheckHostResponseDto(reason = "NotFilteredWhiteList", rule = allowRule))
        }
        val blockRule = filtering.userRules.firstOrNull { !it.startsWith("@@") && it.contains(clean, true) }
        if (blockRule != null) {
            return Result.success(CheckHostResponseDto(reason = "FilteredBlackList", rule = blockRule, filterId = 0))
        }
        if (clean.contains("ads") || clean.contains("doubleclick") || clean.contains("telemetry") || clean.contains("yandex.ru")) {
            return Result.success(CheckHostResponseDto(reason = "FilteredBlackList", rule = "||$clean^", filterId = 1))
        }
        return Result.success(CheckHostResponseDto(reason = "NotFilteredNotFound"))
    }

    override suspend fun getAllBlockedServices() = Result.success(allServices)
    override suspend fun getBlockedServicesConfig() = Result.success(blockedServicesConfig)
    override suspend fun updateBlockedServicesConfig(config: BlockedServicesConfigDto): Result<Unit> {
        blockedServicesConfig = config
        return Result.success(Unit)
    }

    override suspend fun getRewrites() = Result.success(rewrites.toList())
    override suspend fun addRewrite(entry: RewriteEntryDto): Result<Unit> {
        rewrites.add(0, entry)
        return Result.success(Unit)
    }

    override suspend fun updateRewrite(target: RewriteEntryDto, update: RewriteEntryDto): Result<Unit> {
        val idx = rewrites.indexOfFirst { it.domain == target.domain && it.answer == target.answer }
        if (idx >= 0) rewrites[idx] = update else rewrites.add(0, update)
        return Result.success(Unit)
    }

    override suspend fun deleteRewrite(entry: RewriteEntryDto): Result<Unit> {
        rewrites.removeAll { it.domain == entry.domain && it.answer == entry.answer }
        return Result.success(Unit)
    }

    override suspend fun getClients() = Result.success(
        ClientsResponseDto(clients = clients.toList(), autoClients = autoClients, supportedTags = supportedTags)
    )

    override suspend fun addClient(client: ClientDto): Result<Unit> {
        clients.add(client)
        return Result.success(Unit)
    }

    override suspend fun updateClient(originalName: String, client: ClientDto): Result<Unit> {
        val idx = clients.indexOfFirst { it.name == originalName }
        if (idx >= 0) clients[idx] = client else clients.add(client)
        return Result.success(Unit)
    }

    override suspend fun deleteClient(name: String): Result<Unit> {
        clients.removeAll { it.name == name }
        return Result.success(Unit)
    }

    override suspend fun getDnsInfo() = Result.success(dnsInfo)
    override suspend fun setDnsConfig(config: DnsInfoDto): Result<Unit> {
        dnsInfo = config.copy(nxdomainRetry = dnsInfo.nxdomainRetry)
        return Result.success(Unit)
    }

    override suspend fun setNxdomainRetry(config: NxdomainRetryDto): Result<Unit> {
        dnsInfo = dnsInfo.copy(nxdomainRetry = config)
        return Result.success(Unit)
    }

    override suspend fun testUpstreamDns(request: TestUpstreamRequestDto): Result<Map<String, String>> =
        Result.success(request.upstreamDns.associateWith { "OK" })

    override suspend fun clearDnsCache() = Result.success(Unit)

    override suspend fun getAccessList() = Result.success(accessList)
    override suspend fun setAccessList(accessList: AccessListDto): Result<Unit> {
        this.accessList = accessList
        return Result.success(Unit)
    }

    override suspend fun getDhcpStatus() = Result.success(dhcpStatus)
    override suspend fun getDhcpInterfaces() = Result.success(dhcpInterfaces)
    override suspend fun setDhcpConfig(config: DhcpSetConfigRequestDto): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(
            enabled = config.enabled,
            interfaceName = config.interfaceName,
            v4 = config.v4,
            v6 = config.v6,
        )
        return Result.success(Unit)
    }

    override suspend fun findActiveDhcp(interfaceName: String): Result<DhcpFindActiveResponseDto> = Result.success(
        DhcpFindActiveResponseDto(
            v4 = DhcpActiveServerResultDto(
                otherServer = DhcpOtherServerDto(found = "no"),
                staticIp = DhcpStaticIpCheckDto(staticState = "yes", ip = "192.168.1.2"),
            )
        )
    )

    override suspend fun addStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(staticLeases = dhcpStatus.staticLeases + lease)
        return Result.success(Unit)
    }

    override suspend fun updateStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(
            staticLeases = dhcpStatus.staticLeases.map {
                if (it.mac.equals(lease.mac, true)) lease else it
            }
        )
        return Result.success(Unit)
    }

    override suspend fun removeStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(
            staticLeases = dhcpStatus.staticLeases.filterNot { it.mac.equals(lease.mac, true) && it.ip == lease.ip }
        )
        return Result.success(Unit)
    }

    override suspend fun resetDhcp(): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(enabled = false, leases = emptyList(), staticLeases = emptyList())
        return Result.success(Unit)
    }

    override suspend fun resetDhcpLeases(): Result<Unit> {
        dhcpStatus = dhcpStatus.copy(leases = emptyList())
        return Result.success(Unit)
    }

    override suspend fun getTlsStatus() = Result.success(tlsConfig)
    override suspend fun configureTls(config: TlsConfigDto): Result<TlsConfigDto> {
        tlsConfig = config.copy(validCert = true, validChain = true, validKey = true, validPair = true)
        return Result.success(tlsConfig)
    }

    override suspend fun validateTls(config: TlsConfigDto): Result<TlsConfigDto> = Result.success(
        config.copy(
            validCert = config.certificateChain.isNotBlank() || config.certificatePath.isNotBlank(),
            validKey = config.privateKey.isNotBlank() || config.privateKeyPath.isNotBlank(),
            validPair = true,
            subject = "CN=${config.serverName.ifBlank { "dns.home.lan" }}",
            issuer = "CN=Valid Demo CA",
            notAfter = "2027-11-28T00:00:00Z",
        )
    )
}
