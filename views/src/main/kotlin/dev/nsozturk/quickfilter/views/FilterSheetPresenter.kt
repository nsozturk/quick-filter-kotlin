package dev.nsozturk.quickfilter.views

import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme
import kotlinx.coroutines.launch

/**
 * Mirrors the iOS `FilterSheetPresenter` coordinator: observes [store]'s `panelOpen` bit and
 * automatically shows/dismisses a [FilterSheetFragment] against [fragmentManager], so a host
 * Activity/Fragment only has to construct this once (typically right after creating the store)
 * and call [start] -- instead of manually calling show()/dismiss() at every open/close callsite.
 */
class FilterSheetPresenter(
    private val store: FilterStore,
    private val groupIds: List<String>,
    private val fragmentManager: FragmentManager,
    private val theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
    private val strings: QuickFilterStrings = QuickFilterStringsEn.strings,
    private val sectionMaxHeightDp: Int = FilterSheetFragment.DEFAULT_SECTION_MAX_HEIGHT_DP,
    private val tag: String = DEFAULT_TAG,
) {
    private var shown = false

    /** Starts observing [FilterStore.state] for as long as [lifecycleOwner] is at least STARTED. */
    fun start(lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect { onStateChanged() }
            }
        }
    }

    private fun onStateChanged() {
        val open = store.panelOpen
        if (open == shown) return
        shown = open

        if (open) {
            val existing = fragmentManager.findFragmentByTag(tag) as? FilterSheetFragment
            val sheet = existing ?: FilterSheetFragment()
            sheet.bind(store, groupIds, theme, strings, sectionMaxHeightDp)
            if (existing == null) {
                sheet.show(fragmentManager, tag)
            }
        } else {
            (fragmentManager.findFragmentByTag(tag) as? FilterSheetFragment)?.dismiss()
        }
    }

    private companion object {
        const val DEFAULT_TAG = "quick_filter_sheet"
    }
}
