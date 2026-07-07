package dev.nsozturk.quickfilter.compose.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Parses the `#RRGGBB` / `#RRGGBBAA` hex strings and the CSS `rgba(r,g,b,a)` / `rgb(r,g,b)`
 * strings produced by [dev.nsozturk.quickfilter.core.QuickFilterColors] into a Compose [Color].
 *
 * Mirrors the manual parser written for the SwiftUI port (`Color+QuickFilter.swift`) channel
 * for channel, rather than relying on `android.graphics.Color.parseColor` -- that platform
 * helper expects alpha-*first* `#AARRGGBB`, while [dev.nsozturk.quickfilter.core.QuickFilterTheme]
 * hex strings are alpha-*last* (`#RRGGBBAA`), so reusing it here would silently swap channels.
 */
fun String.asQuickFilterColor(): Color {
    val trimmed = trim()
    return when {
        trimmed.startsWith("#") -> parseHexQuickFilterColor(trimmed)
        trimmed.startsWith("rgba(") || trimmed.startsWith("rgb(") -> parseRgbaQuickFilterColor(trimmed)
        else -> Color.Black
    }
}

private fun parseHexQuickFilterColor(hex: String): Color {
    val value = hex.removePrefix("#")
    return when (value.length) {
        8 -> {
            val rgba = value.toLong(16)
            val r = ((rgba shr 24) and 0xFF).toFloat() / 255f
            val g = ((rgba shr 16) and 0xFF).toFloat() / 255f
            val b = ((rgba shr 8) and 0xFF).toFloat() / 255f
            val a = (rgba and 0xFF).toFloat() / 255f
            Color(red = r, green = g, blue = b, alpha = a)
        }
        6 -> {
            val rgb = value.toLong(16)
            val r = ((rgb shr 16) and 0xFF).toFloat() / 255f
            val g = ((rgb shr 8) and 0xFF).toFloat() / 255f
            val b = (rgb and 0xFF).toFloat() / 255f
            Color(red = r, green = g, blue = b, alpha = 1f)
        }
        else -> Color.Black
    }
}

private fun parseRgbaQuickFilterColor(value: String): Color {
    val inner = value
        .removePrefix("rgba(")
        .removePrefix("rgb(")
        .removeSuffix(")")
    val nums = inner.split(",").mapNotNull { it.trim().toDoubleOrNull() }
    if (nums.size < 3) return Color.Black
    val alpha = if (nums.size >= 4) nums[3] else 1.0
    return Color(
        red = (nums[0] / 255).toFloat(),
        green = (nums[1] / 255).toFloat(),
        blue = (nums[2] / 255).toFloat(),
        alpha = alpha.toFloat(),
    )
}

/**
 * Builds a pill/rounded-corner [RoundedCornerShape] from a raw theme radius value (dp).
 *
 * Defensive note (see the module's port history): a raw, oversized corner radius applied
 * directly as a `CALayer.cornerRadius` on the iOS/UIKit port produced a fully-degenerate,
 * invisible mask, because CALayer does not clamp the radius to the view's actual bounds.
 * Jetpack Compose's [RoundedCornerShape] does not have that failure mode -- the shape is
 * rasterized against the real measured size at draw time and an oversized radius safely
 * degenerates into a plain "stadium" pill instead of vanishing. [referenceSizeDp], when
 * supplied, still clamps the effective radius to half of it as a belt-and-suspenders guard;
 * it is optional precisely because Compose does not require it to render correctly.
 */
fun quickFilterCornerShape(radiusDp: Double, referenceSizeDp: Dp? = null): RoundedCornerShape {
    val raw = radiusDp.dp
    val effective = if (referenceSizeDp != null) minOf(raw, referenceSizeDp / 2) else raw
    return RoundedCornerShape(effective)
}
