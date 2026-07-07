package dev.nsozturk.quickfilter.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The headless orchestrator (the "ViewModel"-equivalent) around [FilterState]. Owns the
 * single source of truth [state], plus a debounced [resultCount] query that re-fires whenever
 * committed selection changes (driven off [FilterSelectors.effectiveSelection] so an open,
 * uncommitted draft is reflected in the live preview count).
 */
class FilterStore(
    val facets: List<Facet>,
    val chips: List<ChipSpec>,
    selection: Selection? = null,
    defaultSelection: Selection? = null,
    val defaultApplyMode: ApplyMode? = null,
    val resultCountDebounceMs: Long = 250,
    defaultPanelSide: PanelSide = PanelSide.RIGHT,
    val onSelectionChange: ((Selection) -> Unit)? = null,
    val resolveResultCount: (suspend (Selection) -> Int)? = null,
    private val scope: CoroutineScope,
) {

    data class ResultCountState(val count: Int? = null, val status: Status = Status.IDLE) {
        enum class Status { IDLE, LOADING, READY }
    }

    private val _state = MutableStateFlow(FilterState.initial(selection ?: defaultSelection, defaultPanelSide))
    val state: StateFlow<FilterState> = _state.asStateFlow()

    private val _resultCount = MutableStateFlow(ResultCountState())
    val resultCount: StateFlow<ResultCountState> = _resultCount.asStateFlow()

    private var debounceJob: Job? = null

    fun dispatch(action: FilterAction) {
        val previous = _state.value
        val next = FilterReducer.reduce(previous, action)
        _state.value = next
        if (next.committed != previous.committed) {
            onSelectionChange?.invoke(next.committed)
            scheduleResultCount()
        }
    }

    private fun scheduleResultCount() {
        debounceJob?.cancel()
        val resolver = resolveResultCount ?: return
        debounceJob = scope.launch {
            // Keep the last known count visible while a new one loads.
            _resultCount.value = _resultCount.value.copy(status = ResultCountState.Status.LOADING)
            delay(resultCountDebounceMs)
            val effective = FilterSelectors.effectiveSelection(_state.value)
            val count = resolver(effective)
            _resultCount.value = ResultCountState(count = count, status = ResultCountState.Status.READY)
        }
    }

    /**
     * Controlled-mode external sync. No-op (does not dispatch, does not fire
     * [onSelectionChange] again) when [selection] already equals the current committed value --
     * this is what prevents a controlled<->store sync oscillation loop.
     */
    fun syncControlledSelection(selection: Selection) {
        if (selection != _state.value.committed) {
            dispatch(FilterAction.SyncCommitted(selection))
        }
    }

    fun facet(id: String): Facet? = facets.find { it.id == id }

    val selection: Selection get() = _state.value.committed

    val activeCount: Int get() = FilterSelectors.activeCount(_state.value.committed, facets)

    fun isFacetActive(facetId: String): Boolean {
        val facet = facet(facetId) ?: return false
        return FilterSelectors.isFacetActive(_state.value.committed, facet)
    }

    fun facetCount(facetId: String): Int {
        val facet = facet(facetId) ?: return 0
        return FilterSelectors.facetCount(_state.value.committed, facet)
    }

    val openDropdownFacetId: String? get() = _state.value.ui.openDropdownFacetId
    val panelOpen: Boolean get() = _state.value.ui.panel.open
    val panelSide: PanelSide get() = _state.value.ui.panel.side
    val activePanelGroupId: String? get() = _state.value.ui.panel.activeGroupId

    fun openDropdown(facetId: String) = dispatch(FilterAction.OpenDropdown(facetId))
    fun closeDropdown() = dispatch(FilterAction.CloseDropdown)
    fun openPanel(side: PanelSide? = null) = dispatch(FilterAction.OpenPanel(side, null))
    fun closePanel() = dispatch(FilterAction.ClosePanel)
    fun setPanelGroup(facetId: String?) = dispatch(FilterAction.SetPanelGroup(facetId))
    fun commitAll() = dispatch(FilterAction.CommitAll)
    fun clearAll() = dispatch(FilterAction.ClearAll)
    fun removeFacet(facetId: String) = dispatch(FilterAction.RemoveFacet(facetId))
    fun commitFacet(facetId: String) = dispatch(FilterAction.CommitFacet(facetId))

    fun applyModeFor(facetId: String): ApplyMode {
        val facet = facet(facetId) ?: return defaultApplyMode ?: ApplyMode.DEFERRED
        return FilterSelectors.resolveApplyMode(facet, defaultApplyMode)
    }

    /** True if [facetId] is the open dropdown, OR it's the active panel group while the panel is open. */
    fun isFacetOpen(facetId: String): Boolean {
        val ui = _state.value.ui
        if (ui.openDropdownFacetId == facetId) return true
        return ui.panel.open && ui.panel.activeGroupId == facetId
    }

    fun optionValue(facetId: String): List<String> {
        val drafts = _state.value.drafts
        return if (drafts.options.containsKey(facetId)) {
            drafts.options.getValue(facetId)
        } else {
            FilterSelectors.facetOptionValue(_state.value.committed, facetId)
        }
    }

    fun rangeValue(facetId: String): RangeValue {
        val drafts = _state.value.drafts
        return if (drafts.ranges.containsKey(facetId)) {
            drafts.ranges.getValue(facetId)
        } else {
            FilterSelectors.facetRangeValue(_state.value.committed, facetId)
        }
    }

    fun isOptionSelected(facetId: String, optionId: String): Boolean = optionValue(facetId).contains(optionId)

    fun toggleOption(facetId: String, optionId: String) {
        val multi = facet(facetId)?.kind == FacetKind.MULTI
        when (applyModeFor(facetId)) {
            ApplyMode.INSTANT -> dispatch(FilterAction.InstantToggleOption(facetId, optionId, multi))
            ApplyMode.DEFERRED -> dispatch(FilterAction.DraftToggleOption(facetId, optionId, multi))
        }
    }

    fun setOptions(facetId: String, optionIds: List<String>) {
        when (applyModeFor(facetId)) {
            ApplyMode.INSTANT -> dispatch(FilterAction.InstantSetOptions(facetId, optionIds))
            ApplyMode.DEFERRED -> dispatch(FilterAction.DraftSetOptions(facetId, optionIds))
        }
    }

    fun setRange(facetId: String, range: RangeValue) {
        when (applyModeFor(facetId)) {
            ApplyMode.INSTANT -> dispatch(FilterAction.InstantSetRange(facetId, range))
            ApplyMode.DEFERRED -> dispatch(FilterAction.DraftSetRange(facetId, range))
        }
    }

    fun selectAll(facetId: String) {
        val optionIds = facet(facetId)?.options.orEmptyOptions().map { it.id }
        setOptions(facetId, optionIds)
    }

    fun clearFacet(facetId: String) {
        when (applyModeFor(facetId)) {
            ApplyMode.INSTANT -> {
                dispatch(FilterAction.InstantSetOptions(facetId, emptyList()))
                dispatch(FilterAction.InstantSetRange(facetId, RangeValue()))
            }
            ApplyMode.DEFERRED -> dispatch(FilterAction.DraftClearFacet(facetId))
        }
    }

    fun visibleOptions(facetId: String, searchQuery: String): List<FacetOption> {
        val facet = facet(facetId) ?: return emptyList()
        val options = facet.options.orEmptyOptions()
        if (!facet.searchable || searchQuery.isBlank()) return options
        return options.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    data class ChipState(
        val label: String,
        val kind: ChipKind,
        val active: Boolean,
        val open: Boolean,
        val count: Int,
        val badge: Int,
        val removable: Boolean,
    )

    fun chipState(spec: ChipSpec): ChipState {
        val facet = facet(spec.facetId)
        val committed = _state.value.committed
        val active = facet?.let { FilterSelectors.isFacetActive(committed, it) } ?: false
        val count = facet?.let { FilterSelectors.facetCount(committed, it) } ?: 0
        val badge = when (spec.badge) {
            ChipBadge.ACTIVE_COUNT -> activeCount
            ChipBadge.FACET_COUNT -> count
            ChipBadge.NONE -> 0
            null -> when (spec.kind) {
                ChipKind.ACTION -> activeCount
                ChipKind.DROPDOWN -> count
                else -> 0
            }
        }
        return ChipState(
            label = spec.label ?: facet?.label ?: "",
            kind = spec.kind,
            active = active,
            open = isFacetOpen(spec.facetId),
            count = count,
            badge = badge,
            removable = spec.removable,
        )
    }

    fun chipTapped(spec: ChipSpec) {
        when (spec.kind) {
            ChipKind.ACTION -> if (spec.opens == Presentation.SIDE_PANEL) openPanel() else openDropdown(spec.facetId)
            ChipKind.TOGGLE -> {
                val facet = facet(spec.facetId)
                val optionId = spec.optionId ?: facet?.options?.firstOrNull()?.id
                if (optionId != null) {
                    dispatch(FilterAction.InstantToggleOption(spec.facetId, optionId, facet?.kind == FacetKind.MULTI))
                }
            }
            ChipKind.DROPDOWN, ChipKind.SEGMENT -> openDropdown(spec.facetId)
        }
    }

    fun chipRemoved(spec: ChipSpec) = dispatch(FilterAction.RemoveFacet(spec.facetId))
}

private fun List<FacetOption>?.orEmptyOptions(): List<FacetOption> = this ?: emptyList()
