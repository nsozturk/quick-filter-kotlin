package dev.nsozturk.quickfilter.core

/** The shape of a single facet's values: single choice, multi choice, numeric range, or a boolean toggle. */
enum class FacetKind { SINGLE, MULTI, RANGE, TOGGLE }

/** Where a facet's editor surfaces in the UI. */
enum class Presentation { DROPDOWN, SIDE_PANEL }

/** Whether edits to a facet apply immediately (chips) or go through a draft/commit cycle (dropdowns, panels, sheets). */
enum class ApplyMode { INSTANT, DEFERRED }

/** Which edge a side panel slides in from. */
enum class PanelSide { LEFT, RIGHT }

/** The visual/interaction shape of a quick-filter chip. */
enum class ChipKind { ACTION, DROPDOWN, TOGGLE, SEGMENT }

/** What number, if any, a chip's badge shows by default. */
enum class ChipBadge { ACTIVE_COUNT, FACET_COUNT, NONE }

data class RangeValue(val min: Double? = null, val max: Double? = null) {
    val isEmpty: Boolean get() = min == null && max == null
}

/**
 * The single source of truth for filter values. `options` holds list-valued facets
 * (SINGLE/MULTI/TOGGLE); `ranges` holds RANGE facets. Key presence has meaning: see
 * the commit vs. draft setters in [FilterReducer].
 */
data class Selection(
    val options: Map<String, List<String>> = emptyMap(),
    val ranges: Map<String, RangeValue> = emptyMap(),
) {
    companion object {
        val EMPTY = Selection()
    }
}

data class FacetOption(val id: String, val label: String, val count: Int? = null)

data class RangePreset(val id: String, val label: String, val min: Double? = null, val max: Double? = null)

data class Facet(
    val id: String,
    val label: String,
    val kind: FacetKind,
    val options: List<FacetOption>? = null,
    val searchable: Boolean = false,
    val selectAll: Boolean = false,
    val columns: Int = 1,
    val min: Double? = null,
    val max: Double? = null,
    val step: Double? = null,
    val presets: List<RangePreset>? = null,
    val slider: Boolean = false,
    val presentation: Presentation? = null,
    val applyMode: ApplyMode? = null,
)

data class ChipSpec(
    val facetId: String,
    val kind: ChipKind,
    val label: String? = null,
    val optionId: String? = null,
    val badge: ChipBadge? = null,
    val removable: Boolean = false,
    val pinActiveFirst: Boolean = false,
    val opens: Presentation? = null,
)

data class PanelUIState(
    val open: Boolean = false,
    val side: PanelSide = PanelSide.RIGHT,
    val activeGroupId: String? = null,
)

data class FilterUIState(
    val openDropdownFacetId: String? = null,
    val panel: PanelUIState = PanelUIState(),
)

data class FilterState(
    val committed: Selection = Selection.EMPTY,
    val drafts: Selection = Selection.EMPTY,
    val ui: FilterUIState = FilterUIState(),
) {
    companion object {
        fun initial(selection: Selection? = null, defaultSide: PanelSide = PanelSide.RIGHT): FilterState =
            FilterState(
                committed = selection ?: Selection.EMPTY,
                ui = FilterUIState(panel = PanelUIState(side = defaultSide)),
            )
    }
}
