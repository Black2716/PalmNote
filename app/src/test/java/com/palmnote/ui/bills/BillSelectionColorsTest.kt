package com.palmnote.ui.bills

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.palmnote.ui.theme.BackgroundDark
import com.palmnote.ui.theme.BackgroundLight
import com.palmnote.ui.theme.ModuleBill
import org.junit.Assert.assertTrue
import org.junit.Test

class BillSelectionColorsTest {
    @Test
    fun `selected foreground is at least readable against bill colors`() {
        listOf(
            ModuleBill.copy(alpha = 0.85f),
            Color(0xFF2D4A3E).copy(alpha = 0.85f),
            Color(0xFFEA4335).copy(alpha = 0.85f),
            Color(0xFF34A853).copy(alpha = 0.85f),
            Color(0xFF4285F4).copy(alpha = 0.85f),
            Color(0xFFEA4335),
            Color(0xFF34A853),
            Color(0xFF4285F4)
        ).forEach { background ->
            listOf(BackgroundLight, BackgroundDark).forEach { surface ->
                val foreground = billSelectionContentColor(background, surface)
                val renderedBackground = background.compositeOver(surface)
                val luminance = renderedBackground.luminance()
                val foregroundLuminance = foreground.luminance()
                val ratio = (maxOf(luminance, foregroundLuminance) + 0.05f) /
                    (minOf(luminance, foregroundLuminance) + 0.05f)
                assertTrue(
                    "$foreground on $background over $surface has contrast $ratio",
                    ratio >= 4.5f
                )
            }
        }
    }
}
