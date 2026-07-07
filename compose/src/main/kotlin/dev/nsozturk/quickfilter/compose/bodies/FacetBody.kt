package dev.nsozturk.quickfilter.compose.bodies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.core.FacetKind
import dev.nsozturk.quickfilter.core.FilterStore

/**
 * Compose port of `<FacetBody>`: routes to [RangeBody] for `RANGE` facets, [CheckboxListBody]
 * for everything else (`SINGLE`/`MULTI`/`TOGGLE`).
 */
@Composable
fun FacetBody(store: FilterStore, facetId: String, modifier: Modifier = Modifier) {
    val filterState by store.state.collectAsStateWithLifecycle()
    val kind = remember(filterState, facetId) { store.facet(facetId)?.kind }

    if (kind == FacetKind.RANGE) {
        RangeBody(store = store, facetId = facetId, modifier = modifier)
    } else {
        CheckboxListBody(store = store, facetId = facetId, modifier = modifier)
    }
}
