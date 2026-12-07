package com.palmnote.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class GlassSurfaceMaterial { CONTENT, CHROME }

/** Rendering budget for shared glass surfaces. Lower tiers keep the same palette and layout. */
enum class GlassPerformanceTier {
    FULL,
    REDUCED,
    MINIMAL
}

/** Centralized glass tokens; ordinary content surfaces stay opaque and shadow-free. */
object GlassTokens {
    val chromeRadius = 16.dp
    val contentRadius = 16.dp
    val strokeWidth = 1.dp
    val chromeElevation = 2.dp
    val accentControlForeground = Color(0xFF2B1A0F)

    /** Anchored app bars stay nearly opaque so scroll content never compromises title contrast. */
    fun topBarAlpha(tier: GlassPerformanceTier): Float = when (tier) {
        GlassPerformanceTier.FULL -> 0.94f
        GlassPerformanceTier.REDUCED -> 0.97f
        GlassPerformanceTier.MINIMAL -> 1f
    }

    /** Modal content keeps a near-solid backing; only FULL/REDUCED expose a faint backdrop tint. */
    fun modalAlpha(tier: GlassPerformanceTier): Float = when (tier) {
        GlassPerformanceTier.FULL -> 0.97f
        GlassPerformanceTier.REDUCED -> 0.985f
        GlassPerformanceTier.MINIMAL -> 1f
    }

    fun chromeAlpha(isDark: Boolean, tier: GlassPerformanceTier): Float = when (tier) {
        GlassPerformanceTier.FULL -> if (isDark) 0.70f else 0.80f
        GlassPerformanceTier.REDUCED -> if (isDark) 0.86f else 0.90f
        GlassPerformanceTier.MINIMAL -> 1f
    }

    fun contentStroke(isDark: Boolean): Color = if (isDark) {
        OutlineDark.copy(alpha = 0.45f)
    } else {
        OutlineLight.copy(alpha = 0.55f)
    }

    fun chromeStroke(isDark: Boolean, tier: GlassPerformanceTier): Color = when {
        tier == GlassPerformanceTier.MINIMAL -> if (isDark) OutlineDark else OutlineLight
        isDark -> Color.White.copy(alpha = if (tier == GlassPerformanceTier.FULL) 0.14f else 0.10f)
        else -> Color.White.copy(alpha = if (tier == GlassPerformanceTier.FULL) 0.42f else 0.28f)
    }

    fun highlightAlpha(isDark: Boolean, tier: GlassPerformanceTier): Float = when (tier) {
        GlassPerformanceTier.FULL -> if (isDark) 0.12f else 0.24f
        GlassPerformanceTier.REDUCED -> if (isDark) 0.08f else 0.14f
        GlassPerformanceTier.MINIMAL -> 0f
    }
}

/**
 * Conservative device policy. FULL enables translucent chrome and its small elevation only;
 * no tier enables per-item blur or a backdrop shader.
 */
fun resolveGlassPerformanceTier(
    isLowRamDevice: Boolean,
    memoryClassMb: Int,
    sdkInt: Int
): GlassPerformanceTier = when {
    isLowRamDevice || memoryClassMb < 128 || sdkInt < Build.VERSION_CODES.Q -> GlassPerformanceTier.MINIMAL
    memoryClassMb < 192 || sdkInt < Build.VERSION_CODES.TIRAMISU -> GlassPerformanceTier.REDUCED
    else -> GlassPerformanceTier.FULL
}

fun detectGlassPerformanceTier(context: Context): GlassPerformanceTier {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    return resolveGlassPerformanceTier(
        isLowRamDevice = activityManager?.isLowRamDevice ?: true,
        memoryClassMb = activityManager?.memoryClass ?: 128,
        sdkInt = Build.VERSION.SDK_INT
    )
}

/** Defaults to reduced when a glass component is used outside [PalmNoteTheme]. */
val LocalGlassPerformanceTier = staticCompositionLocalOf { GlassPerformanceTier.REDUCED }
