package com.infer.adguardhome.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.ui.oneui.*
import com.infer.adguardhome.ui.updater.AppUpdateBannerCard
import com.infer.adguardhome.ui.updater.AppUpdateBottomSheet
import com.infer.adguardhome.ui.updater.AppUpdateViewModel

@Composable
fun DashboardScreen(
    onOpenServers: () -> Unit,
    onOpenQueryLogWithSearch: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        updateViewModel.autoCheckIfEnabled()
    }

    var selectedTopTab by remember { mutableIntStateOf(0) }
    var showPauseDialog by remember { mutableStateOf(false) }

    val serverName = state.activeServer?.name ?: "AdGuard Home"
    val bundle = state.bundle
    val status = bundle?.status
    val stats = bundle?.stats

    val subtitleText = when {
        status == null -> state.activeServer?.displayAddress() ?: "Подключение..."
        status.protectionEnabled -> "Защита активна  •  ${status.version}"
        status.protectionDisabledDuration > 0 -> "Защита на паузе  •  ${status.version}"
        else -> "Защита отключена  •  ${status.version}"
    }

    OneUiCollapsingScaffold(
        title = "AdGuard Home",
        subtitle = subtitleText,
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh(recheckVersion = true) },
        headerBadge = {
            Row(
                modifier = Modifier
                    .clip(OneUiPillShape)
                    .background(colors.card)
                    .clickable(onClick = onOpenServers)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                state.error != null -> colors.danger
                                status?.protectionEnabled == true -> colors.adGuardGreen
                                status != null -> colors.warning
                                else -> colors.textTertiary
                            }
                        )
                )
                Text(
                    text = serverName,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                )
                if (state.activeServer?.isDemo == true) {
                    Text(
                        text = "DEMO",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.purple,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Сменить сервер",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        actions = {
            IconButton(onClick = onOpenServers) {
                Icon(Icons.Rounded.Dns, contentDescription = "Серверы", tint = colors.textPrimary)
            }
            IconButton(onClick = { viewModel.refresh(recheckVersion = true) }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = colors.textPrimary)
            }
        },
    ) {
        if (state.error != null) {
            item {
                OneUiErrorBanner(
                    message = state.error ?: "Ошибка сети",
                    onRetry = { viewModel.refresh() },
                )
            }
        }

        updateState.availableUpdate?.let { appUpdate ->
            item(key = "app_update_banner") {
                AppUpdateBannerCard(
                    update = appUpdate,
                    onClick = { updateViewModel.openSheet() },
                )
            }
        }

        if (state.isLoading && bundle == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }
        }

        if (bundle != null && status != null && stats != null) {
            // Update banner if a newer AdGuard Home version is available
            val newVer = bundle.versionInfo?.newVersion
            if (!newVer.isNullOrBlank() && newVer != status.version) {
                item {
                    OneUiGroupCard(
                        containerColor = colors.accentContainer,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Доступна версия $newVer",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = bundle.versionInfo.announcement ?: "Нажмите для обновления сервера",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (bundle.versionInfo.canAutoUpdate) {
                                Spacer(Modifier.width(8.dp))
                                OneUiPrimaryButton(
                                    text = "Обновить",
                                    loading = state.isUpdatingServer,
                                    onClick = { viewModel.triggerServerUpdate() },
                                    modifier = Modifier.height(38.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Master Protection Hero Card
            item {
                val isProtected = status.protectionEnabled
                val heroAccent = when {
                    isProtected -> colors.adGuardGreen
                    status.protectionDisabledDuration > 0 -> colors.warning
                    else -> colors.danger
                }
                val heroBg = when {
                    isProtected -> colors.adGuardGreenContainer
                    status.protectionDisabledDuration > 0 -> colors.warningContainer
                    else -> colors.dangerContainer
                }

                OneUiGroupCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(heroBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = heroAccent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isProtected -> "Защита DNS включена"
                                    status.protectionDisabledDuration > 0 -> "Защита на паузе"
                                    else -> "Защита отключена"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = status.dnsAddresses.firstOrNull()?.let { "$it:${status.dnsPort}" }
                                    ?: "Порт DNS: ${status.dnsPort}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        OneUiSwitch(
                            checked = isProtected,
                            onCheckedChange = { enabled -> viewModel.setProtection(enabled) },
                            activeColor = colors.adGuardGreen,
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Quick Pause Pills (One UI reachability strip)
                    val pausePresets = listOf(
                        "30 сек" to 30_000L,
                        "1 мин" to 60_000L,
                        "10 мин" to 600_000L,
                        "1 час" to 3_600_000L,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            OneUiStatusPill(
                                text = "Пауза:",
                                color = colors.textSecondary,
                                containerColor = Color.Transparent,
                                icon = Icons.Rounded.PauseCircleOutline,
                            )
                        }
                        items(pausePresets) { (label, ms) ->
                            OneUiFilterChip(
                                label = label,
                                selected = !isProtected && status.protectionDisabledDuration == ms,
                                selectedColor = colors.warning,
                                onClick = { viewModel.setProtection(enabled = false, durationMs = ms) },
                            )
                        }
                        item {
                            OneUiFilterChip(
                                label = "Ещё...",
                                selected = false,
                                onClick = { showPauseDialog = true },
                            )
                        }
                    }
                }
            }

            // KPI Summary Grid + Blocked Ratio Donut
            item {
                val total = stats.numDnsQueries
                val blocked = stats.numBlockedFiltering
                val blockedPct = if (total > 0) (blocked * 100.0 / total) else 0.0
                val avgMs = stats.avgProcessingTime * 1000.0

                OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OneUiDonutRatio(
                            ratio = (blockedPct / 100.0).toFloat(),
                            accentColor = colors.danger,
                            centerTitle = String.format("%.1f%%", blockedPct),
                            centerSubtitle = "Блок",
                            size = 92.dp,
                        )
                        Spacer(Modifier.width(18.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMiniTile(
                                    label = "DNS-запросы",
                                    value = formatCompactCount(total),
                                    color = colors.accent,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiMiniTile(
                                    label = "Заблокировано",
                                    value = formatCompactCount(blocked),
                                    color = colors.danger,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMiniTile(
                                    label = "Угрозы / 18+",
                                    value = "${stats.numReplacedSafeBrowsing} / ${stats.numReplacedParental}",
                                    color = colors.warning,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiMiniTile(
                                    label = "Отклик",
                                    value = String.format("%.1f мс", avgMs),
                                    color = colors.adGuardGreen,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Time-Series Chart
            item {
                OneUiSectionHeader("Статистика запросов")
                OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                    OneUiAreaLineChart(
                        series = listOf(
                            ChartSeries("Запросы", stats.dnsQueries, colors.accent),
                            ChartSeries("Блокировки", stats.blockedFiltering, colors.danger),
                        ),
                        unitLabel = if (stats.timeUnits == "days") "д" else "ч",
                    )
                }
            }

            // Quick Protection Modules
            item {
                OneUiSectionHeader("Модули защиты")
                OneUiGroupCard {
                    OneUiSwitchRow(
                        title = "DNS-фильтрация",
                        subtitle = "${bundle.filtering.filters.count { it.enabled }} активных списков",
                        icon = Icons.Rounded.FilterAlt,
                        iconTint = colors.accent,
                        checked = bundle.filtering.enabled,
                        onCheckedChange = viewModel::toggleFiltering,
                    )
                    OneUiDivider(startIndent = 72.dp)
                    OneUiSwitchRow(
                        title = "Безопасный просмотр",
                        subtitle = "Блокировка вредоносных и фишинговых сайтов",
                        icon = Icons.Rounded.Security,
                        iconTint = colors.adGuardGreen,
                        activeColor = colors.adGuardGreen,
                        checked = bundle.safeBrowsingEnabled,
                        onCheckedChange = viewModel::toggleSafeBrowsing,
                    )
                    OneUiDivider(startIndent = 72.dp)
                    OneUiSwitchRow(
                        title = "Родительский контроль",
                        subtitle = "Блокировка сайтов с контентом 18+",
                        icon = Icons.Rounded.FamilyRestroom,
                        iconTint = colors.purple,
                        activeColor = colors.purple,
                        checked = bundle.parentalEnabled,
                        onCheckedChange = viewModel::toggleParental,
                    )
                    OneUiDivider(startIndent = 72.dp)
                    OneUiSwitchRow(
                        title = "Безопасный поиск",
                        subtitle = "Фильтрация выдачи Google, Yandex, YouTube и др.",
                        icon = Icons.Rounded.Search,
                        iconTint = colors.warning,
                        activeColor = colors.warning,
                        checked = bundle.safeSearch.enabled,
                        onCheckedChange = viewModel::toggleSafeSearch,
                    )
                }
            }

            // Top Lists Card
            item {
                OneUiSectionHeader("Топ активности")
                OneUiSegmentedControl(
                    options = listOf("Запросы", "Блоки", "Клиенты", "Апстримы"),
                    selectedIndex = selectedTopTab,
                    onSelect = { selectedTopTab = it },
                )
                Spacer(Modifier.height(10.dp))

                AnimatedContent(
                    targetState = selectedTopTab,
                    transitionSpec = {
                        val dir = if (targetState >= initialState) 1 else -1
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.14f * dir).toInt() } +
                            fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (-it * 0.10f * dir).toInt() } +
                                fadeOut(tween(150)))
                    },
                    label = "topActivityTab",
                ) { tabIdx ->
                    val rows: List<Pair<String, Long>> = when (tabIdx) {
                        0 -> stats.topQueriedDomains.mapNotNull { it.entries.firstOrNull()?.toPair() }
                        1 -> stats.topBlockedDomains.mapNotNull { it.entries.firstOrNull()?.toPair() }
                        2 -> stats.topClients.mapNotNull { it.entries.firstOrNull()?.toPair() }
                        else -> stats.topUpstreamsResponses.mapNotNull { it.entries.firstOrNull()?.toPair() }
                    }
                    val barColor = when (tabIdx) {
                        0 -> colors.accent
                        1 -> colors.danger
                        2 -> colors.adGuardGreen
                        else -> colors.purple
                    }
                    val maxVal = (rows.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)

                    OneUiGroupCard {
                        if (rows.isEmpty()) {
                            OneUiEmptyState(
                                icon = if (tabIdx == 1) Icons.Rounded.Block else Icons.Rounded.Speed,
                                title = "Пока пусто",
                                subtitle = "Статистика появится после первых DNS-запросов",
                            )
                        } else {
                            rows.take(8).forEachIndexed { idx, (name, count) ->
                                OneUiHorizontalBarItem(
                                    label = name,
                                    valueText = formatCompactCount(count),
                                    fraction = count.toFloat() / maxVal.toFloat(),
                                    barColor = barColor,
                                    onClick = if (tabIdx != 3) {
                                        { onOpenQueryLogWithSearch(name) }
                                    } else null,
                                )
                                if (idx < rows.take(8).lastIndex) OneUiDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPauseDialog) {
        var customMinutes by remember { mutableStateOf("15") }
        OneUiBottomDialog(
            onDismiss = { showPauseDialog = false },
            title = "Приостановить защиту",
            subtitle = "Укажите длительность паузы в минутах (0 — отключить бессрочно)",
            confirmText = "Применить",
            onConfirm = {
                val mins = customMinutes.toLongOrNull() ?: 0L
                viewModel.setProtection(enabled = false, durationMs = if (mins > 0) mins * 60_000L else null)
                showPauseDialog = false
            },
        ) {
            OneUiTextField(
                value = customMinutes,
                onValueChange = { customMinutes = it.filter(Char::isDigit) },
                label = "Минуты",
                placeholder = "15",
            )
        }
    }

    if (updateState.showSheet) {
        AppUpdateBottomSheet(
            state = updateState,
            onDismiss = { updateViewModel.dismissSheet() },
            onDownloadAndInstall = { updateViewModel.startDownloadAndInstall(context) },
        )
    }
}

@Composable
private fun KpiMiniTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = OneUiTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
