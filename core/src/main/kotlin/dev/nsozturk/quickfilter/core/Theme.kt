package dev.nsozturk.quickfilter.core

enum class ColorScheme { LIGHT, DARK }

enum class ChipActiveStyle { FILL, OUTLINE }

data class QuickFilterColors(
    val accent: String,
    val accentText: String,
    val success: String,
    val surface: String,
    val surfaceAlt: String,
    val border: String,
    val text: String,
    val textMuted: String,
    val backdrop: String,
    val chipBg: String,
    val chipText: String,
    val chipActiveBg: String,
    val chipActiveBorder: String,
    val badgeBg: String,
    val badgeText: String,
    val cta: String,
    val ctaText: String,
)

data class QuickFilterRadius(val chip: Double, val panel: Double, val button: Double)

data class QuickFilterSpacing(val chipGapX: Double, val chipPadX: Double, val chipPadY: Double, val panelPad: Double)

data class QuickFilterTheme(
    val scheme: ColorScheme,
    val colors: QuickFilterColors,
    val radius: QuickFilterRadius,
    val spacing: QuickFilterSpacing,
    val chipActiveStyle: ChipActiveStyle,
)

object QuickFilterDefaultTheme {
    val light = QuickFilterTheme(
        scheme = ColorScheme.LIGHT,
        colors = QuickFilterColors(
            accent = "#2563EB",
            accentText = "#FFFFFF",
            success = "#16A34A",
            surface = "#FFFFFF",
            surfaceAlt = "#F3F4F6",
            border = "#E5E7EB",
            text = "#111827",
            textMuted = "#6B7280",
            backdrop = "rgba(0,0,0,0.4)",
            chipBg = "#F3F4F6",
            chipText = "#111827",
            chipActiveBg = "#EFF6FF",
            chipActiveBorder = "#2563EB",
            badgeBg = "#2563EB",
            badgeText = "#FFFFFF",
            cta = "#2563EB",
            ctaText = "#FFFFFF",
        ),
        radius = QuickFilterRadius(999.0, 16.0, 12.0),
        spacing = QuickFilterSpacing(8.0, 14.0, 8.0, 16.0),
        chipActiveStyle = ChipActiveStyle.OUTLINE,
    )

    val dark = QuickFilterTheme(
        scheme = ColorScheme.DARK,
        colors = QuickFilterColors(
            accent = "#3B82F6",
            accentText = "#FFFFFF",
            success = "#22C55E",
            surface = "#111317",
            surfaceAlt = "#1C1F26",
            border = "#2A2E37",
            text = "#F3F4F6",
            textMuted = "#9CA3AF",
            backdrop = "rgba(0,0,0,0.6)",
            chipBg = "#1C1F26",
            chipText = "#F3F4F6",
            chipActiveBg = "#172554",
            chipActiveBorder = "#3B82F6",
            badgeBg = "#3B82F6",
            badgeText = "#FFFFFF",
            cta = "#3B82F6",
            ctaText = "#FFFFFF",
        ),
        radius = QuickFilterRadius(999.0, 16.0, 12.0),
        spacing = QuickFilterSpacing(8.0, 14.0, 8.0, 16.0),
        chipActiveStyle = ChipActiveStyle.OUTLINE,
    )
}
