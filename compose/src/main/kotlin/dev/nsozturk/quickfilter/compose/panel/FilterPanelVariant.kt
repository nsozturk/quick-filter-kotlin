package dev.nsozturk.quickfilter.compose.panel

/**
 * How [FilterSidePanel] lays out its facet groups. Pure UI-layer concern -- `:core` has no
 * opinion on presentation, so this lives here rather than in `FilterStore`.
 */
enum class FilterPanelVariant {
    /** One master list of groups; tapping a group drills into its [dev.nsozturk.quickfilter.compose.bodies.FacetBody]. */
    DRILLDOWN,

    /** An always-visible [SidePanelRail] alongside the active group's [dev.nsozturk.quickfilter.compose.bodies.FacetBody]. */
    MASTER_DETAIL,
}
