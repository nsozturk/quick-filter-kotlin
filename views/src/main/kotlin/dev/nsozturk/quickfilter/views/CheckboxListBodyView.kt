package dev.nsozturk.quickfilter.views

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import dev.nsozturk.quickfilter.core.FacetKind
import dev.nsozturk.quickfilter.core.FacetOption
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * The default body for SINGLE/MULTI/TOGGLE facets: an optional search box, an optional
 * "select all"/"clear all" toggle (MULTI facets with `selectAll == true`), and a 1- or
 * 2-column list of checkable option rows driven by [FilterStore.visibleOptions].
 */
class CheckboxListBodyView(context: Context) : FacetBodyView(context) {

    private val searchInput = EditText(context)
    private val selectAllToggle = TextView(context)
    private val optionsContainer = LinearLayout(context).apply { orientation = VERTICAL }

    private var store: FilterStore? = null
    private var facetId: String = ""
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var searchQuery: String = ""

    init {
        orientation = VERTICAL
        addView(searchInput, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(selectAllToggle, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(optionsContainer, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        searchInput.onTextChanged { text ->
            searchQuery = text
            renderOptions()
        }
        selectAllToggle.setOnClickListener {
            val store = this.store ?: return@setOnClickListener
            val facet = store.facet(facetId) ?: return@setOnClickListener
            val total = facet.options?.size ?: 0
            val selected = store.optionValue(facetId).size
            if (total > 0 && selected >= total) store.clearFacet(facetId) else store.selectAll(facetId)
        }
    }

    override fun bind(store: FilterStore, facetId: String, theme: QuickFilterTheme, strings: QuickFilterStrings) {
        this.store = store
        this.facetId = facetId
        this.theme = theme
        this.strings = strings
        searchQuery = ""
        searchInput.setText("")

        val facet = store.facet(facetId)
        searchInput.visibility = if (facet?.searchable == true) VISIBLE else GONE
        searchInput.hint = strings.searchPlaceholder(facet?.label.orEmpty())
        selectAllToggle.visibility = if (facet?.selectAll == true && facet.kind == FacetKind.MULTI) VISIBLE else GONE

        refresh()
    }

    override fun refresh() {
        val store = this.store ?: return
        val facet = store.facet(facetId) ?: return
        if (facet.selectAll && facet.kind == FacetKind.MULTI) {
            val total = facet.options?.size ?: 0
            val selected = store.optionValue(facetId).size
            selectAllToggle.text = if (total > 0 && selected >= total) strings.clearAll else strings.selectAll
        }
        renderOptions()
    }

    private fun renderOptions() {
        val store = this.store ?: return
        val facet = store.facet(facetId) ?: return
        optionsContainer.removeAllViews()
        val options = store.visibleOptions(facetId, searchQuery)
        val columns = facet.columns.coerceAtLeast(1)

        if (columns <= 1) {
            options.forEach { optionsContainer.addView(buildRow(it)) }
            return
        }

        val columnLayouts = (0 until columns).map { LinearLayout(context).apply { orientation = VERTICAL } }
        val outerRow = LinearLayout(context).apply { orientation = HORIZONTAL }
        columnLayouts.forEach { outerRow.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
        options.forEachIndexed { index, option -> columnLayouts[index % columns].addView(buildRow(option)) }
        optionsContainer.addView(outerRow)
    }

    private fun buildRow(option: FacetOption): View {
        val store = this.store
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val checkbox = CheckBox(context).apply {
            isChecked = store?.isOptionSelected(facetId, option.id) == true
            text = if (option.count != null) "${option.label} (${option.count})" else option.label
            setOnClickListener { store?.toggleOption(facetId, option.id) }
        }
        row.addView(checkbox)
        return row
    }
}
