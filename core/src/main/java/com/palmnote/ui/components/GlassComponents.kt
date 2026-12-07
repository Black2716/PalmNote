package com.palmnote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.palmnote.ui.theme.GlassPerformanceTier
import com.palmnote.ui.theme.GlassSurfaceMaterial
import com.palmnote.ui.theme.GlassTokens
import com.palmnote.ui.theme.LocalGlassPerformanceTier
import com.palmnote.ui.theme.LocalIsDarkTheme

/**
 * Shared surface primitive. CHROME is reserved for floating navigation/controls; CONTENT is a
 * quiet grouped surface with no elevation or glass sheen. No realtime backdrop blur is claimed:
 * Compose's graphics-layer RenderEffect filters the layer itself, not the already-drawn backdrop.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    material: GlassSurfaceMaterial = GlassSurfaceMaterial.CONTENT,
    content: @Composable BoxScope.() -> Unit
) {
    val tier = LocalGlassPerformanceTier.current
    val isDark = LocalIsDarkTheme.current
    val chrome = material == GlassSurfaceMaterial.CHROME
    val alpha = if (chrome) GlassTokens.chromeAlpha(isDark, tier) else 1f
    val stroke = if (chrome) GlassTokens.chromeStroke(isDark, tier) else GlassTokens.contentStroke(isDark)
    val highlight = if (chrome) GlassTokens.highlightAlpha(isDark, tier) else 0f
    val elevation = if (chrome && tier == GlassPerformanceTier.FULL) GlassTokens.chromeElevation else 0.dp
    val fill = if (highlight > 0f) {
        Brush.verticalGradient(
            listOf(containerColor.copy(alpha = (alpha + highlight).coerceAtMost(1f)), containerColor.copy(alpha = alpha))
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier.background(containerColor.copy(alpha = alpha)))
            .border(GlassTokens.strokeWidth, stroke, shape),
        content = content
    )
}

/** Compatibility wrapper that delegates to ModuleCard, so it adds no nested glass/card shell. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    ModuleCard(modifier = modifier, tint = containerColor, shape = shape, contentPadding = contentPadding) {
        Box(content = content)
    }
}

/** Compact tinted badge, not a floating glass layer. */
@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = RoundedCornerShape(percent = 50),
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 6.dp
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor.copy(alpha = 0.72f))
            .border(GlassTokens.strokeWidth, GlassTokens.contentStroke(LocalIsDarkTheme.current), shape)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            color = contentColor,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** Row layout helper for actions hosted by a glass chrome surface. */
@Composable
fun GlassActionContent(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(modifier = modifier, content = content)
}
