package dev.nsozturk.quickfilter.views

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.nsozturk.quickfilter.core.ChipActiveStyle
import dev.nsozturk.quickfilter.core.ChipKind
import dev.nsozturk.quickfilter.core.ChipSpec
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * Renders a single quick-filter chip from a [ChipSpec] + its derived [FilterStore.ChipState]:
 * label, a chevron for DROPDOWN/SEGMENT kinds (rotated when open), a badge pill when
 * `badge > 0`, and a remove "x" for removable, active TOGGLE chips.
 *
 * Everything is built programmatically (no XML layout/resources) so this module stays a
 * drop-in library with no resource-merging surface to collide with a host app's.
 */
class ChipView(context: Context) : FrameLayout(context) {

    private val contentRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val labelView = TextView(context)
    private val chevronView = ImageView(context)
    private val badgeView = TextView(context)
    private val removeView = ImageView(context)

    private val chipBackground = GradientDrawable()
    private val badgeBackground = GradientDrawable().apply { shape = GradientDrawable.OVAL }

    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var spec: ChipSpec? = null
    private var state: FilterStore.ChipState? = null
    private var onTap: (() -> Unit)? = null
    private var onRemove: (() -> Unit)? = null

    /** Visible for testing: the corner radius actually applied to [chipBackground], after the
     * defensive clamp in [applyCornerRadius] -- see [clampCornerRadiusPx] for why this can never
     * just be `theme.radius.chip` verbatim. */
    internal var appliedCornerRadiusPx: Float = 0f
        private set

    init {
        background = chipBackground
        isClickable = true
        isFocusable = true

        chevronView.visibility = GONE
        badgeView.visibility = GONE
        removeView.visibility = GONE
        badgeView.background = badgeBackground
        badgeView.gravity = Gravity.CENTER
        badgeView.minWidth = dpToPxInt(18.0, context)
        badgeView.minHeight = dpToPxInt(18.0, context)

        val gapPx = dpToPxInt(ICON_GAP_DP, context)
        contentRow.addView(labelView)
        contentRow.addView(
            chevronView,
            LinearLayout.LayoutParams(dpToPxInt(12.0, context), dpToPxInt(12.0, context)).apply { marginStart = gapPx },
        )
        contentRow.addView(
            badgeView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dpToPxInt(18.0, context)).apply {
                marginStart = gapPx
            },
        )
        contentRow.addView(
            removeView,
            LinearLayout.LayoutParams(dpToPxInt(14.0, context), dpToPxInt(14.0, context)).apply { marginStart = gapPx },
        )
        addView(contentRow, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        setOnClickListener { onTap?.invoke() }
        removeView.setOnClickListener { onRemove?.invoke() }
    }

    /** Binds this chip to a concrete [spec]/[state]/[theme] and re-renders it synchronously. */
    fun bind(
        spec: ChipSpec,
        state: FilterStore.ChipState,
        theme: QuickFilterTheme,
        strings: QuickFilterStrings = QuickFilterStringsEn.strings,
        onTap: () -> Unit,
        onRemove: () -> Unit,
    ) {
        this.spec = spec
        this.state = state
        this.theme = theme
        this.strings = strings
        this.onTap = onTap
        this.onRemove = onRemove
        render()
    }

    private fun render() {
        val spec = this.spec ?: return
        val state = this.state ?: return

        labelView.text = state.label
        contentDescription = state.label

        val showChevron = spec.kind == ChipKind.DROPDOWN || spec.kind == ChipKind.SEGMENT
        chevronView.visibility = if (showChevron) VISIBLE else GONE
        chevronView.rotation = if (state.open) 180f else 0f

        badgeView.visibility = if (state.badge > 0) VISIBLE else GONE
        badgeView.text = state.badge.toString()

        val showRemove = spec.removable && state.active && spec.kind == ChipKind.TOGGLE
        removeView.visibility = if (showRemove) VISIBLE else GONE
        removeView.contentDescription = strings.removeLabel(state.label)

        applyColors(state)

        val padX = theme.spacing.chipPadX.dpToPx(context).toInt()
        val padY = theme.spacing.chipPadY.dpToPx(context).toInt()
        setPadding(padX, padY, padX, padY)

        // Corner radius depends on the theme (may have changed) as well as size; re-derive it
        // now using whatever the last known measured bounds were (0x0 before first layout, which
        // is harmless -- onSizeChanged will re-clamp for real once layout happens).
        applyCornerRadius(width, height)
    }

    private fun applyColors(state: FilterStore.ChipState) {
        val colors = theme.colors
        val textColor: Int
        val bgColor: Int
        var strokeColor: Int? = null

        if (state.active) {
            when (theme.chipActiveStyle) {
                // FILL: a solid accent-colored chip with contrasting text (like a selected
                // Material filter chip).
                ChipActiveStyle.FILL -> {
                    bgColor = parseThemeColor(colors.chipActiveBorder)
                    textColor = parseThemeColor(colors.accentText)
                }
                // OUTLINE: the light `chipActiveBg` tint as the fill, with the accent color used
                // for both the border stroke and the label (theme has no separate
                // "chipActiveText" token, so the border color doubles as the text color here).
                ChipActiveStyle.OUTLINE -> {
                    bgColor = parseThemeColor(colors.chipActiveBg)
                    textColor = parseThemeColor(colors.chipActiveBorder)
                    strokeColor = parseThemeColor(colors.chipActiveBorder)
                }
            }
        } else {
            bgColor = parseThemeColor(colors.chipBg)
            textColor = parseThemeColor(colors.chipText)
        }

        chipBackground.setColor(bgColor)
        if (strokeColor != null) {
            chipBackground.setStroke(dpToPxInt(1.0, context), strokeColor)
        } else {
            chipBackground.setStroke(0, 0)
        }

        labelView.setTextColor(textColor)
        chevronView.setImageDrawable(ChevronDrawable(textColor))
        removeView.setImageDrawable(RemoveIconDrawable(textColor))
        badgeBackground.setColor(parseThemeColor(colors.badgeBg))
        badgeView.setTextColor(parseThemeColor(colors.badgeText))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyCornerRadius(w, h)
    }

    private fun applyCornerRadius(widthPx: Int, heightPx: Int) {
        val rawPx = theme.radius.chip.dpToPx(context)
        val clamped = clampCornerRadiusPx(rawPx, widthPx, heightPx)
        chipBackground.cornerRadius = clamped
        appliedCornerRadiusPx = clamped
        // The badge is circular via GradientDrawable.OVAL, which adapts to its own bounds by
        // construction -- there is no radius value to clamp there, which sidesteps this exact
        // bug class entirely for the badge.
    }

    private companion object {
        const val ICON_GAP_DP = 6.0
    }
}
