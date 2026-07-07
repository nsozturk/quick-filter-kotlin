package dev.nsozturk.quickfilter.views

import android.content.Context
import kotlin.math.min
import kotlin.math.roundToInt

/** Converts a dp value (as used throughout [dev.nsozturk.quickfilter.core.QuickFilterTheme]) to px. */
internal fun Double.dpToPx(context: Context): Float = (this * context.resources.displayMetrics.density).toFloat()

internal fun dpToPxInt(dp: Double, context: Context): Int = dp.dpToPx(context).roundToInt()

/**
 * Clamps a raw corner-radius (already in px) so it never exceeds half of the ACTUAL, final
 * measured size of the view it's being applied to.
 *
 * This is a direct, defensive port of a lesson learned the hard way on the sibling Swift/UIKit
 * port of this same library: `theme.radius.chip == 999.0` is the CSS/React-Native "pill"
 * convention -- a radius intentionally larger than half the view's size, which CSS auto-clamps
 * to render a full capsule. iOS's `CALayer.cornerRadius` does NOT auto-clamp the way CSS does;
 * passing 999 straight into it on a small (~80x36pt) button produced a degenerate rounded-rect
 * mask that clipped the ENTIRE view to nothing -- invisible chips, many hours lost bisecting it.
 *
 * Android's Skia-based canvas is generally more forgiving than CALayer here, but do not assume
 * it's safe by default: always run any theme radius through this clamp before handing it to
 * `GradientDrawable.cornerRadius` / `RoundRectShape` / etc., and always compute [widthPx] /
 * [heightPx] from the view's REAL measured size (e.g. in `onSizeChanged`, after layout) --
 * never a hardcoded guess, and never at construction time when a view may still be 0x0.
 */
internal fun clampCornerRadiusPx(rawRadiusPx: Float, widthPx: Int, heightPx: Int): Float {
    if (widthPx <= 0 || heightPx <= 0) return rawRadiusPx
    return min(rawRadiusPx, min(widthPx, heightPx) / 2f)
}
