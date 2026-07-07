package dev.nsozturk.quickfilter.views

import android.app.Dialog
import android.content.DialogInterface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dev.nsozturk.quickfilter.core.FilterAction
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme
import kotlinx.coroutines.launch

/**
 * The bottom-sheet presentation of the filter editor. Every facet in [groupIds] renders as its
 * own labeled section, each independently scrollable (capped at [sectionMaxHeightDp]) so a very
 * long option list (e.g. many brands) doesn't require scrolling the whole sheet.
 *
 * NOTE: [store] is assigned directly via [bind] rather than through Fragment arguments, because
 * [FilterStore] is not Parcelable -- it owns a CoroutineScope and callback lambdas. This means
 * the fragment does not survive process death; the host must recreate + re-[bind] it if that
 * happens (an intrinsic limitation of FilterStore's headless design, not specific to this port).
 */
class FilterSheetFragment : BottomSheetDialogFragment() {

    private lateinit var store: FilterStore
    private var groupIds: List<String> = emptyList()
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings
    private var sectionMaxHeightDp: Int = DEFAULT_SECTION_MAX_HEIGHT_DP

    private val sectionBodies = mutableListOf<FacetBodyView>()
    private lateinit var footer: RadiusAwareTextView
    private lateinit var clearButton: TextView
    private lateinit var titleLabel: TextView

    /** Must be called before the sheet is shown (see [FilterSheetPresenter]). */
    fun bind(
        store: FilterStore,
        groupIds: List<String>,
        theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
        strings: QuickFilterStrings = QuickFilterStringsEn.strings,
        sectionMaxHeightDp: Int = DEFAULT_SECTION_MAX_HEIGHT_DP,
    ) {
        this.store = store
        this.groupIds = groupIds
        this.theme = theme
        this.strings = strings
        this.sectionMaxHeightDp = sectionMaxHeightDp
    }

    override fun getTheme(): Int = com.google.android.material.R.style.Theme_MaterialComponents_DayNight_BottomSheetDialog

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            if (bottomSheet != null) {
                BottomSheetBehavior.from(bottomSheet).addBottomSheetCallback(
                    object : BottomSheetBehavior.BottomSheetCallback() {
                        override fun onStateChanged(bottomSheetView: View, newState: Int) {
                            // A native swipe-to-dismiss doesn't go through our footer/close
                            // handlers, so without this the store's `panelOpen` bit would
                            // desync from what's actually on screen (the analogous fix on the
                            // iOS/UIKit port lives in
                            // UIAdaptivePresentationControllerDelegate.presentationControllerDidDismiss).
                            if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                                store.closePanel()
                            }
                        }

                        override fun onSlide(bottomSheetView: View, slideOffset: Float) = Unit
                    },
                )
            }
        }
        return dialog
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val padX = theme.spacing.panelPad.dpToPx(context).toInt()

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padX, padX, padX, dpToPxInt(8.0, context))
        }
        titleLabel = TextView(context).apply {
            text = strings.filter
            setTextColor(parseThemeColor(theme.colors.text))
        }
        clearButton = TextView(context).apply {
            text = strings.clearAll
            setTextColor(parseThemeColor(theme.colors.textMuted))
            isClickable = true
            setOnClickListener { store.clearAll() }
        }
        headerRow.addView(titleLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(clearButton)
        root.addView(headerRow)

        val scrollHost = NestedScrollView(context)
        val sectionsColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padX, 0, padX, padX)
        }
        scrollHost.addView(sectionsColumn, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scrollHost, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        sectionBodies.clear()
        for (facetId in groupIds) {
            val facet = store.facet(facetId) ?: continue

            val sectionLabel = TextView(context).apply {
                text = facet.label
                setTextColor(parseThemeColor(theme.colors.text))
                setPadding(0, dpToPxInt(12.0, context), 0, dpToPxInt(4.0, context))
            }
            sectionsColumn.addView(sectionLabel)

            val body = FacetBodyViewFactory.create(context, facet)
            body.bind(store, facetId, theme, strings)
            sectionBodies.add(body)

            val sectionScroll = NestedScrollView(context)
            sectionScroll.addView(body, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            sectionsColumn.addView(
                sectionScroll,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpToPxInt(sectionMaxHeightDp.toDouble(), context)),
            )
        }

        val footerBackground = GradientDrawable().apply { setColor(parseThemeColor(theme.colors.cta)) }
        footer = RadiusAwareTextView(context).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setTextColor(parseThemeColor(theme.colors.ctaText))
            background = footerBackground
            onSizeChangedListener = { w, h ->
                footerBackground.cornerRadius = clampCornerRadiusPx(theme.radius.button.dpToPx(context), w, h)
            }
            setPadding(padX, dpToPxInt(14.0, context), padX, dpToPxInt(14.0, context))
            setOnClickListener {
                store.commitAll()
                store.closePanel()
                dismiss()
            }
        }
        root.addView(
            footer,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(padX, 0, padX, padX)
            },
        )

        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        store.dispatch(FilterAction.SeedDrafts(groupIds))
        updateFooterText()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect { onStateChanged() }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.resultCount.collect { updateFooterText() }
            }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        // Belt-and-suspenders: any dismissal path (footer CTA, native swipe, back press) must
        // leave the store's `panelOpen` bit in sync -- closePanel() is idempotent so calling it
        // again here after the BottomSheetCallback already did is harmless.
        if (::store.isInitialized) store.closePanel()
    }

    private fun onStateChanged() {
        sectionBodies.forEach { it.refresh() }
        updateFooterText()
    }

    private fun updateFooterText() {
        if (!::footer.isInitialized) return
        footer.text = strings.resultCount(store.resultCount.value.count ?: 0)
    }

    companion object {
        const val DEFAULT_SECTION_MAX_HEIGHT_DP = 240
    }
}
