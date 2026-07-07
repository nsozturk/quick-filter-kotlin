package dev.nsozturk.quickfilter.views

import android.graphics.Color

/**
 * Parses a [dev.nsozturk.quickfilter.core.QuickFilterColors] string value into an Android color
 * int. Supports `#RRGGBB` / `#RRGGBBAA` (delegated to [Color.parseColor]) and the CSS
 * `rgba(r, g, b, a)` / `rgb(r, g, b)` form used by `QuickFilterColors.backdrop` -- a syntax
 * `Color.parseColor` does not understand natively.
 */
internal fun parseThemeColor(value: String): Int {
    val trimmed = value.trim()
    if (trimmed.startsWith("rgba(", ignoreCase = true) || trimmed.startsWith("rgb(", ignoreCase = true)) {
        val inner = trimmed.substringAfter('(').substringBeforeLast(')')
        val parts = inner.split(',').map { it.trim() }
        val r = parts.getOrNull(0)?.toFloatOrNull()?.toInt()?.coerceIn(0, 255) ?: 0
        val g = parts.getOrNull(1)?.toFloatOrNull()?.toInt()?.coerceIn(0, 255) ?: 0
        val b = parts.getOrNull(2)?.toFloatOrNull()?.toInt()?.coerceIn(0, 255) ?: 0
        val a = parts.getOrNull(3)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
        return Color.argb((a * 255f).toInt(), r, g, b)
    }
    return Color.parseColor(trimmed)
}
