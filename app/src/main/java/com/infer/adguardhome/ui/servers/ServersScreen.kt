package com.infer.adguardhome.ui.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Science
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.ui.oneui.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(
    onNavigateBack: () -> Unit,
    viewModel: ServersViewModel = hiltViewModel(),
) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors

    var showEditor by remember { mutableStateOf(false) }
    var serverToDelete by remember { mutableStateOf<ServerConfig?>(null) }

    OneUiCollapsingScaffold(
        title = "Серверы",
        subtitle = "Управление подключениями AdGuard Home",
        onNavigateBack = onNavigateBack,
        bottomPadding = 40.dp,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.startAdd()
                    showEditor = true
                },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = OneUiPillShape,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить сервер")
            }
        },
    ) {
        item {
            OneUiSectionHeader("Сохранённые серверы")
            OneUiGroupCard {
                if (servers.isEmpty()) {
                    OneUiEmptyState(
                        icon = Icons.Rounded.Dns,
                        title = "Нет серверов",
                        subtitle = "Добавьте свой AdGuard Home или откройте встроенный демо-режим.",
                        actionLabel = "Добавить сервер",
                        onAction = {
                            viewModel.startAdd()
                            showEditor = true
                        },
                    )
                } else {
                    servers.forEachIndexed { idx, server ->
                        OneUiListRow(
                            title = server.name,
                            subtitle = buildString {
                                append(server.displayAddress())
                                if (server.lastKnownVersion.isNotBlank()) {
                                    append("  •  ")
                                    append(server.lastKnownVersion)
                                }
                            },
                            icon = if (server.isDemo) Icons.Rounded.Science else Icons.Rounded.Dns,
                            iconTint = if (server.isActive) colors.adGuardGreen else colors.accent,
                            onClick = { viewModel.selectServer(server.id, onNavigateBack) },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (server.isActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Активен",
                                            tint = colors.adGuardGreen,
                                        )
                                    }
                                    if (!server.isDemo) {
                                        IconButton(onClick = {
                                            viewModel.startEdit(server)
                                            showEditor = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Изменить", tint = colors.textSecondary)
                                        }
                                    }
                                    if (servers.size > 1) {
                                        IconButton(onClick = { serverToDelete = server }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = colors.danger)
                                        }
                                    }
                                }
                            },
                        )
                        if (idx < servers.lastIndex) OneUiDivider(startIndent = 72.dp)
                    }
                }
            }
        }

        if (servers.none { it.isDemo }) {
            item {
                OneUiSectionHeader("Ознакомление")
                OneUiGroupCard {
                    OneUiListRow(
                        title = "Добавить Demo-сервер",
                        subtitle = "Локальная песочница со всеми функциями без реального сервера",
                        icon = Icons.Rounded.Science,
                        iconTint = colors.purple,
                        showChevron = true,
                        onClick = { viewModel.addDemoServer() },
                    )
                }
            }
        }
    }

    if (showEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = sheetState,
            containerColor = colors.card,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (form.editingId == 0L) "Новый сервер AdGuard Home" else "Редактировать сервер",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )

                OneUiSegmentedControl(
                    options = listOf("HTTP", "HTTPS"),
                    selectedIndex = if (form.protocol == "https") 1 else 0,
                    onSelect = { idx ->
                        val proto = if (idx == 1) "https" else "http"
                        viewModel.updateForm {
                            it.copy(
                                protocol = proto,
                                port = if (it.port == "3000" && proto == "https") "443"
                                else if (it.port == "443" && proto == "http") "3000"
                                else it.port,
                            )
                        }
                    },
                )

                OneUiTextField(
                    value = form.name,
                    onValueChange = { v -> viewModel.updateForm { it.copy(name = v) } },
                    label = "Название",
                    placeholder = "Например, Домашний роутер",
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OneUiTextField(
                        value = form.host,
                        onValueChange = { v -> viewModel.updateForm { it.copy(host = v) } },
                        label = "Хост / IP",
                        placeholder = "192.168.1.2",
                        modifier = Modifier.weight(2f),
                    )
                    OneUiTextField(
                        value = form.port,
                        onValueChange = { v -> viewModel.updateForm { it.copy(port = v.filter(Char::isDigit)) } },
                        label = "Порт",
                        placeholder = "3000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                OneUiTextField(
                    value = form.basePath,
                    onValueChange = { v -> viewModel.updateForm { it.copy(basePath = v) } },
                    label = "Префикс пути (опционально)",
                    placeholder = "/adguard",
                    supportingText = "Заполните, если AdGuard Home работает за reverse proxy",
                )

                OneUiTextField(
                    value = form.username,
                    onValueChange = { v -> viewModel.updateForm { it.copy(username = v) } },
                    label = "Логин",
                    placeholder = "admin",
                )

                OneUiTextField(
                    value = form.password,
                    onValueChange = { v -> viewModel.updateForm { it.copy(password = v) } },
                    label = "Пароль",
                    placeholder = "••••••••",
                    isPassword = true,
                )

                if (form.protocol == "https") {
                    OneUiGroupCard(containerColor = colors.cardElevated) {
                        OneUiSwitchRow(
                            title = "Доверять самоподписанному SSL",
                            subtitle = "Для локальных HTTPS-сертификатов",
                            checked = form.trustSelfSigned,
                            onCheckedChange = { v -> viewModel.updateForm { it.copy(trustSelfSigned = v) } },
                        )
                    }
                }

                form.testResult?.let { msg ->
                    val ok = form.testSuccess == true
                    OneUiGroupCard(
                        containerColor = if (ok) colors.adGuardGreenContainer else colors.dangerContainer,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (ok) colors.adGuardGreen else colors.danger,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OneUiSecondaryButton(
                        text = if (form.isTesting) "Проверка..." else "Проверить",
                        onClick = { viewModel.testConnection() },
                        enabled = form.host.isNotBlank() && !form.isTesting,
                        modifier = Modifier.weight(1f),
                    )
                    OneUiPrimaryButton(
                        text = "Сохранить",
                        onClick = {
                            viewModel.saveForm {
                                showEditor = false
                                onNavigateBack()
                            }
                        },
                        enabled = form.host.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    serverToDelete?.let { target ->
        OneUiBottomDialog(
            onDismiss = { serverToDelete = null },
            title = "Удалить сервер?",
            subtitle = "Конфигурация «${target.name}» будет удалена с устройства.",
            confirmText = "Удалить",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteServer(target)
                serverToDelete = null
            },
        )
    }
}
