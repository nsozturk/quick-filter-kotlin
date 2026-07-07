package dev.nsozturk.quickfilter.views

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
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
 * The dropdown presentation of a single facet's editor. Meant to be added as a sibling BELOW
 * [QuickFilterBarView] in the host screen's layout (e.g. right underneath it in a vertical
 * container); shows/hides itself based on [FilterStore.openDropdownFacetId] and swaps its body
 * to match whichever facet is open.
 */
class FilterDropdownView(context: Context) : CardView(context) {

    private val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val bodyContainer = FrameLayout(context)
    private val footer = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.END
    }
    private val clearButton = TextView(context)
    private val applyButton = RadiusAwareTextView(context)
    private val applyBackground = GradientDrawable()

    private var store: FilterStore? = null
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var currentBody: FacetBodyView? = null
    private var currentFacetId: String? = null

    init {
        visibility = GONE
        radius = 0f
        cardElevation = 4.0.dpToPx(context)

        addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(
            bodyContainer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        footer.addView(clearButton)
        footer.addView(applyButton)
        content.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        clearButton.isClickable = true
        clearButton.setOnClickListener { currentFacetId?.let { id -> store?.clearFacet(id) } }
        applyButton.isClickable = true
        applyButton.gravity = Gravity.CENTER
        applyButton.setOnClickListener {
            val id = currentFacetId ?: return@setOnClickListener
            store?.let {
                it.commitFacet(id)
                it.closeDropdown()
            }
        }

        applyButton.background = applyBackground
        applyButton.onSizeChangedListener = { w, h ->
            applyBackground.cornerRadius = clampCornerRadiusPx(theme.radius.button.dpToPx(context), w, h)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        radius = clampCornerRadiusPx(theme.radius.panel.dpToPx(context), w, h)
    }

    /** Wires this dropdown to [store], rebuilding its visibility/body on every state emission. */
    fun bind(
        store: FilterStore,
        lifecycleOwner: LifecycleOwner,
        theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
        strings: QuickFilterStrings = QuickFilterStringsEn.strings,
    ) {
        this.store = store
        this.theme = theme
        this.strings = strings
        applyTheme()

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect { rebuild() }
            }
        }
    }

    private fun applyTheme() {
        setCardBackgroundColor(parseThemeColor(theme.colors.surface))
        clearButton.text = strings.clear
        clearButton.setTextColor(parseThemeColor(theme.colors.textMuted))
        applyButton.text = strings.apply
        applyButton.setTextColor(parseThemeColor(theme.colors.ctaText))
        applyBackground.setColor(parseThemeColor(theme.colors.cta))

        val padX = theme.spacing.panelPad.dpToPx(context).toInt()
        content.setPadding(padX, padX, padX, padX)
        val gap = dpToPxInt(8.0, context)
        (clearButton.layoutParams as? LinearLayout.LayoutParams)?.marginEnd = gap
        val applyPadX = theme.spacing.chipPadX.dpToPx(context).toInt()
        val applyPadY = theme.spacing.chipPadY.dpToPx(context).toInt()
        applyButton.setPadding(applyPadX, applyPadY, applyPadX, applyPadY)
    }

    private fun rebuild() {
        val store = this.store ?: return
        val facetId = store.openDropdownFacetId
        if (facetId == null) {
            visibility = GONE
            currentFacetId = null
            currentBody = null
            bodyContainer.removeAllViews()
            return
        }

        visibility = VISIBLE
        if (facetId != currentFacetId) {
            currentFacetId = facetId
            bodyContainer.removeAllViews()
            val facet = store.facet(facetId)
            val body = facet?.let { FacetBodyViewFactory.create(context, it) }
            currentBody = body
            if (body != null) {
                bodyContainer.addView(
                    body,
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
                )
                body.bind(store, facetId, theme, strings)
            }
        } else {
            currentBody?.refresh()
        }
    }
}
