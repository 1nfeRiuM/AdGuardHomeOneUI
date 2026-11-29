package com.infer.adguardhome.ui.clients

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.data.api.BlockedServiceDto
import com.infer.adguardhome.data.api.ClientDto
import com.infer.adguardhome.data.api.SafeSearchConfigDto
import com.infer.adguardhome.ui.oneui.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsScreen(
    viewModel: ClientsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors

    var search by remember { mutableStateOf("") }
    var editingOriginalName by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf<ClientDto?>(null) }
    var clientToDelete by remember { mutableStateOf<ClientDto?>(null) }

    val persistentFiltered = state.persistentClients.filter { c ->
        search.isBlank() ||
            c.name.contains(search, true) ||
            c.ids.any { it.contains(search, true) }
    }
    val autoFiltered = state.autoClients.filter { c ->
        search.isBlank() ||
            c.name.contains(search, true) ||
            c.ip.contains(search, true)
    }

    OneUiCollapsingScaffold(
        title = "Клиенты",
        subtitle = "${state.persistentClients.size} постоянных  •  ${state.autoClients.size} обнаружено",
        isRefreshing = state.isRefreshing,
        onRefresh = { viewModel.refresh() },
        actions = {
            IconButton(onClick = {
                editingOriginalName = null
                editingDraft = ClientDto()
            }) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить клиента", tint = colors.accent)
            }
        },
        pinnedSubHeader = {
            OneUiSearchBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Поиск клиента по имени, IP или MAC...",
            )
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
            item { OneUiErrorBanner(message = state.error!!, onRetry = { viewModel.refresh() }) }
        }

        item {
            OneUiSectionHeader("Постоянные клиенты (${persistentFiltered.size})")
        }
        if (persistentFiltered.isEmpty()) {
            item {
                OneUiGroupCard {
                    OneUiEmptyState(
                        icon = Icons.Rounded.Devices,
                        title = "Нет постоянных клиентов",
                        subtitle = "Настройте индивидуальные правила, апстримы и блокировки для каждого устройства.",
                    )
                }
            }
        } else {
            oneUiGroupedItems(
                items = persistentFiltered,
                key = { _, c -> "p_${c.name}" },
                contentType = "persistent_client",
                dividerStartIndent = 72.dp,
            ) { _, client ->
                val summary = buildString {
                    append(client.ids.joinToString(", "))
                    if (!client.useGlobalSettings) append("  •  Свои настройки")
                    if (!client.useGlobalBlockedServices && client.blockedServices.isNotEmpty()) {
                        append("  •  ${client.blockedServices.size} сервисов")
                    }
                }
                OneUiListRow(
                    title = client.name,
                    subtitle = summary,
                    icon = clientIconForTags(client.tags),
                    iconTint = if (client.useGlobalSettings) colors.accent else colors.purple,
                    onClick = {
                        editingOriginalName = client.name
                        editingDraft = client
                    },
                    trailing = {
                        IconButton(onClick = { clientToDelete = client }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = colors.danger)
                        }
                    },
                )
            }
        }

        if (autoFiltered.isNotEmpty()) {
            item {
                OneUiSectionHeader("Обнаружены в сети (${autoFiltered.size})")
            }
            oneUiGroupedItems(
                items = autoFiltered,
                key = { _, a -> "a_${a.ip}_${a.name}" },
                contentType = "auto_client",
                dividerStartIndent = 72.dp,
            ) { _, auto ->
                OneUiListRow(
                    title = auto.name.ifBlank { auto.ip },
                    subtitle = "${auto.ip}  •  Источник: ${auto.source.uppercase()}",
                    icon = Icons.Rounded.Router,
                    iconTint = colors.adGuardGreen,
                    trailing = {
                        OneUiFilterChip(
                            label = "Настроить",
                            selected = false,
                            onClick = {
                                editingOriginalName = null
                                editingDraft = ClientDto(
                                    name = auto.name.ifBlank { auto.ip },
                                    ids = listOf(auto.ip),
                                )
                            },
                        )
                    },
                )
            }
        }
    }

    editingDraft?.let { initial ->
        ClientEditorSheet(
            initial = initial,
            isNew = editingOriginalName == null,
            supportedTags = state.supportedTags,
            allServices = state.allServices,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                viewModel.saveClient(editingOriginalName, updated)
                editingDraft = null
            },
        )
    }

    clientToDelete?.let { target ->
        OneUiBottomDialog(
            onDismiss = { clientToDelete = null },
            title = "Удалить клиента?",
            subtitle = "Индивидуальные настройки для «${target.name}» будут удалены.",
            confirmText = "Удалить",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteClient(target.name)
                clientToDelete = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientEditorSheet(
    initial: ClientDto,
    isNew: Boolean,
    supportedTags: List<String>,
    allServices: List<BlockedServiceDto>,
    onDismiss: () -> Unit,
    onSave: (ClientDto) -> Unit,
) {
    val colors = OneUiTheme.colors
    var name by remember(initial) { mutableStateOf(initial.name) }
    var idsText by remember(initial) { mutableStateOf(initial.ids.joinToString("\n")) }
    var tags by remember(initial) { mutableStateOf(initial.tags.toSet()) }
    var useGlobalSettings by remember(initial) { mutableStateOf(initial.useGlobalSettings) }
    var filtering by remember(initial) { mutableStateOf(initial.filteringEnabled) }
    var safeBrowsing by remember(initial) { mutableStateOf(initial.safeBrowsingEnabled) }
    var parental by remember(initial) { mutableStateOf(initial.parentalEnabled) }
    var safeSearch by remember(initial) { mutableStateOf(initial.safeSearch?.enabled ?: initial.safeSearchEnabled) }
    var useGlobalServices by remember(initial) { mutableStateOf(initial.useGlobalBlockedServices) }
    var blockedServices by remember(initial) { mutableStateOf(initial.blockedServices.toSet()) }
    var upstreamsText by remember(initial) { mutableStateOf(initial.upstreams.joinToString("\n")) }
    var upstreamsCache by remember(initial) { mutableStateOf(initial.upstreamsCacheEnabled) }
    var ignoreQueryLog by remember(initial) { mutableStateOf(initial.ignoreQueryLog) }
    var ignoreStats by remember(initial) { mutableStateOf(initial.ignoreStatistics) }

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
            Text(
                text = if (isNew) "Новый клиент" else "Клиент: ${initial.name}",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )

            OneUiTextField(value = name, onValueChange = { name = it }, label = "Имя клиента", placeholder = "Galaxy S25 Ultra")
            OneUiTextField(
                value = idsText,
                onValueChange = { idsText = it },
                label = "Идентификаторы (IP, CIDR, MAC, ClientID — по строкам)",
                placeholder = "192.168.1.14\nAA:BB:CC:11:22:33",
                singleLine = false,
                minLines = 2,
            )

            if (supportedTags.isNotEmpty()) {
                Text("Теги устройства", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(supportedTags) { tag ->
                        val sel = tag in tags
                        OneUiFilterChip(
                            label = tag,
                            selected = sel,
                            onClick = { tags = if (sel) tags - tag else tags + tag },
                        )
                    }
                }
            }

            OneUiGroupCard(containerColor = colors.cardElevated) {
                OneUiSwitchRow(
                    title = "Глобальные настройки",
                    subtitle = "Наследовать параметры фильтрации с сервера",
                    checked = useGlobalSettings,
                    onCheckedChange = { useGlobalSettings = it },
                )
                if (!useGlobalSettings) {
                    OneUiDivider()
                    OneUiSwitchRow(title = "Фильтрация и списки", checked = filtering, onCheckedChange = { filtering = it })
                    OneUiDivider()
                    OneUiSwitchRow(title = "Безопасный просмотр", checked = safeBrowsing, onCheckedChange = { safeBrowsing = it })
                    OneUiDivider()
                    OneUiSwitchRow(title = "Родительский контроль", checked = parental, onCheckedChange = { parental = it })
                    OneUiDivider()
                    OneUiSwitchRow(title = "Безопасный поиск", checked = safeSearch, onCheckedChange = { safeSearch = it })
                }
            }

            OneUiGroupCard(containerColor = colors.cardElevated) {
                OneUiSwitchRow(
                    title = "Глобальные блокировки сервисов",
                    checked = useGlobalServices,
                    onCheckedChange = { useGlobalServices = it },
                )
                if (!useGlobalServices && allServices.isNotEmpty()) {
                    OneUiDivider()
                    LazyRow(
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(allServices) { svc ->
                            val sel = svc.id in blockedServices
                            OneUiFilterChip(
                                label = svc.name,
                                selected = sel,
                                selectedColor = colors.danger,
                                onClick = {
                                    blockedServices = if (sel) blockedServices - svc.id else blockedServices + svc.id
                                },
                            )
                        }
                    }
                }
            }

            OneUiTextField(
                value = upstreamsText,
                onValueChange = { upstreamsText = it },
                label = "Индивидуальные Upstream DNS (опционально)",
                placeholder = "https://cloudflare-dns.com/dns-query",
                singleLine = false,
                minLines = 2,
            )

            OneUiGroupCard(containerColor = colors.cardElevated) {
                OneUiSwitchRow(
                    title = "Отдельный кэш апстримов",
                    checked = upstreamsCache,
                    onCheckedChange = { upstreamsCache = it },
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Игнорировать в журнале запросов",
                    checked = ignoreQueryLog,
                    onCheckedChange = { ignoreQueryLog = it },
                )
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Игнорировать в статистике",
                    checked = ignoreStats,
                    onCheckedChange = { ignoreStats = it },
                )
            }

            OneUiPrimaryButton(
                text = "Сохранить клиента",
                enabled = name.isNotBlank() && idsText.isNotBlank(),
                onClick = {
                    val idList = idsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val upList = upstreamsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            ids = idList,
                            tags = tags.toList(),
                            useGlobalSettings = useGlobalSettings,
                            filteringEnabled = filtering,
                            safeBrowsingEnabled = safeBrowsing,
                            parentalEnabled = parental,
                            safeSearchEnabled = safeSearch,
                            safeSearch = SafeSearchConfigDto(enabled = safeSearch),
                            useGlobalBlockedServices = useGlobalServices,
                            blockedServices = blockedServices.toList(),
                            upstreams = upList,
                            upstreamsCacheEnabled = upstreamsCache,
                            ignoreQueryLog = ignoreQueryLog,
                            ignoreStatistics = ignoreStats,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(22.dp))
        }
    }
}

private fun clientIconForTags(tags: List<String>): ImageVector = when {
    tags.any { it.contains("phone") || it.contains("android") || it.contains("ios") } -> Icons.Rounded.PhoneAndroid
    tags.any { it.contains("tablet") } -> Icons.Rounded.TabletAndroid
    tags.any { it.contains("tv") } -> Icons.Rounded.Tv
    tags.any { it.contains("pc") || it.contains("laptop") || it.contains("windows") || it.contains("macos") } -> Icons.Rounded.Computer
    else -> Icons.Rounded.Devices
}
