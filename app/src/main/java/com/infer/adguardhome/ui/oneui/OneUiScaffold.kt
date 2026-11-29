package com.infer.adguardhome.ui.oneui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * High-performance Samsung One UI 7/8 Reachability Scaffold:
 * - Scroll alpha transitions happen purely in graphicsLayer (draw phase) -> ZERO recompositions on scroll.
 * - Supports true LazyColumn virtualization via oneUiGroupedItems().
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneUiCollapsingScaffold(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onNavigateBack: (() -> Unit)? = null,
    headerBadge: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    pinnedSubHeader: (@Composable ColumnScope.() -> Unit)? = null,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    bottomPadding: Dp = 104.dp,
    floatingActionButton: (@Composable () -> Unit)? = null,
    animatedTabKey: Int? = null,
    tabContent: (LazyListScope.(Int) -> Unit)? = null,
    content: LazyListScope.() -> Unit = {},
) {
    val colors = OneUiTheme.colors

    fun collapseProgress(): Float = if (listState.firstVisibleItemIndex > 0) {
        1f
    } else {
        (listState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky compact top bar (alpha evaluated in draw phase only)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary,
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                alpha = ((collapseProgress() - 0.55f) / 0.45f).coerceIn(0f, 1f)
                            },
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = actions,
                    )
                }
            }

            if (pinnedSubHeader != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    content = pinnedSubHeader,
                )
            }

            @Composable
            fun RenderList(targetListState: LazyListState, listContent: LazyListScope.() -> Unit) {
                LazyColumn(
                    state = targetListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 0.dp,
                        bottom = bottomPadding,
                    ),
                ) {
                    // One UI Expandable Viewing Area (item 0)
                    item(key = "__oneui_expanded_header__", contentType = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp, bottom = 18.dp)
                                .graphicsLayer {
                                    val prog = if (targetListState.firstVisibleItemIndex > 0) 1f
                                    else (targetListState.firstVisibleItemScrollOffset / 240f).coerceIn(0f, 1f)
                                    alpha = (1f - prog * 1.35f).coerceIn(0f, 1f)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.displaySmall,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (headerBadge != null) {
                                Spacer(Modifier.height(12.dp))
                                headerBadge()
                            }
                        }
                    }

                    listContent()
                }
            }

            val bodyComposable: @Composable () -> Unit = {
                if (animatedTabKey != null && tabContent != null) {
                    AnimatedContent(
                        targetState = animatedTabKey,
                        transitionSpec = {
                            val dir = if (targetState >= initialState) 1 else -1
                            (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { (it * 0.22f * dir).toInt() } +
                                fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (-it * 0.16f * dir).toInt() } +
                                    fadeOut(tween(150)))
                        },
                        label = "oneUiScaffoldTabTransition",
                        modifier = Modifier.fillMaxSize(),
                    ) { tabKey ->
                        val tabListState = rememberLazyListState()
                        RenderList(tabListState) { tabContent(tabKey) }
                    }
                } else {
                    RenderList(listState, content)
                }
            }

            if (onRefresh != null) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.weight(1f),
                ) {
                    bodyComposable()
                }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    bodyComposable()
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, colors.background.copy(alpha = 0.85f))
                    )
                )
        )

        if (floatingActionButton != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = bottomPadding - 8.dp)
            ) {
                floatingActionButton()
            }
        }
    }
}
