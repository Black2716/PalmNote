package com.palmnote.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.palmnote.ui.theme.GlassPerformanceTier
import com.palmnote.ui.theme.LocalGlassPerformanceTier
import com.palmnote.ui.theme.LocalIsDarkTheme
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.roundToInt

@Composable
internal fun LiquidGlassBottomBar(items: List<BottomNavItem>, selectedIndex: Int, onTabSelected: (Int) -> Unit) {
    if (items.isEmpty()) return
    val pill = remember(items.size) { NavPillMotion(selectedIndex) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dark = LocalIsDarkTheme.current
    val tier = LocalGlassPerformanceTier.current
    val surface = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary
    val direction = if (rtl) -1f else 1f
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(selectedIndex, pill.dragging) {
        if (!pill.dragging) pill.settleAt(selectedIndex)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp)
            .height(62.dp)
            .graphicsLayer {
                shape = CircleShape
                shadowElevation = if (tier == GlassPerformanceTier.FULL) 5.dp.toPx() else 0f
            }
            .glassRail(surface, dark)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val slotWidth = maxWidth / items.size
        GlassLens(
            pill = pill,
            modifier = Modifier.padding(start = 4.dp).width(slotWidth - 8.dp).height(48.dp),
            appearance = LensAppearance(dark, surface, accent, tier),
            slotWidth = slotWidth,
            direction = direction,
            selectedIndex = selectedIndex
        )
        NavTabRow(items, selectedIndex, onTabSelected, pill, direction, haptics)
    }
}

@Composable
private fun NavTabRow(
    items: List<BottomNavItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    pill: NavPillMotion,
    direction: Float,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val route by rememberUpdatedState(selectedIndex)
    val select by rememberUpdatedState(onTabSelected)
    Row(
        modifier = Modifier.fillMaxWidth().fillMaxHeight().selectableGroup()
            .pointerInput(pill, direction, items.size) {
                val tracker = VelocityTracker()
                val step = (size.width.toFloat() / items.size).coerceAtLeast(1f)
                var hapticIndex = pill.position.roundToInt()
                try {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            hapticIndex = pill.position.roundToInt()
                            pill.startDrag()
                        },
                        onDragCancel = { pill.finishDrag(route) },
                        onDragEnd = {
                            // Settle to the position actually reached by the finger. Predicting extra
                            // travel from release velocity can skip tabs and looks like a double jump.
                            val target = pill.position.roundToInt().coerceIn(items.indices)
                            pill.finishDrag(target)
                            if (target != route) select(target)
                        },
                        onHorizontalDrag = { change, dx ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val velocity = direction * tracker.calculateVelocity().x / step
                            pill.updateDragVelocity(velocity)
                            pill.dragBy(direction * dx / step, items.lastIndex)
                            val crossedIndex = pill.position.roundToInt().coerceIn(items.indices)
                            if (crossedIndex != hapticIndex) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hapticIndex = crossedIndex
                            }
                            change.consume()
                        }
                    )
                } finally {
                    if (pill.dragging) pill.finishDrag(route)
                }
            }
    ) {
        items.forEachIndexed { index, item ->
            GlassNavTab(item, selectedIndex == index, Modifier.weight(1f)) { select(index) }
        }
    }
}

// A gesture previews a position. Only the route changes the committed selection.
private class NavPillMotion(initialIndex: Int) {
    private val anchor = Animatable(initialIndex.toFloat())
    private var heldPosition by mutableFloatStateOf(initialIndex.toFloat())
    private var showingHeldPosition by mutableStateOf(false)
    // Kept until the route state catches up with a gesture release. This prevents the
    // drag-finished effect from briefly settling back to the previous tab.
    private var pendingTarget: Int? = null
    var dragVelocity by mutableFloatStateOf(0f)
        private set
    var dragging by mutableStateOf(false)
        private set
    val position: Float get() = if (showingHeldPosition) heldPosition else anchor.value

    fun startDrag() {
        heldPosition = position
        showingHeldPosition = true
        dragVelocity = 0f
        pendingTarget = null
        dragging = true
    }

    fun dragBy(delta: Float, maxIndex: Int) {
        val proposed = heldPosition + delta
        val resisted = when {
            proposed < 0f -> proposed * EDGE_RESISTANCE
            proposed > maxIndex -> maxIndex + (proposed - maxIndex) * EDGE_RESISTANCE
            else -> proposed
        }
        heldPosition = resisted.coerceIn(-EDGE_OVERSHOOT, maxIndex + EDGE_OVERSHOOT)
    }

    fun updateDragVelocity(velocity: Float) {
        dragVelocity = velocity.coerceIn(-MAX_RELEASE_VELOCITY, MAX_RELEASE_VELOCITY)
    }

    fun finishDrag(targetIndex: Int) {
        pendingTarget = targetIndex
        dragVelocity = 0f
        dragging = false
    }

    suspend fun settleAt(index: Int) {
        val target = pendingTarget ?: index
        if (showingHeldPosition) {
            anchor.snapTo(heldPosition)
            showingHeldPosition = false
        }
        if (anchor.value != target.toFloat()) {
            anchor.animateTo(
                targetValue = target.toFloat(),
                animationSpec = spring(dampingRatio = 1f, stiffness = 500f)
            )
        }
        if (pendingTarget == target) pendingTarget = null
    }

    private companion object {
        const val EDGE_RESISTANCE = 0.18f
        const val EDGE_OVERSHOOT = 0.16f
        const val MAX_RELEASE_VELOCITY = 8f
    }
}

private data class LensAppearance(
    val dark: Boolean,
    val surface: Color,
    val accent: Color,
    val tier: GlassPerformanceTier
)

@Composable
private fun GlassLens(
    pill: NavPillMotion,
    modifier: Modifier,
    appearance: LensAppearance,
    slotWidth: Dp,
    direction: Float,
    selectedIndex: Int
) {
    val squeeze = animateFloatAsState(
        targetValue = if (pill.dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 650f),
        label = "Glass lens squeeze"
    )
    Box(
        modifier.graphicsLayer {
            // Motion changes layer properties only. The cached material and tab labels do not redraw per step.
            val slot = pill.position
            val held = squeeze.value
            val speedStretch = (abs(pill.dragVelocity) * 0.012f).coerceAtMost(0.12f)
            val travelDirection = sign(selectedIndex - slot)
            translationX = direction * slot * slotWidth.toPx()
            translationY = -2.5.dp.toPx() * held
            scaleX = 1f + speedStretch + held * 0.025f
            scaleY = 1f - speedStretch * 0.42f - held * 0.045f
            rotationZ = travelDirection * speedStretch * 2f
        }.glassLensMaterial(appearance)
    )
}

private fun Modifier.glassRail(surface: Color, dark: Boolean): Modifier = drawWithCache {
    val canvas = lerp(surface, if (dark) Color(0xFF26313B) else Color(0xFFF9FCFE), 0.78f)
    val fill = Brush.verticalGradient(
        0f to lerp(canvas, Color.White, if (dark) 0.11f else 0.72f).copy(alpha = 0.97f),
        0.40f to canvas.copy(alpha = 0.94f),
        1f to lerp(canvas, Color(0xFF788C9E), if (dark) 0.04f else 0.18f).copy(alpha = 0.96f)
    )
    val rim = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (dark) 0.32f else 0.96f),
        0.47f to Color.White.copy(alpha = if (dark) 0.06f else 0.42f),
        1f to Color(0xFF26394D).copy(alpha = if (dark) 0.52f else 0.23f)
    )
    val line = 1.dp.toPx()
    val radius = size.height / 2f
    onDrawBehind {
        drawRoundRect(fill, cornerRadius = CornerRadius(radius))
        drawRoundRect(rim, Offset(line / 2, line / 2), Size(size.width - line, size.height - line),
            CornerRadius(radius - line / 2), style = Stroke(line))
    }
}

private fun Modifier.glassLensMaterial(appearance: LensAppearance): Modifier = drawWithCache {
    val dark = appearance.dark
    val surface = appearance.surface
    val accent = appearance.accent
    val tier = appearance.tier
    val light = Color.White
    val depth = lerp(accent, Color(0xFF405D76), 0.6f)
    val body = lerp(surface, accent, if (dark) 0.34f else 0.15f)
    val inset = 2.dp.toPx()
    val radius = size.height / 2f
    val fill = Brush.verticalGradient(
        0f to lerp(body, light, if (dark) 0.33f else 0.85f),
        0.22f to lerp(body, light, if (dark) 0.12f else 0.55f),
        0.68f to body,
        1f to lerp(body, depth, if (dark) 0.34f else 0.16f),
        startY = inset,
        endY = size.height - inset
    )
    val edge = Brush.linearGradient(
        0f to light.copy(alpha = if (dark) 0.80f else 0.98f),
        0.38f to light.copy(alpha = if (dark) 0.35f else 0.88f),
        0.71f to depth.copy(alpha = if (dark) 0.48f else 0.46f),
        1f to lerp(accent, light, 0.64f).copy(alpha = 0.82f),
        end = Offset(size.width * 0.66f, size.height)
    )
    val innerGlint = Brush.verticalGradient(
        0f to light.copy(alpha = if (dark) 0.20f else 0.60f),
        0.5f to Color.Transparent,
        1f to light.copy(alpha = if (dark) 0.35f else 0.69f)
    )
    val lensSize = Size(size.width - inset * 2, size.height - inset * 2)
    val lensOrigin = Offset(inset, inset)
    val lensRadius = CornerRadius(radius - inset)
    val edgeWidth = 1.dp.toPx()
    val innerInset = inset + edgeWidth * 1.65f
    val innerSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
    onDrawBehind {
        if (tier != GlassPerformanceTier.MINIMAL) {
            drawRoundRect(depth.copy(alpha = if (dark) 0.25f else 0.14f), Offset(inset / 2, inset * 1.6f),
                Size(size.width - inset, lensSize.height + inset / 2), lensRadius)
        }
        drawRoundRect(fill, lensOrigin, lensSize, lensRadius)
        drawRoundRect(edge, lensOrigin, lensSize, lensRadius, style = Stroke(edgeWidth))
        if (tier != GlassPerformanceTier.MINIMAL) {
            drawRoundRect(innerGlint, Offset(innerInset, innerInset), innerSize,
                CornerRadius(radius - innerInset), style = Stroke(edgeWidth * 0.65f))
        }
    }
}

@Composable
private fun GlassNavTab(item: BottomNavItem, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalIsDarkTheme.current
    val inactive = colors.onSurfaceVariant
    val active = lerp(item.activeColor, colors.onSurface, if (dark) 0.46f else 0.33f)
    val iconScale = animateFloatAsState(
        targetValue = if (selected) 1.06f else 0.96f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 520f),
        label = "Tab icon scale"
    )
    Box(
        modifier = modifier.fillMaxHeight().selectable(
            selected = selected,
            interactionSource = null,
            indication = null, // Use the glass lens instead of the default rectangular ripple.
            role = Role.Tab,
            onClick = onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(25.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = null,
                    tint = if (selected) active else inactive,
                    modifier = Modifier.size(item.iconSize).graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = scaleX
                    }
                )
            }
            Text(
                text = stringResource(item.labelRes),
                modifier = Modifier.padding(horizontal = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) colors.onSurface else inactive,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
