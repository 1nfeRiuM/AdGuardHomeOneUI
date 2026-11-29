package com.infer.adguardhome.system.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.infer.adguardhome.MainActivity
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.ServerRepository
import com.infer.adguardhome.ui.oneui.formatCompactCount
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun repository(): AdGuardRepository
    fun serverRepository(): ServerRepository
}

class AdGuardGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val server = ep.serverRepository().getActiveServer()
        val bundle = ep.repository().getDashboardBundle().getOrNull()

        val serverName = server?.name ?: "AdGuard Home"
        val isProtected = bundle?.status?.protectionEnabled ?: false
        val total = bundle?.stats?.numDnsQueries ?: 0L
        val blocked = bundle?.stats?.numBlockedFiltering ?: 0L
        val pct = if (total > 0) String.format("%.1f%%", blocked * 100.0 / total) else "0%"

        provideContent {
            OneUiWidgetContent(
                serverName = serverName,
                isProtected = isProtected,
                totalQueries = formatCompactCount(total),
                blockedPercent = pct,
            )
        }
    }
}

@Composable
private fun OneUiWidgetContent(
    serverName: String,
    isProtected: Boolean,
    totalQueries: String,
    blockedPercent: String,
) {
    val bgColor = Color(0xFF17171A)
    val accent = if (isProtected) Color(0xFF68BC71) else Color(0xFFF2555A)
    val pillBg = if (isProtected) Color(0xFF132B18) else Color(0xFF381417)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = serverName,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFAFAFC)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = if (isProtected) "Защита активна" else "Защита отключена",
                    style = TextStyle(
                        color = ColorProvider(accent),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            Text(
                text = if (isProtected) "Пауза" else "Вкл",
                style = TextStyle(
                    color = ColorProvider(accent),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier
                    .background(pillBg)
                    .cornerRadius(16.dp)
                    .clickable(actionRunCallback<ToggleProtectionWidgetAction>())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }

        Spacer(GlanceModifier.height(12.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Запросы",
                    style = TextStyle(color = ColorProvider(Color(0xFF9C9CA4)), fontSize = 11.sp),
                )
                Text(
                    text = totalQueries,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF3E82FF)),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(GlanceModifier.width(12.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Заблокировано",
                    style = TextStyle(color = ColorProvider(Color(0xFF9C9CA4)), fontSize = 11.sp),
                )
                Text(
                    text = blockedPercent,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF2555A)),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

class ToggleProtectionWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val repo = ep.repository()
        val current = repo.getStatus().getOrNull()?.protectionEnabled ?: true
        repo.setProtection(enabled = !current)
        AdGuardGlanceWidget().update(context, glanceId)
    }
}

class AdGuardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AdGuardGlanceWidget()
}
