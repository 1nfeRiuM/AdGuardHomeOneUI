package com.infer.adguardhome.core.model

import androidx.compose.ui.graphics.Color
import com.infer.adguardhome.ui.oneui.OneUiColors
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object AdGuardFormatters {

    private val localTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun formatElapsedMs(raw: String): String {
        val value = raw.trim().replace(',', '.').toDoubleOrNull() ?: return "$raw мс"
        return when {
            value < 0.01 -> "< 0.01 мс"
            value < 10.0 -> String.format(Locale.US, "%.2f мс", value)
            value < 100.0 -> String.format(Locale.US, "%.1f мс", value)
            else -> String.format(Locale.US, "%.0f мс", value)
        }
    }

    fun formatLocalTime(isoTime: String): String {
        if (isoTime.isBlank()) return ""
        return runCatching {
            OffsetDateTime.parse(isoTime)
                .atZoneSameInstant(ZoneId.systemDefault())
                .format(localTimeFormatter)
        }.getOrElse {
            isoTime.substringAfter("T").take(8)
        }
    }

    fun humanReason(reason: String, serviceName: String? = null): String = when (reason) {
        "NotFilteredNotFound" -> "Разрешено (не в фильтрах)"
        "NotFilteredWhiteList" -> "Разрешено исключением"
        "NotFilteredError" -> "Ошибка обработки"
        "FilteredBlackList" -> "Заблокировано списком фильтров"
        "FilteredSafeBrowsing" -> "Заблокировано: вредоносный сайт"
        "FilteredParental" -> "Заблокировано: родительский контроль (18+)"
        "FilteredSafeSearch" -> "Применён безопасный поиск"
        "FilteredBlockedService" -> if (!serviceName.isNullOrBlank()) {
            "Заблокированный сервис ($serviceName)"
        } else {
            "Заблокированный сервис"
        }
        "Rewrite" -> "DNS-перезапись (список перезаписей)"
        "RewriteEtcHosts" -> "Перезаписано через /etc/hosts"
        "RewriteRule" -> "Перезаписано пользовательским правилом"
        "FilteredInvalid" -> "Некорректный запрос"
        else -> reason.ifBlank { "Обработано" }
    }

    fun reasonColor(reason: String, colors: OneUiColors): Color = when {
        reason == "FilteredSafeBrowsing" || reason == "FilteredParental" || reason == "FilteredSafeSearch" -> colors.warning
        reason.startsWith("Filtered") -> colors.danger
        reason == "NotFilteredWhiteList" -> colors.adGuardGreen
        reason.startsWith("Rewrite") -> colors.purple
        else -> colors.accent
    }
}
