package dev.nsozturk.quickfilter.app.views

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.nsozturk.quickfilter.app.DemoData
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.views.FilterDropdownView
import dev.nsozturk.quickfilter.views.FilterPanelVariant
import dev.nsozturk.quickfilter.views.FilterSidePanelView
import dev.nsozturk.quickfilter.views.QuickFilterBarView
import kotlinx.coroutines.launch

/**
 * Classic Android Views demo: [QuickFilterBarView] + [FilterDropdownView] + a [FilterSidePanelView]
 * overlay whose variant (DRILLDOWN vs MASTER_DETAIL) is switchable at runtime via [SwitchCompat],
 * proving both side-panel layouts work against the same [FilterStore] without rebuilding the view.
 */
class ViewsDemoActivity : AppCompatActivity() {

    private lateinit var store: FilterStore
    private lateinit var panelView: FilterSidePanelView
    private var variant = FilterPanelVariant.DRILLDOWN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = FilterStore(
            facets = DemoData.facets,
            chips = DemoData.chips,
            resolveResultCount = { selection ->
                kotlinx.coroutines.delay(200)
                DemoData.fakeResultCount(selection)
            },
            scope = lifecycleScope,
        )

        val root = FrameLayout(this)

        val barView = QuickFilterBarView(this)
        val countLabel = TextView(this).apply {
            setPadding(24, 16, 24, 8)
            setTextColor(Color.GRAY)
        }
        val dropdownView = FilterDropdownView(this)
        val switchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 8, 24, 8)
        }
        val variantSwitch = SwitchCompat(this).apply {
            text = "Master-detail (off = drilldown)"
            isChecked = false
        }
        switchRow.addView(variantSwitch)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(barView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(countLabel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(switchRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(dropdownView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        root.addView(content, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        panelView = FilterSidePanelView(this)
        root.addView(panelView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        // targetSdk 35+ enforces edge-to-edge: without this, `content` draws underneath the
        // status bar, which then intercepts touches meant for the chip bar (the status bar's
        // own system window sits above the app's and claims that strip of the screen).
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, view.paddingBottom)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(panelView) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, bars.top, view.paddingRight, bars.bottom)
            insets
        }

        setContentView(root)

        barView.bind(store = store, lifecycleOwner = this)
        dropdownView.bind(store = store, lifecycleOwner = this)
        bindPanel()

        variantSwitch.setOnCheckedChangeListener { _, isChecked ->
            variant = if (isChecked) FilterPanelVariant.MASTER_DETAIL else FilterPanelVariant.DRILLDOWN
            bindPanel()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect {
                    countLabel.text = "${DemoData.fakeResultCount(store.selection)} products found"
                }
            }
        }
    }

    private fun bindPanel() {
        panelView.bind(
            store = store,
            groupIds = DemoData.panelGroups,
            lifecycleOwner = this,
            variant = variant,
        )
    }
}
