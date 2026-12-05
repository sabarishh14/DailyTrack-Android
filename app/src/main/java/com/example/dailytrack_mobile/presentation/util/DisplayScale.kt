package com.example.dailytrack_mobile.presentation.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import kotlin.math.min

/**
 * How far the app follows the phone's Display size and Font size settings.
 *
 * At the largest Display size Android zooms in until the screen is only about
 * 320dp across, and Font size goes up to 2× on Android 14+. The layouts here
 * are built for 360dp and up, so past that rows get squeezed, labels wrap a
 * letter at a time and text is cut off. So the app follows both settings up to
 * a point: it still comes out bigger than the phone's default, with the room
 * it was designed for.
 *
 * Applied in each activity's attachBaseContext, so dialogs, sheets and menus,
 * which open in windows of their own, get the same scale as the screen behind.
 */
object DisplayScale {

    /** The narrowest the Display size setting may make the screen, in dp. */
    const val MIN_SCREEN_WIDTH_DP = 360

    /** The largest Font size the app follows; Android's own "Largest" before 14. */
    const val MAX_FONT_SCALE = 1.3f

    private const val DP_DENSITY = 160 // DisplayMetrics.DENSITY_DEFAULT

    /** [base] with the caps applied; [base] itself when the phone is within them. */
    fun wrap(base: Context): Context {
        val current = base.resources.configuration
        // The screen's short side rather than the window's, so split screen
        // doesn't shrink the app; only the Display size setting does.
        val screen = Resources.getSystem().displayMetrics
        val density = cappedDensityDpi(current.densityDpi, min(screen.widthPixels, screen.heightPixels))
        val fontScale = cappedFontScale(current.fontScale)
        if (density == current.densityDpi && fontScale == current.fontScale) return base

        // Only what changes; everything else follows the phone.
        val override = Configuration()
        if (fontScale != current.fontScale) override.fontScale = fontScale
        if (density != current.densityDpi) {
            override.densityDpi = density
            // Screen sizes in dp follow the density, or the app's own size
            // checks (and the sheets sized from screen height) would read the old ones.
            override.screenWidthDp = rescaledDp(current.screenWidthDp, current.densityDpi, density)
            override.screenHeightDp = rescaledDp(current.screenHeightDp, current.densityDpi, density)
            override.smallestScreenWidthDp = rescaledDp(current.smallestScreenWidthDp, current.densityDpi, density)
        }
        return base.createConfigurationContext(override)
    }

    /**
     * The density that keeps a screen [shortSidePx] across at least
     * [MIN_SCREEN_WIDTH_DP] wide; [densityDpi] when it already is. Never raises it.
     */
    internal fun cappedDensityDpi(densityDpi: Int, shortSidePx: Int): Int {
        if (densityDpi <= 0 || shortSidePx <= 0) return densityDpi
        val fitting = shortSidePx * DP_DENSITY / MIN_SCREEN_WIDTH_DP
        return min(densityDpi, fitting)
    }

    internal fun cappedFontScale(fontScale: Float): Float =
        if (fontScale > MAX_FONT_SCALE) MAX_FONT_SCALE else fontScale

    /** A size in dp at [fromDpi], measured again at [toDpi]. 0 (not known) stays 0. */
    internal fun rescaledDp(dp: Int, fromDpi: Int, toDpi: Int): Int =
        if (dp <= 0 || toDpi <= 0) dp else (dp.toLong() * fromDpi / toDpi).toInt()
}
