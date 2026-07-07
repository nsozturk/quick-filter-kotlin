package dev.nsozturk.quickfilter.core

object FilterSelectors {

    fun facetOptionValue(sel: Selection, facetId: String): List<String> = sel.options[facetId] ?: emptyList()

    fun facetRangeValue(sel: Selection, facetId: String): RangeValue = sel.ranges[facetId] ?: RangeValue()

    fun isFacetActive(sel: Selection, facet: Facet): Boolean = if (facet.kind == FacetKind.RANGE) {
        !(sel.ranges[facet.id]?.isEmpty ?: true)
    } else {
        (sel.options[facet.id]?.size ?: 0) > 0
    }

    fun facetCount(sel: Selection, facet: Facet): Int = if (facet.kind == FacetKind.RANGE) {
        val range = sel.ranges[facet.id]
        if (range == null || range.isEmpty) 0 else 1
    } else {
        sel.options[facet.id]?.size ?: 0
    }

    fun activeCount(sel: Selection, facets: List<Facet>): Int = facets.count { isFacetActive(sel, it) }

    /**
     * Overlays drafts on top of committed -- the "live preview" used to drive the debounced
     * result-count query while a panel/dropdown is open but not yet applied. Every key present
     * in drafts (options or ranges) overwrites the corresponding committed key; committed itself
     * is left untouched.
     */
    fun effectiveSelection(state: FilterState): Selection {
        val options = state.committed.options.toMutableMap()
        for ((facetId, value) in state.drafts.options) {
            options[facetId] = value
        }
        val ranges = state.committed.ranges.toMutableMap()
        for ((facetId, value) in state.drafts.ranges) {
            ranges[facetId] = value
        }
        return Selection(options = options, ranges = ranges)
    }

    fun resolveApplyMode(facet: Facet, fallback: ApplyMode? = null): ApplyMode {
        facet.applyMode?.let { return it }
        fallback?.let { return it }
        return if (facet.kind == FacetKind.TOGGLE) ApplyMode.INSTANT else ApplyMode.DEFERRED
    }
}
