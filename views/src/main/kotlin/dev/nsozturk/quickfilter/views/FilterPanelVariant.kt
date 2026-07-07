package dev.nsozturk.quickfilter.views

/** The two ways [FilterSidePanelView] can present its facet groups. */
enum class FilterPanelVariant {
    /** A master list of facet groups that swaps to a detail (facet body) view on tap, with a
     * back button returning to the master list. */
    DRILLDOWN,

    /** A narrow rail of facet groups always shown side-by-side with the active group's detail. */
    MASTER_DETAIL,
}
