package com.example.dailytrack_mobile

import com.example.dailytrack_mobile.presentation.util.DisplayScale
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayScaleTest {

    @Test
    fun `largest display size on a 1080px phone is brought back to 360dp`() {
        // Android's largest Display size makes a 1080px screen 320dp wide: 540dpi.
        val capped = DisplayScale.cappedDensityDpi(densityDpi = 540, shortSidePx = 1080)
        assertEquals(480, capped)
        assertEquals(360, 1080 * 160 / capped)
    }

    @Test
    fun `largest display size on a 1440px phone is brought back to 360dp`() {
        val capped = DisplayScale.cappedDensityDpi(densityDpi = 720, shortSidePx = 1440)
        assertEquals(640, capped)
    }

    @Test
    fun `default and slightly larger display sizes are left alone`() {
        assertEquals(420, DisplayScale.cappedDensityDpi(densityDpi = 420, shortSidePx = 1080)) // 411dp
        assertEquals(474, DisplayScale.cappedDensityDpi(densityDpi = 474, shortSidePx = 1080)) // 364dp
        assertEquals(480, DisplayScale.cappedDensityDpi(densityDpi = 480, shortSidePx = 1080)) // 360dp exactly
    }

    @Test
    fun `smaller display sizes are never made bigger`() {
        assertEquals(360, DisplayScale.cappedDensityDpi(densityDpi = 360, shortSidePx = 1080))
    }

    @Test
    fun `unknown sizes leave the density alone`() {
        assertEquals(540, DisplayScale.cappedDensityDpi(densityDpi = 540, shortSidePx = 0))
        assertEquals(0, DisplayScale.cappedDensityDpi(densityDpi = 0, shortSidePx = 1080))
    }

    @Test
    fun `font scale is followed up to the cap`() {
        assertEquals(1.0f, DisplayScale.cappedFontScale(1.0f))
        assertEquals(1.15f, DisplayScale.cappedFontScale(1.15f))
        assertEquals(1.3f, DisplayScale.cappedFontScale(1.3f))
        assertEquals(1.3f, DisplayScale.cappedFontScale(1.5f))
        assertEquals(1.3f, DisplayScale.cappedFontScale(2.0f))
        assertEquals(0.85f, DisplayScale.cappedFontScale(0.85f))
    }

    @Test
    fun `screen sizes in dp follow the new density`() {
        assertEquals(360, DisplayScale.rescaledDp(320, fromDpi = 540, toDpi = 480))
        assertEquals(720, DisplayScale.rescaledDp(640, fromDpi = 540, toDpi = 480))
        assertEquals(0, DisplayScale.rescaledDp(0, fromDpi = 540, toDpi = 480))
    }
}
