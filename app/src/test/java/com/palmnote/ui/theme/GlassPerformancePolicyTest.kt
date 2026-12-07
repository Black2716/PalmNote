package com.palmnote.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassPerformancePolicyTest {
    @Test
    fun `low ram legacy and small memory devices use flat fallback`() {
        assertEquals(GlassPerformanceTier.MINIMAL, resolveGlassPerformanceTier(true, 512, 35))
        assertEquals(GlassPerformanceTier.MINIMAL, resolveGlassPerformanceTier(false, 512, 28))
        assertEquals(GlassPerformanceTier.MINIMAL, resolveGlassPerformanceTier(false, 127, 35))
    }

    @Test
    fun `moderate devices use reduced effects`() {
        assertEquals(GlassPerformanceTier.REDUCED, resolveGlassPerformanceTier(false, 160, 35))
        assertEquals(GlassPerformanceTier.REDUCED, resolveGlassPerformanceTier(false, 256, 32))
    }

    @Test
    fun `recent devices with memory headroom use full glass treatment`() {
        assertEquals(GlassPerformanceTier.FULL, resolveGlassPerformanceTier(false, 256, 35))
    }
}
