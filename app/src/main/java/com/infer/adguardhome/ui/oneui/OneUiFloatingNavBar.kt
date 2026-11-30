package com.infer.adguardhome.ui.oneui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt

data class OneUiNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

/**
 * One UI 7/8 fluid floating pill navigation bar synchronized 1:1 with HorizontalPager:
 * - Swiping the screen smoothly drives the dock capsule via `pageProgress()`.
 * - Tapping a tab animates the pager and glides the capsule in lockstep with zero jump.
 * - Dragging across the dock scrubs the pager 1:1 with haptics and settles seamlessly on release.
 */
@Composable
fun OneUiFloatingNavBar(
    items: List<OneUiNavItem>,
    selectedIndex: Int,
    pageProgress: () -> Float,
    onSelectIndex: (Int) -> Unit,
    onScrubProgress: (Float) -> Unit = {},
    onScrubEnd: (Int) -> Unit = onSelectIndex,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestPageProgress by rememberUpdatedState(pageProgress)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    val latestOnScrubProgress by rememberUpdatedState(onScrubProgress)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var hoveredIndex by remember { mutableIntStateOf(selectedIndex) }

    val pillColor by animateColorAsState(
        targetValue = if (isDragging) colors.accent.copy(alpha = 0.24f) else colors.accent.copy(alpha = 0.16f),
        label = "dockPillColor",
    )
    val dragSlopDpPx = with(density) { 5.dp.toPx() }
    val tapSlopMinPx = with(density) { 10.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = colors.navBarBackground,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 14.dp else 8.dp,
            border = BorderStroke(0.6.dp, colors.border.copy(alpha = 0.85f)),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .pointerInput(items.size) {
                        val count = items.size.coerceAtLeast(1)
                        val maxIndexF = (count - 1).toFloat()
                        val tapSlopPx = maxOf(viewConfiguration.touchSlop, tapSlopMinPx)
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val slotWidth = widthPx / count

                            fun indexForX(x: Float): Int =
                                (x / slotWidth).toInt().coerceIn(0, count - 1)

                            val startX = down.position.x.coerceIn(0f, widthPx)
                            val startY = down.position.y
                            val downIdx = indexForX(startX)
                            val startProgress = latestPageProgress().coerceIn(0f, maxIndexF)
                            val activeCenterX = startProgress * slotWidth + slotWidth / 2f
                            val grabbedActive = abs(startX - activeCenterX) <= slotWidth * 0.55f
                            val grabOffsetPx = if (grabbedActive) startX - activeCenterX else 0f

                            var startedDrag = false
                            var tapCancelled = false
                            var currentFrac = startProgress
                            var lastHapticIdx = startProgress.roundToInt().coerceIn(0, count - 1)

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        if (startedDrag) {
                                            val finalIdx = currentFrac.roundToInt().coerceIn(0, count - 1)
                                            isDragging = false
                                            hoveredIndex = finalIdx
                                            latestOnScrubEnd(finalIdx)
                                        } else if (!tapCancelled) {
                                            val upIdx = indexForX(change.position.x.coerceIn(0f, widthPx))
                                            if (upIdx == downIdx) {
                                                if (downIdx != latestSelectedIndex) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                latestOnSelect(downIdx)
                                            }
                                        }
                                        break
                                    }

                                    val x = change.position.x.coerceIn(0f, widthPx)
                                    val dx = x - startX
                                    val dy = change.position.y - startY

                                    if (grabbedActive) {
                                        if (!startedDrag && abs(dx) > dragSlopDpPx) {
                                            startedDrag = true
                                            isDragging = true
                                            currentFrac = latestPageProgress().coerceIn(0f, maxIndexF)
                                            dragFraction = currentFrac
                                            hoveredIndex = currentFrac.roundToInt().coerceIn(0, count - 1)
                                            lastHapticIdx = hoveredIndex
                                        }

                                        if (startedDrag) {
                                            currentFrac = ((x - grabOffsetPx - slotWidth / 2f) / slotWidth)
                                                .coerceIn(0f, maxIndexF)
                                            dragFraction = currentFrac
                                            latestOnScrubProgress(currentFrac)
                                            val idx = currentFrac.roundToInt().coerceIn(0, count - 1)
                                            if (idx != lastHapticIdx) {
                                                lastHapticIdx = idx
                                                hoveredIndex = idx
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            change.consume()
                                        }
                                    } else {
                                        if (abs(dx) > tapSlopPx || abs(dy) > tapSlopPx) {
                                            tapCancelled = true
                                        }
                                        if (abs(dx) > dragSlopDpPx) {
                                            change.consume()
                                        }
                                    }
                                }
                            } finally {
                                if (isDragging) {
                                    isDragging = false
                                    latestOnScrubEnd(currentFrac.roundToInt().coerceIn(0, count - 1))
                                }
                            }
                        }
                    },
            ) {
                val slotWidthDp = maxWidth / items.size
                val slotWidthPx = with(density) { slotWidthDp.toPx() }
                val activeIndex = if (isDragging) hoveredIndex else selectedIndex

                // 1:1 synchronized concentric sliding capsule (evaluated in layout/offset phase -> 0 recompositions)
                Box(
                    modifier = Modifier
                        .offset {
                            val fraction = if (isDragging) {
                                dragFraction
                            } else {
                                pageProgress().coerceIn(0f, (items.size - 1).toFloat())
                            }
                            val maxOffsetPx = (constraints.maxWidth - slotWidthPx.roundToInt()).coerceAtLeast(0)
                            val xPx = (fraction * slotWidthPx).roundToInt().coerceIn(0, maxOffsetPx)
                            IntOffset(x = xPx, y = 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                        .background(pillColor),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { idx, item ->
                        val selected = idx == activeIndex
                        val tint by animateColorAsState(
                            targetValue = if (selected) colors.accent else colors.textSecondary,
                            label = "navTint_$idx",
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected && isDragging) 1.08f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "navIconScale_$idx",
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
