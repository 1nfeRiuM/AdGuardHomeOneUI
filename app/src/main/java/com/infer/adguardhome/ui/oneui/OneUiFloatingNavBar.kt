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
 * - Pressing & dragging horizontally across the dock smoothly glides the capsule & pager with haptics.
 */
@Composable
fun OneUiFloatingNavBar(
    items: List<OneUiNavItem>,
    selectedIndex: Int,
    pageProgress: () -> Float,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var hoveredIndex by remember { mutableIntStateOf(selectedIndex) }

    val animatedDragFraction by animateFloatAsState(
        targetValue = dragFraction,
        animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = 0.85f),
        label = "dockDragFraction",
    )
    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.07f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.72f),
        label = "dockPillScale",
    )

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
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val widthPx = size.width.toFloat().coerceAtLeast(1f)
                            val slotWidth = widthPx / count

                            fun indexForX(x: Float): Int =
                                (x / slotWidth).toInt().coerceIn(0, count - 1)

                            fun fractionForX(x: Float): Float =
                                ((x - slotWidth / 2f) / slotWidth).coerceIn(0f, (count - 1).toFloat())

                            var lastIdx = indexForX(down.position.x)
                            hoveredIndex = lastIdx
                            dragFraction = fractionForX(down.position.x)
                            isDragging = true

                            var movedSignificantly = false
                            val startX = down.position.x

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    val finalIdx = indexForX(change.position.x)
                                    isDragging = false
                                    hoveredIndex = finalIdx
                                    if (finalIdx != latestSelectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnSelect(finalIdx)
                                    break
                                }

                                val x = change.position.x.coerceIn(0f, widthPx)
                                if (abs(x - startX) > 10f) {
                                    movedSignificantly = true
                                }
                                dragFraction = fractionForX(x)
                                val idx = indexForX(x)
                                if (idx != lastIdx) {
                                    lastIdx = idx
                                    hoveredIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (movedSignificantly) {
                                        latestOnSelect(idx)
                                    }
                                }
                                change.consume()
                            }
                        }
                    },
            ) {
                val slotWidthDp = maxWidth / items.size
                val slotWidthPx = with(density) { slotWidthDp.toPx() }
                val activeIndex = if (isDragging) hoveredIndex else selectedIndex

                // 1:1 synchronized sliding capsule (evaluated in layout/offset phase -> 0 recompositions on swipe)
                Box(
                    modifier = Modifier
                        .offset {
                            val fraction = if (isDragging) {
                                animatedDragFraction
                            } else {
                                pageProgress().coerceIn(0f, (items.size - 1).toFloat())
                            }
                            IntOffset(x = (fraction * slotWidthPx).roundToInt(), y = 0)
                        }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (isDragging) colors.accent.copy(alpha = 0.24f)
                            else colors.accent.copy(alpha = 0.16f)
                        ),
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
                            targetValue = if (selected && isDragging) 1.12f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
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
