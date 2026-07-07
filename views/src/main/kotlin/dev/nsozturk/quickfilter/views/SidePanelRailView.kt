package dev.nsozturk.quickfilter.views

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * The narrow (~96dp) left/right rail used by [FilterSidePanelView]'s MASTER_DETAIL variant: one
 * row per facet group with a 2-line label, an active indicator bar, and a count badge.
 */
class SidePanelRailView(context: Context) : ScrollView(context) {

    private val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

    private var store: FilterStore? = null
    private var groupIds: List<String> = emptyList()
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var onGroupSelected: ((String) -> Unit)? = null

    init {
        isFillViewport = true
        isVerticalScrollBarEnabled = false
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    fun bind(
        store: FilterStore,
        groupIds: List<String>,
        theme: QuickFilterTheme,
        strings: QuickFilterStrings,
        onGroupSelected: (String) -> Unit,
    ) {
        this.store = store
        this.groupIds = groupIds
        this.theme = theme
        this.strings = strings
        this.onGroupSelected = onGroupSelected
        setBackgroundColor(parseThemeColor(theme.colors.surfaceAlt))
        rebuild()
    }

    /** Re-syncs row selection/count after a [FilterStore.state] emission. */
    fun refresh() = rebuild()

    private fun rebuild() {
        val store = this.store ?: return
        val activeGroupId = store.activePanelGroupId
        column.removeAllViews()
        for (facetId in groupIds) {
            val facet = store.facet(facetId) ?: continue
            val isActive = facetId == activeGroupId
            val count = store.facetCount(facetId)
            column.addView(buildRow(facet.label, count, isActive, facetId))
        }
    }

    private fun buildRow(label: String, count: Int, isActive: Boolean, facetId: String): View {
        val padY = dpToPxInt(12.0, context)
        val padX = dpToPxInt(8.0, context)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            setPadding(padX, padY, padX, padY)
            setOnClickListener { onGroupSelected?.invoke(facetId) }
        }

        val indicator = View(context)
        indicator.setBackgroundColor(
            if (isActive) parseThemeColor(theme.colors.chipActiveBorder) else Color.TRANSPARENT,
        )
        row.addView(indicator, LinearLayout.LayoutParams(dpToPxInt(3.0, context), LinearLayout.LayoutParams.MATCH_PARENT))

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPxInt(8.0, context), 0, 0, 0)
        }
        val labelView = TextView(context).apply {
            text = label
            maxLines = 2
            setTextColor(parseThemeColor(if (isActive) theme.colors.text else theme.colors.textMuted))
        }
        textColumn.addView(labelView)
        if (count > 0) {
            val countView = TextView(context).apply {
                text = strings.facetCount(count)
                setTextColor(parseThemeColor(theme.colors.accent))
            }
            textColumn.addView(countView)
        }
        row.addView(
            textColumn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
        )
        return row
    }
}
