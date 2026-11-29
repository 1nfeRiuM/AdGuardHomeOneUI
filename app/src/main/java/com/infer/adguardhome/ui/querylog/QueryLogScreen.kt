package com.infer.adguardhome.ui.querylog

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.core.model.AdGuardFormatters
import com.infer.adguardhome.data.api.QueryLogItemDto
import com.infer.adguardhome.ui.oneui.*

private val queryLogFilters = listOf(
    "all" to "Все",
    "blocked" to "Заблокировано",
    "filtered" to "Отфильтровано",
    "whitelisted" to "Исключения",
    "rewritten" to "Перезаписи",
    "blocked_safebrowsing" to "Угрозы",
    "blocked_parental" to "18+",
    "processed" to "Разрешено",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueryLogScreen(
    initialSearch: String = "",
    onClearInitialSearch: () -> Unit = {},
    viewModel: QueryLogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()

    var selectedEntry by remember { mutableStateOf<QueryLogItemDto?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var rewriteDomain by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSearch) {
        if (initialSearch.isNotBlank()) {
            viewModel.applyInitialSearch(initialSearch)
            onClearInitialSearch()
        }
    }

    // Automatic infinite scroll: preload next page smoothly when nearing the bottom
    LaunchedEffect(listState, state.hasMore, state.isLoadingMore, state.isLoading, state.items.size) {
        if (!state.hasMore || state.isLoadingMore || state.isLoading || state.items.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            total > 0 && lastVisible >= (total - 8).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                viewModel.loadMore()
            }
    }

    OneUiCollapsingScaffold(
        title = "Журнал запросов",
        subtitle = "${state.items.size} записей" + if (state.liveMode) "  •  LIVE" else "",
        listState = listState,
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        actions = {
            IconButton(onClick = { viewModel.toggleLiveMode() }) {
                Icon(
                    imageVector = if (state.liveMode) Icons.Rounded.StopCircle else Icons.Rounded.PlayCircleOutline,
                    contentDescription = "Live-режим",
                    tint = if (state.liveMode) colors.adGuardGreen else colors.textPrimary,
                )
            }
            IconButton(onClick = { showClearDialog = true }) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Очистить журнал", tint = colors.textPrimary)
            }
        },
        pinnedSubHeader = {
            OneUiSearchBar(
                query = state.search,
                onQueryChange = viewModel::onSearchChanged,
                placeholder = "Поиск по домену или клиенту...",
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(queryLogFilters) { (code, label) ->
                    OneUiFilterChip(
                        label = label,
                        selected = state.statusFilter == code,
                        onClick = { viewModel.onStatusFilterSelected(code) },
                    )
                }
            }
        },
    ) {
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

        if (state.error != null) {
            item {
                OneUiErrorBanner(message = state.error!!, onRetry = { viewModel.refresh() })
            }
        }

        if (state.isLoading && state.items.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }
        } else if (state.items.isEmpty()) {
            item {
                OneUiGroupCard {
                    OneUiEmptyState(
                        icon = Icons.Rounded.History,
                        title = "Запросов не найдено",
                        subtitle = "Попробуйте изменить фильтр или поисковый запрос",
                    )
                }
            }
        } else {
            oneUiGroupedItems(
                items = state.items,
                key = { idx, item -> "${item.time}_${item.question.name}_$idx" },
                contentType = "query_log_row",
                dividerStartIndent = 44.dp,
            ) { _, entry ->
                QueryLogRow(
                    entry = entry,
                    onClick = { selectedEntry = entry },
                )
            }

            if (state.isLoadingMore) {
                item(key = "query_log_loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isBlocked = entry.reason.startsWith("Filtered")
        ModalBottomSheet(
            onDismissRequest = { selectedEntry = null },
            sheetState = sheetState,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.question.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        OneUiStatusPill(
                            text = AdGuardFormatters.humanReason(entry.reason, entry.serviceName),
                            color = AdGuardFormatters.reasonColor(entry.reason, colors),
                            containerColor = AdGuardFormatters.reasonColor(entry.reason, colors).copy(alpha = 0.16f),
                        )
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(entry.question.name))
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", tint = colors.textSecondary)
                    }
                }

                OneUiGroupCard(containerColor = colors.cardElevated) {
                    DetailKV("Клиент", buildString {
                        val name = entry.clientInfo?.name.orEmpty()
                        if (name.isNotBlank()) append("$name (${entry.client})") else append(entry.client)
                    })
                    OneUiDivider()
                    DetailKV(
                        "Тип и статус",
                        "${entry.question.type}  •  ${entry.status}  •  ${AdGuardFormatters.formatElapsedMs(entry.elapsedMs)}",
                    )
                    if (entry.upstream.isNotBlank()) {
                        OneUiDivider()
                        DetailKV("Апстрим", entry.upstream)
                    }
                    val matchedRules = buildList {
                        entry.rule?.takeIf { it.isNotBlank() }?.let { add(it) }
                        entry.rules.map { it.text }.filter { it.isNotBlank() }.forEach { if (it !in this) add(it) }
                    }
                    if (matchedRules.isNotEmpty()) {
                        OneUiDivider()
                        DetailKV("Правило", matchedRules.joinToString("\n"))
                    }
                    if (!entry.serviceName.isNullOrBlank()) {
                        OneUiDivider()
                        DetailKV("Сервис", entry.serviceName)
                    }
                    if (entry.answer.isNotEmpty()) {
                        OneUiDivider()
                        DetailKV(
                            "DNS-ответ",
                            entry.answer.joinToString("\n") { "${it.type}  ${it.value} (TTL ${it.ttl})" },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OneUiPrimaryButton(
                        text = if (isBlocked) "Разблокировать" else "Заблокировать",
                        containerColor = if (isBlocked) colors.adGuardGreen else colors.danger,
                        onClick = {
                            viewModel.toggleDomainBlock(entry.question.name, block = !isBlocked)
                            selectedEntry = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiSecondaryButton(
                        text = "Перезапись",
                        onClick = {
                            rewriteDomain = entry.question.name
                            selectedEntry = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                OneUiSecondaryButton(
                    text = "Показать запросы клиента ${entry.client}",
                    onClick = {
                        viewModel.onSearchChanged(entry.client)
                        selectedEntry = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(22.dp))
            }
        }
    }

    rewriteDomain?.let { dom ->
        var answerIp by remember { mutableStateOf("192.168.1.1") }
        OneUiBottomDialog(
            onDismiss = { rewriteDomain = null },
            title = "DNS-перезапись",
            subtitle = "Укажите IP или CNAME для домена $dom",
            confirmText = "Сохранить",
            confirmEnabled = answerIp.isNotBlank(),
            onConfirm = {
                viewModel.addRewrite(dom, answerIp)
                rewriteDomain = null
            },
        ) {
            OneUiTextField(
                value = answerIp,
                onValueChange = { answerIp = it },
                label = "Ответ (IP или домен)",
                placeholder = "192.168.1.10",
            )
        }
    }

    if (showClearDialog) {
        OneUiBottomDialog(
            onDismiss = { showClearDialog = false },
            title = "Очистить журнал запросов?",
            subtitle = "Вся история DNS-запросов на сервере будет удалена.",
            confirmText = "Очистить",
            isDestructive = true,
            onConfirm = {
                viewModel.clearLog()
                showClearDialog = false
            },
        )
    }
}

@Composable
private fun QueryLogRow(
    entry: QueryLogItemDto,
    onClick: () -> Unit,
) {
    val colors = OneUiTheme.colors
    val dotColor = AdGuardFormatters.reasonColor(entry.reason, colors)
    val timeShort = AdGuardFormatters.formatLocalTime(entry.time)
    val elapsedText = AdGuardFormatters.formatElapsedMs(entry.elapsedMs)
    val clientLabel = entry.clientInfo?.name?.takeIf { it.isNotBlank() } ?: entry.client

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.question.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = clientLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("•", color = colors.textTertiary, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = entry.question.type,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent,
                )
                if (entry.cached) {
                    Text(
                        text = "CACHE",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.adGuardGreen,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timeShort,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = elapsedText,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DetailKV(key: String, value: String) {
    val colors = OneUiTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(key, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}
