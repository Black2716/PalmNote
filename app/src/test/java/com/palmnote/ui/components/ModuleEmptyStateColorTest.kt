package com.palmnote.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ModuleEmptyStateColorTest {
    @Test
    fun `hint keeps full secondary text opacity`() {
        val color = Color(0xFF7A7570)
        assertEquals(color, moduleEmptyStateHintColor(color))
    }
}
