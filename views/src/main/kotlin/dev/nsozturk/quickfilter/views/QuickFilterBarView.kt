package dev.nsozturk.quickfilter.views

import android.content.Context
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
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
 * The horizontal quick-filter chip bar: one [ChipView] per entry in [FilterStore.chips],
 * rebuilt every time [FilterStore.state] emits (chip badges/active-state only depend on
 * `state`, not on the debounced result count).
 */
class QuickFilterBarView(context: Context) : HorizontalScrollView(context) {

    private val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
    }

    private var store: FilterStore? = null
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings

    init {
        isHorizontalScrollBarEnabled = false
        clipToPadding = false
        addView(row, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    /**
     * Wires this bar to [store]: rebuilds the chip row on every [FilterStore.state] emission,
     * for as long as [lifecycleOwner] is at least STARTED.
     */
    fun bind(
        store: FilterStore,
        lifecycleOwner: LifecycleOwner,
        theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
        strings: QuickFilterStrings = QuickFilterStringsEn.strings,
    ) {
        this.store = store
        this.theme = theme
        this.strings = strings

        val padX = theme.spacing.panelPad.dpToPx(context).toInt()
        setPadding(padX, 0, padX, 0)

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect { rebuild() }
            }
        }
    }

    private fun rebuild() {
        val store = this.store ?: return
        row.removeAllViews()
        val gapPx = theme.spacing.chipGapX.dpToPx(context).toInt()
        store.chips.forEachIndexed { index, spec ->
            val chip = ChipView(context)
            val state = store.chipState(spec)
            chip.bind(
                spec = spec,
                state = state,
                theme = theme,
                strings = strings,
                onTap = { store.chipTapped(spec) },
                onRemove = { store.chipRemoved(spec) },
            )
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            if (index > 0) lp.marginStart = gapPx
            row.addView(chip, lp)
        }
    }
}
