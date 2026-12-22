package com.infer.adguardhome.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import com.infer.adguardhome.R
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.ui.oneui.*

// ===================== 1. GENERAL SERVER SETTINGS =====================

@Composable
fun GeneralServerSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    LaunchedEffect(Unit) { viewModel.loadGeneral() }
    var showResetStatsDialog by remember { mutableStateOf(false) }

    var qIgnored by remember(state.queryLogConfig) { mutableStateOf(state.queryLogConfig.ignored.joinToString("\n")) }
    var sIgnored by remember(state.statsConfig) { mutableStateOf(state.statsConfig.ignored.joinToString("\n")) }

    OneUiCollapsingScaffold(
        title = "Общие настройки",
        subtitle = "Защита, Safe Search, журнал и статистика",
        onNavigateBack = onNavigateBack,
        bottomPadding = 40.dp,
    ) {
        state.message?.let { msg ->
            item { StatusFeedbackCard(msg, onDismiss = viewModel::clearMessage) }
        }

        // Security & Safe Search per engine
        item {
            OneUiSectionHeader("Веб-защита и Безопасный поиск")
            OneUiGroupCard {
                OneUiSwitchRow(
                    title = "Безопасный просмотр",
                    subtitle = "Блокировка фишинга и вредоносных доменов",
                    checked = state.safeBrowsing,
                    onCheckedChange = viewModel::setSafeBrowsing,
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Родительский контроль",
                    subtitle = "Блокировка доменов для взрослых",
                    checked = state.parental,
                    onCheckedChange = viewModel::setParental,
                )
                OneUiDivider()
                val ss = state.safeSearch
                OneUiSwitchRow(
                    title = "Безопасный поиск (общий)",
                    checked = ss.enabled,
                    onCheckedChange = { viewModel.updateSafeSearch(ss.copy(enabled = it)) },
                )
                if (ss.enabled) {
                    OneUiDivider()
                    LazyRow(
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val engines = listOf(
                            "Google" to (ss.google to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(google = v)) }),
                            "Yandex" to (ss.yandex to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(yandex = v)) }),
                            "YouTube" to (ss.youtube to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(youtube = v)) }),
                            "Bing" to (ss.bing to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(bing = v)) }),
                            "DuckDuckGo" to (ss.duckduckgo to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(duckduckgo = v)) }),
                            "Pixabay" to (ss.pixabay to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(pixabay = v)) }),
                            "Ecosia" to (ss.ecosia to { v: Boolean -> viewModel.updateSafeSearch(ss.copy(ecosia = v)) }),
                        )
                        items(engines) { (label, pair) ->
                            OneUiFilterChip(
                                label = label,
                                selected = pair.first,
                                onClick = { pair.second(!pair.first) },
                            )
                        }
                    }
                }
            }
        }

        // Filtering Update Interval
        item {
            OneUiSectionHeader("Обновление фильтров")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                Text("Интервал автообновления списков", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(10.dp))
                val hoursOptions = listOf(0 to "Выкл", 1 to "1ч", 12 to "12ч", 24 to "24ч", 72 to "3д", 168 to "7д")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(hoursOptions) { (hrs, label) ->
                        OneUiFilterChip(
                            label = label,
                            selected = state.filteringIntervalHours == hrs,
                            onClick = { viewModel.updateFilteringInterval(state.filteringEnabled, hrs) },
                        )
                    }
                }
            }
        }

        // Query Log Config
        item {
            val q = state.queryLogConfig
            OneUiSectionHeader("Журнал запросов")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiSwitchRow(
                    title = "Вести журнал запросов",
                    checked = q.enabled,
                    onCheckedChange = { viewModel.updateQueryLogConfig(q.copy(enabled = it)) },
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Анонимизировать IP клиентов",
                    checked = q.anonymizeClientIp,
                    onCheckedChange = { viewModel.updateQueryLogConfig(q.copy(anonymizeClientIp = it)) },
                )
                Spacer(Modifier.height(10.dp))
                Text("Срок хранения журнала", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                val qRetention = listOf(
                    21_600_000L to "6ч",
                    86_400_000L to "24ч",
                    604_800_000L to "7д",
                    2_592_000_000L to "30д",
                    7_776_000_000L to "90д",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(qRetention) { (ms, label) ->
                        OneUiFilterChip(
                            label = label,
                            selected = q.interval == ms,
                            onClick = { viewModel.updateQueryLogConfig(q.copy(interval = ms)) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OneUiTextField(
                    value = qIgnored,
                    onValueChange = { qIgnored = it },
                    label = "Игнорируемые домены (по строкам)",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                OneUiSecondaryButton(
                    text = "Сохранить исключения журнала",
                    onClick = {
                        viewModel.updateQueryLogConfig(
                            q.copy(ignored = qIgnored.lines().map { it.trim() }.filter { it.isNotEmpty() })
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Statistics Config
        item {
            val s = state.statsConfig
            OneUiSectionHeader("Статистика")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiSwitchRow(
                    title = "Сбор статистики",
                    checked = s.enabled,
                    onCheckedChange = { viewModel.updateStatsConfig(s.copy(enabled = it)) },
                )
                Spacer(Modifier.height(10.dp))
                Text("Хранение статистики", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                val sRetention = listOf(
                    86_400_000L to "24ч",
                    604_800_000L to "7д",
                    2_592_000_000L to "30д",
                    7_776_000_000L to "90д",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sRetention) { (ms, label) ->
                        OneUiFilterChip(
                            label = label,
                            selected = s.interval == ms,
                            onClick = { viewModel.updateStatsConfig(s.copy(interval = ms)) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OneUiTextField(
                    value = sIgnored,
                    onValueChange = { sIgnored = it },
                    label = "Игнорируемые домены статистики",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiSecondaryButton(
                        text = "Сохранить",
                        onClick = {
                            viewModel.updateStatsConfig(
                                s.copy(ignored = sIgnored.lines().map { it.trim() }.filter { it.isNotEmpty() })
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiPrimaryButton(
                        text = "Сбросить",
                        containerColor = colors.danger,
                        onClick = { showResetStatsDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showResetStatsDialog) {
        OneUiBottomDialog(
            onDismiss = { showResetStatsDialog = false },
            title = "Сбросить всю статистику?",
            subtitle = "Счётчики DNS-запросов и графики будут обнулены.",
            confirmText = "Сбросить",
            isDestructive = true,
            onConfirm = {
                viewModel.resetStats()
                showResetStatsDialog = false
            },
        )
    }
}

// ===================== 2. DNS & ACCESS SETTINGS =====================

@Composable
fun DnsSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    LaunchedEffect(state.activeServer) { viewModel.loadDns() }
    val d = state.dnsInfo
    val a = state.accessList

    var upstreams by remember(d) { mutableStateOf(d.upstreamDns.joinToString("\n")) }
    var fallback by remember(d) { mutableStateOf(d.fallbackDns.joinToString("\n")) }
    var bootstrap by remember(d) { mutableStateOf(d.bootstrapDns.joinToString("\n")) }
    var privatePtr by remember(d) { mutableStateOf(d.localPtrUpstreams.joinToString("\n")) }
    var upstreamMode by remember(d) { mutableStateOf(d.upstreamMode.ifBlank { "load_balance" }) }

    val retry = d.nxdomainRetry
    var retryForm by remember(retry, state.activeServer) {
        mutableStateOf(retry?.let(::NxdomainRetryForm) ?: NxdomainRetryForm(NxdomainRetryDto()))
    }
    val retryError = retryForm.validate()

    var rateLimit by remember(d) { mutableStateOf(d.ratelimit.toString()) }
    var edns by remember(d) { mutableStateOf(d.ednsCsEnabled) }
    var dnssec by remember(d) { mutableStateOf(d.dnssecEnabled) }
    var disableIpv6 by remember(d) { mutableStateOf(d.disableIpv6) }
    var blockingMode by remember(d) { mutableStateOf(d.blockingMode.ifBlank { "default" }) }
    var blockingIpv4 by remember(d) { mutableStateOf(d.blockingIpv4) }
    var blockingIpv6 by remember(d) { mutableStateOf(d.blockingIpv6) }
    var blockedTtl by remember(d) { mutableStateOf(d.blockedResponseTtl.toString()) }

    var cacheSize by remember(d) { mutableStateOf(d.cacheSize.toString()) }
    var cacheMinTtl by remember(d) { mutableStateOf(d.cacheTtlMin.toString()) }
    var cacheMaxTtl by remember(d) { mutableStateOf(d.cacheTtlMax.toString()) }
    var cacheOptimistic by remember(d) { mutableStateOf(d.cacheOptimistic) }

    var allowedClients by remember(a) { mutableStateOf(a.allowedClients.joinToString("\n")) }
    var disallowedClients by remember(a) { mutableStateOf(a.disallowedClients.joinToString("\n")) }
    var disallowedDomains by remember(a) { mutableStateOf(a.blockedHosts.joinToString("\n")) }

    OneUiCollapsingScaffold(
        title = "Настройки DNS",
        subtitle = "Апстримы, DNSSEC, кэш и контроль доступа",
        onNavigateBack = onNavigateBack,
        bottomPadding = 40.dp,
    ) {
        state.message?.let { msg ->
            item { StatusFeedbackCard(msg, onDismiss = viewModel::clearMessage) }
        }

        // Upstreams
        item {
            OneUiSectionHeader("Upstream DNS-серверы")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiTextField(
                    value = upstreams,
                    onValueChange = { upstreams = it },
                    label = "Upstream DNS (DoH, DoT, DoQ, IP)",
                    placeholder = "quic://dns.adguard-dns.com",
                    singleLine = false,
                    minLines = 3,
                )
                Spacer(Modifier.height(12.dp))
                Text("Режим запросов", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                val modes = listOf("load_balance" to "Баланс", "parallel" to "Параллельно", "fastest_addr" to "Быстрый IP")
                OneUiSegmentedControl(
                    options = modes.map { it.second },
                    selectedIndex = modes.indexOfFirst { it.first == upstreamMode }.coerceAtLeast(0),
                    onSelect = { upstreamMode = modes[it].first },
                )
                Spacer(Modifier.height(12.dp))
                OneUiTextField(
                    value = fallback,
                    onValueChange = { fallback = it },
                    label = "Резервные DNS (Fallback)",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = bootstrap,
                    onValueChange = { bootstrap = it },
                    label = "Bootstrap DNS",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = privatePtr,
                    onValueChange = { privatePtr = it },
                    label = "Приватные обратные DNS (PTR)",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(14.dp))
                OneUiSecondaryButton(
                    text = if (state.isTestingUpstreams) "Тестирование..." else "Проверить апстримы",
                    enabled = !state.isTestingUpstreams,
                    onClick = {
                        viewModel.testUpstreams(
                            upstreams = upstreams.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            bootstrap = bootstrap.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            fallback = fallback.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                state.upstreamTestResults?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    OneUiGroupCard(containerColor = colors.cardElevated, contentPadding = PaddingValues(12.dp)) {
                        res.forEach { (srv, status) ->
                            val ok = status.equals("OK", true)
                            Text(
                                text = "$srv → $status",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) colors.adGuardGreen else colors.danger,
                            )
                        }
                    }
                }
            }
        }

        // NXDOMAIN retry is separate from the transport-failure fallback above.
        if (state.dnsInfoLoaded && retry != null) {
            item {
                OneUiSectionHeader(stringResource(R.string.nxdomain_retry_title))
                OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                    OneUiSwitchRow(
                        title = stringResource(R.string.nxdomain_retry_enable),
                        subtitle = stringResource(R.string.nxdomain_retry_description),
                        checked = retryForm.enabled,
                        enabled = !state.isSavingNxdomainRetry,
                        onCheckedChange = { retryForm = retryForm.copy(enabled = it) },
                    )
                    Spacer(Modifier.height(12.dp))
                    OneUiTextField(
                        value = retryForm.domains,
                        onValueChange = { if (!state.isSavingNxdomainRetry) retryForm = retryForm.copy(domains = it) },
                        label = stringResource(R.string.nxdomain_retry_domains),
                        placeholder = "x.com\ntwimg.com",
                        singleLine = false, minLines = 3,
                        supportingText = stringResource(R.string.nxdomain_retry_domains_hint),
                    )
                    Spacer(Modifier.height(10.dp))
                    OneUiTextField(
                        value = retryForm.upstreams,
                        onValueChange = { if (!state.isSavingNxdomainRetry) retryForm = retryForm.copy(upstreams = it) },
                        label = stringResource(R.string.nxdomain_retry_upstreams),
                        placeholder = "https://unfiltered.adguard-dns.com/dns-query",
                        singleLine = false, minLines = 2,
                        supportingText = stringResource(R.string.nxdomain_retry_upstreams_hint),
                    )
                    Spacer(Modifier.height(10.dp))
                    OneUiSecondaryButton(
                        text = stringResource(R.string.nxdomain_retry_preset),
                        enabled = !state.isSavingNxdomainRetry,
                        onClick = {
                            retryForm = retryForm.copy(
                                domains = NxdomainRetryForm.xDomains.joinToString("\n"),
                                upstreams = NxdomainRetryForm.recommendedUpstreams.joinToString("\n"),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.nxdomain_retry_limits),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    retryError?.let { error ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(when (error) {
                                NxdomainRetryError.DOMAIN_COUNT -> R.string.nxdomain_retry_error_domain_count
                                NxdomainRetryError.UPSTREAM_COUNT -> R.string.nxdomain_retry_error_upstream_count
                                NxdomainRetryError.DOMAIN -> R.string.nxdomain_retry_error_domain
                                NxdomainRetryError.UPSTREAM -> R.string.nxdomain_retry_error_upstream
                                NxdomainRetryError.DUPLICATE_UPSTREAM -> R.string.nxdomain_retry_error_duplicate
                            }),
                            color = colors.danger,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OneUiPrimaryButton(
                        text = stringResource(R.string.nxdomain_retry_save),
                        enabled = retryError == null && retryForm.toConfig() != retry,
                        loading = state.isSavingNxdomainRetry,
                        onClick = { viewModel.saveNxdomainRetry(retryForm.toConfig()) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else if (state.dnsInfoLoaded) {
            item {
                OneUiSectionHeader(stringResource(R.string.nxdomain_retry_title))
                OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                    Text(stringResource(R.string.nxdomain_retry_unsupported), color = colors.textSecondary,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // DNS Server & Blocking Mode
        item {
            OneUiSectionHeader("Параметры DNS-сервера")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiTextField(
                    value = rateLimit,
                    onValueChange = { rateLimit = it.filter(Char::isDigit) },
                    label = "Лимит запросов в секунду (Rate Limit)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(8.dp))
                OneUiSwitchRow(title = "EDNS Client Subnet", checked = edns, onCheckedChange = { edns = it })
                OneUiDivider()
                OneUiSwitchRow(title = "DNSSEC", checked = dnssec, onCheckedChange = { dnssec = it })
                OneUiDivider()
                OneUiSwitchRow(title = "Отключить резолвинг IPv6 (AAAA)", checked = disableIpv6, onCheckedChange = { disableIpv6 = it })
                Spacer(Modifier.height(12.dp))
                Text("Режим блокировки", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Spacer(Modifier.height(8.dp))
                val blockModes = listOf("default" to "По умолч.", "null_ip" to "Null IP", "nxdomain" to "NXDOMAIN", "refused" to "REFUSED", "custom_ip" to "Свой IP")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(blockModes) { (code, label) ->
                        OneUiFilterChip(
                            label = label,
                            selected = blockingMode == code,
                            onClick = { blockingMode = code },
                        )
                    }
                }
                if (blockingMode == "custom_ip") {
                    Spacer(Modifier.height(10.dp))
                    OneUiTextField(value = blockingIpv4, onValueChange = { blockingIpv4 = it }, label = "IPv4 для блокировки")
                    Spacer(Modifier.height(8.dp))
                    OneUiTextField(value = blockingIpv6, onValueChange = { blockingIpv6 = it }, label = "IPv6 для блокировки")
                }
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = blockedTtl,
                    onValueChange = { blockedTtl = it.filter(Char::isDigit) },
                    label = "TTL заблокированного ответа (сек)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        }

        // DNS Cache
        item {
            OneUiSectionHeader("Кэш DNS")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiTextField(
                    value = cacheSize,
                    onValueChange = { cacheSize = it.filter(Char::isDigit) },
                    label = "Размер кэша (байт)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(
                        value = cacheMinTtl,
                        onValueChange = { cacheMinTtl = it.filter(Char::isDigit) },
                        label = "Мин. TTL",
                        modifier = Modifier.weight(1f),
                    )
                    OneUiTextField(
                        value = cacheMaxTtl,
                        onValueChange = { cacheMaxTtl = it.filter(Char::isDigit) },
                        label = "Макс. TTL",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OneUiSwitchRow(
                    title = "Оптимистичное кэширование",
                    subtitle = "Ускоряет отклик за счёт фонового обновления кэша",
                    checked = cacheOptimistic,
                    onCheckedChange = { cacheOptimistic = it },
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiSecondaryButton(
                        text = "Очистить кэш",
                        onClick = { viewModel.clearDnsCache() },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiPrimaryButton(
                        text = "Сохранить DNS",
                        enabled = state.dnsInfoLoaded && !state.isSavingNxdomainRetry,
                        onClick = {
                            viewModel.saveDnsConfig(
                                d.copy(
                                    upstreamDns = upstreams.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                    fallbackDns = fallback.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                    bootstrapDns = bootstrap.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                    localPtrUpstreams = privatePtr.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                    upstreamMode = upstreamMode,
                                    ratelimit = rateLimit.toIntOrNull() ?: d.ratelimit,
                                    ednsCsEnabled = edns,
                                    dnssecEnabled = dnssec,
                                    disableIpv6 = disableIpv6,
                                    blockingMode = blockingMode,
                                    blockingIpv4 = blockingIpv4,
                                    blockingIpv6 = blockingIpv6,
                                    blockedResponseTtl = blockedTtl.toIntOrNull() ?: d.blockedResponseTtl,
                                    cacheSize = cacheSize.toLongOrNull() ?: d.cacheSize,
                                    cacheTtlMin = cacheMinTtl.toIntOrNull() ?: 0,
                                    cacheTtlMax = cacheMaxTtl.toIntOrNull() ?: 0,
                                    cacheOptimistic = cacheOptimistic,
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Access Control
        item {
            OneUiSectionHeader("Контроль доступа")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiTextField(
                    value = allowedClients,
                    onValueChange = { allowedClients = it },
                    label = "Разрешённые клиенты (IP/CIDR/ClientID)",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = disallowedClients,
                    onValueChange = { disallowedClients = it },
                    label = "Запрещённые клиенты",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = disallowedDomains,
                    onValueChange = { disallowedDomains = it },
                    label = "Запрещённые домены",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(12.dp))
                OneUiPrimaryButton(
                    text = "Сохранить контроль доступа",
                    onClick = {
                        viewModel.saveAccessList(
                            AccessListDto(
                                allowedClients = allowedClients.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                disallowedClients = disallowedClients.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                blockedHosts = disallowedDomains.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ===================== 3. DHCP SERVER SETTINGS =====================

@Composable
fun DhcpSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    LaunchedEffect(Unit) { viewModel.loadDhcp() }
    val dhcp = state.dhcpStatus

    var enabled by remember(dhcp) { mutableStateOf(dhcp.enabled) }
    var iface by remember(dhcp) { mutableStateOf(dhcp.interfaceName.ifBlank { state.dhcpInterfaces.keys.firstOrNull().orEmpty() }) }
    var gateway by remember(dhcp) { mutableStateOf(dhcp.v4.gatewayIp) }
    var subnet by remember(dhcp) { mutableStateOf(dhcp.v4.subnetMask) }
    var rangeStart by remember(dhcp) { mutableStateOf(dhcp.v4.rangeStart) }
    var rangeEnd by remember(dhcp) { mutableStateOf(dhcp.v4.rangeEnd) }
    var leaseDuration by remember(dhcp) { mutableStateOf(dhcp.v4.leaseDuration.toString()) }
    var v6Start by remember(dhcp) { mutableStateOf(dhcp.v6.rangeStart) }

    var showAddLeaseDialog by remember { mutableStateOf(false) }

    OneUiCollapsingScaffold(
        title = "DHCP-сервер",
        subtitle = if (dhcp.enabled) "Активен на ${dhcp.interfaceName}" else "Выключен",
        onNavigateBack = onNavigateBack,
        bottomPadding = 40.dp,
    ) {
        state.message?.let { msg ->
            item { StatusFeedbackCard(msg, onDismiss = viewModel::clearMessage) }
        }

        item {
            OneUiSectionHeader("Конфигурация DHCP")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiSwitchRow(
                    title = "Включить DHCP-сервер",
                    checked = enabled,
                    activeColor = colors.adGuardGreen,
                    onCheckedChange = { enabled = it },
                )
                if (state.dhcpInterfaces.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Сетевой интерфейс", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.dhcpInterfaces.keys.toList()) { name ->
                            OneUiFilterChip(
                                label = name,
                                selected = iface == name,
                                onClick = { iface = name },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(value = gateway, onValueChange = { gateway = it }, label = "IP шлюза", modifier = Modifier.weight(1f))
                    OneUiTextField(value = subnet, onValueChange = { subnet = it }, label = "Маска подсети", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(value = rangeStart, onValueChange = { rangeStart = it }, label = "Начало диапазона", modifier = Modifier.weight(1f))
                    OneUiTextField(value = rangeEnd, onValueChange = { rangeEnd = it }, label = "Конец диапазона", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = leaseDuration,
                    onValueChange = { leaseDuration = it.filter(Char::isDigit) },
                    label = "Время аренды (секунды)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = v6Start,
                    onValueChange = { v6Start = it },
                    label = "IPv6 начало диапазона (опционально)",
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiSecondaryButton(
                        text = "Проверить DHCP",
                        onClick = { if (iface.isNotBlank()) viewModel.checkActiveDhcp(iface) },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiPrimaryButton(
                        text = "Сохранить",
                        onClick = {
                            viewModel.saveDhcpConfig(
                                DhcpSetConfigRequestDto(
                                    enabled = enabled,
                                    interfaceName = iface,
                                    v4 = DhcpV4ConfigDto(
                                        gatewayIp = gateway.trim(),
                                        subnetMask = subnet.trim(),
                                        rangeStart = rangeStart.trim(),
                                        rangeEnd = rangeEnd.trim(),
                                        leaseDuration = leaseDuration.toLongOrNull() ?: 86400L,
                                    ),
                                    v6 = DhcpV6ConfigDto(
                                        rangeStart = v6Start.trim(),
                                        leaseDuration = leaseDuration.toLongOrNull() ?: 86400L,
                                    ),
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                state.dhcpCheckResult?.let { chk ->
                    Spacer(Modifier.height(10.dp))
                    Text(chk, style = MaterialTheme.typography.bodySmall, color = colors.accent)
                }
            }
        }

        // Static Leases
        item {
            OneUiSectionHeader(
                title = "Статические аренды (${dhcp.staticLeases.size})",
                actionLabel = "Добавить",
                onActionClick = { showAddLeaseDialog = true },
            )
            OneUiGroupCard {
                if (dhcp.staticLeases.isEmpty()) {
                    OneUiListRow(title = "Нет статических аренд", subtitle = "Нажмите «Добавить» чтобы закрепить IP за MAC-адресом")
                } else {
                    dhcp.staticLeases.forEachIndexed { idx, lease ->
                        OneUiListRow(
                            title = lease.hostname.ifBlank { lease.ip },
                            subtitle = "${lease.ip}  •  ${lease.mac}",
                            trailing = {
                                IconButton(onClick = { viewModel.removeStaticLease(lease) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = colors.danger)
                                }
                            },
                        )
                        if (idx < dhcp.staticLeases.lastIndex) OneUiDivider()
                    }
                }
            }
        }

        // Dynamic Leases
        item {
            OneUiSectionHeader(
                title = "Активные аренды (${dhcp.leases.size})",
                actionLabel = "Сбросить",
                onActionClick = { viewModel.resetDhcpLeases() },
            )
            OneUiGroupCard {
                if (dhcp.leases.isEmpty()) {
                    OneUiListRow(title = "Нет активных аренд", subtitle = "Выданные устройства появятся здесь")
                } else {
                    dhcp.leases.forEachIndexed { idx, lease ->
                        OneUiListRow(
                            title = lease.hostname.ifBlank { lease.ip },
                            subtitle = "${lease.ip}  •  ${lease.mac}",
                            trailing = {
                                IconButton(onClick = {
                                    viewModel.addStaticLease(
                                        DhcpStaticLeaseDto(lease.mac, lease.ip, lease.hostname.ifBlank { lease.ip })
                                    )
                                }) {
                                    Icon(Icons.Rounded.PinDrop, contentDescription = "Сделать статической", tint = colors.accent)
                                }
                            },
                        )
                        if (idx < dhcp.leases.lastIndex) OneUiDivider()
                    }
                }
            }
        }

        item {
            OneUiSecondaryButton(
                text = "Сбросить всю конфигурацию DHCP",
                onClick = { viewModel.resetDhcpAll() },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showAddLeaseDialog) {
        var mac by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("") }
        var host by remember { mutableStateOf("") }
        OneUiBottomDialog(
            onDismiss = { showAddLeaseDialog = false },
            title = "Новая статическая аренда",
            confirmText = "Добавить",
            confirmEnabled = mac.isNotBlank() && ip.isNotBlank(),
            onConfirm = {
                viewModel.addStaticLease(DhcpStaticLeaseDto(mac.trim(), ip.trim(), host.trim()))
                showAddLeaseDialog = false
            },
        ) {
            OneUiTextField(value = mac, onValueChange = { mac = it }, label = "MAC-адрес", placeholder = "AA:BB:CC:DD:EE:FF")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = ip, onValueChange = { ip = it }, label = "IPv4-адрес", placeholder = "192.168.1.50")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = host, onValueChange = { host = it }, label = "Имя хоста", placeholder = "My-Server")
        }
    }
}

// ===================== 4. TLS / ENCRYPTION SETTINGS =====================

@Composable
fun TlsSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    LaunchedEffect(Unit) { viewModel.loadTls() }
    val tls = state.tlsConfig

    var enabled by remember(tls) { mutableStateOf(tls.enabled) }
    var serverName by remember(tls) { mutableStateOf(tls.serverName) }
    var forceHttps by remember(tls) { mutableStateOf(tls.forceHttps) }
    var portHttps by remember(tls) { mutableStateOf(tls.portHttps.toString()) }
    var portDot by remember(tls) { mutableStateOf(tls.portDnsOverTls.toString()) }
    var portDoq by remember(tls) { mutableStateOf(tls.portDnsOverQuic.toString()) }
    var certPath by remember(tls) { mutableStateOf(tls.certificatePath) }
    var keyPath by remember(tls) { mutableStateOf(tls.privateKeyPath) }
    var certChain by remember(tls) { mutableStateOf(tls.certificateChain) }
    var privKey by remember(tls) { mutableStateOf(tls.privateKey) }

    fun buildPayload() = tls.copy(
        enabled = enabled,
        serverName = serverName.trim(),
        forceHttps = forceHttps,
        portHttps = portHttps.toIntOrNull() ?: 443,
        portDnsOverTls = portDot.toIntOrNull() ?: 853,
        portDnsOverQuic = portDoq.toIntOrNull() ?: 853,
        certificatePath = certPath.trim(),
        privateKeyPath = keyPath.trim(),
        certificateChain = certChain,
        privateKey = privKey,
    )

    OneUiCollapsingScaffold(
        title = "Шифрование (TLS)",
        subtitle = "HTTPS, DNS-over-HTTPS, DoT, DoQ",
        onNavigateBack = onNavigateBack,
        bottomPadding = 40.dp,
    ) {
        state.message?.let { msg ->
            item { StatusFeedbackCard(msg, onDismiss = viewModel::clearMessage) }
        }

        item {
            OneUiSectionHeader("Основные параметры")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiSwitchRow(
                    title = "Включить шифрование (DoH / DoT / DoQ)",
                    checked = enabled,
                    activeColor = colors.adGuardGreen,
                    onCheckedChange = { enabled = it },
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Принудительный редирект на HTTPS",
                    checked = forceHttps,
                    onCheckedChange = { forceHttps = it },
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(value = serverName, onValueChange = { serverName = it }, label = "Доменное имя сервера", placeholder = "dns.example.com")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(value = portHttps, onValueChange = { portHttps = it.filter(Char::isDigit) }, label = "HTTPS/DoH", modifier = Modifier.weight(1f))
                    OneUiTextField(value = portDot, onValueChange = { portDot = it.filter(Char::isDigit) }, label = "DoT", modifier = Modifier.weight(1f))
                    OneUiTextField(value = portDoq, onValueChange = { portDoq = it.filter(Char::isDigit) }, label = "DoQ", modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            OneUiSectionHeader("Сертификат и приватный ключ")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                OneUiTextField(value = certPath, onValueChange = { certPath = it }, label = "Путь к файлу сертификата", placeholder = "/etc/letsencrypt/live/.../fullchain.pem")
                Spacer(Modifier.height(10.dp))
                OneUiTextField(value = keyPath, onValueChange = { keyPath = it }, label = "Путь к файлу приватного ключа", placeholder = "/etc/letsencrypt/live/.../privkey.pem")
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = certChain,
                    onValueChange = { certChain = it },
                    label = "Или вставьте PEM-цепочку сертификатов",
                    singleLine = false,
                    minLines = 3,
                )
                Spacer(Modifier.height(10.dp))
                OneUiTextField(
                    value = privKey,
                    onValueChange = { privKey = it },
                    label = "Или вставьте PEM приватного ключа",
                    singleLine = false,
                    minLines = 3,
                )

                val valInfo = state.tlsValidation ?: tls
                if (valInfo.subject.isNotBlank() || valInfo.warningValidation.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    OneUiGroupCard(
                        containerColor = if (valInfo.validPair) colors.adGuardGreenContainer else colors.warningContainer,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = if (valInfo.validPair) "Сертификат и ключ валидны" else "Проверьте сертификат",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (valInfo.validPair) colors.adGuardGreen else colors.warning,
                        )
                        if (valInfo.subject.isNotBlank()) {
                            Text("Subject: ${valInfo.subject}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                        if (valInfo.issuer.isNotBlank()) {
                            Text("Issuer: ${valInfo.issuer}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        if (valInfo.notAfter.isNotBlank()) {
                            Text("Действует до: ${valInfo.notAfter}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        if (valInfo.warningValidation.isNotBlank()) {
                            Text(valInfo.warningValidation, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiSecondaryButton(
                        text = "Проверить",
                        onClick = { viewModel.validateTls(buildPayload()) },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiPrimaryButton(
                        text = "Сохранить TLS",
                        onClick = { viewModel.saveTls(buildPayload()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusFeedbackCard(message: String, onDismiss: () -> Unit) {
    val colors = OneUiTheme.colors
    OneUiGroupCard(
        containerColor = colors.accentContainer,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text(
                text = "ОК",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onDismiss).padding(4.dp),
            )
        }
    }
}
