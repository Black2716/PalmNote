package com.palmnote.ui.bills

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** Pick the higher-contrast black/white foreground for a saturated bill type color. */
internal fun billSelectionContentColor(background: Color, surface: Color): Color {
    val renderedBackground = background.compositeOver(surface)
    val luminance = renderedBackground.luminance()
    val whiteContrast = 1.05f / (luminance + 0.05f)
    val blackContrast = (luminance + 0.05f) / 0.05f
    return if (whiteContrast >= blackContrast) Color.White else Color.Black
}
