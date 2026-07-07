package dev.nsozturk.quickfilter.views

import android.content.Context
import dev.nsozturk.quickfilter.core.Facet
import dev.nsozturk.quickfilter.core.FacetKind

/** Returns the right [FacetBodyView] implementation for a given [Facet.kind]. */
object FacetBodyViewFactory {
    fun create(context: Context, facet: Facet): FacetBodyView = when (facet.kind) {
        FacetKind.RANGE -> RangeBodyView(context)
        FacetKind.SINGLE, FacetKind.MULTI, FacetKind.TOGGLE -> CheckboxListBodyView(context)
    }
}
