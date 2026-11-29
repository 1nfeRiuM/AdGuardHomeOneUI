package com.infer.adguardhome.ui.filters

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.core.model.AdGuardFormatters
import com.infer.adguardhome.core.model.ParsedUserRule
import com.infer.adguardhome.core.model.RuleCategoryGroup
import com.infer.adguardhome.core.model.UserRuleKind
import com.infer.adguardhome.core.model.UserRulesParser
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.ui.oneui.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersScreen(
    viewModel: FiltersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors

    var selectedTab by remember { mutableIntStateOf(0) } // 0 Lists, 1 Services, 2 Rewrites, 3 Rules
    var listTypeTab by remember { mutableIntStateOf(0) } // 0 Blocklists, 1 Allowlists
    var serviceSearch by remember { mutableStateOf("") }
    var hostToCheck by remember { mutableStateOf("") }

    // User Rules UI state
    var rulesRawMode by remember { mutableStateOf(false) }
    var ruleSearch by remember { mutableStateOf("") }
    var ruleKindFilter by remember { mutableStateOf("all") } // all, rewrite, block, allow, off
    var collapsedCategories by remember { mutableStateOf(setOf<String>()) }
    var showAddRuleSheet by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<ParsedUserRule?>(null) }

    var showAddListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<FilterListDto?>(null) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showRewriteDialog by remember { mutableStateOf(false) }
    var editingRewrite by remember { mutableStateOf<RewriteEntryDto?>(null) }

    val totalRules = state.filtering.filters.filter { it.enabled }.sumOf { it.rulesCount }
    val blockedServicesCount = state.blockedServicesConfig.ids.size
    val filteredServices = remember(state.allServices, serviceSearch) {
        state.allServices.filter {
            serviceSearch.isBlank() ||
                it.name.contains(serviceSearch, ignoreCase = true) ||
                it.id.contains(serviceSearch, ignoreCase = true)
        }
    }
    val blockedServiceIds = remember(state.blockedServicesConfig.ids) {
        state.blockedServicesConfig.ids.toSet()
    }
    val filteredRuleGroups = remember(state.ruleGroups, ruleSearch, ruleKindFilter) {
        val q = ruleSearch.trim().lowercase()
        state.ruleGroups.mapNotNull { group ->
            val matching = group.rules.filter { rule ->
                val matchesKind = when (ruleKindFilter) {
                    "rewrite" -> rule.kind == UserRuleKind.REWRITE
                    "block" -> rule.kind == UserRuleKind.BLOCK
                    "allow" -> rule.kind == UserRuleKind.ALLOW
                    "off" -> !rule.enabled
                    else -> true
                }
                val matchesQuery = q.isEmpty() ||
                    rule.domain.lowercase().contains(q) ||
                    rule.rawRule.lowercase().contains(q) ||
                    (rule.rewriteTarget?.lowercase()?.contains(q) == true) ||
                    (rule.note?.lowercase()?.contains(q) == true) ||
                    group.name.lowercase().contains(q)
                matchesKind && matchesQuery
            }
            if (matching.isNotEmpty()) group.copy(rules = matching) else null
        }
    }

    OneUiCollapsingScaffold(
        title = "Фильтры",
        subtitle = "${formatCompactCount(totalRules)} правил  •  $blockedServicesCount сервисов  •  ${state.rewrites.size} перезаписей",
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refreshAll() },
        actions = {
            when (selectedTab) {
                0 -> {
                    IconButton(onClick = {
                        editingList = null
                        showAddListDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить список", tint = colors.accent)
                    }
                    IconButton(onClick = { showPresetsSheet = true }) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Каталог списков", tint = colors.textPrimary)
                    }
                    IconButton(onClick = { viewModel.forceRefreshLists(whitelist = listTypeTab == 1) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить списки", tint = colors.textPrimary)
                    }
                }
                1 -> {
                    IconButton(onClick = { showScheduleSheet = true }) {
                        Icon(Icons.Rounded.Schedule, contentDescription = "Расписание", tint = colors.accent)
                    }
                }
                2 -> {
                    IconButton(onClick = {
                        editingRewrite = null
                        showRewriteDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить перезапись", tint = colors.accent)
                    }
                }
                3 -> {
                    IconButton(onClick = { showAddRuleSheet = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить правило", tint = colors.accent)
                    }
                    IconButton(onClick = { viewModel.autoSortUserRules() }) {
                        Icon(Icons.Rounded.SortByAlpha, contentDescription = "Автосортировка", tint = colors.textPrimary)
                    }
                    IconButton(onClick = { rulesRawMode = !rulesRawMode }) {
                        Icon(
                            imageVector = if (rulesRawMode) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.Code,
                            contentDescription = "Переключить режим",
                            tint = colors.textPrimary,
                        )
                    }
                }
            }
        },
        pinnedSubHeader = {
            OneUiSegmentedControl(
                options = listOf("Списки", "Сервисы", "DNS", "Правила"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )
        },
        animatedTabKey = selectedTab,
        tabContent = { activeTab ->
            state.message?.let { msg ->
                item {
                    OneUiGroupCard(
                        containerColor = colors.accentContainer,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(msg, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = "ОК",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.accent,
                                modifier = Modifier.clickable { viewModel.clearMessage() }.padding(4.dp),
                            )
                        }
                    }
                }
            }

            when (activeTab) {
            // ================= 0: BLOCKLISTS & ALLOWLISTS =================
            0 -> {
                item(key = "list_type_toggle") {
                    OneUiSegmentedControl(
                        options = listOf(
                            "Чёрные (${state.filtering.filters.size})",
                            "Белые (${state.filtering.whitelistFilters.size})",
                        ),
                        selectedIndex = listTypeTab,
                        onSelect = { listTypeTab = it },
                    )
                    Spacer(Modifier.height(8.dp))
                }

                item(key = "filter_lists_animated") {
                    AnimatedContent(
                        targetState = listTypeTab,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.16f * dir).toInt() } +
                                fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { (-it * 0.12f * dir).toInt() } +
                                    fadeOut(tween(140)))
                        },
                        label = "blockAllowListsTransition",
                    ) { tabIdx ->
                        val lists = if (tabIdx == 0) state.filtering.filters else state.filtering.whitelistFilters
                        val isWhitelist = tabIdx == 1
                        Column {
                            OneUiSectionHeader(
                                title = if (isWhitelist) "Списки исключений" else "Списки блокировок",
                                actionLabel = "Каталог",
                                onActionClick = { showPresetsSheet = true },
                            )
                            OneUiGroupCard {
                                if (lists.isEmpty()) {
                                    OneUiEmptyState(
                                        icon = Icons.Rounded.FilterList,
                                        title = "Списков нет",
                                        subtitle = "Добавьте URL-список вручную или выберите из каталога популярных фильтров.",
                                        actionLabel = "Открыть каталог",
                                        onAction = { showPresetsSheet = true },
                                    )
                                } else {
                                    lists.forEachIndexed { idx, filter ->
                                        OneUiListRow(
                                            title = filter.name.ifBlank { filter.url },
                                            subtitle = "${formatCompactCount(filter.rulesCount)} правил  •  ${filter.url.removePrefix("https://").take(42)}",
                                            onClick = {
                                                editingList = filter
                                                showAddListDialog = true
                                            },
                                            trailing = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(onClick = { viewModel.removeFilterList(filter.url, isWhitelist) }) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = colors.danger)
                                                    }
                                                    OneUiSwitch(
                                                        checked = filter.enabled,
                                                        onCheckedChange = { checked ->
                                                            viewModel.toggleFilterList(filter, checked, isWhitelist)
                                                        },
                                                        activeColor = if (isWhitelist) colors.adGuardGreen else colors.accent,
                                                    )
                                                }
                                            },
                                        )
                                        if (idx < lists.lastIndex) OneUiDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ================= 1: BLOCKED SERVICES =================
            1 -> {
                item {
                    OneUiSearchBar(
                        query = serviceSearch,
                        onQueryChange = { serviceSearch = it },
                        placeholder = "Поиск сервиса (YouTube, TikTok, Steam...)",
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OneUiFilterChip(
                            label = "Расписание паузы",
                            selected = hasActiveSchedule(state.blockedServicesConfig.schedule),
                            selectedColor = colors.purple,
                            onClick = { showScheduleSheet = true },
                        )
                        OneUiFilterChip(
                            label = "Снять все",
                            selected = false,
                            onClick = { viewModel.setAllServicesBlocked(false) },
                        )
                    }
                }

                item {
                    OneUiSectionHeader("Сервисы (${blockedServiceIds.size} заблокировано)")
                }
                if (filteredServices.isEmpty()) {
                    item {
                        OneUiGroupCard {
                            OneUiEmptyState(
                                icon = Icons.Rounded.Apps,
                                title = "Сервисы не найдены",
                                subtitle = "Попробуйте другой запрос",
                            )
                        }
                    }
                } else {
                    oneUiGroupedItems(
                        items = filteredServices,
                        key = { _, svc -> svc.id },
                        contentType = "blocked_service_row",
                    ) { _, svc ->
                        val isBlocked = svc.id in blockedServiceIds
                        OneUiSwitchRow(
                            title = svc.name,
                            subtitle = svc.groupId.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            checked = isBlocked,
                            activeColor = colors.danger,
                            onCheckedChange = { viewModel.toggleService(svc.id, it) },
                        )
                    }
                }
            }

            // ================= 2: DNS REWRITES =================
            2 -> {
                item {
                    OneUiSectionHeader("DNS-перезаписи (${state.rewrites.size})")
                }
                if (state.rewrites.isEmpty()) {
                    item {
                        OneUiGroupCard {
                            OneUiEmptyState(
                                icon = Icons.Rounded.SwapHoriz,
                                title = "Нет DNS-перезаписей",
                                subtitle = "Перенаправляйте локальные домены (например home.lan) на нужные IP-адреса.",
                                actionLabel = "Добавить перезапись",
                                onAction = {
                                    editingRewrite = null
                                    showRewriteDialog = true
                                },
                            )
                        }
                    }
                } else {
                    oneUiGroupedItems(
                        items = state.rewrites,
                        key = { idx, e -> "${e.domain}_${e.answer}_$idx" },
                        contentType = "rewrite_row",
                        dividerStartIndent = 72.dp,
                    ) { _, entry ->
                        OneUiListRow(
                            title = entry.domain,
                            subtitle = "→  ${entry.answer}",
                            icon = Icons.Rounded.SwapHoriz,
                            iconTint = colors.purple,
                            onClick = {
                                editingRewrite = entry
                                showRewriteDialog = true
                            },
                            trailing = {
                                Row {
                                    IconButton(onClick = {
                                        editingRewrite = entry
                                        showRewriteDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Изменить", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { viewModel.deleteRewrite(entry) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = colors.danger)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // ================= 3: CUSTOM RULES (STRUCTURED LIST + CHECK HOST) =================
            3 -> {
                // Host Checker with rich Russian status description
                item(key = "check_host_card") {
                    OneUiSectionHeader("Проверка домена")
                    OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                        OneUiTextField(
                            value = hostToCheck,
                            onValueChange = { hostToCheck = it },
                            label = "Домен для диагностики",
                            placeholder = "gemini.google.com",
                        )
                        Spacer(Modifier.height(12.dp))
                        OneUiPrimaryButton(
                            text = "Проверить фильтрацию",
                            loading = state.isCheckingHost,
                            enabled = hostToCheck.isNotBlank(),
                            onClick = { viewModel.checkHost(hostToCheck) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        state.checkHostResult?.let { res ->
                            Spacer(Modifier.height(12.dp))
                            val statusColor = AdGuardFormatters.reasonColor(res.reason, colors)
                            val matchedRules = buildList {
                                res.rule?.takeIf { it.isNotBlank() }?.let { add(it) }
                                res.rules.map { it.text }.filter { it.isNotBlank() }.forEach { if (it !in this) add(it) }
                            }
                            OneUiGroupCard(
                                containerColor = statusColor.copy(alpha = 0.14f),
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Text(
                                    text = AdGuardFormatters.humanReason(res.reason, res.serviceName),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (matchedRules.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Правило: ${matchedRules.joinToString("\n")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                    )
                                }
                                if (!res.cname.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("CNAME: ${res.cname}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (res.ipAddrs.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("IP: ${res.ipAddrs.joinToString()}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }

                if (rulesRawMode) {
                    // RAW text mode for power edits
                    item(key = "raw_rules_editor") {
                        OneUiSectionHeader(
                            title = "Редактор текста (RAW)",
                            actionLabel = "К списку",
                            onActionClick = { rulesRawMode = false },
                        )
                        OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                            OneUiTextField(
                                value = state.userRulesText,
                                onValueChange = viewModel::updateRulesDraft,
                                label = "Правила (по одному на строку)",
                                placeholder = "||chatgpt.com^\$dnsrewrite=185.58.204.40",
                                singleLine = false,
                                minLines = 10,
                                maxLines = 22,
                            )
                            Spacer(Modifier.height(14.dp))
                            OneUiPrimaryButton(
                                text = "Сохранить правила",
                                onClick = { viewModel.saveRawUserRules() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    // Structured Category & Switch List Mode!
                    item(key = "rules_toolbar") {
                        OneUiSectionHeader(
                            title = "Пользовательские правила (${state.ruleGroups.sumOf { it.rules.size }})",
                            actionLabel = "Автосортировка",
                            onActionClick = { viewModel.autoSortUserRules() },
                        )
                        OneUiSearchBar(
                            query = ruleSearch,
                            onQueryChange = { ruleSearch = it },
                            placeholder = "Поиск по домену, категории или IP...",
                        )
                        Spacer(Modifier.height(8.dp))
                        val filterChips = listOf(
                            "all" to "Все",
                            "rewrite" to "Перезаписи",
                            "block" to "Блок",
                            "allow" to "Исключения",
                            "off" to "Выкл",
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 6.dp),
                        ) {
                            items(filterChips) { (code, label) ->
                                OneUiFilterChip(
                                    label = label,
                                    selected = ruleKindFilter == code,
                                    onClick = { ruleKindFilter = code },
                                )
                            }
                        }
                    }

                    if (filteredRuleGroups.isEmpty()) {
                        item(key = "rules_empty") {
                            OneUiGroupCard {
                                OneUiEmptyState(
                                    icon = Icons.Rounded.Code,
                                    title = "Правил не найдено",
                                    subtitle = "Добавьте правило перезаписи или блокировки кнопкой «+».",
                                    actionLabel = "Добавить правило",
                                    onAction = { showAddRuleSheet = true },
                                )
                            }
                        }
                    } else {
                        filteredRuleGroups.forEach { group ->
                            val isCollapsed = group.name in collapsedCategories
                            val enabledCount = group.rules.count { it.enabled }
                            val allEnabled = enabledCount == group.rules.size && group.rules.isNotEmpty()

                            item(key = "cat_hdr_${group.name}", contentType = "rule_cat_header") {
                                CategoryHeaderRow(
                                    group = group,
                                    enabledCount = enabledCount,
                                    allEnabled = allEnabled,
                                    isCollapsed = isCollapsed,
                                    onToggleCollapse = {
                                        collapsedCategories = if (isCollapsed) {
                                            collapsedCategories - group.name
                                        } else {
                                            collapsedCategories + group.name
                                        }
                                    },
                                    onToggleAll = { checked -> viewModel.toggleRuleCategory(group.name, checked) },
                                )
                            }

                            if (!isCollapsed) {
                                oneUiGroupedItems(
                                    items = group.rules,
                                    key = { _, rule -> rule.id },
                                    contentType = "user_rule_row",
                                    animatePlacement = true,
                                ) { _, rule ->
                                    UserRuleRow(
                                        rule = rule,
                                        onToggle = { checked -> viewModel.toggleUserRule(rule.id, checked) },
                                        onClick = { editingRule = rule },
                                        onDelete = { viewModel.deleteUserRule(rule.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        },
    )

    // ---- Add Rule Template Bottom Sheet (with Remembered Rewrite IPs!) ----
    if (showAddRuleSheet) {
        AddUserRuleSheet(
            existingCategories = state.ruleGroups.map { it.name },
            lastRewriteIp = state.lastRewriteTarget,
            recentRewriteIps = state.recentRewriteTargets,
            onDismiss = { showAddRuleSheet = false },
            onAddRewrite = { domains, ip, cat, note ->
                viewModel.addRewriteRules(domains, ip, cat, note)
                showAddRuleSheet = false
            },
            onAddCustom = { rawRule, cat, note ->
                viewModel.addCustomRule(rawRule, cat, note)
                showAddRuleSheet = false
            },
        )
    }

    // ---- Edit Single Rule Bottom Dialog ----
    editingRule?.let { rule ->
        var rawText by remember(rule) { mutableStateOf(rule.rawRule) }
        var category by remember(rule) { mutableStateOf(rule.category) }
        var note by remember(rule) { mutableStateOf(rule.note.orEmpty()) }
        OneUiBottomDialog(
            onDismiss = { editingRule = null },
            title = "Редактировать правило",
            confirmText = "Сохранить",
            confirmEnabled = rawText.isNotBlank(),
            onConfirm = {
                viewModel.editUserRule(rule.id, rawText, category, note)
                editingRule = null
            },
        ) {
            OneUiTextField(value = rawText, onValueChange = { rawText = it }, label = "Правило AdGuard")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = category, onValueChange = { category = it }, label = "Категория")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = note, onValueChange = { note = it }, label = "Подгруппа / заметка (опционально)")
        }
    }

    // ---- Add / Edit Filter List Dialog ----
    if (showAddListDialog) {
        val editing = editingList
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var url by remember(editing) { mutableStateOf(editing?.url.orEmpty()) }
        val isWhitelist = listTypeTab == 1
        OneUiBottomDialog(
            onDismiss = { showAddListDialog = false },
            title = if (editing == null) "Добавить список" else "Редактировать список",
            confirmText = "Сохранить",
            confirmEnabled = url.isNotBlank(),
            onConfirm = {
                if (editing == null) {
                    viewModel.addFilterList(name.ifBlank { url }, url, isWhitelist)
                } else {
                    viewModel.editFilterList(editing.url, name.ifBlank { url }, url, editing.enabled, isWhitelist)
                }
                showAddListDialog = false
            },
        ) {
            OneUiTextField(value = name, onValueChange = { name = it }, label = "Название", placeholder = "OISD Big")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = url, onValueChange = { url = it }, label = "URL списка", placeholder = "https://big.oisd.nl")
        }
    }

    // ---- Curated Presets Sheet ----
    if (showPresetsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPresetsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Популярные списки фильтров", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OneUiGroupCard(containerColor = colors.cardElevated) {
                    CuratedFilterPresets.forEachIndexed { idx, preset ->
                        OneUiListRow(
                            title = preset.name,
                            subtitle = preset.description + if (preset.whitelist) " (Белый список)" else "",
                            trailing = {
                                Text(
                                    text = "Добавить",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            onClick = {
                                viewModel.addFilterList(preset.name, preset.url, preset.whitelist)
                                showPresetsSheet = false
                            },
                        )
                        if (idx < CuratedFilterPresets.lastIndex) OneUiDivider()
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ---- Add / Edit DNS Rewrite Dialog (also remembers IP!) ----
    if (showRewriteDialog) {
        val editing = editingRewrite
        var domain by remember(editing) { mutableStateOf(editing?.domain.orEmpty()) }
        var answer by remember(editing) { mutableStateOf(editing?.answer ?: state.lastRewriteTarget) }
        OneUiBottomDialog(
            onDismiss = { showRewriteDialog = false },
            title = if (editing == null) "Новая DNS-перезапись" else "Редактировать перезапись",
            confirmText = "Сохранить",
            confirmEnabled = domain.isNotBlank() && answer.isNotBlank(),
            onConfirm = {
                if (editing == null) viewModel.addRewrite(domain, answer)
                else viewModel.updateRewrite(editing, domain, answer)
                showRewriteDialog = false
            },
        ) {
            OneUiTextField(value = domain, onValueChange = { domain = it }, label = "Домен или *.wildcard", placeholder = "home.lan")
            Spacer(Modifier.height(10.dp))
            OneUiTextField(value = answer, onValueChange = { answer = it }, label = "IP-адрес или CNAME", placeholder = "192.168.1.10")
            if (state.recentRewriteTargets.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.recentRewriteTargets) { ip ->
                        OneUiFilterChip(label = ip, selected = answer == ip, onClick = { answer = ip })
                    }
                }
            }
        }
    }

    // ---- Blocked Services Pause Schedule Sheet ----
    if (showScheduleSheet) {
        val cur = state.blockedServicesConfig.schedule
        var tz by remember(cur) { mutableStateOf(cur.timeZone.ifBlank { "Local" }) }
        var startHour by remember(cur) { mutableStateOf(((cur.mon?.start ?: (18 * 3_600_000L)) / 3_600_000L).toString()) }
        var endHour by remember(cur) { mutableStateOf(((cur.mon?.end ?: (21 * 3_600_000L)) / 3_600_000L).toString()) }
        var mon by remember(cur) { mutableStateOf(cur.mon != null) }
        var tue by remember(cur) { mutableStateOf(cur.tue != null) }
        var wed by remember(cur) { mutableStateOf(cur.wed != null) }
        var thu by remember(cur) { mutableStateOf(cur.thu != null) }
        var fri by remember(cur) { mutableStateOf(cur.fri != null) }
        var sat by remember(cur) { mutableStateOf(cur.sat != null) }
        var sun by remember(cur) { mutableStateOf(cur.sun != null) }

        ModalBottomSheet(
            onDismissRequest = { showScheduleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Расписание паузы блокировки", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(
                    "В указанные дни и часы выбранные сервисы будут временно разрешены.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                OneUiTextField(value = tz, onValueChange = { tz = it }, label = "Часовой пояс", placeholder = "Europe/Moscow")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = "С часа (0–23)",
                        modifier = Modifier.weight(1f),
                    )
                    OneUiTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = "До часа (1–24)",
                        modifier = Modifier.weight(1f),
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val days = listOf(
                        "Пн" to (mon to { v: Boolean -> mon = v }),
                        "Вт" to (tue to { v: Boolean -> tue = v }),
                        "Ср" to (wed to { v: Boolean -> wed = v }),
                        "Чт" to (thu to { v: Boolean -> thu = v }),
                        "Пт" to (fri to { v: Boolean -> fri = v }),
                        "Сб" to (sat to { v: Boolean -> sat = v }),
                        "Вс" to (sun to { v: Boolean -> sun = v }),
                    )
                    items(days) { (label, pair) ->
                        OneUiFilterChip(
                            label = label,
                            selected = pair.first,
                            onClick = { pair.second(!pair.first) },
                        )
                    }
                }
                OneUiPrimaryButton(
                    text = "Сохранить расписание",
                    onClick = {
                        val sMs = (startHour.toLongOrNull()?.coerceIn(0, 23) ?: 0L) * 3_600_000L
                        val eMs = (endHour.toLongOrNull()?.coerceIn(1, 24) ?: 24L) * 3_600_000L
                        val range = DayRangeDto(start = sMs, end = eMs.coerceAtLeast(sMs + 60_000L))
                        viewModel.updateBlockedServicesSchedule(
                            BlockedServicesScheduleDto(
                                timeZone = tz.ifBlank { "Local" },
                                mon = if (mon) range else null,
                                tue = if (tue) range else null,
                                wed = if (wed) range else null,
                                thu = if (thu) range else null,
                                fri = if (fri) range else null,
                                sat = if (sat) range else null,
                                sun = if (sun) range else null,
                            )
                        )
                        showScheduleSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun CategoryHeaderRow(
    group: RuleCategoryGroup,
    enabledCount: Int,
    allEnabled: Boolean,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onToggleAll: (Boolean) -> Unit,
) {
    val colors = OneUiTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (isCollapsed) -90f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "catChevronRot",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleCollapse)
            .padding(start = 10.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = group.name,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$enabledCount/${group.rules.size}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        OneUiSwitch(
            checked = allEnabled,
            onCheckedChange = onToggleAll,
            activeColor = colors.accent,
        )
    }
}

@Composable
private fun UserRuleRow(
    rule: ParsedUserRule,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = OneUiTheme.colors
    val badgeColor = when (rule.kind) {
        UserRuleKind.REWRITE -> colors.purple
        UserRuleKind.BLOCK -> colors.danger
        UserRuleKind.ALLOW -> colors.adGuardGreen
        UserRuleKind.CUSTOM -> colors.accent
    }
    val typeText = when (rule.kind) {
        UserRuleKind.REWRITE -> "→ ${rule.rewriteTarget.orEmpty()}"
        UserRuleKind.BLOCK -> "Блокировка"
        UserRuleKind.ALLOW -> "Исключение"
        UserRuleKind.CUSTOM -> "Правило"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = rule.domain,
                style = MaterialTheme.typography.titleMedium,
                color = if (rule.enabled) colors.textPrimary else colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = if (rule.enabled) 0.16f else 0.08f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = typeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rule.enabled) badgeColor else colors.textTertiary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                if (!rule.note.isNullOrBlank()) {
                    Text(
                        text = rule.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Удалить",
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        OneUiSwitch(
            checked = rule.enabled,
            onCheckedChange = onToggle,
            activeColor = badgeColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddUserRuleSheet(
    existingCategories: List<String>,
    lastRewriteIp: String,
    recentRewriteIps: List<String>,
    onDismiss: () -> Unit,
    onAddRewrite: (domains: String, ip: String, category: String?, note: String?) -> Unit,
    onAddCustom: (rawRule: String, category: String?, note: String?) -> Unit,
) {
    val colors = OneUiTheme.colors
    var mode by remember { mutableIntStateOf(0) } // 0 Перезапись, 1 Блок, 2 Исключение, 3 Своё
    var domainInput by remember { mutableStateOf("") }
    var targetIp by remember(lastRewriteIp) { mutableStateOf(lastRewriteIp) }
    var importantFlag by remember { mutableStateOf(false) }
    var customRaw by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") } // blank = auto
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Добавить правило", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)

            OneUiSegmentedControl(
                options = listOf("Перезапись", "Блок", "Исключ.", "Своё"),
                selectedIndex = mode,
                onSelect = { mode = it },
            )

            when (mode) {
                0 -> {
                    OneUiTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = "Домен (можно несколько через пробел или новую строку)",
                        placeholder = "gemini.google.com\nchatgpt.com",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 5,
                    )
                    OneUiTextField(
                        value = targetIp,
                        onValueChange = { targetIp = it },
                        label = "IP / хост назначения (запоминается)",
                        placeholder = "185.58.204.40",
                    )
                    if (recentRewriteIps.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentRewriteIps) { ip ->
                                OneUiFilterChip(
                                    label = ip,
                                    selected = targetIp.trim() == ip,
                                    selectedColor = colors.purple,
                                    onClick = { targetIp = ip },
                                )
                            }
                        }
                    }
                    val previewDomain = domainInput.lines().firstOrNull { it.isNotBlank() }
                        ?.let { UserRulesParser.cleanDomain(it) }
                        ?.ifBlank { "example.com" } ?: "example.com"
                    val previewIp = targetIp.trim().ifBlank { "185.58.204.40" }
                    OneUiGroupCard(containerColor = colors.cardElevated, contentPadding = PaddingValues(12.dp)) {
                        Text("Предпросмотр правила", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = UserRulesParser.buildRewriteRule(previewDomain, previewIp),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.purple,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                1 -> {
                    OneUiTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = "Домен для блокировки",
                        placeholder = "ads.example.com",
                    )
                    OneUiGroupCard(containerColor = colors.cardElevated) {
                        OneUiSwitchRow(
                            title = "Приоритетное (\$important)",
                            subtitle = "Перекрывает разрешающие исключения",
                            checked = importantFlag,
                            onCheckedChange = { importantFlag = it },
                        )
                    }
                }
                2 -> {
                    OneUiTextField(
                        value = domainInput,
                        onValueChange = { domainInput = it },
                        label = "Домен в исключения (@@||...^)",
                        placeholder = "api.github.com",
                    )
                }
                else -> {
                    OneUiTextField(
                        value = customRaw,
                        onValueChange = { customRaw = it },
                        label = "Синтаксис AdGuard Home",
                        placeholder = "||example.com^\$client='192.168.1.10'",
                    )
                }
            }

            // Category picker (Auto or existing or custom)
            Text("Категория", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OneUiFilterChip(
                        label = "Авто",
                        selected = selectedCategory.isBlank(),
                        onClick = { selectedCategory = "" },
                    )
                }
                items(existingCategories) { cat ->
                    OneUiFilterChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                    )
                }
            }
            OneUiTextField(
                value = selectedCategory,
                onValueChange = { selectedCategory = it },
                label = "Или введите новую категорию",
                placeholder = "Оставьте пустым для авто-категории",
            )
            OneUiTextField(
                value = note,
                onValueChange = { note = it },
                label = "Подгруппа / заметка (опционально)",
                placeholder = "Например, OpenAI & ChatGPT",
            )

            val canSave = when (mode) {
                0 -> domainInput.isNotBlank() && targetIp.isNotBlank()
                1, 2 -> domainInput.isNotBlank()
                else -> customRaw.isNotBlank()
            }
            OneUiPrimaryButton(
                text = "Добавить",
                enabled = canSave,
                onClick = {
                    val cat = selectedCategory.trim().ifBlank { null }
                    val n = note.trim().ifBlank { null }
                    when (mode) {
                        0 -> onAddRewrite(domainInput, targetIp, cat, n)
                        1 -> onAddCustom(UserRulesParser.buildBlockRule(domainInput, importantFlag), cat, n)
                        2 -> onAddCustom(UserRulesParser.buildAllowRule(domainInput), cat, n)
                        else -> onAddCustom(customRaw, cat, n)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(22.dp))
        }
    }
}

private fun hasActiveSchedule(s: BlockedServicesScheduleDto): Boolean =
    listOf(s.mon, s.tue, s.wed, s.thu, s.fri, s.sat, s.sun).any { it != null }
