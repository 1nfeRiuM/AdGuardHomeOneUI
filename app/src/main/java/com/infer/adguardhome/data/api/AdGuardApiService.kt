package com.infer.adguardhome.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface AdGuardApiService {

    // ---- Global & Status ----
    @GET("control/status")
    suspend fun getStatus(): ServerStatusDto

    @POST("control/protection")
    suspend fun setProtection(@Body body: ProtectionConfigDto): Response<ResponseBody>

    @POST("control/version.json")
    suspend fun getVersionInfo(@Body body: VersionInfoRequestDto): VersionInfoDto

    @POST("control/update")
    suspend fun beginUpdate(): Response<ResponseBody>

    // ---- Safe Browsing, Parental, Safe Search ----
    @GET("control/safebrowsing/status")
    suspend fun getSafeBrowsingStatus(): EnabledStatusDto

    @POST("control/safebrowsing/enable")
    suspend fun enableSafeBrowsing(): Response<ResponseBody>

    @POST("control/safebrowsing/disable")
    suspend fun disableSafeBrowsing(): Response<ResponseBody>

    @GET("control/parental/status")
    suspend fun getParentalStatus(): EnabledStatusDto

    @POST("control/parental/enable")
    suspend fun enableParental(): Response<ResponseBody>

    @POST("control/parental/disable")
    suspend fun disableParental(): Response<ResponseBody>

    @GET("control/safesearch/status")
    suspend fun getSafeSearchStatus(): SafeSearchConfigDto

    @PUT("control/safesearch/settings")
    suspend fun setSafeSearchSettings(@Body body: SafeSearchConfigDto): Response<ResponseBody>

    @POST("control/safesearch/enable")
    suspend fun enableSafeSearchLegacy(): Response<ResponseBody>

    @POST("control/safesearch/disable")
    suspend fun disableSafeSearchLegacy(): Response<ResponseBody>

    // ---- Statistics ----
    @GET("control/stats")
    suspend fun getStats(): StatsDto

    @POST("control/stats_reset")
    suspend fun resetStats(): Response<ResponseBody>

    @GET("control/stats/config")
    suspend fun getStatsConfig(): StatsConfigDto

    @PUT("control/stats/config/update")
    suspend fun updateStatsConfig(@Body body: StatsConfigDto): Response<ResponseBody>

    @GET("control/stats_info")
    suspend fun getStatsInfoLegacy(): StatsConfigDto

    // ---- Query Log ----
    @GET("control/querylog")
    suspend fun getQueryLog(
        @Query("older_than") olderThan: String? = null,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null,
        @Query("response_status") responseStatus: String? = null,
    ): QueryLogResponseDto

    @POST("control/querylog_clear")
    suspend fun clearQueryLog(): Response<ResponseBody>

    @GET("control/querylog/config")
    suspend fun getQueryLogConfig(): QueryLogConfigDto

    @PUT("control/querylog/config/update")
    suspend fun updateQueryLogConfig(@Body body: QueryLogConfigDto): Response<ResponseBody>

    @GET("control/querylog_info")
    suspend fun getQueryLogInfoLegacy(): QueryLogConfigDto

    // ---- Filtering ----
    @GET("control/filtering/status")
    suspend fun getFilteringStatus(): FilteringStatusDto

    @POST("control/filtering/config")
    suspend fun setFilteringConfig(@Body body: FilterConfigRequestDto): Response<ResponseBody>

    @POST("control/filtering/add_url")
    suspend fun addFilterUrl(@Body body: AddUrlRequestDto): Response<ResponseBody>

    @POST("control/filtering/remove_url")
    suspend fun removeFilterUrl(@Body body: RemoveUrlRequestDto): Response<ResponseBody>

    @POST("control/filtering/set_url")
    suspend fun setFilterUrl(@Body body: SetUrlRequestDto): Response<ResponseBody>

    @POST("control/filtering/refresh")
    suspend fun refreshFilters(@Body body: RefreshFiltersRequestDto): RefreshFiltersResponseDto

    @POST("control/filtering/set_rules")
    suspend fun setUserRules(@Body body: SetRulesRequestDto): Response<ResponseBody>

    @GET("control/filtering/check_host")
    suspend fun checkHost(
        @Query("name") name: String,
        @Query("client") client: String? = null,
    ): CheckHostResponseDto

    // ---- Blocked Services ----
    @GET("control/blocked_services/all")
    suspend fun getAllBlockedServices(): BlockedServicesAllDto

    @GET("control/blocked_services/get")
    suspend fun getBlockedServices(): BlockedServicesConfigDto

    @PUT("control/blocked_services/update")
    suspend fun updateBlockedServices(@Body body: BlockedServicesConfigDto): Response<ResponseBody>

    @GET("control/blocked_services/list")
    suspend fun getBlockedServicesLegacy(): List<String>

    @POST("control/blocked_services/set")
    suspend fun setBlockedServicesLegacy(@Body body: List<String>): Response<ResponseBody>

    // ---- DNS Rewrites ----
    @GET("control/rewrite/list")
    suspend fun getRewrites(): List<RewriteEntryDto>

    @POST("control/rewrite/add")
    suspend fun addRewrite(@Body body: RewriteEntryDto): Response<ResponseBody>

    @POST("control/rewrite/delete")
    suspend fun deleteRewrite(@Body body: RewriteEntryDto): Response<ResponseBody>

    @PUT("control/rewrite/update")
    suspend fun updateRewrite(@Body body: RewriteUpdateRequestDto): Response<ResponseBody>

    // ---- Clients ----
    @GET("control/clients")
    suspend fun getClients(): ClientsResponseDto

    @POST("control/clients/add")
    suspend fun addClient(@Body body: ClientDto): Response<ResponseBody>

    @POST("control/clients/update")
    suspend fun updateClient(@Body body: ClientUpdateRequestDto): Response<ResponseBody>

    @POST("control/clients/delete")
    suspend fun deleteClient(@Body body: ClientDeleteRequestDto): Response<ResponseBody>

    // ---- DNS & Access ----
    @GET("control/dns_info")
    suspend fun getDnsInfo(): DnsInfoDto

    @POST("control/dns_config")
    suspend fun setDnsConfig(@Body body: DnsInfoDto): Response<ResponseBody>

    @POST("control/dns_config")
    suspend fun setNxdomainRetry(@Body body: NxdomainRetryRequestDto): Response<ResponseBody>

    @POST("control/test_upstream_dns")
    suspend fun testUpstreamDns(@Body body: TestUpstreamRequestDto): Map<String, String>

    @POST("control/cache_clear")
    suspend fun clearDnsCache(): Response<ResponseBody>

    @GET("control/access/list")
    suspend fun getAccessList(): AccessListDto

    @POST("control/access/set")
    suspend fun setAccessList(@Body body: AccessListDto): Response<ResponseBody>

    // ---- DHCP ----
    @GET("control/dhcp/status")
    suspend fun getDhcpStatus(): DhcpStatusDto

    @GET("control/dhcp/interfaces")
    suspend fun getDhcpInterfaces(): Map<String, DhcpInterfaceDto>

    @POST("control/dhcp/set_config")
    suspend fun setDhcpConfig(@Body body: DhcpSetConfigRequestDto): Response<ResponseBody>

    @POST("control/dhcp/find_active_dhcp")
    suspend fun findActiveDhcp(@Body body: DhcpFindActiveRequestDto): DhcpFindActiveResponseDto

    @POST("control/dhcp/add_static_lease")
    suspend fun addStaticLease(@Body body: DhcpStaticLeaseDto): Response<ResponseBody>

    @POST("control/dhcp/remove_static_lease")
    suspend fun removeStaticLease(@Body body: DhcpStaticLeaseDto): Response<ResponseBody>

    @POST("control/dhcp/update_static_lease")
    suspend fun updateStaticLease(@Body body: DhcpStaticLeaseDto): Response<ResponseBody>

    @POST("control/dhcp/reset")
    suspend fun resetDhcp(): Response<ResponseBody>

    @POST("control/dhcp/reset_leases")
    suspend fun resetDhcpLeases(): Response<ResponseBody>

    // ---- TLS / Encryption ----
    @GET("control/tls/status")
    suspend fun getTlsStatus(): TlsConfigDto

    @POST("control/tls/configure")
    suspend fun configureTls(@Body body: TlsConfigDto): TlsConfigDto

    @POST("control/tls/validate")
    suspend fun validateTls(@Body body: TlsConfigDto): TlsConfigDto
}
