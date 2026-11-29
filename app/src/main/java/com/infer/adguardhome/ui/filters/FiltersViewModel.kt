package com.infer.adguardhome.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.core.model.ParsedUserRule
import com.infer.adguardhome.core.model.RuleCategoryGroup
import com.infer.adguardhome.core.model.UserRulesParser
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.data.local.AppPreferences
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FilterPreset(
    val name: String,
    val url: String,
    val description: String,
    val whitelist: Boolean = false,
)

val CuratedFilterPresets = listOf(
    FilterPreset(
        name = "AdGuard DNS filter",
        url = "https://adguardteam.github.io/HostlistsRegistry/assets/filter_1.txt",
        description = "Официальный сбалансированный список AdGuard",
    ),
    FilterPreset(
        name = "OISD Big Blocklist",
        url = "https://big.oisd.nl",
        description = "Крупный список с минимальным числом ложных срабатываний",
    ),
    FilterPreset(
        name = "HaGeZi Multi PRO",
        url = "https://cdn.jsdelivr.net/gh/hagezi/dns-blocklists@latest/adblock/pro.txt",
        description = "Мощная защита от рекламы, трекеров и телеметрии",
    ),
    FilterPreset(
        name = "AdAway Default Blocklist",
        url = "https://adguardteam.github.io/HostlistsRegistry/assets/filter_2.txt",
        description = "Классический список блокировки мобильной рекламы",
    ),
    FilterPreset(
        name = "RU AdList (DNS)",
        url = "https://adguardteam.github.io/HostlistsRegistry/assets/filter_29.txt",
        description = "Блокировка рекламы на русскоязычных сайтах",
    ),
    FilterPreset(
        name = "Anudeep Whitelist",
        url = "https://raw.githubusercontent.com/anudeepND/whitelist/master/domains/whitelist.txt",
        description = "Популярный белый список часто нужных доменов",
        whitelist = true,
    ),
)

data class FiltersUiState(
    val filtering: FilteringStatusDto = FilteringStatusDto(),
    val allServices: List<BlockedServiceDto> = emptyList(),
    val blockedServicesConfig: BlockedServicesConfigDto = BlockedServicesConfigDto(),
    val rewrites: List<RewriteEntryDto> = emptyList(),
    val ruleGroups: List<RuleCategoryGroup> = emptyList(),
    val userRulesText: String = "",
    val lastRewriteTarget: String = "",
    val recentRewriteTargets: List<String> = emptyList(),
    val checkHostResult: CheckHostResponseDto? = null,
    val isCheckingHost: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val repository: AdGuardRepository,
    private val serverRepository: ServerRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiltersUiState())
    val uiState: StateFlow<FiltersUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appPreferences.settings.collectLatest { prefs ->
                _uiState.update { state ->
                    val detected = UserRulesParser.extractRewriteTargets(state.ruleGroups)
                    val merged = (prefs.recentRewriteTargets + detected).distinct().take(10)
                    val last = prefs.lastRewriteTarget.ifBlank { merged.firstOrNull().orEmpty() }
                    state.copy(
                        lastRewriteTarget = last,
                        recentRewriteTargets = merged,
                    )
                }
            }
        }
        viewModelScope.launch {
            serverRepository.activeServer.collectLatest {
                refreshAll()
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = !it.isLoading, error = null) }
            coroutineScope {
                val filtDef = async { repository.getFilteringStatus() }
                val allSvcDef = async { repository.getAllBlockedServices() }
                val cfgSvcDef = async { repository.getBlockedServicesConfig() }
                val rewritesDef = async { repository.getRewrites() }

                val filt = filtDef.await()
                val allSvc = allSvcDef.await()
                val cfgSvc = cfgSvcDef.await()
                val rewrites = rewritesDef.await()

                _uiState.update { state ->
                    val fData = filt.getOrNull() ?: state.filtering
                    val groups = UserRulesParser.parse(fData.userRules)
                    val detectedTargets = UserRulesParser.extractRewriteTargets(groups)
                    val mergedTargets = (state.recentRewriteTargets + detectedTargets).distinct().take(10)
                    val lastTarget = state.lastRewriteTarget.ifBlank { mergedTargets.firstOrNull().orEmpty() }

                    state.copy(
                        filtering = fData,
                        ruleGroups = groups,
                        userRulesText = fData.userRules.joinToString("\n"),
                        lastRewriteTarget = lastTarget,
                        recentRewriteTargets = mergedTargets,
                        allServices = allSvc.getOrNull()?.blockedServices ?: state.allServices,
                        blockedServicesConfig = cfgSvc.getOrNull() ?: state.blockedServicesConfig,
                        rewrites = rewrites.getOrNull() ?: state.rewrites,
                        isLoading = false,
                        isRefreshing = false,
                        error = filt.exceptionOrNull()?.localizedMessage,
                    )
                }
            }
        }
    }

    // ---- Lists ----
    fun toggleFilterList(item: FilterListDto, enabled: Boolean, whitelist: Boolean) {
        viewModelScope.launch {
            repository.updateFilterList(item.url, item.name, item.url, enabled, whitelist)
                .onFailure { e -> _uiState.update { it.copy(message = e.localizedMessage) } }
            refreshAll()
        }
    }

    fun addFilterList(name: String, url: String, whitelist: Boolean) {
        viewModelScope.launch {
            val res = repository.addFilterList(name.trim(), url.trim(), whitelist)
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Список «$name» добавлен" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    fun editFilterList(originalUrl: String, newName: String, newUrl: String, enabled: Boolean, whitelist: Boolean) {
        viewModelScope.launch {
            val res = repository.updateFilterList(originalUrl, newName.trim(), newUrl.trim(), enabled, whitelist)
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Список обновлён" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    fun removeFilterList(url: String, whitelist: Boolean) {
        viewModelScope.launch {
            val res = repository.removeFilterList(url, whitelist)
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Список удалён" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    fun forceRefreshLists(whitelist: Boolean) {
        viewModelScope.launch {
            val res = repository.refreshFilters(whitelist)
            _uiState.update {
                it.copy(
                    message = if (res.isSuccess) "Обновлено списков: ${res.getOrNull()}" else res.exceptionOrNull()?.localizedMessage
                )
            }
            refreshAll()
        }
    }

    // ---- Blocked Services ----
    fun toggleService(serviceId: String, blocked: Boolean) {
        val current = _uiState.value.blockedServicesConfig
        val nextIds = if (blocked) (current.ids + serviceId).distinct() else current.ids - serviceId
        val updated = current.copy(ids = nextIds)
        _uiState.update { it.copy(blockedServicesConfig = updated) }
        viewModelScope.launch {
            repository.updateBlockedServicesConfig(updated).onFailure { e ->
                _uiState.update { it.copy(message = e.localizedMessage) }
                refreshAll()
            }
        }
    }

    fun setAllServicesBlocked(blockAll: Boolean) {
        val current = _uiState.value.blockedServicesConfig
        val nextIds = if (blockAll) _uiState.value.allServices.map { it.id } else emptyList()
        val updated = current.copy(ids = nextIds)
        _uiState.update { it.copy(blockedServicesConfig = updated) }
        viewModelScope.launch {
            repository.updateBlockedServicesConfig(updated)
            _uiState.update { it.copy(message = if (blockAll) "Все сервисы заблокированы" else "Блокировка сервисов снята") }
        }
    }

    fun updateBlockedServicesSchedule(schedule: BlockedServicesScheduleDto) {
        val updated = _uiState.value.blockedServicesConfig.copy(schedule = schedule)
        viewModelScope.launch {
            val res = repository.updateBlockedServicesConfig(updated)
            _uiState.update {
                it.copy(
                    blockedServicesConfig = updated,
                    message = if (res.isSuccess) "Расписание сохранено" else res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    // ---- Rewrites (Control /rewrite) ----
    fun addRewrite(domain: String, answer: String) {
        viewModelScope.launch {
            appPreferences.rememberRewriteTarget(answer)
            val res = repository.addRewrite(RewriteEntryDto(domain.trim(), answer.trim()))
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Перезапись добавлена" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    fun updateRewrite(old: RewriteEntryDto, newDomain: String, newAnswer: String) {
        viewModelScope.launch {
            appPreferences.rememberRewriteTarget(newAnswer)
            val res = repository.updateRewrite(old, RewriteEntryDto(newDomain.trim(), newAnswer.trim()))
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Перезапись обновлена" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    fun deleteRewrite(entry: RewriteEntryDto) {
        viewModelScope.launch {
            val res = repository.deleteRewrite(entry)
            _uiState.update {
                it.copy(message = if (res.isSuccess) "Перезапись удалена" else res.exceptionOrNull()?.localizedMessage)
            }
            refreshAll()
        }
    }

    // ---- Structured Custom User Rules ----
    private fun persistRuleGroups(newGroups: List<RuleCategoryGroup>, successMsg: String? = null) {
        val lines = UserRulesParser.serialize(newGroups)
        _uiState.update {
            it.copy(
                ruleGroups = newGroups,
                userRulesText = lines.joinToString("\n"),
            )
        }
        viewModelScope.launch {
            val res = repository.setUserRules(lines)
            if (res.isFailure) {
                _uiState.update { it.copy(message = res.exceptionOrNull()?.localizedMessage ?: "Ошибка сохранения правил") }
                refreshAll()
            } else if (successMsg != null) {
                _uiState.update { it.copy(message = successMsg) }
            }
        }
    }

    fun toggleUserRule(ruleId: String, enabled: Boolean) {
        val updated = _uiState.value.ruleGroups.map { group ->
            group.copy(rules = group.rules.map { r -> if (r.id == ruleId) r.copy(enabled = enabled) else r })
        }
        persistRuleGroups(updated)
    }

    fun toggleRuleCategory(categoryName: String, enabled: Boolean) {
        val updated = _uiState.value.ruleGroups.map { group ->
            if (group.name == categoryName) {
                group.copy(rules = group.rules.map { it.copy(enabled = enabled) })
            } else group
        }
        persistRuleGroups(updated, if (enabled) "Категория «$categoryName» включена" else "Категория «$categoryName» отключена")
    }

    fun deleteUserRule(ruleId: String) {
        val updated = _uiState.value.ruleGroups
            .map { group -> group.copy(rules = group.rules.filterNot { it.id == ruleId }) }
            .filter { it.rules.isNotEmpty() }
        persistRuleGroups(updated, "Правило удалено")
    }

    fun addRewriteRules(domainsInput: String, targetIp: String, category: String?, note: String?) {
        val target = targetIp.trim()
        val domains = domainsInput
            .split("\n", ",", " ", ";")
            .map { UserRulesParser.cleanDomain(it) }
            .filter { it.isNotEmpty() }
            .distinct()
        if (domains.isEmpty() || target.isEmpty()) return

        viewModelScope.launch {
            appPreferences.rememberRewriteTarget(target)
        }

        val existingCats = _uiState.value.ruleGroups.map { it.name }
        val newRules = domains.map { dom ->
            val raw = UserRulesParser.buildRewriteRule(dom, target)
            UserRulesParser.createParsedRule(
                rawRule = raw,
                category = category,
                note = note,
                existingCategories = existingCats,
            )
        }
        val merged = mergeNewRules(_uiState.value.ruleGroups, newRules)
        persistRuleGroups(merged, "Добавлено правил перезаписи: ${newRules.size}")
    }

    fun addCustomRule(rawRule: String, category: String?, note: String?) {
        val clean = rawRule.trim()
        if (clean.isEmpty()) return
        val existingCats = _uiState.value.ruleGroups.map { it.name }
        val parsed = UserRulesParser.createParsedRule(
            rawRule = clean,
            category = category,
            note = note,
            existingCategories = existingCats,
        )
        val merged = mergeNewRules(_uiState.value.ruleGroups, listOf(parsed))
        persistRuleGroups(merged, "Правило добавлено")
    }

    fun editUserRule(ruleId: String, newRawRule: String, newCategory: String, newNote: String?) {
        val cleanRaw = newRawRule.trim()
        if (cleanRaw.isEmpty()) return
        val allExisting = _uiState.value.ruleGroups.flatMap { it.rules }
        val target = allExisting.firstOrNull { it.id == ruleId } ?: return
        val replacement = UserRulesParser.createParsedRule(
            rawRule = cleanRaw,
            category = newCategory.ifBlank { null },
            note = newNote,
            enabled = target.enabled,
        ).copy(id = ruleId)

        val withoutOld = _uiState.value.ruleGroups
            .map { g -> g.copy(rules = g.rules.filterNot { it.id == ruleId }) }
            .filter { it.rules.isNotEmpty() }
        val merged = mergeNewRules(withoutOld, listOf(replacement))
        persistRuleGroups(merged, "Правило обновлено")
    }

    fun autoSortUserRules() {
        val sorted = UserRulesParser.autoSortAndCategorize(_uiState.value.ruleGroups)
        persistRuleGroups(sorted, "Правила автоматически отсортированы по категориям")
    }

    private fun mergeNewRules(
        existing: List<RuleCategoryGroup>,
        additions: List<ParsedUserRule>,
    ): List<RuleCategoryGroup> {
        val map = LinkedHashMap<String, MutableList<ParsedUserRule>>()
        for (g in existing) {
            map.getOrPut(g.name) { mutableListOf() }.addAll(g.rules)
        }
        for (rule in additions) {
            val list = map.getOrPut(rule.category) { mutableListOf() }
            if (list.none { it.rawRule.equals(rule.rawRule, ignoreCase = true) }) {
                list.add(rule)
            }
        }
        return map.map { (name, list) -> RuleCategoryGroup(name, list) }
    }

    // ---- RAW Text Editor & Check Host ----
    fun updateRulesDraft(text: String) {
        _uiState.update { it.copy(userRulesText = text) }
    }

    fun saveRawUserRules() {
        val lines = _uiState.value.userRulesText
            .lines()
            .map { it.trimEnd() }
            .dropLastWhile { it.isBlank() }
        viewModelScope.launch {
            val res = repository.setUserRules(lines)
            _uiState.update {
                val parsed = UserRulesParser.parse(lines)
                it.copy(
                    ruleGroups = parsed,
                    message = if (res.isSuccess) "Пользовательские правила сохранены" else res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun checkHost(domain: String) {
        val clean = domain.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHost = true, checkHostResult = null) }
            val res = repository.checkHost(clean)
            _uiState.update {
                it.copy(
                    isCheckingHost = false,
                    checkHostResult = res.getOrNull(),
                    message = res.exceptionOrNull()?.localizedMessage,
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
