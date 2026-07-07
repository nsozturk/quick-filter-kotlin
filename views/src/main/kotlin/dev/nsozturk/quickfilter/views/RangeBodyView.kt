package dev.nsozturk.quickfilter.views

import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme
import dev.nsozturk.quickfilter.core.RangeValue

/** The default body for RANGE facets: Min/Max numeric inputs plus a row of preset shortcuts. */
class RangeBodyView(context: Context) : FacetBodyView(context) {

    private val minInput = EditText(context)
    private val maxInput = EditText(context)
    private val presetsRow = LinearLayout(context).apply { orientation = HORIZONTAL }

    private var store: FilterStore? = null
    private var facetId: String = ""
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var suppressWatchers = false

    init {
        orientation = VERTICAL

        val inputsRow = LinearLayout(context).apply { orientation = HORIZONTAL }
        val numberInputType = InputType.TYPE_CLASS_NUMBER or
            InputType.TYPE_NUMBER_FLAG_DECIMAL or
            InputType.TYPE_NUMBER_FLAG_SIGNED
        minInput.inputType = numberInputType
        maxInput.inputType = numberInputType
        inputsRow.addView(minInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        inputsRow.addView(maxInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(inputsRow, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(presetsRow, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        minInput.onTextChanged { commitFromInputs() }
        maxInput.onTextChanged { commitFromInputs() }
    }

    override fun bind(store: FilterStore, facetId: String, theme: QuickFilterTheme, strings: QuickFilterStrings) {
        this.store = store
        this.facetId = facetId
        this.theme = theme
        this.strings = strings

        minInput.hint = strings.priceMin
        maxInput.hint = strings.priceMax

        val facet = store.facet(facetId)
        presetsRow.removeAllViews()
        facet?.presets.orEmpty().forEach { preset ->
            val presetView = TextView(context).apply {
                text = preset.label
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener { store.setRange(facetId, RangeValue(preset.min, preset.max)) }
            }
            presetsRow.addView(presetView)
        }

        refresh()
    }

    override fun refresh() {
        val store = this.store ?: return
        val range = store.rangeValue(facetId)
        suppressWatchers = true
        val minText = range.min?.let(::formatRangeNumber).orEmpty()
        val maxText = range.max?.let(::formatRangeNumber).orEmpty()
        if (minInput.text.toString() != minText) minInput.setText(minText)
        if (maxInput.text.toString() != maxText) maxInput.setText(maxText)
        suppressWatchers = false
    }

    private fun commitFromInputs() {
        if (suppressWatchers) return
        val store = this.store ?: return
        val min = minInput.text.toString().toDoubleOrNull()
        val max = maxInput.text.toString().toDoubleOrNull()
        store.setRange(facetId, RangeValue(min, max))
    }

    private fun formatRangeNumber(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
}
