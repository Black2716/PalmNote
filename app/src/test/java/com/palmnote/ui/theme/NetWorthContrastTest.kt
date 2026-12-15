package com.palmnote.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetWorthContrastTest {

    @Test
    fun `normal net worth card keeps the established income color`() {
        assertEquals(IncomeGreenLight, netWorthIncomeColor(Color(0xFF0891B2), darkTheme = false))
    }

    @Test
    fun `low contrast custom card color uses a readable income foreground`() {
        val yellowCard = Color(0xFFFFCA28)
        val foreground = netWorthIncomeColor(yellowCard, darkTheme = false)

        assertNotEquals(IncomeGreenLight, foreground)
        assertTrue(
            "income foreground should remain distinguishable across the card gradient",
            worstGradientContrast(foreground, yellowCard, darkTheme = false) >= 2f
        )
    }

    private fun worstGradientContrast(foreground: Color, cardColor: Color, darkTheme: Boolean): Float {
        val surface = if (darkTheme) BackgroundDark else BackgroundLight
        val gradientEnd = cardColor.copy(alpha = 0.85f).compositeOver(surface)
        return minOf(contrast(foreground, cardColor), contrast(foreground, gradientEnd))
    }

    private fun contrast(foreground: Color, background: Color): Float {
        val foregroundLuminance = foreground.luminance()
        val backgroundLuminance = background.luminance()
        val lighter = maxOf(foregroundLuminance, backgroundLuminance)
        val darker = minOf(foregroundLuminance, backgroundLuminance)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
