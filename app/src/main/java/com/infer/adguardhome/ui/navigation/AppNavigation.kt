package com.infer.adguardhome.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.infer.adguardhome.ui.clients.ClientsScreen
import com.infer.adguardhome.ui.dashboard.DashboardScreen
import com.infer.adguardhome.ui.filters.FiltersScreen
import com.infer.adguardhome.ui.oneui.OneUiFloatingNavBar
import com.infer.adguardhome.ui.oneui.OneUiNavItem
import com.infer.adguardhome.ui.oneui.OneUiTheme
import com.infer.adguardhome.ui.querylog.QueryLogScreen
import com.infer.adguardhome.ui.servers.ServersScreen
import com.infer.adguardhome.ui.settings.DhcpSettingsScreen
import com.infer.adguardhome.ui.settings.DnsSettingsScreen
import com.infer.adguardhome.ui.settings.GeneralServerSettingsScreen
import com.infer.adguardhome.ui.settings.SettingsScreen
import com.infer.adguardhome.ui.settings.TlsSettingsScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

object Routes {
    const val MAIN = "main"
    const val SERVERS = "servers"
    const val SETTINGS_GENERAL = "settings/general"
    const val SETTINGS_DNS = "settings/dns"
    const val SETTINGS_DHCP = "settings/dhcp"
    const val SETTINGS_TLS = "settings/tls"
}

private val TopLevelNavItems = listOf(
    OneUiNavItem("dashboard", "Обзор", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
    OneUiNavItem("query_log", "Журнал", Icons.Outlined.History, Icons.Rounded.History),
    OneUiNavItem("filters", "Фильтры", Icons.Outlined.FilterAlt, Icons.Rounded.FilterAlt),
    OneUiNavItem("clients", "Клиенты", Icons.Outlined.Devices, Icons.Rounded.Devices),
    OneUiNavItem("settings", "Настройки", Icons.Outlined.Settings, Icons.Rounded.Settings),
)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.oneUiPushEnter(): EnterTransition =
    slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it } +
        fadeIn(tween(180, easing = FastOutSlowInEasing))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.oneUiPushExit(): ExitTransition =
    slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { (-it * 0.24f).toInt() } +
        scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 0.96f) +
        fadeOut(tween(240))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.oneUiPopEnter(): EnterTransition =
    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { (-it * 0.24f).toInt() } +
        scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.96f) +
        fadeIn(tween(200))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.oneUiPopExit(): ExitTransition =
    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it } +
        scaleOut(tween(280, easing = FastOutSlowInEasing), targetScale = 0.94f) +
        fadeOut(tween(220))

@Composable
fun AdGuardAppNavHost() {
    val navController = rememberNavController()
    val colors = OneUiTheme.colors

    NavHost(
        navController = navController,
        startDestination = Routes.MAIN,
        enterTransition = { oneUiPushEnter() },
        exitTransition = { oneUiPushExit() },
        popEnterTransition = { oneUiPopEnter() },
        popExitTransition = { oneUiPopExit() },
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        composable(Routes.MAIN) {
            MainTabsShell(
                onOpenServers = { navController.navigate(Routes.SERVERS) },
                onOpenGeneralSettings = { navController.navigate(Routes.SETTINGS_GENERAL) },
                onOpenDnsSettings = { navController.navigate(Routes.SETTINGS_DNS) },
                onOpenDhcpSettings = { navController.navigate(Routes.SETTINGS_DHCP) },
                onOpenTlsSettings = { navController.navigate(Routes.SETTINGS_TLS) },
            )
        }
        composable(Routes.SERVERS) {
            ServersScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_GENERAL) {
            GeneralServerSettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_DNS) {
            DnsSettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_DHCP) {
            DhcpSettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_TLS) {
            TlsSettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun MainTabsShell(
    onOpenServers: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenDnsSettings: () -> Unit,
    onOpenDhcpSettings: () -> Unit,
    onOpenTlsSettings: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { TopLevelNavItems.size })
    val coroutineScope = rememberCoroutineScope()
    var pendingQueryLogSearch by remember { mutableStateOf("") }
    var tabAnimJob by remember { mutableStateOf<Job?>(null) }
    val scrubProgress = remember { MutableStateFlow<Float?>(null) }

    LaunchedEffect(Unit) {
        scrubProgress.collectLatest { progress ->
            if (progress != null) {
                tabAnimJob?.cancel()
                val clamped = progress.coerceIn(0f, TopLevelNavItems.lastIndex.toFloat())
                val page = clamped.roundToInt().coerceIn(0, TopLevelNavItems.lastIndex)
                val offset = (clamped - page).coerceIn(-0.5f, 0.5f)
                pagerState.scrollToPage(page, offset)
            }
        }
    }

    fun animateToTab(index: Int) {
        val target = index.coerceIn(0, TopLevelNavItems.lastIndex)
        scrubProgress.value = null
        tabAnimJob?.cancel()
        if (target == pagerState.currentPage && abs(pagerState.currentPageOffsetFraction) < 0.001f) return
        tabAnimJob = coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioNoBouncy,
                ),
            )
        }
    }

    // Back gesture from secondary tabs smoothly slides back to Overview
    BackHandler(enabled = pagerState.currentPage != 0) {
        animateToTab(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 4, // Keep all 5 top-level tabs warm in memory for instant 120fps sliding!
            key = { TopLevelNavItems[it].route },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                0 -> DashboardScreen(
                    onOpenServers = onOpenServers,
                    onOpenQueryLogWithSearch = { query ->
                        pendingQueryLogSearch = query
                        animateToTab(1)
                    },
                )
                1 -> QueryLogScreen(
                    initialSearch = pendingQueryLogSearch,
                    onClearInitialSearch = { pendingQueryLogSearch = "" },
                )
                2 -> FiltersScreen()
                3 -> ClientsScreen()
                else -> SettingsScreen(
                    onOpenServers = onOpenServers,
                    onOpenGeneralSettings = onOpenGeneralSettings,
                    onOpenDnsSettings = onOpenDnsSettings,
                    onOpenDhcpSettings = onOpenDhcpSettings,
                    onOpenTlsSettings = onOpenTlsSettings,
                )
            }
        }

        OneUiFloatingNavBar(
            items = TopLevelNavItems,
            selectedIndex = pagerState.currentPage,
            pageProgress = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            onSelectIndex = ::animateToTab,
            onScrubProgress = { scrubProgress.value = it },
            onScrubEnd = ::animateToTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
