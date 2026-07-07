package dev.nsozturk.quickfilter.core

import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FilterStore-level tests. These need kotlinx-coroutines-test's runTest/TestScope since the
 * store launches a coroutine (scope.launch) to drive the debounced result-count fetch.
 */
class FilterStoreTest {

    private val colorFacet = Facet(
        id = "color",
        label = "Color",
        kind = FacetKind.MULTI,
        options = listOf(FacetOption("red", "Red"), FacetOption("blue", "Blue"), FacetOption("green", "Green")),
    )

    private val sortFacet = Facet(
        id = "sort",
        label = "Sort",
        kind = FacetKind.SINGLE,
        options = listOf(FacetOption("newest", "Newest"), FacetOption("price_asc", "Price: low to high")),
    )

    private val inStockFacet = Facet(id = "inStock", label = "In stock", kind = FacetKind.TOGGLE)

    // 5. Select-all then clear round-trips correctly through FilterStore.selectAll + clearFacet.
    @Test
    fun `select all then clear facet round trips through store`() = runTest {
        val store = FilterStore(facets = listOf(colorFacet), chips = emptyList(), scope = this)

        store.selectAll("color")
        assertEquals(listOf("red", "blue", "green"), store.optionValue("color"), "deferred draft holds the selection")
        assertFalse(store.selection.options.containsKey("color"), "not committed yet")

        store.commitFacet("color")
        assertEquals(listOf("red", "blue", "green"), store.selection.options["color"])

        store.clearFacet("color")
        assertEquals(emptyList(), store.optionValue("color"))

        store.commitFacet("color")
        assertFalse(store.selection.options.containsKey("color"), "clearing then committing removes the key")
    }

    // 12. Controlled-mode sync fires onSelectionChange exactly once for a genuinely new value and
    // is a no-op when called again with the identical value (regression test for sync-oscillation).
    @Test
    fun `controlled selection sync fires once for new value and is a no-op for identical value`() = runTest {
        var callCount = 0
        var lastValue: Selection? = null
        val store = FilterStore(
            facets = listOf(colorFacet),
            chips = emptyList(),
            selection = Selection.EMPTY,
            onSelectionChange = {
                callCount++
                lastValue = it
            },
            scope = this,
        )

        val newSelection = Selection(options = mapOf("color" to listOf("red")))
        store.syncControlledSelection(newSelection)
        assertEquals(1, callCount)
        assertEquals(newSelection, lastValue)
        assertEquals(newSelection, store.selection)

        // Regression: calling again with the identical value must NOT dispatch or fire the callback again.
        store.syncControlledSelection(newSelection)
        assertEquals(1, callCount, "must not fire again for an identical value")

        val anotherSelection = Selection(options = mapOf("color" to listOf("blue")))
        store.syncControlledSelection(anotherSelection)
        assertEquals(2, callCount, "a genuinely new value fires exactly once more")
    }

    // 15. Chip badge derivation: ACTION chip with no explicit badge shows activeCount by default;
    // DROPDOWN chip with no explicit badge shows that facet's own facetCount by default.
    @Test
    fun `chip badge derivation defaults to active count for action chips and facet count for dropdown chips`() = runTest {
        val committed = Selection(options = mapOf("color" to listOf("red", "blue", "green")))
        val store = FilterStore(
            facets = listOf(colorFacet, sortFacet),
            chips = emptyList(),
            defaultSelection = committed,
            scope = this,
        )

        val actionChip = ChipSpec(facetId = "color", kind = ChipKind.ACTION, badge = null)
        assertEquals(1, store.chipState(actionChip).badge, "only color is active -> activeCount == 1")

        val dropdownChip = ChipSpec(facetId = "color", kind = ChipKind.DROPDOWN, badge = null)
        assertEquals(3, store.chipState(dropdownChip).badge, "color's own facetCount == 3")
    }

    // Debounced result count: LOADING while waiting out resultCountDebounceMs, then READY with
    // the resolver's value, computed off FilterSelectors.effectiveSelection.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `debounced result count transitions to loading then ready after resolver resolves`() = runTest {
        val store = FilterStore(
            facets = listOf(colorFacet),
            chips = emptyList(),
            resultCountDebounceMs = 300,
            resolveResultCount = { selection -> selection.options["color"]?.size ?: 0 },
            scope = this,
        )

        store.dispatch(FilterAction.InstantSetOptions("color", listOf("red", "blue")))
        runCurrent()
        assertEquals(FilterStore.ResultCountState.Status.LOADING, store.resultCount.value.status)

        advanceTimeBy(301)
        runCurrent()

        assertEquals(FilterStore.ResultCountState.Status.READY, store.resultCount.value.status)
        assertEquals(2, store.resultCount.value.count)
    }

    // toggleOption routes to Instant dispatch for TOGGLE facets (default INSTANT) and Draft
    // dispatch otherwise (default DEFERRED).
    @Test
    fun `toggle option routes through instant or deferred dispatch based on apply mode`() = runTest {
        val store = FilterStore(facets = listOf(colorFacet, inStockFacet), chips = emptyList(), scope = this)

        store.toggleOption("color", "red")
        assertTrue(store.state.value.drafts.options.containsKey("color"), "MULTI facet defaults to deferred")
        assertFalse(store.selection.options.containsKey("color"), "not committed yet")

        store.toggleOption("inStock", "true")
        assertEquals(listOf("true"), store.selection.options["inStock"], "TOGGLE facet applies instantly")
    }

    // chipTapped: ACTION chips configured to open a side panel open the panel; otherwise they open
    // their facet's dropdown (also covers DROPDOWN/SEGMENT chip kinds).
    @Test
    fun `chip tapped opens panel for action chip configured to open side panel, opens dropdown otherwise`() = runTest {
        val panelStore = FilterStore(facets = listOf(colorFacet), chips = emptyList(), scope = this)
        panelStore.chipTapped(ChipSpec(facetId = "color", kind = ChipKind.ACTION, opens = Presentation.SIDE_PANEL))
        assertTrue(panelStore.panelOpen)
        assertEquals(null, panelStore.openDropdownFacetId)

        val dropdownStore = FilterStore(facets = listOf(colorFacet), chips = emptyList(), scope = this)
        dropdownStore.chipTapped(ChipSpec(facetId = "color", kind = ChipKind.ACTION, opens = null))
        assertEquals("color", dropdownStore.openDropdownFacetId)
        assertFalse(dropdownStore.panelOpen)
    }

    // chipRemoved dispatches RemoveFacet, clearing the facet from committed selection.
    @Test
    fun `chip removed clears the facet from committed selection`() = runTest {
        val committed = Selection(options = mapOf("color" to listOf("red")))
        val store = FilterStore(facets = listOf(colorFacet), chips = emptyList(), defaultSelection = committed, scope = this)

        store.chipRemoved(ChipSpec(facetId = "color", kind = ChipKind.DROPDOWN, removable = true))

        assertFalse(store.selection.options.containsKey("color"))
    }
}
