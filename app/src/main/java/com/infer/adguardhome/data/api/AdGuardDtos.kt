package com.infer.adguardhome.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ===================== GLOBAL & STATUS =====================

@Serializable
data class ServerStatusDto(
    @SerialName("dns_addresses") val dnsAddresses: List<String> = emptyList(),
    @SerialName("dns_port") val dnsPort: Int = 53,
    @SerialName("http_port") val httpPort: Int = 80,
    @SerialName("protection_enabled") val protectionEnabled: Boolean = false,
    @SerialName("protection_disabled_duration") val protectionDisabledDuration: Long = 0,
    @SerialName("protection_disabled_until") val protectionDisabledUntil: String? = null,
    @SerialName("dhcp_available") val dhcpAvailable: Boolean = false,
    @SerialName("running") val running: Boolean = true,
    @SerialName("version") val version: String = "",
    @SerialName("language") val language: String = "",
)

@Serializable
data class ProtectionConfigDto(
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("duration") val duration: Long? = null,
)

@Serializable
data class VersionInfoRequestDto(
    @SerialName("recheck_now") val recheckNow: Boolean = false,
)

@Serializable
data class VersionInfoDto(
    @SerialName("disabled") val disabled: Boolean = false,
    @SerialName("new_version") val newVersion: String? = null,
    @SerialName("announcement") val announcement: String? = null,
    @SerialName("announcement_url") val announcementUrl: String? = null,
    @SerialName("can_autoupdate") val canAutoUpdate: Boolean = false,
)

@Serializable
data class EnabledStatusDto(
    @SerialName("enabled") val enabled: Boolean = false,
)

@Serializable
data class SafeSearchConfigDto(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("bing") val bing: Boolean = true,
    @SerialName("duckduckgo") val duckduckgo: Boolean = true,
    @SerialName("ecosia") val ecosia: Boolean = true,
    @SerialName("google") val google: Boolean = true,
    @SerialName("pixabay") val pixabay: Boolean = true,
    @SerialName("yandex") val yandex: Boolean = true,
    @SerialName("youtube") val youtube: Boolean = true,
)

// ===================== STATS =====================

@Serializable
data class StatsDto(
    @SerialName("time_units") val timeUnits: String = "hours",
    @SerialName("num_dns_queries") val numDnsQueries: Long = 0,
    @SerialName("num_blocked_filtering") val numBlockedFiltering: Long = 0,
    @SerialName("num_replaced_safebrowsing") val numReplacedSafeBrowsing: Long = 0,
    @SerialName("num_replaced_safesearch") val numReplacedSafeSearch: Long = 0,
    @SerialName("num_replaced_parental") val numReplacedParental: Long = 0,
    @SerialName("avg_processing_time") val avgProcessingTime: Double = 0.0,
    @SerialName("top_queried_domains") val topQueriedDomains: List<Map<String, Long>> = emptyList(),
    @SerialName("top_blocked_domains") val topBlockedDomains: List<Map<String, Long>> = emptyList(),
    @SerialName("top_clients") val topClients: List<Map<String, Long>> = emptyList(),
    @SerialName("top_upstreams_responses") val topUpstreamsResponses: List<Map<String, Long>> = emptyList(),
    @SerialName("top_upstreams_avg_time") val topUpstreamsAvgTime: List<Map<String, Double>> = emptyList(),
    @SerialName("dns_queries") val dnsQueries: List<Long> = emptyList(),
    @SerialName("blocked_filtering") val blockedFiltering: List<Long> = emptyList(),
    @SerialName("replaced_safebrowsing") val replacedSafeBrowsing: List<Long> = emptyList(),
    @SerialName("replaced_parental") val replacedParental: List<Long> = emptyList(),
)

@Serializable
data class StatsConfigDto(
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("interval") val interval: Long = 86_400_000L, // milliseconds in v0.107.30+
    @SerialName("ignored") val ignored: List<String> = emptyList(),
)

// ===================== QUERY LOG =====================

@Serializable
data class QueryLogResponseDto(
    @SerialName("data") val data: List<QueryLogItemDto> = emptyList(),
    @SerialName("oldest") val oldest: String = "",
)

@Serializable
data class QueryLogItemDto(
    @SerialName("time") val time: String = "",
    @SerialName("question") val question: QueryLogQuestionDto = QueryLogQuestionDto(),
    @SerialName("client") val client: String = "",
    @SerialName("client_proto") val clientProto: String = "",
    @SerialName("client_info") val clientInfo: QueryLogClientInfoDto? = null,
    @SerialName("upstream") val upstream: String = "",
    @SerialName("status") val status: String = "",
    @SerialName("reason") val reason: String = "",
    @SerialName("rule") val rule: String? = null,
    @SerialName("filterId") val filterId: Long? = null,
    @SerialName("rules") val rules: List<QueryLogRuleDto> = emptyList(),
    @SerialName("elapsedMs") val elapsedMs: String = "0",
    @SerialName("cached") val cached: Boolean = false,
    @SerialName("service_name") val serviceName: String? = null,
    @SerialName("answer") val answer: List<QueryLogAnswerDto> = emptyList(),
    @SerialName("original_answer") val originalAnswer: List<QueryLogAnswerDto> = emptyList(),
)

@Serializable
data class QueryLogQuestionDto(
    @SerialName("name") val name: String = "",
    @SerialName("type") val type: String = "A",
    @SerialName("class") val qClass: String = "IN",
)

@Serializable
data class QueryLogAnswerDto(
    @SerialName("type") val type: String = "",
    @SerialName("value") val value: String = "",
    @SerialName("ttl") val ttl: Long = 0,
)

@Serializable
data class QueryLogRuleDto(
    @SerialName("filter_list_id") val filterListId: Long = 0,
    @SerialName("text") val text: String = "",
)

@Serializable
data class QueryLogClientInfoDto(
    @SerialName("name") val name: String = "",
    @SerialName("whois") val whois: Map<String, String> = emptyMap(),
    @SerialName("disallowed") val disallowed: Boolean = false,
)

@Serializable
data class QueryLogConfigDto(
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("interval") val interval: Long = 7_776_000_000L, // ms
    @SerialName("anonymize_client_ip") val anonymizeClientIp: Boolean = false,
    @SerialName("ignored") val ignored: List<String> = emptyList(),
)

// ===================== FILTERING =====================

@Serializable
data class FilteringStatusDto(
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("interval") val interval: Int = 24, // hours
    @SerialName("filters") val filters: List<FilterListDto> = emptyList(),
    @SerialName("whitelist_filters") val whitelistFilters: List<FilterListDto> = emptyList(),
    @SerialName("user_rules") val userRules: List<String> = emptyList(),
)

@Serializable
data class FilterListDto(
    @SerialName("id") val id: Long = 0,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("url") val url: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("rules_count") val rulesCount: Long = 0,
    @SerialName("last_updated") val lastUpdated: String? = null,
)

@Serializable
data class FilterConfigRequestDto(
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("interval") val interval: Int,
)

@Serializable
data class AddUrlRequestDto(
    @SerialName("name") val name: String,
    @SerialName("url") val url: String,
    @SerialName("whitelist") val whitelist: Boolean = false,
)

@Serializable
data class RemoveUrlRequestDto(
    @SerialName("url") val url: String,
    @SerialName("whitelist") val whitelist: Boolean = false,
)

@Serializable
data class SetUrlRequestDto(
    @SerialName("url") val url: String,
    @SerialName("whitelist") val whitelist: Boolean = false,
    @SerialName("data") val data: SetUrlDataDto,
)

@Serializable
data class SetUrlDataDto(
    @SerialName("name") val name: String,
    @SerialName("url") val url: String,
    @SerialName("enabled") val enabled: Boolean,
)

@Serializable
data class RefreshFiltersRequestDto(
    @SerialName("whitelist") val whitelist: Boolean = false,
)

@Serializable
data class RefreshFiltersResponseDto(
    @SerialName("updated") val updated: Int = 0,
)

@Serializable
data class SetRulesRequestDto(
    @SerialName("rules") val rules: List<String>,
)

@Serializable
data class CheckHostResponseDto(
    @SerialName("reason") val reason: String = "",
    @SerialName("filter_id") val filterId: Long? = null,
    @SerialName("rule") val rule: String? = null,
    @SerialName("rules") val rules: List<QueryLogRuleDto> = emptyList(),
    @SerialName("service_name") val serviceName: String? = null,
    @SerialName("cname") val cname: String? = null,
    @SerialName("ip_addrs") val ipAddrs: List<String> = emptyList(),
)

// ===================== BLOCKED SERVICES =====================

@Serializable
data class BlockedServicesAllDto(
    @SerialName("blocked_services") val blockedServices: List<BlockedServiceDto> = emptyList(),
    @SerialName("groups") val groups: List<BlockedServiceGroupDto> = emptyList(),
)

@Serializable
data class BlockedServiceGroupDto(
    @SerialName("id") val id: String = "",
)

@Serializable
data class BlockedServiceDto(
    @SerialName("id") val id: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("group_id") val groupId: String = "",
)

@Serializable
data class BlockedServicesConfigDto(
    @SerialName("ids") val ids: List<String> = emptyList(),
    @SerialName("schedule") val schedule: BlockedServicesScheduleDto = BlockedServicesScheduleDto(),
)

@Serializable
data class BlockedServicesScheduleDto(
    @SerialName("time_zone") val timeZone: String = "Local",
    @SerialName("sun") val sun: DayRangeDto? = null,
    @SerialName("mon") val mon: DayRangeDto? = null,
    @SerialName("tue") val tue: DayRangeDto? = null,
    @SerialName("wed") val wed: DayRangeDto? = null,
    @SerialName("thu") val thu: DayRangeDto? = null,
    @SerialName("fri") val fri: DayRangeDto? = null,
    @SerialName("sat") val sat: DayRangeDto? = null,
)

@Serializable
data class DayRangeDto(
    @SerialName("start") val start: Long = 0, // ms since midnight
    @SerialName("end") val end: Long = 0,
)

// ===================== DNS REWRITES =====================

@Serializable
data class RewriteEntryDto(
    @SerialName("domain") val domain: String = "",
    @SerialName("answer") val answer: String = "",
)

@Serializable
data class RewriteUpdateRequestDto(
    @SerialName("target") val target: RewriteEntryDto,
    @SerialName("update") val update: RewriteEntryDto,
)

// ===================== CLIENTS =====================

@Serializable
data class ClientsResponseDto(
    @SerialName("clients") val clients: List<ClientDto> = emptyList(),
    @SerialName("auto_clients") val autoClients: List<AutoClientDto> = emptyList(),
    @SerialName("supported_tags") val supportedTags: List<String> = emptyList(),
)

@Serializable
data class ClientDto(
    @SerialName("dns_policy") val policy: DnsPolicy? = null,
    @SerialName("dns_policy_usage") val usage: PolicyUsage? = null,
    @SerialName("name") val name: String = "",
    @SerialName("ids") val ids: List<String> = emptyList(),
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("use_global_settings") val useGlobalSettings: Boolean = true,
    @SerialName("filtering_enabled") val filteringEnabled: Boolean = false,
    @SerialName("parental_enabled") val parentalEnabled: Boolean = false,
    @SerialName("safebrowsing_enabled") val safeBrowsingEnabled: Boolean = false,
    @SerialName("safesearch_enabled") val safeSearchEnabled: Boolean = false,
    @SerialName("safe_search") val safeSearch: SafeSearchConfigDto? = null,
    @SerialName("use_global_blocked_services") val useGlobalBlockedServices: Boolean = true,
    @SerialName("blocked_services") val blockedServices: List<String> = emptyList(),
    @SerialName("blocked_services_schedule") val blockedServicesSchedule: BlockedServicesScheduleDto = BlockedServicesScheduleDto(),
    @SerialName("upstreams") val upstreams: List<String> = emptyList(),
    @SerialName("upstreams_cache_enabled") val upstreamsCacheEnabled: Boolean = false,
    @SerialName("upstreams_cache_size") val upstreamsCacheSize: Long = 0,
    @SerialName("ignore_querylog") val ignoreQueryLog: Boolean = false,
    @SerialName("ignore_statistics") val ignoreStatistics: Boolean = false,
)

@Serializable
data class AutoClientDto(
    @SerialName("ip") val ip: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("source") val source: String = "",
    @SerialName("whois_info") val whoisInfo: Map<String, String> = emptyMap(),
)

@Serializable
data class ClientUpdateRequestDto(
    @SerialName("name") val name: String,
    @SerialName("data") val data: ClientDto,
)

@Serializable
data class ClientDeleteRequestDto(
    @SerialName("name") val name: String,
)

// ===================== DNS & ACCESS =====================

/** Optional fork feature. An absent field means the server does not support it. */
@Serializable
data class NxdomainRetryDto(
    val enabled: Boolean = false,
    val domains: List<String> = emptyList(),
    val upstreams: List<String> = emptyList(),
)

/** dns_config supports partial updates; do not resend unrelated DNS settings. */
@Serializable
data class NxdomainRetryRequestDto(
    @SerialName("nxdomain_retry") val retry: NxdomainRetryDto,
)

@Serializable
data class DnsInfoDto(
    @SerialName("upstream_dns") val upstreamDns: List<String> = emptyList(),
    @SerialName("upstream_dns_file") val upstreamDnsFile: String = "",
    @SerialName("bootstrap_dns") val bootstrapDns: List<String> = emptyList(),
    @SerialName("fallback_dns") val fallbackDns: List<String> = emptyList(),
    @SerialName("upstream_mode") val upstreamMode: String = "load_balance",
    @SerialName("protection_enabled") val protectionEnabled: Boolean = true,
    @SerialName("ratelimit") val ratelimit: Int = 20,
    @SerialName("ratelimit_subnet_len_ipv4") val ratelimitSubnetLenIpv4: Int = 24,
    @SerialName("ratelimit_subnet_len_ipv6") val ratelimitSubnetLenIpv6: Int = 56,
    @SerialName("ratelimit_whitelist") val ratelimitWhitelist: List<String> = emptyList(),
    @SerialName("blocking_mode") val blockingMode: String = "default",
    @SerialName("blocking_ipv4") val blockingIpv4: String = "",
    @SerialName("blocking_ipv6") val blockingIpv6: String = "",
    @SerialName("blocked_response_ttl") val blockedResponseTtl: Int = 10,
    @SerialName("edns_cs_enabled") val ednsCsEnabled: Boolean = false,
    @SerialName("edns_cs_use_custom") val ednsCsUseCustom: Boolean = false,
    @SerialName("edns_cs_custom_ip") val ednsCsCustomIp: String = "",
    @SerialName("disable_ipv6") val disableIpv6: Boolean = false,
    @SerialName("dnssec_enabled") val dnssecEnabled: Boolean = false,
    @SerialName("cache_size") val cacheSize: Long = 4_194_304,
    @SerialName("cache_ttl_min") val cacheTtlMin: Int = 0,
    @SerialName("cache_ttl_max") val cacheTtlMax: Int = 0,
    @SerialName("cache_optimistic") val cacheOptimistic: Boolean = false,
    @SerialName("resolve_clients") val resolveClients: Boolean = true,
    @SerialName("use_private_ptr_resolvers") val usePrivatePtrResolvers: Boolean = true,
    @SerialName("local_ptr_upstreams") val localPtrUpstreams: List<String> = emptyList(),
    @SerialName("nxdomain_retry") val nxdomainRetry: NxdomainRetryDto? = null,
)

@Serializable
data class TestUpstreamRequestDto(
    @SerialName("bootstrap_dns") val bootstrapDns: List<String> = emptyList(),
    @SerialName("upstream_dns") val upstreamDns: List<String> = emptyList(),
    @SerialName("fallback_dns") val fallbackDns: List<String> = emptyList(),
    @SerialName("private_upstream") val privateUpstream: List<String> = emptyList(),
)

@Serializable
data class AccessListDto(
    @SerialName("allowed_clients") val allowedClients: List<String> = emptyList(),
    @SerialName("disallowed_clients") val disallowedClients: List<String> = emptyList(),
    @SerialName("blocked_hosts") val blockedHosts: List<String> = emptyList(),
)

// ===================== DHCP =====================

@Serializable
data class DhcpStatusDto(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("interface_name") val interfaceName: String = "",
    @SerialName("v4") val v4: DhcpV4ConfigDto = DhcpV4ConfigDto(),
    @SerialName("v6") val v6: DhcpV6ConfigDto = DhcpV6ConfigDto(),
    @SerialName("leases") val leases: List<DhcpLeaseDto> = emptyList(),
    @SerialName("static_leases") val staticLeases: List<DhcpStaticLeaseDto> = emptyList(),
)

@Serializable
data class DhcpV4ConfigDto(
    @SerialName("gateway_ip") val gatewayIp: String = "",
    @SerialName("subnet_mask") val subnetMask: String = "",
    @SerialName("range_start") val rangeStart: String = "",
    @SerialName("range_end") val rangeEnd: String = "",
    @SerialName("lease_duration") val leaseDuration: Long = 86400,
)

@Serializable
data class DhcpV6ConfigDto(
    @SerialName("range_start") val rangeStart: String = "",
    @SerialName("lease_duration") val leaseDuration: Long = 86400,
)

@Serializable
data class DhcpLeaseDto(
    @SerialName("mac") val mac: String = "",
    @SerialName("ip") val ip: String = "",
    @SerialName("hostname") val hostname: String = "",
    @SerialName("expires") val expires: String = "",
)

@Serializable
data class DhcpStaticLeaseDto(
    @SerialName("mac") val mac: String = "",
    @SerialName("ip") val ip: String = "",
    @SerialName("hostname") val hostname: String = "",
)

@Serializable
data class DhcpInterfaceDto(
    @SerialName("name") val name: String = "",
    @SerialName("hardware_address") val hardwareAddress: String = "",
    @SerialName("flags") val flags: String = "",
    @SerialName("gateway_ip") val gatewayIp: String = "",
    @SerialName("ipv4_addresses") val ipv4Addresses: List<String> = emptyList(),
    @SerialName("ipv6_addresses") val ipv6Addresses: List<String> = emptyList(),
)

@Serializable
data class DhcpSetConfigRequestDto(
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("interface_name") val interfaceName: String,
    @SerialName("v4") val v4: DhcpV4ConfigDto,
    @SerialName("v6") val v6: DhcpV6ConfigDto,
)

@Serializable
data class DhcpFindActiveRequestDto(
    @SerialName("interface") val iface: String,
)

@Serializable
data class DhcpFindActiveResponseDto(
    @SerialName("v4") val v4: DhcpActiveServerResultDto? = null,
    @SerialName("v6") val v6: DhcpActiveServerResultDto? = null,
)

@Serializable
data class DhcpActiveServerResultDto(
    @SerialName("other_server") val otherServer: DhcpOtherServerDto? = null,
    @SerialName("static_ip") val staticIp: DhcpStaticIpCheckDto? = null,
)

@Serializable
data class DhcpOtherServerDto(
    @SerialName("found") val found: String = "no",
    @SerialName("error") val error: String = "",
)

@Serializable
data class DhcpStaticIpCheckDto(
    @SerialName("static") val staticState: String = "",
    @SerialName("ip") val ip: String = "",
)

// ===================== TLS / ENCRYPTION =====================

@Serializable
data class TlsConfigDto(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("server_name") val serverName: String = "",
    @SerialName("force_https") val forceHttps: Boolean = false,
    @SerialName("port_https") val portHttps: Int = 443,
    @SerialName("port_dns_over_tls") val portDnsOverTls: Int = 853,
    @SerialName("port_dns_over_quic") val portDnsOverQuic: Int = 853,
    @SerialName("port_dnscrypt") val portDnscrypt: Int = 0,
    @SerialName("dnscrypt_config_file") val dnscryptConfigFile: String = "",
    @SerialName("allow_unencrypted_doh") val allowUnencryptedDoh: Boolean = false,
    @SerialName("certificate_chain") val certificateChain: String = "",
    @SerialName("private_key") val privateKey: String = "",
    @SerialName("certificate_path") val certificatePath: String = "",
    @SerialName("private_key_path") val privateKeyPath: String = "",
    @SerialName("valid_cert") val validCert: Boolean = false,
    @SerialName("valid_chain") val validChain: Boolean = false,
    @SerialName("subject") val subject: String = "",
    @SerialName("issuer") val issuer: String = "",
    @SerialName("not_before") val notBefore: String = "",
    @SerialName("not_after") val notAfter: String = "",
    @SerialName("dns_names") val dnsNames: List<String> = emptyList(),
    @SerialName("valid_key") val validKey: Boolean = false,
    @SerialName("key_type") val keyType: String = "",
    @SerialName("valid_pair") val validPair: Boolean = false,
    @SerialName("warning_validation") val warningValidation: String = "",
)
