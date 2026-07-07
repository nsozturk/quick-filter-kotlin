package dev.nsozturk.quickfilter.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Pure reducer + selector tests -- no coroutines involved, so these run as plain synchronous
 * JVM unit tests. FilterStore-specific behavior (debounce, controlled-mode sync) lives in
 * FilterStoreTest.kt since it needs kotlinx-coroutines-test.
 */
class FilterReducerTest {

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

    private val priceFacet = Facet(id = "price", label = "Price", kind = FacetKind.RANGE, min = 0.0, max = 1000.0)

    private val inStockFacet = Facet(id = "inStock", label = "In stock", kind = FacetKind.TOGGLE)

    // 1. Instant toggle on a TOGGLE facet applies immediately; toggling again removes the key entirely.
    @Test
    fun `instant toggle applies immediately and removes key on second toggle`() {
        val initial = FilterState.initial()

        val afterFirst = FilterReducer.reduce(
            initial,
            FilterAction.InstantToggleOption("inStock", "true", multi = false),
        )
        assertEquals(listOf("true"), afterFirst.committed.options["inStock"])

        val afterSecond = FilterReducer.reduce(
            afterFirst,
            FilterAction.InstantToggleOption("inStock", "true", multi = false),
        )
        assertFalse(afterSecond.committed.options.containsKey("inStock"), "key must be ABSENT, not just emptied")
    }

    // 2. Opening a dropdown seeds its draft from committed; draft mutation doesn't affect committed
    // until CommitFacet; committing moves it over and clears the draft.
    @Test
    fun `opening dropdown seeds draft, mutation is isolated, commit promotes and clears draft`() {
        val committedColor = FilterState.initial(Selection(options = mapOf("color" to listOf("red"))))

        val opened = FilterReducer.reduce(committedColor, FilterAction.OpenDropdown("color"))
        assertEquals("color", opened.ui.openDropdownFacetId)
        assertEquals(listOf("red"), opened.drafts.options["color"])

        val mutated = FilterReducer.reduce(
            opened,
            FilterAction.DraftToggleOption("color", "blue", multi = true),
        )
        assertEquals(listOf("red", "blue"), mutated.drafts.options["color"])
        assertEquals(listOf("red"), mutated.committed.options["color"], "committed must be untouched by draft edits")

        val committed = FilterReducer.reduce(mutated, FilterAction.CommitFacet("color"))
        assertEquals(listOf("red", "blue"), committed.committed.options["color"])
        assertFalse(committed.drafts.options.containsKey("color"), "draft must be cleared after commit")
    }

    // 3. Closing a dropdown without committing discards the draft; committed unaffected.
    @Test
    fun `closing dropdown without committing discards draft`() {
        val committedColor = FilterState.initial(Selection(options = mapOf("color" to listOf("red"))))
        val opened = FilterReducer.reduce(committedColor, FilterAction.OpenDropdown("color"))
        val mutated = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("green")))

        val closed = FilterReducer.reduce(mutated, FilterAction.CloseDropdown)

        assertNull(closed.ui.openDropdownFacetId)
        assertFalse(closed.drafts.options.containsKey("color"))
        assertEquals(listOf("red"), closed.committed.options["color"], "committed must be unaffected")
    }

    // 4. SINGLE-kind facet: selecting a different option replaces; tapping the same option clears it.
    @Test
    fun `single kind facet replaces selection and clears on repeat tap`() {
        val state = FilterState.initial()

        val selected = FilterReducer.reduce(
            state,
            FilterAction.DraftToggleOption("sort", "newest", multi = false),
        )
        assertEquals(listOf("newest"), selected.drafts.options["sort"])

        val replaced = FilterReducer.reduce(
            selected,
            FilterAction.DraftToggleOption("sort", "price_asc", multi = false),
        )
        assertEquals(listOf("price_asc"), replaced.drafts.options["sort"], "must replace, not append")

        val cleared = FilterReducer.reduce(
            replaced,
            FilterAction.DraftToggleOption("sort", "price_asc", multi = false),
        )
        assertEquals(emptyList(), cleared.drafts.options["sort"], "tapping the same option again clears it")
    }

    // 6. Range facet: setting min/max applies; setting back to RangeValue() removes the key.
    @Test
    fun `range facet set and clear removes key from committed`() {
        val state = FilterState.initial()

        val withRange = FilterReducer.reduce(
            state,
            FilterAction.InstantSetRange("price", RangeValue(min = 10.0, max = 200.0)),
        )
        assertEquals(RangeValue(10.0, 200.0), withRange.committed.ranges["price"])

        val cleared = FilterReducer.reduce(withRange, FilterAction.InstantSetRange("price", RangeValue()))
        assertFalse(cleared.committed.ranges.containsKey("price"), "empty range must remove the key")
    }

    // 7. CommitAll applies every facet currently touched in drafts in one shot.
    @Test
    fun `commit all applies every facet touched in drafts`() {
        val state = FilterState.initial()
        val opened = FilterReducer.reduce(state, FilterAction.OpenPanel(PanelSide.RIGHT, "color"))
        val colorEdited = FilterReducer.reduce(
            opened,
            FilterAction.DraftSetOptions("color", listOf("red", "blue")),
        )
        val priceEdited = FilterReducer.reduce(
            colorEdited,
            FilterAction.DraftSetRange("price", RangeValue(min = 5.0, max = 50.0)),
        )

        val committedAll = FilterReducer.reduce(priceEdited, FilterAction.CommitAll)

        assertEquals(listOf("red", "blue"), committedAll.committed.options["color"])
        assertEquals(RangeValue(5.0, 50.0), committedAll.committed.ranges["price"])
        assertTrue(committedAll.drafts.options.isEmpty() && committedAll.drafts.ranges.isEmpty())
    }

    // 8. ClosePanel without an Apply discards ALL open drafts.
    @Test
    fun `close panel without apply discards all open drafts`() {
        val state = FilterState.initial()
        val opened = FilterReducer.reduce(state, FilterAction.OpenPanel(PanelSide.LEFT, "color"))
        val colorEdited = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("red")))
        val priceEdited = FilterReducer.reduce(
            colorEdited,
            FilterAction.DraftSetRange("price", RangeValue(min = 1.0, max = 2.0)),
        )

        val closed = FilterReducer.reduce(priceEdited, FilterAction.ClosePanel)

        assertEquals(Selection.EMPTY, closed.drafts)
        assertTrue(closed.committed.options.isEmpty() && closed.committed.ranges.isEmpty())
        assertFalse(closed.ui.panel.open)
        assertEquals("color", closed.ui.panel.activeGroupId, "side/activeGroupId are preserved, only open flips")
    }

    // 9. activeCount/facetCount selectors are correct for a mix of option-based and range facets.
    @Test
    fun `active count and facet count selectors for mixed facets`() {
        val selection = Selection(
            options = mapOf("color" to listOf("red", "blue"), "sort" to emptyList()),
            ranges = mapOf("price" to RangeValue(min = 10.0, max = null)),
        )
        val facets = listOf(colorFacet, sortFacet, priceFacet, inStockFacet)

        assertEquals(2, FilterSelectors.facetCount(selection, colorFacet))
        assertEquals(0, FilterSelectors.facetCount(selection, sortFacet))
        assertEquals(1, FilterSelectors.facetCount(selection, priceFacet))
        assertEquals(0, FilterSelectors.facetCount(selection, inStockFacet))

        assertTrue(FilterSelectors.isFacetActive(selection, colorFacet))
        assertFalse(FilterSelectors.isFacetActive(selection, sortFacet))
        assertTrue(FilterSelectors.isFacetActive(selection, priceFacet))
        assertFalse(FilterSelectors.isFacetActive(selection, inStockFacet))

        // color + price are active => 2
        assertEquals(2, FilterSelectors.activeCount(selection, facets))
    }

    // 10. effectiveSelection overlays an open draft on top of committed, leaving committed untouched.
    @Test
    fun `effective selection overlays draft on top of committed without mutating committed`() {
        val committed = Selection(options = mapOf("color" to listOf("red")))
        val state = FilterState(committed = committed)
        val opened = FilterReducer.reduce(state, FilterAction.OpenDropdown("color"))
        val mutated = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("green")))

        val effective = FilterSelectors.effectiveSelection(mutated)

        assertEquals(listOf("green"), effective.options["color"], "preview reflects the draft")
        assertEquals(listOf("red"), mutated.committed.options["color"], "committed itself is untouched")
    }

    // 11. resolveApplyMode: TOGGLE defaults to INSTANT, everything else DEFERRED; explicit
    // facet.applyMode always wins over both the fallback and the kind-based default.
    @Test
    fun `resolve apply mode defaults and explicit override`() {
        assertEquals(ApplyMode.INSTANT, FilterSelectors.resolveApplyMode(inStockFacet))
        assertEquals(ApplyMode.DEFERRED, FilterSelectors.resolveApplyMode(colorFacet))

        assertEquals(ApplyMode.DEFERRED, FilterSelectors.resolveApplyMode(inStockFacet, fallback = ApplyMode.DEFERRED))
        assertEquals(ApplyMode.INSTANT, FilterSelectors.resolveApplyMode(colorFacet, fallback = ApplyMode.INSTANT))

        val explicit = colorFacet.copy(applyMode = ApplyMode.INSTANT)
        assertEquals(
            ApplyMode.INSTANT,
            FilterSelectors.resolveApplyMode(explicit, fallback = ApplyMode.DEFERRED),
            "explicit facet.applyMode wins over both fallback and kind default",
        )
    }

    // 13. removeFacet clears the facet from BOTH committed and drafts.
    @Test
    fun `remove facet clears both committed and drafts`() {
        val committed = Selection(options = mapOf("color" to listOf("red")))
        val state = FilterState(committed = committed)
        val opened = FilterReducer.reduce(state, FilterAction.OpenDropdown("color"))
        val mutated = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("blue")))

        val removed = FilterReducer.reduce(mutated, FilterAction.RemoveFacet("color"))

        assertFalse(removed.committed.options.containsKey("color"))
        assertFalse(removed.drafts.options.containsKey("color"))
    }

    // 14. clearAll resets both committed and drafts to empty.
    @Test
    fun `clear all resets both committed and drafts`() {
        val committed = Selection(options = mapOf("color" to listOf("red")))
        val state = FilterState(committed = committed)
        val opened = FilterReducer.reduce(state, FilterAction.OpenDropdown("color"))
        val mutated = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("blue")))

        val cleared = FilterReducer.reduce(mutated, FilterAction.ClearAll)

        assertEquals(Selection.EMPTY, cleared.committed)
        assertEquals(Selection.EMPTY, cleared.drafts)
    }

    // OpenPanel keeps the currently active group when the action doesn't specify one.
    @Test
    fun `open panel keeps current active group when action doesn't specify one`() {
        val state = FilterState.initial()
        val openedWithGroup = FilterReducer.reduce(state, FilterAction.OpenPanel(PanelSide.RIGHT, "color"))
        val closed = FilterReducer.reduce(openedWithGroup, FilterAction.ClosePanel)

        val reopened = FilterReducer.reduce(closed, FilterAction.OpenPanel(side = null, activeGroupId = null))

        assertEquals("color", reopened.ui.panel.activeGroupId, "must keep the prior group, not clear it")
        assertTrue(reopened.ui.panel.open)
    }

    // Switching the active group in a master-detail panel seeds that group's draft.
    @Test
    fun `set panel group seeds draft for the new group`() {
        val committed = Selection(options = mapOf("sort" to listOf("newest")))
        val state = FilterState(committed = committed)

        val switched = FilterReducer.reduce(state, FilterAction.SetPanelGroup("sort"))

        assertEquals("sort", switched.ui.panel.activeGroupId)
        assertEquals(listOf("newest"), switched.drafts.options["sort"], "switching group seeds its draft")
    }

    // DraftClearFacet clears both the option list AND the range for that facet, still as a draft.
    @Test
    fun `draft clear facet clears both options and range in draft`() {
        val state = FilterState.initial()
        val opened = FilterReducer.reduce(state, FilterAction.OpenDropdown("color"))
        val edited = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("red")))

        val clearedDraft = FilterReducer.reduce(edited, FilterAction.DraftClearFacet("color"))

        assertEquals(emptyList(), clearedDraft.drafts.options["color"])
        assertEquals(RangeValue(), clearedDraft.drafts.ranges["color"])
        assertTrue(clearedDraft.committed.options.isEmpty(), "still a draft, not committed")
    }

    // A sheet presentation seeds every open section's draft from committed in one shot.
    @Test
    fun `seed drafts seeds multiple facets at once`() {
        val committed = Selection(
            options = mapOf("color" to listOf("red"), "sort" to listOf("newest")),
            ranges = mapOf("price" to RangeValue(min = 1.0, max = 2.0)),
        )
        val state = FilterState(committed = committed)

        val seeded = FilterReducer.reduce(state, FilterAction.SeedDrafts(listOf("color", "sort", "price")))

        assertEquals(listOf("red"), seeded.drafts.options["color"])
        assertEquals(listOf("newest"), seeded.drafts.options["sort"])
        assertEquals(RangeValue(1.0, 2.0), seeded.drafts.ranges["price"])
    }

    // CommitFacet only commits the touched facet, leaving other open drafts untouched.
    @Test
    fun `commit facet only commits touched draft keys leaving others untouched`() {
        val state = FilterState.initial()
        val opened = FilterReducer.reduce(state, FilterAction.OpenPanel(PanelSide.RIGHT, "color"))
        val colorEdited = FilterReducer.reduce(opened, FilterAction.DraftSetOptions("color", listOf("red")))
        val priceEdited = FilterReducer.reduce(
            colorEdited,
            FilterAction.DraftSetRange("price", RangeValue(min = 1.0, max = 2.0)),
        )

        val colorCommitted = FilterReducer.reduce(priceEdited, FilterAction.CommitFacet("color"))

        assertEquals(listOf("red"), colorCommitted.committed.options["color"])
        assertFalse(colorCommitted.drafts.options.containsKey("color"))
        assertEquals(RangeValue(1.0, 2.0), colorCommitted.drafts.ranges["price"], "price draft is untouched")
        assertFalse(colorCommitted.committed.ranges.containsKey("price"), "price was never committed")
    }
}
