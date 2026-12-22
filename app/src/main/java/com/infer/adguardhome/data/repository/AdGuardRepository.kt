package com.infer.adguardhome.data.repository

import com.infer.adguardhome.core.network.AdGuardClientFactory
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.data.demo.DemoAdGuardRepository
import com.infer.adguardhome.data.local.ServerConfig
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import retrofit2.Response
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class DashboardBundle(
    val status: ServerStatusDto,
    val stats: StatsDto,
    val filtering: FilteringStatusDto,
    val safeBrowsingEnabled: Boolean,
    val parentalEnabled: Boolean,
    val safeSearch: SafeSearchConfigDto,
    val versionInfo: VersionInfoDto? = null,
)

interface AdGuardRepository {
    suspend fun getDashboardBundle(recheckVersion: Boolean = false): Result<DashboardBundle>
    suspend fun getVersionInfo(recheckNow: Boolean = false): Result<VersionInfoDto>
    suspend fun getStatus(): Result<ServerStatusDto>
    suspend fun setProtection(enabled: Boolean, durationMs: Long? = null): Result<Unit>
    suspend fun triggerUpdate(): Result<Unit>

    // Toggles
    suspend fun getSafeBrowsing(): Result<Boolean>
    suspend fun setSafeBrowsing(enabled: Boolean): Result<Unit>
    suspend fun getParental(): Result<Boolean>
    suspend fun setParental(enabled: Boolean): Result<Unit>
    suspend fun getSafeSearch(): Result<SafeSearchConfigDto>
    suspend fun setSafeSearch(config: SafeSearchConfigDto): Result<Unit>

    // Stats
    suspend fun getStats(): Result<StatsDto>
    suspend fun resetStats(): Result<Unit>
    suspend fun getStatsConfig(): Result<StatsConfigDto>
    suspend fun updateStatsConfig(config: StatsConfigDto): Result<Unit>

    // Query Log
    suspend fun getQueryLog(
        olderThan: String? = null,
        limit: Int = 50,
        search: String? = null,
        responseStatus: String? = null,
    ): Result<QueryLogResponseDto>
    suspend fun clearQueryLog(): Result<Unit>
    suspend fun getQueryLogConfig(): Result<QueryLogConfigDto>
    suspend fun updateQueryLogConfig(config: QueryLogConfigDto): Result<Unit>

    // Filtering
    suspend fun getFilteringStatus(): Result<FilteringStatusDto>
    suspend fun setFilteringConfig(enabled: Boolean, intervalHours: Int): Result<Unit>
    suspend fun addFilterList(name: String, url: String, whitelist: Boolean): Result<Unit>
    suspend fun removeFilterList(url: String, whitelist: Boolean): Result<Unit>
    suspend fun updateFilterList(originalUrl: String, newName: String, newUrl: String, enabled: Boolean, whitelist: Boolean): Result<Unit>
    suspend fun refreshFilters(whitelist: Boolean): Result<Int>
    suspend fun setUserRules(rules: List<String>): Result<Unit>
    suspend fun toggleDomainRule(domain: String, block: Boolean): Result<List<String>>
    suspend fun checkHost(name: String, client: String? = null): Result<CheckHostResponseDto>

    // Blocked services
    suspend fun getAllBlockedServices(): Result<BlockedServicesAllDto>
    suspend fun getBlockedServicesConfig(): Result<BlockedServicesConfigDto>
    suspend fun updateBlockedServicesConfig(config: BlockedServicesConfigDto): Result<Unit>

    // DNS Rewrites
    suspend fun getRewrites(): Result<List<RewriteEntryDto>>
    suspend fun addRewrite(entry: RewriteEntryDto): Result<Unit>
    suspend fun updateRewrite(target: RewriteEntryDto, update: RewriteEntryDto): Result<Unit>
    suspend fun deleteRewrite(entry: RewriteEntryDto): Result<Unit>

    // Clients
    suspend fun getClients(): Result<ClientsResponseDto>
    suspend fun addClient(client: ClientDto): Result<Unit>
    suspend fun updateClient(originalName: String, client: ClientDto): Result<Unit>
    suspend fun deleteClient(name: String): Result<Unit>

    // DNS & Access
    suspend fun getDnsInfo(): Result<DnsInfoDto>
    suspend fun setDnsConfig(config: DnsInfoDto): Result<Unit>
    suspend fun setNxdomainRetry(config: NxdomainRetryDto): Result<Unit>
    suspend fun testUpstreamDns(request: TestUpstreamRequestDto): Result<Map<String, String>>
    suspend fun clearDnsCache(): Result<Unit>
    suspend fun getAccessList(): Result<AccessListDto>
    suspend fun setAccessList(accessList: AccessListDto): Result<Unit>

    // DHCP
    suspend fun getDhcpStatus(): Result<DhcpStatusDto>
    suspend fun getDhcpInterfaces(): Result<Map<String, DhcpInterfaceDto>>
    suspend fun setDhcpConfig(config: DhcpSetConfigRequestDto): Result<Unit>
    suspend fun findActiveDhcp(interfaceName: String): Result<DhcpFindActiveResponseDto>
    suspend fun addStaticLease(lease: DhcpStaticLeaseDto): Result<Unit>
    suspend fun updateStaticLease(lease: DhcpStaticLeaseDto): Result<Unit>
    suspend fun removeStaticLease(lease: DhcpStaticLeaseDto): Result<Unit>
    suspend fun resetDhcp(): Result<Unit>
    suspend fun resetDhcpLeases(): Result<Unit>

    // TLS
    suspend fun getTlsStatus(): Result<TlsConfigDto>
    suspend fun configureTls(config: TlsConfigDto): Result<TlsConfigDto>
    suspend fun validateTls(config: TlsConfigDto): Result<TlsConfigDto>
}

object DomainRuleHelper {
    fun buildUpdatedRules(currentRules: List<String>, rawDomain: String, block: Boolean): List<String> {
        val domain = rawDomain.trim().lowercase().removeSuffix(".")
        if (domain.isEmpty()) return currentRules
        val blockRule = "||$domain^"
        val allowRule = "@@||$domain^"
        val filtered = currentRules.filterNot {
            val t = it.trim()
            t.equals(blockRule, ignoreCase = true) || t.equals(allowRule, ignoreCase = true)
        }
        return filtered + if (block) blockRule else allowRule
    }
}

class LiveAdGuardRepository(
    private val api: AdGuardApiService,
) : AdGuardRepository {

    private fun Response<*>.ensureSuccess() {
        if (!isSuccessful) {
            val msg = errorBody()?.string()?.take(240).orEmpty()
            throw IllegalStateException("HTTP ${code()}: ${msg.ifBlank { message() }}")
        }
    }

    override suspend fun getDashboardBundle(recheckVersion: Boolean): Result<DashboardBundle> = runCatching {
        coroutineScope {
            val statusDef = async { api.getStatus() }
            val statsDef = async { api.getStats() }
            val filteringDef = async { api.getFilteringStatus() }
            val sbDef = async { runCatching { api.getSafeBrowsingStatus().enabled }.getOrDefault(false) }
            val parentalDef = async { runCatching { api.getParentalStatus().enabled }.getOrDefault(false) }
            val safeSearchDef = async { runCatching { api.getSafeSearchStatus() }.getOrDefault(SafeSearchConfigDto()) }

            DashboardBundle(
                status = statusDef.await(),
                stats = statsDef.await(),
                filtering = filteringDef.await(),
                safeBrowsingEnabled = sbDef.await(),
                parentalEnabled = parentalDef.await(),
                safeSearch = safeSearchDef.await(),
                versionInfo = null,
            )
        }
    }

    override suspend fun getVersionInfo(recheckNow: Boolean): Result<VersionInfoDto> = runCatching {
        api.getVersionInfo(VersionInfoRequestDto(recheckNow))
    }

    override suspend fun getStatus(): Result<ServerStatusDto> = runCatching { api.getStatus() }

    override suspend fun setProtection(enabled: Boolean, durationMs: Long?): Result<Unit> = runCatching {
        api.setProtection(ProtectionConfigDto(enabled = enabled, duration = if (enabled) null else durationMs)).ensureSuccess()
    }

    override suspend fun triggerUpdate(): Result<Unit> = runCatching {
        api.beginUpdate().ensureSuccess()
    }

    override suspend fun getSafeBrowsing(): Result<Boolean> = runCatching {
        api.getSafeBrowsingStatus().enabled
    }

    override suspend fun setSafeBrowsing(enabled: Boolean): Result<Unit> = runCatching {
        (if (enabled) api.enableSafeBrowsing() else api.disableSafeBrowsing()).ensureSuccess()
    }

    override suspend fun getParental(): Result<Boolean> = runCatching {
        api.getParentalStatus().enabled
    }

    override suspend fun setParental(enabled: Boolean): Result<Unit> = runCatching {
        (if (enabled) api.enableParental() else api.disableParental()).ensureSuccess()
    }

    override suspend fun getSafeSearch(): Result<SafeSearchConfigDto> = runCatching {
        api.getSafeSearchStatus()
    }

    override suspend fun setSafeSearch(config: SafeSearchConfigDto): Result<Unit> = runCatching {
        val resp = api.setSafeSearchSettings(config)
        if (resp.code() == 404 || resp.code() == 405) {
            (if (config.enabled) api.enableSafeSearchLegacy() else api.disableSafeSearchLegacy()).ensureSuccess()
        } else {
            resp.ensureSuccess()
        }
    }

    override suspend fun getStats(): Result<StatsDto> = runCatching { api.getStats() }

    override suspend fun resetStats(): Result<Unit> = runCatching { api.resetStats().ensureSuccess() }

    override suspend fun getStatsConfig(): Result<StatsConfigDto> = runCatching {
        try {
            api.getStatsConfig()
        } catch (e: HttpException) {
            if (e.code() == 404) api.getStatsInfoLegacy() else throw e
        }
    }

    override suspend fun updateStatsConfig(config: StatsConfigDto): Result<Unit> = runCatching {
        api.updateStatsConfig(config).ensureSuccess()
    }

    override suspend fun getQueryLog(
        olderThan: String?,
        limit: Int,
        search: String?,
        responseStatus: String?,
    ): Result<QueryLogResponseDto> = runCatching {
        api.getQueryLog(
            olderThan = olderThan?.ifBlank { null },
            limit = limit,
            search = search?.ifBlank { null },
            responseStatus = responseStatus?.takeIf { it.isNotBlank() && it != "all" },
        )
    }

    override suspend fun clearQueryLog(): Result<Unit> = runCatching { api.clearQueryLog().ensureSuccess() }

    override suspend fun getQueryLogConfig(): Result<QueryLogConfigDto> = runCatching {
        try {
            api.getQueryLogConfig()
        } catch (e: HttpException) {
            if (e.code() == 404) api.getQueryLogInfoLegacy() else throw e
        }
    }

    override suspend fun updateQueryLogConfig(config: QueryLogConfigDto): Result<Unit> = runCatching {
        api.updateQueryLogConfig(config).ensureSuccess()
    }

    override suspend fun getFilteringStatus(): Result<FilteringStatusDto> = runCatching { api.getFilteringStatus() }

    override suspend fun setFilteringConfig(enabled: Boolean, intervalHours: Int): Result<Unit> = runCatching {
        api.setFilteringConfig(FilterConfigRequestDto(enabled, intervalHours)).ensureSuccess()
    }

    override suspend fun addFilterList(name: String, url: String, whitelist: Boolean): Result<Unit> = runCatching {
        api.addFilterUrl(AddUrlRequestDto(name, url, whitelist)).ensureSuccess()
    }

    override suspend fun removeFilterList(url: String, whitelist: Boolean): Result<Unit> = runCatching {
        api.removeFilterUrl(RemoveUrlRequestDto(url, whitelist)).ensureSuccess()
    }

    override suspend fun updateFilterList(
        originalUrl: String,
        newName: String,
        newUrl: String,
        enabled: Boolean,
        whitelist: Boolean,
    ): Result<Unit> = runCatching {
        api.setFilterUrl(
            SetUrlRequestDto(
                url = originalUrl,
                whitelist = whitelist,
                data = SetUrlDataDto(newName, newUrl, enabled),
            )
        ).ensureSuccess()
    }

    override suspend fun refreshFilters(whitelist: Boolean): Result<Int> = runCatching {
        api.refreshFilters(RefreshFiltersRequestDto(whitelist)).updated
    }

    override suspend fun setUserRules(rules: List<String>): Result<Unit> = runCatching {
        api.setUserRules(SetRulesRequestDto(rules)).ensureSuccess()
    }

    override suspend fun toggleDomainRule(domain: String, block: Boolean): Result<List<String>> = runCatching {
        val current = api.getFilteringStatus().userRules
        val updated = DomainRuleHelper.buildUpdatedRules(current, domain, block)
        api.setUserRules(SetRulesRequestDto(updated)).ensureSuccess()
        updated
    }

    override suspend fun checkHost(name: String, client: String?): Result<CheckHostResponseDto> = runCatching {
        api.checkHost(name, client?.ifBlank { null })
    }

    override suspend fun getAllBlockedServices(): Result<BlockedServicesAllDto> = runCatching {
        api.getAllBlockedServices()
    }

    override suspend fun getBlockedServicesConfig(): Result<BlockedServicesConfigDto> = runCatching {
        try {
            api.getBlockedServices()
        } catch (e: HttpException) {
            if (e.code() == 404) {
                BlockedServicesConfigDto(ids = api.getBlockedServicesLegacy())
            } else throw e
        }
    }

    override suspend fun updateBlockedServicesConfig(config: BlockedServicesConfigDto): Result<Unit> = runCatching {
        val resp = api.updateBlockedServices(config)
        if (resp.code() == 404 || resp.code() == 405) {
            api.setBlockedServicesLegacy(config.ids).ensureSuccess()
        } else {
            resp.ensureSuccess()
        }
    }

    override suspend fun getRewrites(): Result<List<RewriteEntryDto>> = runCatching { api.getRewrites() }

    override suspend fun addRewrite(entry: RewriteEntryDto): Result<Unit> = runCatching {
        api.addRewrite(entry).ensureSuccess()
    }

    override suspend fun updateRewrite(target: RewriteEntryDto, update: RewriteEntryDto): Result<Unit> = runCatching {
        val resp = api.updateRewrite(RewriteUpdateRequestDto(target, update))
        if (resp.code() == 404 || resp.code() == 405) {
            api.deleteRewrite(target).ensureSuccess()
            api.addRewrite(update).ensureSuccess()
        } else {
            resp.ensureSuccess()
        }
    }

    override suspend fun deleteRewrite(entry: RewriteEntryDto): Result<Unit> = runCatching {
        api.deleteRewrite(entry).ensureSuccess()
    }

    override suspend fun getClients(): Result<ClientsResponseDto> = runCatching { api.getClients() }

    override suspend fun addClient(client: ClientDto): Result<Unit> = runCatching {
        api.addClient(client.copy(usage = null)).ensureSuccess()
    }

    override suspend fun updateClient(originalName: String, client: ClientDto): Result<Unit> = runCatching {
        api.updateClient(ClientUpdateRequestDto(originalName, client.copy(usage = null))).ensureSuccess()
    }

    override suspend fun deleteClient(name: String): Result<Unit> = runCatching {
        api.deleteClient(ClientDeleteRequestDto(name)).ensureSuccess()
    }

    override suspend fun getDnsInfo(): Result<DnsInfoDto> = runCatching { api.getDnsInfo() }

    override suspend fun setDnsConfig(config: DnsInfoDto): Result<Unit> = runCatching {
        // The retry setting has its own partial-save action. Don't overwrite a newer
        // server value when saving ordinary DNS settings or send it to stock servers.
        api.setDnsConfig(config.copy(nxdomainRetry = null)).ensureSuccess()
    }

    override suspend fun setNxdomainRetry(config: NxdomainRetryDto): Result<Unit> = runCatching {
        api.setNxdomainRetry(NxdomainRetryRequestDto(config)).ensureSuccess()
    }

    override suspend fun testUpstreamDns(request: TestUpstreamRequestDto): Result<Map<String, String>> = runCatching {
        api.testUpstreamDns(request)
    }

    override suspend fun clearDnsCache(): Result<Unit> = runCatching { api.clearDnsCache().ensureSuccess() }

    override suspend fun getAccessList(): Result<AccessListDto> = runCatching { api.getAccessList() }

    override suspend fun setAccessList(accessList: AccessListDto): Result<Unit> = runCatching {
        api.setAccessList(accessList).ensureSuccess()
    }

    override suspend fun getDhcpStatus(): Result<DhcpStatusDto> = runCatching { api.getDhcpStatus() }

    override suspend fun getDhcpInterfaces(): Result<Map<String, DhcpInterfaceDto>> = runCatching {
        api.getDhcpInterfaces()
    }

    override suspend fun setDhcpConfig(config: DhcpSetConfigRequestDto): Result<Unit> = runCatching {
        api.setDhcpConfig(config).ensureSuccess()
    }

    override suspend fun findActiveDhcp(interfaceName: String): Result<DhcpFindActiveResponseDto> = runCatching {
        api.findActiveDhcp(DhcpFindActiveRequestDto(interfaceName))
    }

    override suspend fun addStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> = runCatching {
        api.addStaticLease(lease).ensureSuccess()
    }

    override suspend fun updateStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> = runCatching {
        api.updateStaticLease(lease).ensureSuccess()
    }

    override suspend fun removeStaticLease(lease: DhcpStaticLeaseDto): Result<Unit> = runCatching {
        api.removeStaticLease(lease).ensureSuccess()
    }

    override suspend fun resetDhcp(): Result<Unit> = runCatching { api.resetDhcp().ensureSuccess() }

    override suspend fun resetDhcpLeases(): Result<Unit> = runCatching { api.resetDhcpLeases().ensureSuccess() }

    override suspend fun getTlsStatus(): Result<TlsConfigDto> = runCatching { api.getTlsStatus() }

    override suspend fun configureTls(config: TlsConfigDto): Result<TlsConfigDto> = runCatching {
        api.configureTls(config)
    }

    override suspend fun validateTls(config: TlsConfigDto): Result<TlsConfigDto> = runCatching {
        api.validateTls(config)
    }
}

@Singleton
class ActiveAdGuardRepository @Inject constructor(
    private val serverRepository: ServerRepository,
    private val clientFactory: AdGuardClientFactory,
    private val demoRepository: DemoAdGuardRepository,
) : AdGuardRepository {

    private val allServicesCache = ConcurrentHashMap<String, BlockedServicesAllDto>()
    private val liveRepoCache = ConcurrentHashMap<String, LiveAdGuardRepository>()

    private suspend fun activeServerKey(): Pair<String, ServerConfig?> {
        serverRepository.ensureDefaultDemoIfEmpty()
        val server = serverRepository.getActiveServer()
        val key = server?.let { "${it.id}|${it.buildBaseUrl()}|${it.isDemo}" } ?: "demo"
        return key to server
    }

    private suspend fun current(): AdGuardRepository {
        val (key, server) = activeServerKey()
        if (server == null || server.isDemo) return demoRepository
        return liveRepoCache.getOrPut(key) {
            LiveAdGuardRepository(clientFactory.create(server))
        }
    }

    override suspend fun getDashboardBundle(recheckVersion: Boolean): Result<DashboardBundle> {
        val server = serverRepository.getActiveServer()
        val res = current().getDashboardBundle(recheckVersion)
        if (server != null && !server.isDemo) {
            val newVersion = res.getOrNull()?.status?.version.orEmpty()
            if (newVersion.isNotBlank() && newVersion != server.lastKnownVersion) {
                serverRepository.updateVersion(server.id, newVersion)
            }
        }
        return res
    }

    override suspend fun getVersionInfo(recheckNow: Boolean) = current().getVersionInfo(recheckNow)

    override suspend fun getStatus() = current().getStatus()
    override suspend fun setProtection(enabled: Boolean, durationMs: Long?) = current().setProtection(enabled, durationMs)
    override suspend fun triggerUpdate() = current().triggerUpdate()
    override suspend fun getSafeBrowsing() = current().getSafeBrowsing()
    override suspend fun setSafeBrowsing(enabled: Boolean) = current().setSafeBrowsing(enabled)
    override suspend fun getParental() = current().getParental()
    override suspend fun setParental(enabled: Boolean) = current().setParental(enabled)
    override suspend fun getSafeSearch() = current().getSafeSearch()
    override suspend fun setSafeSearch(config: SafeSearchConfigDto) = current().setSafeSearch(config)
    override suspend fun getStats() = current().getStats()
    override suspend fun resetStats() = current().resetStats()
    override suspend fun getStatsConfig() = current().getStatsConfig()
    override suspend fun updateStatsConfig(config: StatsConfigDto) = current().updateStatsConfig(config)
    override suspend fun getQueryLog(olderThan: String?, limit: Int, search: String?, responseStatus: String?) =
        current().getQueryLog(olderThan, limit, search, responseStatus)
    override suspend fun clearQueryLog() = current().clearQueryLog()
    override suspend fun getQueryLogConfig() = current().getQueryLogConfig()
    override suspend fun updateQueryLogConfig(config: QueryLogConfigDto) = current().updateQueryLogConfig(config)
    override suspend fun getFilteringStatus() = current().getFilteringStatus()
    override suspend fun setFilteringConfig(enabled: Boolean, intervalHours: Int) = current().setFilteringConfig(enabled, intervalHours)
    override suspend fun addFilterList(name: String, url: String, whitelist: Boolean) = current().addFilterList(name, url, whitelist)
    override suspend fun removeFilterList(url: String, whitelist: Boolean) = current().removeFilterList(url, whitelist)
    override suspend fun updateFilterList(originalUrl: String, newName: String, newUrl: String, enabled: Boolean, whitelist: Boolean) =
        current().updateFilterList(originalUrl, newName, newUrl, enabled, whitelist)
    override suspend fun refreshFilters(whitelist: Boolean) = current().refreshFilters(whitelist)
    override suspend fun setUserRules(rules: List<String>) = current().setUserRules(rules)
    override suspend fun toggleDomainRule(domain: String, block: Boolean) = current().toggleDomainRule(domain, block)
    override suspend fun checkHost(name: String, client: String?) = current().checkHost(name, client)
    override suspend fun getAllBlockedServices(): Result<BlockedServicesAllDto> {
        val (key, _) = activeServerKey()
        allServicesCache[key]?.let { return Result.success(it) }
        return current().getAllBlockedServices().onSuccess { allServicesCache[key] = it }
    }
    override suspend fun getBlockedServicesConfig() = current().getBlockedServicesConfig()
    override suspend fun updateBlockedServicesConfig(config: BlockedServicesConfigDto) = current().updateBlockedServicesConfig(config)
    override suspend fun getRewrites() = current().getRewrites()
    override suspend fun addRewrite(entry: RewriteEntryDto) = current().addRewrite(entry)
    override suspend fun updateRewrite(target: RewriteEntryDto, update: RewriteEntryDto) = current().updateRewrite(target, update)
    override suspend fun deleteRewrite(entry: RewriteEntryDto) = current().deleteRewrite(entry)
    override suspend fun getClients() = current().getClients()
    override suspend fun addClient(client: ClientDto) = current().addClient(client)
    override suspend fun updateClient(originalName: String, client: ClientDto) = current().updateClient(originalName, client)
    override suspend fun deleteClient(name: String) = current().deleteClient(name)
    override suspend fun getDnsInfo() = current().getDnsInfo()
    override suspend fun setDnsConfig(config: DnsInfoDto) = current().setDnsConfig(config)
    override suspend fun setNxdomainRetry(config: NxdomainRetryDto) = current().setNxdomainRetry(config)
    override suspend fun testUpstreamDns(request: TestUpstreamRequestDto) = current().testUpstreamDns(request)
    override suspend fun clearDnsCache() = current().clearDnsCache()
    override suspend fun getAccessList() = current().getAccessList()
    override suspend fun setAccessList(accessList: AccessListDto) = current().setAccessList(accessList)
    override suspend fun getDhcpStatus() = current().getDhcpStatus()
    override suspend fun getDhcpInterfaces() = current().getDhcpInterfaces()
    override suspend fun setDhcpConfig(config: DhcpSetConfigRequestDto) = current().setDhcpConfig(config)
    override suspend fun findActiveDhcp(interfaceName: String) = current().findActiveDhcp(interfaceName)
    override suspend fun addStaticLease(lease: DhcpStaticLeaseDto) = current().addStaticLease(lease)
    override suspend fun updateStaticLease(lease: DhcpStaticLeaseDto) = current().updateStaticLease(lease)
    override suspend fun removeStaticLease(lease: DhcpStaticLeaseDto) = current().removeStaticLease(lease)
    override suspend fun resetDhcp() = current().resetDhcp()
    override suspend fun resetDhcpLeases() = current().resetDhcpLeases()
    override suspend fun getTlsStatus() = current().getTlsStatus()
    override suspend fun configureTls(config: TlsConfigDto) = current().configureTls(config)
    override suspend fun validateTls(config: TlsConfigDto) = current().validateTls(config)
}
