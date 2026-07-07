package dev.nsozturk.quickfilter.core

sealed interface FilterAction {
    data class OpenDropdown(val facetId: String) : FilterAction
    data object CloseDropdown : FilterAction
    data class OpenPanel(val side: PanelSide?, val activeGroupId: String?) : FilterAction
    data object ClosePanel : FilterAction
    data class SetPanelGroup(val facetId: String?) : FilterAction

    data class SeedDraft(val facetId: String) : FilterAction
    data class SeedDrafts(val facetIds: List<String>) : FilterAction

    data class DraftToggleOption(val facetId: String, val optionId: String, val multi: Boolean) : FilterAction
    data class DraftSetOptions(val facetId: String, val optionIds: List<String>) : FilterAction
    data class DraftSetRange(val facetId: String, val range: RangeValue) : FilterAction
    data class DraftClearFacet(val facetId: String) : FilterAction

    data class CommitFacet(val facetId: String) : FilterAction
    data object CommitAll : FilterAction
    data object DiscardDrafts : FilterAction

    data class InstantToggleOption(val facetId: String, val optionId: String, val multi: Boolean) : FilterAction
    data class InstantSetOptions(val facetId: String, val optionIds: List<String>) : FilterAction
    data class InstantSetRange(val facetId: String, val range: RangeValue) : FilterAction

    data class RemoveFacet(val facetId: String) : FilterAction
    data object ClearAll : FilterAction

    data class SyncCommitted(val selection: Selection) : FilterAction
}
