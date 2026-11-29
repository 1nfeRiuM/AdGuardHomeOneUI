package com.infer.adguardhome.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infer.adguardhome.BuildConfig
import com.infer.adguardhome.ui.oneui.*
import com.infer.adguardhome.ui.updater.AppUpdateBottomSheet
import com.infer.adguardhome.ui.updater.AppUpdateViewModel

@Composable
fun SettingsScreen(
    onOpenServers: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenDnsSettings: () -> Unit,
    onOpenDhcpSettings: () -> Unit,
    onOpenTlsSettings: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: AppUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val colors = OneUiTheme.colors
    val context = LocalContext.current

    LaunchedEffect(state.activeServer?.id) {
        viewModel.loadHubSummary()
    }

    OneUiCollapsingScaffold(
        title = "Настройки",
        subtitle = state.activeServer?.let { "${it.name}  •  ${it.displayAddress()}" } ?: "Конфигурация сервера и приложения",
        isRefreshing = state.isLoading,
        onRefresh = { viewModel.refreshAll() },
    ) {
        // Active Server Section
        item {
            OneUiSectionHeader("Подключение")
            OneUiGroupCard {
                OneUiListRow(
                    title = state.activeServer?.name ?: "Выбрать сервер",
                    subtitle = state.activeServer?.displayAddress() ?: "Нажмите для добавления AdGuard Home",
                    icon = Icons.Rounded.Storage,
                    iconTint = colors.adGuardGreen,
                    showChevron = true,
                    onClick = onOpenServers,
                )
            }
        }

        // Server Configuration Sections (All AdGuard Home modules)
        item {
            OneUiSectionHeader("Управление сервером AdGuard Home")
            OneUiGroupCard {
                OneUiListRow(
                    title = "Общие настройки",
                    subtitle = "Safe Search по поисковикам, журнал запросов, статистика, фильтры",
                    icon = Icons.Rounded.Tune,
                    iconTint = colors.accent,
                    showChevron = true,
                    onClick = onOpenGeneralSettings,
                )
                OneUiDivider(startIndent = 72.dp)
                OneUiListRow(
                    title = "Настройки DNS и Доступ",
                    subtitle = "${state.dnsInfo.upstreamDns.size} апстримов  •  DNSSEC, кэш, режим блокировки, контроль доступа",
                    icon = Icons.Rounded.Dns,
                    iconTint = colors.purple,
                    showChevron = true,
                    onClick = onOpenDnsSettings,
                )
                OneUiDivider(startIndent = 72.dp)
                OneUiListRow(
                    title = "DHCP-сервер",
                    subtitle = if (state.dhcpStatus.enabled) {
                        "Активен (${state.dhcpStatus.interfaceName})  •  ${state.dhcpStatus.leases.size + state.dhcpStatus.staticLeases.size} аренд"
                    } else "Отключён  •  Настройка диапазона и статических аренд",
                    icon = Icons.Rounded.Router,
                    iconTint = colors.adGuardGreen,
                    showChevron = true,
                    onClick = onOpenDhcpSettings,
                )
                OneUiDivider(startIndent = 72.dp)
                OneUiListRow(
                    title = "Шифрование / TLS",
                    subtitle = if (state.tlsConfig.enabled) {
                        "Включено  •  DoH:${state.tlsConfig.portHttps} DoT:${state.tlsConfig.portDnsOverTls}"
                    } else "HTTPS, DNS-over-TLS, DNS-over-QUIC, сертификаты",
                    icon = Icons.Rounded.Lock,
                    iconTint = colors.warning,
                    showChevron = true,
                    onClick = onOpenTlsSettings,
                )
            }
        }

        // Appearance & One UI Customization
        item {
            OneUiSectionHeader("Оформление One UI")
            OneUiGroupCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "Тема приложения",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(10.dp))
                OneUiSegmentedControl(
                    options = listOf("Система", "Светлая", "AMOLED"),
                    selectedIndex = when (appSettings.themeMode) {
                        ThemeMode.SYSTEM -> 0
                        ThemeMode.LIGHT -> 1
                        ThemeMode.DARK -> 2
                    },
                    onSelect = { idx ->
                        val mode = when (idx) {
                            1 -> ThemeMode.LIGHT
                            2 -> ThemeMode.DARK
                            else -> ThemeMode.SYSTEM
                        }
                        viewModel.setThemeMode(mode)
                    },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(12.dp))
                    OneUiSwitchRow(
                        title = "Динамические цвета (Material You)",
                        subtitle = "Акцентный цвет из обоев One UI",
                        icon = Icons.Rounded.Palette,
                        iconTint = colors.accent,
                        checked = appSettings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor,
                    )
                }
            }
        }

        // Behavior & Security
        item {
            OneUiSectionHeader("Приложение и безопасность")
            OneUiGroupCard {
                OneUiListRow(
                    title = "Автообновление обзора",
                    subtitle = if (appSettings.autoRefreshSeconds == 0) "Выключено" else "Каждые ${appSettings.autoRefreshSeconds} сек",
                    icon = Icons.Rounded.Settings,
                    iconTint = colors.accent,
                )
                LazyRow(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val intervals = listOf(0 to "Выкл", 5 to "5с", 10 to "10с", 30 to "30с", 60 to "60с")
                    items(intervals) { (sec, label) ->
                        OneUiFilterChip(
                            label = label,
                            selected = appSettings.autoRefreshSeconds == sec,
                            onClick = { viewModel.setAutoRefreshSeconds(sec) },
                        )
                    }
                }
                OneUiDivider()
                OneUiSwitchRow(
                    title = "Биометрическая блокировка",
                    subtitle = "Запрашивать отпечаток пальца или лицо при входе",
                    icon = Icons.Rounded.Fingerprint,
                    iconTint = colors.purple,
                    checked = appSettings.biometricLock,
                    onCheckedChange = viewModel::setBiometricLock,
                )
            }
        }

        // About & GitHub Auto-Updates
        item {
            OneUiSectionHeader("Обновления и о приложении")
            OneUiGroupCard {
                OneUiSwitchRow(
                    title = "Автопроверка обновлений",
                    subtitle = "Проверять новые релизы на GitHub при запуске",
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = colors.adGuardGreen,
                    activeColor = colors.adGuardGreen,
                    checked = appSettings.autoCheckUpdates,
                    onCheckedChange = viewModel::setAutoCheckUpdates,
                )
                OneUiDivider(startIndent = 72.dp)
                OneUiListRow(
                    title = "Проверить обновления",
                    subtitle = updateState.statusText ?: "Текущая версия: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    icon = Icons.Rounded.Info,
                    iconTint = if (updateState.availableUpdate != null) colors.adGuardGreen else colors.accent,
                    showChevron = !updateState.isChecking,
                    trailing = if (updateState.isChecking) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent,
                            )
                        }
                    } else null,
                    onClick = {
                        if (updateState.availableUpdate != null) {
                            updateViewModel.openSheet()
                        } else {
                            updateViewModel.checkForUpdates(force = true, openSheetOnAvailable = true)
                        }
                    },
                )
                OneUiDivider(startIndent = 72.dp)
                OneUiListRow(
                    title = "Репозиторий GitHub",
                    subtitle = BuildConfig.GITHUB_REPO,
                    icon = Icons.Rounded.Code,
                    iconTint = colors.textSecondary,
                    showChevron = true,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateViewModel.repoWebUrl)))
                        }
                    },
                )
            }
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
