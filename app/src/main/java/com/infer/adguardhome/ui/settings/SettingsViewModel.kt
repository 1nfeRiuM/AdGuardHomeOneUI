package com.infer.adguardhome.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.data.local.AppPreferences
import com.infer.adguardhome.data.local.AppSettings
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.ServerRepository
import com.infer.adguardhome.ui.oneui.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerSettingsUiState(
    val activeServer: ServerConfig? = null,
    val safeBrowsing: Boolean = false,
    val parental: Boolean = false,
    val safeSearch: SafeSearchConfigDto = SafeSearchConfigDto(),
    val filteringEnabled: Boolean = true,
    val filteringIntervalHours: Int = 24,
    val queryLogConfig: QueryLogConfigDto = QueryLogConfigDto(),
    val statsConfig: StatsConfigDto = StatsConfigDto(),
    val dnsInfo: DnsInfoDto = DnsInfoDto(),
    val dnsInfoLoaded: Boolean = false,
    val isSavingNxdomainRetry: Boolean = false,
    val upstreamTestResults: Map<String, String>? = null,
    val isTestingUpstreams: Boolean = false,
    val accessList: AccessListDto = AccessListDto(),
    val dhcpStatus: DhcpStatusDto = DhcpStatusDto(),
    val dhcpInterfaces: Map<String, DhcpInterfaceDto> = emptyMap(),
    val dhcpCheckResult: String? = null,
    val tlsConfig: TlsConfigDto = TlsConfigDto(),
    val tlsValidation: TlsConfigDto? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AdGuardRepository,
    private val serverRepository: ServerRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    val appSettings: StateFlow<AppSettings> = appPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _state = MutableStateFlow(ServerSettingsUiState())
    val state: StateFlow<ServerSettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            serverRepository.activeServer.collectLatest { server ->
                _state.update { current ->
                    if (current.activeServer == server) current else current.copy(
                        activeServer = server,
                        dnsInfo = DnsInfoDto(),
                        dnsInfoLoaded = false,
                        isSavingNxdomainRetry = false,
                    )
                }
            }
        }
    }

    fun loadHubSummary() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            coroutineScope {
                val dnsDef = async { repository.getDnsInfo().getOrNull() }
                val dhcpDef = async { repository.getDhcpStatus().getOrNull() }
                val tlsDef = async { repository.getTlsStatus().getOrNull() }
                val dns = dnsDef.await()
                val dhcp = dhcpDef.await()
                val tls = tlsDef.await()
                _state.update { cur ->
                    cur.copy(
                        dnsInfo = dns ?: cur.dnsInfo,
                        dhcpStatus = dhcp ?: cur.dhcpStatus,
                        tlsConfig = tls ?: cur.tlsConfig,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun loadGeneral() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            coroutineScope {
                val filtDef = async { repository.getFilteringStatus().getOrNull() }
                val sbDef = async { repository.getSafeBrowsing().getOrNull() }
                val parentalDef = async { repository.getParental().getOrNull() }
                val ssDef = async { repository.getSafeSearch().getOrNull() }
                val qCfgDef = async { repository.getQueryLogConfig().getOrNull() }
                val sCfgDef = async { repository.getStatsConfig().getOrNull() }

                val filt = filtDef.await()
                val sb = sbDef.await()
                val parental = parentalDef.await()
                val ss = ssDef.await()
                val qCfg = qCfgDef.await()
                val sCfg = sCfgDef.await()

                _state.update { cur ->
                    cur.copy(
                        safeBrowsing = sb ?: cur.safeBrowsing,
                        parental = parental ?: cur.parental,
                        safeSearch = ss ?: cur.safeSearch,
                        filteringEnabled = filt?.enabled ?: cur.filteringEnabled,
                        filteringIntervalHours = filt?.interval ?: cur.filteringIntervalHours,
                        queryLogConfig = qCfg ?: cur.queryLogConfig,
                        statsConfig = sCfg ?: cur.statsConfig,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun loadDns() {
        viewModelScope.launch {
            val server = _state.value.activeServer
            _state.update { it.copy(isLoading = true, dnsInfoLoaded = false) }
            coroutineScope {
                val dnsDef = async { repository.getDnsInfo() }
                val accessDef = async { repository.getAccessList().getOrNull() }
                val dns = dnsDef.await()
                val access = accessDef.await()
                _state.update { cur ->
                    if (cur.activeServer != server) cur else cur.copy(
                        dnsInfo = dns.getOrNull() ?: cur.dnsInfo.copy(nxdomainRetry = null),
                        dnsInfoLoaded = dns.isSuccess,
                        accessList = access ?: cur.accessList,
                        isLoading = false,
                        message = dns.exceptionOrNull()?.localizedMessage ?: cur.message,
                    )
                }
            }
        }
    }

    fun loadDhcp() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            coroutineScope {
                val dhcpDef = async { repository.getDhcpStatus().getOrNull() }
                val ifacesDef = async { repository.getDhcpInterfaces().getOrNull() }
                val dhcp = dhcpDef.await()
                val ifaces = ifacesDef.await()
                _state.update { cur ->
                    cur.copy(
                        dhcpStatus = dhcp ?: cur.dhcpStatus,
                        dhcpInterfaces = ifaces ?: cur.dhcpInterfaces,
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun loadTls() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val tls = repository.getTlsStatus().getOrNull()
            _state.update { cur ->
                cur.copy(
                    tlsConfig = tls ?: cur.tlsConfig,
                    isLoading = false,
                )
            }
        }
    }

    fun refreshAll() = loadHubSummary()

    // ---- App Settings ----
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { appPreferences.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { appPreferences.setDynamicColor(enabled) }
    fun setAutoRefreshSeconds(sec: Int) = viewModelScope.launch { appPreferences.setAutoRefreshSeconds(sec) }
    fun setBiometricLock(enabled: Boolean) = viewModelScope.launch { appPreferences.setBiometricLock(enabled) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { appPreferences.setAutoCheckUpdates(enabled) }

    // ---- General Server Settings ----
    fun setSafeBrowsing(enabled: Boolean) = viewModelScope.launch {
        repository.setSafeBrowsing(enabled)
            .onSuccess { _state.update { it.copy(safeBrowsing = enabled) } }
            .onFailure { notifyError(it) }
    }

    fun setParental(enabled: Boolean) = viewModelScope.launch {
        repository.setParental(enabled)
            .onSuccess { _state.update { it.copy(parental = enabled) } }
            .onFailure { notifyError(it) }
    }

    fun updateSafeSearch(config: SafeSearchConfigDto) = viewModelScope.launch {
        repository.setSafeSearch(config)
            .onSuccess { _state.update { it.copy(safeSearch = config, message = "Настройки безопасного поиска сохранены") } }
            .onFailure { notifyError(it) }
    }

    fun updateFilteringInterval(enabled: Boolean, hours: Int) = viewModelScope.launch {
        repository.setFilteringConfig(enabled, hours)
            .onSuccess {
                _state.update { it.copy(filteringEnabled = enabled, filteringIntervalHours = hours, message = "Интервал обновления фильтров сохранён") }
            }
            .onFailure { notifyError(it) }
    }

    fun updateQueryLogConfig(config: QueryLogConfigDto) = viewModelScope.launch {
        repository.updateQueryLogConfig(config)
            .onSuccess { _state.update { it.copy(queryLogConfig = config, message = "Настройки журнала сохранены") } }
            .onFailure { notifyError(it) }
    }

    fun updateStatsConfig(config: StatsConfigDto) = viewModelScope.launch {
        repository.updateStatsConfig(config)
            .onSuccess { _state.update { it.copy(statsConfig = config, message = "Настройки статистики сохранены") } }
            .onFailure { notifyError(it) }
    }

    fun resetStats() = viewModelScope.launch {
        repository.resetStats()
            .onSuccess { _state.update { it.copy(message = "Статистика сброшена") } }
            .onFailure { notifyError(it) }
    }

    // ---- DNS & Access ----
    fun saveDnsConfig(config: DnsInfoDto) = viewModelScope.launch {
        repository.setDnsConfig(config)
            .onSuccess { _state.update { it.copy(dnsInfo = config.copy(nxdomainRetry = it.dnsInfo.nxdomainRetry), message = "Настройки DNS сохранены") } }
            .onFailure { notifyError(it) }
    }

    fun saveNxdomainRetry(config: NxdomainRetryDto) = viewModelScope.launch {
        val current = _state.value
        if (!current.dnsInfoLoaded || current.dnsInfo.nxdomainRetry == null || current.isSavingNxdomainRetry) return@launch
        val server = current.activeServer
        _state.update { it.copy(isSavingNxdomainRetry = true) }
        val result = repository.setNxdomainRetry(config)
        // Refresh from the actual server after a successful write so normalized values
        // and feature support reflect what the server actually stored.
        val saved = if (result.isSuccess && _state.value.activeServer == server) repository.getDnsInfo() else null
        _state.update { state ->
            if (state.activeServer != server) state else state.copy(
                isSavingNxdomainRetry = false,
                dnsInfo = saved?.getOrNull()?.let { state.dnsInfo.copy(nxdomainRetry = it.nxdomainRetry) }
                    ?: state.dnsInfo,
                message = when {
                    result.isFailure -> result.exceptionOrNull()?.localizedMessage ?: "Не удалось сохранить повтор NXDOMAIN"
                    saved?.getOrNull()?.nxdomainRetry == config -> "Настройки повторов NXDOMAIN сохранены"
                    else -> "Запрос принят; проверьте настройки после обновления экрана"
                },
            )
        }
    }

    fun testUpstreams(upstreams: List<String>, bootstrap: List<String>, fallback: List<String>) = viewModelScope.launch {
        _state.update { it.copy(isTestingUpstreams = true, upstreamTestResults = null) }
        val res = repository.testUpstreamDns(
            TestUpstreamRequestDto(
                bootstrapDns = bootstrap,
                upstreamDns = upstreams,
                fallbackDns = fallback,
            )
        )
        _state.update {
            if (res.isSuccess) it.copy(isTestingUpstreams = false, upstreamTestResults = res.getOrNull())
            else it.copy(isTestingUpstreams = false, message = res.exceptionOrNull()?.localizedMessage)
        }
    }

    fun clearDnsCache() = viewModelScope.launch {
        repository.clearDnsCache()
            .onSuccess { _state.update { it.copy(message = "DNS-кэш очищен") } }
            .onFailure { notifyError(it) }
    }

    fun saveAccessList(accessList: AccessListDto) = viewModelScope.launch {
        repository.setAccessList(accessList)
            .onSuccess { _state.update { it.copy(accessList = accessList, message = "Правила доступа сохранены") } }
            .onFailure { notifyError(it) }
    }

    // ---- DHCP ----
    fun saveDhcpConfig(config: DhcpSetConfigRequestDto) = viewModelScope.launch {
        repository.setDhcpConfig(config)
            .onSuccess {
                _state.update { it.copy(message = "Конфигурация DHCP сохранена") }
                loadDhcp()
            }
            .onFailure { notifyError(it) }
    }

    fun checkActiveDhcp(iface: String) = viewModelScope.launch {
        val res = repository.findActiveDhcp(iface)
        _state.update {
            if (res.isSuccess) {
                val found = res.getOrNull()?.v4?.otherServer?.found ?: "no"
                val text = if (found == "yes") "Обнаружен другой активный DHCP-сервер в сети!"
                else "Других DHCP-серверов на интерфейсе $iface не обнаружено."
                it.copy(dhcpCheckResult = text)
            } else {
                it.copy(dhcpCheckResult = res.exceptionOrNull()?.localizedMessage ?: "Ошибка проверки")
            }
        }
    }

    fun addStaticLease(lease: DhcpStaticLeaseDto) = viewModelScope.launch {
        repository.addStaticLease(lease)
            .onSuccess {
                _state.update { it.copy(message = "Статическая аренда добавлена") }
                loadDhcp()
            }
            .onFailure { notifyError(it) }
    }

    fun removeStaticLease(lease: DhcpStaticLeaseDto) = viewModelScope.launch {
        repository.removeStaticLease(lease)
            .onSuccess {
                _state.update { it.copy(message = "Статическая аренда удалена") }
                loadDhcp()
            }
            .onFailure { notifyError(it) }
    }

    fun resetDhcpLeases() = viewModelScope.launch {
        repository.resetDhcpLeases()
            .onSuccess {
                _state.update { it.copy(message = "Динамические аренды сброшены") }
                loadDhcp()
            }
            .onFailure { notifyError(it) }
    }

    fun resetDhcpAll() = viewModelScope.launch {
        repository.resetDhcp()
            .onSuccess {
                _state.update { it.copy(message = "Настройки DHCP сброшены") }
                loadDhcp()
            }
            .onFailure { notifyError(it) }
    }

    // ---- TLS ----
    fun validateTls(config: TlsConfigDto) = viewModelScope.launch {
        repository.validateTls(config)
            .onSuccess { valid -> _state.update { it.copy(tlsValidation = valid) } }
            .onFailure { notifyError(it) }
    }

    fun saveTls(config: TlsConfigDto) = viewModelScope.launch {
        repository.configureTls(config)
            .onSuccess { saved ->
                _state.update { it.copy(tlsConfig = saved, tlsValidation = saved, message = "Настройки шифрования сохранены") }
            }
            .onFailure { notifyError(it) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private fun notifyError(t: Throwable) {
        _state.update { it.copy(message = t.localizedMessage ?: "Ошибка операции") }
    }
}
