package com.infer.adguardhome.ui.updater

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infer.adguardhome.BuildConfig
import com.infer.adguardhome.core.updater.AppUpdateInfo
import com.infer.adguardhome.core.updater.UpdateDownloadState
import com.infer.adguardhome.ui.oneui.*
import java.util.Locale

@Composable
fun AppUpdateBannerCard(
    update: AppUpdateInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = OneUiTheme.colors
    OneUiGroupCard(
        modifier = modifier,
        containerColor = colors.adGuardGreenContainer,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = null,
                tint = colors.adGuardGreen,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Обновление приложения v${update.versionName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Текущая: v${BuildConfig.VERSION_NAME}  •  Нажмите для установки",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(8.dp))
            OneUiPrimaryButton(
                text = "Обновить",
                containerColor = colors.adGuardGreen,
                onClick = onClick,
                modifier = Modifier.height(38.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateBottomSheet(
    state: AppUpdateUiState,
    onDismiss: () -> Unit,
    onDownloadAndInstall: () -> Unit,
) {
    val update = state.availableUpdate ?: return
    val colors = OneUiTheme.colors
    val context = LocalContext.current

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = colors.adGuardGreen,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = update.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = buildString {
                            append("v${BuildConfig.VERSION_NAME} → v${update.versionName}")
                            if (update.apkSizeBytes > 0) {
                                append("  •  ")
                                append(formatSizeMb(update.apkSizeBytes))
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            if (update.changelog.isNotBlank()) {
                OneUiGroupCard(
                    containerColor = colors.cardElevated,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(
                        text = "Что нового",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = update.changelog,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                }
            }

            when (val dl = state.downloadState) {
                is UpdateDownloadState.Downloading -> {
                    OneUiGroupCard(
                        containerColor = colors.cardElevated,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        val pct = (dl.progress * 100).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Загрузка APK...", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            Text("$pct%", style = MaterialTheme.typography.labelMedium, color = colors.accent, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { dl.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(OneUiPillShape),
                            color = colors.accent,
                            trackColor = colors.divider,
                        )
                    }
                }
                is UpdateDownloadState.Error -> {
                    OneUiErrorBanner(message = dl.message)
                }
                is UpdateDownloadState.ReadyToInstall -> {
                    if (state.needsInstallPermission) {
                        OneUiGroupCard(
                            containerColor = colors.warningContainer,
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Text(
                                text = "Разрешите установку из неизвестных источников для AdGuard Home в открывшихся настройках, затем нажмите «Установить» ещё раз.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
                UpdateDownloadState.Idle -> Unit
            }

            val isDownloading = state.downloadState is UpdateDownloadState.Downloading
            val isReady = state.downloadState is UpdateDownloadState.ReadyToInstall

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OneUiSecondaryButton(
                    text = "GitHub",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl)))
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                OneUiPrimaryButton(
                    text = when {
                        isDownloading -> "Загрузка..."
                        isReady -> "Установить"
                        else -> "Скачать APK"
                    },
                    enabled = !isDownloading && update.apkDownloadUrl != null,
                    loading = isDownloading,
                    containerColor = colors.adGuardGreen,
                    onClick = onDownloadAndInstall,
                    modifier = Modifier.weight(1.5f),
                )
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

private fun formatSizeMb(bytes: Long): String =
    String.format(Locale.US, "%.1f МБ", bytes / (1024.0 * 1024.0))
