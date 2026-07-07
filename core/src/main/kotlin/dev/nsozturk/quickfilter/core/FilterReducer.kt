package dev.nsozturk.quickfilter.core

/**
 * Pure state transitions for the quick-filter state machine. Two apply paths live here:
 * "instant" (chip taps -> committed directly) and "deferred" (dropdowns/panels/sheets ->
 * drafts, then [FilterAction.CommitFacet]/[FilterAction.CommitAll] to promote to committed,
 * or discard by closing without applying).
 */
object FilterReducer {

    fun reduce(state: FilterState, action: FilterAction): FilterState = when (action) {
        is FilterAction.OpenDropdown -> {
            state.copy(
                drafts = seedDraft(state, action.facetId),
                ui = state.ui.copy(openDropdownFacetId = action.facetId),
            )
        }

        FilterAction.CloseDropdown -> {
            val openId = state.ui.openDropdownFacetId
            val drafts = if (openId != null) withoutFacet(state.drafts, openId) else state.drafts
            state.copy(drafts = drafts, ui = state.ui.copy(openDropdownFacetId = null))
        }

        is FilterAction.OpenPanel -> {
            // If the action doesn't specify a group, keep whatever group is already active.
            val resolvedGroupId = action.activeGroupId ?: state.ui.panel.activeGroupId
            val drafts = if (resolvedGroupId != null) seedDraft(state, resolvedGroupId) else state.drafts
            state.copy(
                drafts = drafts,
                ui = state.ui.copy(
                    panel = state.ui.panel.copy(
                        open = true,
                        side = action.side ?: state.ui.panel.side,
                        activeGroupId = resolvedGroupId,
                    ),
                ),
            )
        }

        FilterAction.ClosePanel -> {
            // Cancel semantics: every open, uncommitted draft is thrown away. Applying the
            // panel is the caller's responsibility (dispatch CommitAll BEFORE ClosePanel);
            // ClosePanel itself never commits.
            state.copy(
                drafts = Selection.EMPTY,
                ui = state.ui.copy(panel = state.ui.panel.copy(open = false)),
            )
        }

        is FilterAction.SetPanelGroup -> {
            val drafts = if (action.facetId != null) seedDraft(state, action.facetId) else state.drafts
            state.copy(
                drafts = drafts,
                ui = state.ui.copy(panel = state.ui.panel.copy(activeGroupId = action.facetId)),
            )
        }

        is FilterAction.SeedDraft -> state.copy(drafts = seedDraft(state, action.facetId))

        is FilterAction.SeedDrafts -> {
            var next = state
            for (facetId in action.facetIds) {
                next = next.copy(drafts = seedDraft(next, facetId))
            }
            next
        }

        is FilterAction.DraftToggleOption -> {
            val current = state.drafts.options[action.facetId] ?: emptyList()
            val next = toggleOrReplace(current, action.optionId, action.multi)
            state.copy(drafts = draftOption(state.drafts, action.facetId, next))
        }

        is FilterAction.DraftSetOptions -> state.copy(
            drafts = draftOption(state.drafts, action.facetId, action.optionIds),
        )

        is FilterAction.DraftSetRange -> state.copy(
            drafts = draftRange(state.drafts, action.facetId, action.range),
        )

        is FilterAction.DraftClearFacet -> {
            val cleared = draftRange(
                draftOption(state.drafts, action.facetId, emptyList()),
                action.facetId,
                RangeValue(),
            )
            state.copy(drafts = cleared)
        }

        is FilterAction.CommitFacet -> commitFacetState(state, action.facetId)

        FilterAction.CommitAll -> {
            var next = state
            for (facetId in draftFacetIds(state.drafts)) {
                next = commitFacetState(next, facetId)
            }
            next
        }

        FilterAction.DiscardDrafts -> state.copy(drafts = Selection.EMPTY)

        is FilterAction.InstantToggleOption -> {
            val current = state.committed.options[action.facetId] ?: emptyList()
            val next = toggleOrReplace(current, action.optionId, action.multi)
            state.copy(committed = commitOption(state.committed, action.facetId, next))
        }

        is FilterAction.InstantSetOptions -> state.copy(
            committed = commitOption(state.committed, action.facetId, action.optionIds),
        )

        is FilterAction.InstantSetRange -> state.copy(
            committed = commitRange(state.committed, action.facetId, action.range),
        )

        is FilterAction.RemoveFacet -> state.copy(
            committed = withoutFacet(state.committed, action.facetId),
            drafts = withoutFacet(state.drafts, action.facetId),
        )

        FilterAction.ClearAll -> state.copy(committed = Selection.EMPTY, drafts = Selection.EMPTY)

        is FilterAction.SyncCommitted -> state.copy(committed = action.selection)
    }

    // -- Immutable Selection helpers -----------------------------------------------------

    /** Committed setter: removes the key entirely when [value] is empty (clean payload). */
    private fun commitOption(sel: Selection, facetId: String, value: List<String>): Selection {
        val options = sel.options.toMutableMap()
        if (value.isEmpty()) {
            options.remove(facetId)
        } else {
            options[facetId] = value
        }
        return sel.copy(options = options)
    }

    /** Committed setter: removes the key entirely when [range] is empty. */
    private fun commitRange(sel: Selection, facetId: String, range: RangeValue): Selection {
        val ranges = sel.ranges.toMutableMap()
        if (range.isEmpty) {
            ranges.remove(facetId)
        } else {
            ranges[facetId] = range
        }
        return sel.copy(ranges = ranges)
    }

    /** Draft setter: always sets the key, even to an empty list -- presence means "being edited". */
    private fun draftOption(sel: Selection, facetId: String, value: List<String>): Selection {
        val options = sel.options.toMutableMap()
        options[facetId] = value
        return sel.copy(options = options)
    }

    /** Draft setter: always sets the key, even to an empty range. Never deletes. */
    private fun draftRange(sel: Selection, facetId: String, range: RangeValue): Selection {
        val ranges = sel.ranges.toMutableMap()
        ranges[facetId] = range
        return sel.copy(ranges = ranges)
    }

    private fun withoutFacet(sel: Selection, facetId: String): Selection {
        val options = sel.options.toMutableMap().apply { remove(facetId) }
        val ranges = sel.ranges.toMutableMap().apply { remove(facetId) }
        return sel.copy(options = options, ranges = ranges)
    }

    /** Copies the facet's current committed value into drafts so editing starts from the applied value. */
    private fun seedDraft(state: FilterState, facetId: String): Selection {
        val optionValue = FilterSelectors.facetOptionValue(state.committed, facetId)
        val rangeValue = FilterSelectors.facetRangeValue(state.committed, facetId)
        val withOption = draftOption(state.drafts, facetId, optionValue)
        return draftRange(withOption, facetId, rangeValue)
    }

    /** Promotes a facet's touched draft value(s) into committed, then clears its draft entirely. */
    private fun commitFacetState(state: FilterState, facetId: String): FilterState {
        var committed = state.committed
        if (state.drafts.options.containsKey(facetId)) {
            committed = commitOption(committed, facetId, state.drafts.options.getValue(facetId))
        }
        if (state.drafts.ranges.containsKey(facetId)) {
            committed = commitRange(committed, facetId, state.drafts.ranges.getValue(facetId))
        }
        val drafts = withoutFacet(state.drafts, facetId)
        return state.copy(committed = committed, drafts = drafts)
    }

    /** Order-preserving (first-seen) union of every facetId currently touched in drafts. */
    private fun draftFacetIds(drafts: Selection): List<String> {
        val result = LinkedHashSet<String>()
        result.addAll(drafts.options.keys)
        result.addAll(drafts.ranges.keys)
        return result.toList()
    }

    /**
     * multi: toggles presence (order-preserving append on add).
     * non-multi (single/radio-like): tapping the selected option again clears it;
     * selecting a different option replaces (does not append).
     */
    private fun toggleOrReplace(current: List<String>, optionId: String, multi: Boolean): List<String> =
        if (multi) {
            if (current.contains(optionId)) current - optionId else current + optionId
        } else {
            if (current.contains(optionId)) emptyList() else listOf(optionId)
        }
}
