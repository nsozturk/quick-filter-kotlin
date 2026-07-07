package dev.nsozturk.quickfilter.views

import android.content.Context
import android.widget.LinearLayout
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * Common shape every facet-editing body view (checkbox list, numeric range) implements, so
 * dropdown/panel/sheet containers can swap between them without knowing which concrete one
 * they're holding.
 */
abstract class FacetBodyView(context: Context) : LinearLayout(context) {

    /** One-time setup for a specific [facetId]; call [refresh] afterwards on every subsequent
     * [FilterStore.state] emission to re-sync the widget tree (selection state, labels, etc). */
    abstract fun bind(store: FilterStore, facetId: String, theme: QuickFilterTheme, strings: QuickFilterStrings)

    /** Re-syncs this body's rendered content from the store's current draft/committed values. */
    abstract fun refresh()
}
