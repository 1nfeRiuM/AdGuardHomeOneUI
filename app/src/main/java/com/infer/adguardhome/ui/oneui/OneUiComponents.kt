package com.infer.adguardhome.ui.oneui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

val OneUiCardShape = RoundedCornerShape(26.dp)
val OneUiPillShape = RoundedCornerShape(50)

@Composable
fun OneUiSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = OneUiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
fun OneUiGroupCard(
    modifier: Modifier = Modifier,
    containerColor: Color = OneUiTheme.colors.card,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = OneUiTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = OneUiCardShape,
        color = containerColor,
        border = BorderStroke(0.5.dp, colors.border.copy(alpha = if (colors.isDark) 0.5f else 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * True LazyColumn-virtualized One UI 26dp rounded grouped list.
 * Renders only visible items on screen while preserving authentic Samsung One UI grouped card styling.
 */
fun <T> LazyListScope.oneUiGroupedItems(
    items: List<T>,
    key: ((index: Int, item: T) -> Any)? = null,
    contentType: String = "oneui_row",
    dividerStartIndent: Dp = 20.dp,
    animatePlacement: Boolean = false,
    itemContent: @Composable (index: Int, item: T) -> Unit,
) {
    val lastIdx = items.lastIndex
    itemsIndexed(
        items = items,
        key = key,
        contentType = { _, _ -> contentType },
    ) { index, item ->
        val colors = OneUiTheme.colors
        val shape = when {
            lastIdx == 0 -> OneUiCardShape
            index == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
            index == lastIdx -> RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
            else -> RectangleShape
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (animatePlacement) Modifier.animateItem() else Modifier)
                .padding(bottom = if (index == lastIdx) 12.dp else 0.dp)
                .clip(shape)
                .background(colors.card),
        ) {
            itemContent(index, item)
            if (index < lastIdx) {
                OneUiDivider(startIndent = dividerStartIndent)
            }
        }
    }
}

@Composable
fun OneUiDivider(
    startIndent: Dp = 20.dp,
    endIndent: Dp = 20.dp,
) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.7.dp,
        color = OneUiTheme.colors.divider,
    )
}

@Composable
fun OneUiListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = OneUiTheme.colors.accent,
    iconContainerColor: Color = iconTint.copy(alpha = 0.14f),
    showChevron: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = OneUiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .then(
                if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) colors.textPrimary else colors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        } else if (showChevron) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun OneUiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = OneUiTheme.colors.accent,
) {
    val colors = OneUiTheme.colors
    val haptic = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.switchOffTrack.copy(alpha = 0.45f)
            checked -> activeColor
            else -> colors.switchOffTrack
        },
        label = "oneUiSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "oneUiSwitchThumb",
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCheckedChange(!checked)
            }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(colors.switchThumb),
        )
    }
}

@Composable
fun OneUiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = OneUiTheme.colors.accent,
    activeColor: Color = OneUiTheme.colors.accent,
    enabled: Boolean = true,
) {
    OneUiListRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = iconTint,
        enabled = enabled,
        modifier = modifier,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            OneUiSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                activeColor = activeColor,
            )
        },
    )
}

@Composable
fun OneUiSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = OneUiTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestSelectedIndex by rememberUpdatedState(safeIndex)

    var targetIndex by remember { mutableIntStateOf(safeIndex) }
    LaunchedEffect(safeIndex, options.size) {
        targetIndex = safeIndex
    }

    var activeDragFraction by remember { mutableStateOf<Float?>(null) }
    var hoveredIndex by remember { mutableIntStateOf(safeIndex) }
    val pillAnim = remember { Animatable(safeIndex.toFloat()) }

    LaunchedEffect(activeDragFraction, targetIndex) {
        val drag = activeDragFraction
        if (drag != null) {
            pillAnim.snapTo(drag)
        } else {
            pillAnim.animateTo(
                targetValue = targetIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val trackColor = if (colors.isDark) Color(0xFF141418) else colors.cardElevated
    val pillColor = if (colors.isDark) Color(0xFF2C2C34) else colors.card
    val trackBorderColor = colors.border.copy(alpha = if (colors.isDark) 0.9f else 0.6f)
    val hSlopDpPx = with(density) { 5.dp.toPx() }
    val tapSlopMinPx = with(density) { 10.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(trackColor)
            .border(0.6.dp, trackBorderColor, RoundedCornerShape(22.dp))
            .padding(4.dp)
            .pointerInput(options.size) {
                val count = options.size.coerceAtLeast(1)
                val maxIndexF = (count - 1).toFloat()
                val horizontalSlop = minOf(hSlopDpPx, viewConfiguration.touchSlop * 0.55f)
                val tapSlop = maxOf(viewConfiguration.touchSlop, tapSlopMinPx)
                val verticalSlop = viewConfiguration.touchSlop

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val widthPx = size.width.toFloat().coerceAtLeast(1f)
                    val slotWidth = widthPx / count

                    fun indexForX(x: Float): Int =
                        (x / slotWidth).toInt().coerceIn(0, count - 1)

                    val startX = down.position.x.coerceIn(0f, widthPx)
                    val startY = down.position.y
                    val downIdx = indexForX(startX)
                    val currentSel = latestSelectedIndex
                    val activeCenterX = pillAnim.value * slotWidth + slotWidth / 2f
                    val grabbedSelected = abs(startX - activeCenterX) <= slotWidth * 0.55f
                    val grabOffsetPx = if (grabbedSelected) startX - activeCenterX else 0f

                    var startedDrag = false
                    var tapCancelled = false
                    var lastEmittedIdx = currentSel
                    var currentFrac = pillAnim.value

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!change.pressed) {
                                if (startedDrag) {
                                    val finalIdx = currentFrac.roundToInt().coerceIn(0, count - 1)
                                    activeDragFraction = null
                                    targetIndex = finalIdx
                                    hoveredIndex = finalIdx
                                    if (finalIdx != latestSelectedIndex) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnSelect(finalIdx)
                                    }
                                } else if (!tapCancelled) {
                                    val upIdx = indexForX(change.position.x.coerceIn(0f, widthPx))
                                    if (upIdx == downIdx) {
                                        targetIndex = downIdx
                                        hoveredIndex = downIdx
                                        if (downIdx != latestSelectedIndex) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestOnSelect(downIdx)
                                        }
                                    }
                                }
                                break
                            }

                            val x = change.position.x.coerceIn(0f, widthPx)
                            val dx = x - startX
                            val dy = change.position.y - startY

                            if (!startedDrag && abs(dy) > verticalSlop && abs(dy) > abs(dx) * 1.2f) {
                                // Yield vertical gesture to parent LazyColumn
                                tapCancelled = true
                                break
                            }

                            if (grabbedSelected) {
                                if (!startedDrag && abs(dx) > horizontalSlop && abs(dx) >= abs(dy)) {
                                    startedDrag = true
                                }

                                if (startedDrag) {
                                    val nextFrac = ((x - grabOffsetPx - slotWidth / 2f) / slotWidth)
                                        .coerceIn(0f, maxIndexF)
                                    currentFrac = nextFrac
                                    activeDragFraction = nextFrac
                                    val nearestIdx = nextFrac.roundToInt().coerceIn(0, count - 1)
                                    hoveredIndex = nearestIdx
                                    if (nearestIdx != lastEmittedIdx) {
                                        lastEmittedIdx = nearestIdx
                                        targetIndex = nearestIdx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnSelect(nearestIdx)
                                    }
                                    change.consume()
                                }
                            } else {
                                if (abs(dx) > tapSlop || abs(dy) > tapSlop) {
                                    tapCancelled = true
                                }
                                if (abs(dx) > horizontalSlop && abs(dx) >= abs(dy)) {
                                    change.consume()
                                }
                            }
                        }
                    } finally {
                        if (activeDragFraction != null) {
                            val settleIdx = currentFrac.roundToInt().coerceIn(0, count - 1)
                            activeDragFraction = null
                            targetIndex = settleIdx
                            hoveredIndex = settleIdx
                        }
                    }
                }
            },
    ) {
        val slotWidthDp = maxWidth / options.size
        val slotWidthPx = with(density) { slotWidthDp.toPx() }
        val activeIndex = if (activeDragFraction != null) hoveredIndex else targetIndex

        Box(
            modifier = Modifier
                .offset {
                    val frac = activeDragFraction ?: pillAnim.value
                    val maxOffsetPx = (constraints.maxWidth - slotWidthPx.roundToInt()).coerceAtLeast(0)
                    val xPx = (frac * slotWidthPx).roundToInt().coerceIn(0, maxOffsetPx)
                    IntOffset(xPx, 0)
                }
                .width(slotWidthDp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(pillColor),
        )

        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == activeIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.textPrimary else colors.textSecondary,
                    label = "segText_$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = textColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun OneUiSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = OneUiTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(OneUiPillShape)
            .background(colors.inputBackground)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun OneUiFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = OneUiTheme.colors.accent,
) {
    val colors = OneUiTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else colors.cardElevated,
        label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else colors.textSecondary,
        label = "chipFg",
    )
    Box(
        modifier = modifier
            .clip(OneUiPillShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun OneUiStatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(OneUiPillShape)
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun OneUiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = OneUiTheme.colors.accent,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = OneUiPillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
        ),
        modifier = modifier.height(50.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = Color.White,
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun OneUiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = OneUiTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = OneUiPillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.cardElevated,
            contentColor = colors.textPrimary,
        ),
        modifier = modifier.height(50.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
fun OneUiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supportingText: String? = null,
) {
    val colors = OneUiTheme.colors
    var passwordVisible by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.inputBackground)
                .border(0.7.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textTertiary,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (isPassword) {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
    }
}

/**
 * One UI style bottom-anchored Alert Dialog for effortless thumb reachability.
 */
@Composable
fun OneUiBottomDialog(
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = "Отмена",
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = OneUiTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.card,
                border = BorderStroke(0.5.dp, colors.border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    if (content != null) {
                        Spacer(Modifier.height(16.dp))
                        content()
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OneUiSecondaryButton(
                            text = dismissText,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        OneUiPrimaryButton(
                            text = confirmText,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            containerColor = if (isDestructive) colors.danger else colors.accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OneUiErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = OneUiTheme.colors
    OneUiGroupCard(
        modifier = modifier,
        containerColor = colors.dangerContainer,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text("Повтор", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun OneUiEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = OneUiTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.cardElevated),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            OneUiPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
