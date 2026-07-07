package dev.nsozturk.quickfilter.views

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.PanelSide
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The side-panel presentation of the filter editor: a semi-transparent backdrop + a sliding
 * panel card, supporting two [FilterPanelVariant]s. Meant to be added as the top-most child of
 * a `FrameLayout`/`ConstraintLayout` root that also hosts the rest of the host screen's content.
 */
class FilterSidePanelView(context: Context) : FrameLayout(context) {

    private var store: FilterStore? = null
    private var groupIds: List<String> = emptyList()
    private var variant: FilterPanelVariant = FilterPanelVariant.DRILLDOWN
    private var animated: Boolean = true
    private var theme: QuickFilterTheme = QuickFilterDefaultTheme.light
    private var strings: QuickFilterStrings = QuickFilterStringsEn.strings

    private var lastPanelOpen = false
    private var lastGroupId: String? = null
    private var lastPanelSide: PanelSide = PanelSide.RIGHT

    private var currentDetailBody: FacetBodyView? = null
    private var currentDetailFacetId: String? = null

    private val panelWidthPx = dpToPxInt(PANEL_WIDTH_DP, context)

    private val backdrop = android.view.View(context)
    private val panelCard = RadiusAwareLinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val panelBackground = GradientDrawable()

    private val headerRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    private val backButton = ImageView(context)
    private val titleLabel = TextView(context)
    private val clearButton = TextView(context)
    private val closeButton = ImageView(context)

    private val bodyContainer = FrameLayout(context)
    private val footer = RadiusAwareTextView(context)
    private val footerBackground = GradientDrawable()

    // DRILLDOWN
    private val masterList = RecyclerView(context)
    private val drilldownDetailContainer = FrameLayout(context)
    private var masterAdapter: FacetGroupAdapter? = null

    // MASTER_DETAIL
    private val masterDetailRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val rail = SidePanelRailView(context)
    private val railDetailContainer = FrameLayout(context)

    private var dragStartRawX = 0f
    private var dragging = false
    private var velocityTracker: VelocityTracker? = null

    init {
        visibility = GONE
        addView(backdrop, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        backdrop.setOnClickListener { store?.closePanel() }

        backButton.setImageDrawable(ChevronDrawable(0))
        backButton.rotation = 90f // point left, "back" direction
        backButton.isClickable = true
        backButton.setOnClickListener { store?.setPanelGroup(null) }

        closeButton.isClickable = true
        closeButton.setOnClickListener { store?.closePanel() }

        clearButton.isClickable = true
        clearButton.setOnClickListener { store?.clearAll() }

        headerRow.addView(backButton, LinearLayout.LayoutParams(dpToPxInt(20.0, context), dpToPxInt(20.0, context)))
        headerRow.addView(titleLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(clearButton)
        headerRow.addView(closeButton, LinearLayout.LayoutParams(dpToPxInt(20.0, context), dpToPxInt(20.0, context)))

        panelCard.addView(headerRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panelCard.addView(bodyContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        panelCard.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panelCard.background = panelBackground
        panelCard.onSizeChangedListener = { w, h ->
            panelBackground.cornerRadius = clampCornerRadiusPx(theme.radius.panel.dpToPx(context), w, h)
        }

        addView(panelCard, LayoutParams(panelWidthPx, LayoutParams.MATCH_PARENT))

        masterList.layoutManager = LinearLayoutManager(context)

        footer.gravity = Gravity.CENTER
        footer.isClickable = true
        footer.background = footerBackground
        footer.onSizeChangedListener = { w, h ->
            footerBackground.cornerRadius = clampCornerRadiusPx(theme.radius.button.dpToPx(context), w, h)
        }
        footer.setOnClickListener {
            store?.let {
                it.commitAll()
                it.closePanel()
            }
        }

        headerRow.setOnTouchListener(::handleHeaderDrag)
    }

    /**
     * Wires this panel to [store]. [groupIds] is the ordered list of facet ids to show as
     * groups (drilldown master rows / rail rows). [animated] defaults to sliding for
     * [FilterPanelVariant.DRILLDOWN] and to a plain show/hide for
     * [FilterPanelVariant.MASTER_DETAIL], matching how each variant is normally presented.
     */
    fun bind(
        store: FilterStore,
        groupIds: List<String>,
        lifecycleOwner: LifecycleOwner,
        variant: FilterPanelVariant,
        animated: Boolean = variant != FilterPanelVariant.MASTER_DETAIL,
        theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
        strings: QuickFilterStrings = QuickFilterStringsEn.strings,
    ) {
        this.store = store
        this.groupIds = groupIds
        this.variant = variant
        this.animated = animated
        this.theme = theme
        this.strings = strings

        applyTheme()

        bodyContainer.removeAllViews()
        drilldownDetailContainer.removeAllViews()
        railDetailContainer.removeAllViews()
        currentDetailBody = null
        currentDetailFacetId = null

        when (variant) {
            FilterPanelVariant.DRILLDOWN -> {
                masterAdapter = FacetGroupAdapter(store, groupIds, theme) { facetId -> store.setPanelGroup(facetId) }
                masterList.adapter = masterAdapter
                bodyContainer.addView(masterList, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                bodyContainer.addView(drilldownDetailContainer, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            }
            FilterPanelVariant.MASTER_DETAIL -> {
                rail.bind(store, groupIds, theme, strings) { facetId -> store.setPanelGroup(facetId) }
                masterDetailRow.removeAllViews()
                masterDetailRow.addView(rail, LinearLayout.LayoutParams(dpToPxInt(96.0, context), ViewGroup.LayoutParams.MATCH_PARENT))
                masterDetailRow.addView(railDetailContainer, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
                bodyContainer.addView(masterDetailRow, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                if (store.activePanelGroupId == null && groupIds.isNotEmpty()) {
                    store.setPanelGroup(groupIds.first())
                }
            }
        }

        lastPanelOpen = store.panelOpen
        lastGroupId = store.activePanelGroupId
        lastPanelSide = store.panelSide
        applyPanelSideGravity()
        visibility = if (lastPanelOpen) VISIBLE else GONE
        panelCard.translationX = if (lastPanelOpen || !animated) 0f else closedTranslationX()
        updateHeader(lastGroupId)
        updateDetailContent(lastGroupId)
        updateFooterText()

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.state.collect { onStateChanged() }
            }
        }
        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                store.resultCount.collect { updateFooterText() }
            }
        }
    }

    private fun applyTheme() {
        backdrop.setBackgroundColor(parseThemeColor(theme.colors.backdrop))
        panelBackground.setColor(parseThemeColor(theme.colors.surface))
        footerBackground.setColor(parseThemeColor(theme.colors.cta))
        footer.setTextColor(parseThemeColor(theme.colors.ctaText))
        titleLabel.setTextColor(parseThemeColor(theme.colors.text))
        clearButton.text = strings.clearAll
        clearButton.setTextColor(parseThemeColor(theme.colors.textMuted))
        closeButton.setImageDrawable(RemoveIconDrawable(parseThemeColor(theme.colors.textMuted)))
        closeButton.contentDescription = strings.close
        backButton.contentDescription = strings.back
        (backButton.drawable as? ChevronDrawable)?.setTint(parseThemeColor(theme.colors.text))

        val padX = theme.spacing.panelPad.dpToPx(context).toInt()
        headerRow.setPadding(padX, padX, padX, padX)
        footer.setPadding(padX, dpToPxInt(12.0, context), padX, dpToPxInt(12.0, context))
    }

    private fun applyPanelSideGravity() {
        val side = store?.panelSide ?: PanelSide.RIGHT
        (panelCard.layoutParams as? LayoutParams)?.let {
            it.gravity = if (side == PanelSide.RIGHT) Gravity.END or Gravity.TOP else Gravity.START or Gravity.TOP
            panelCard.layoutParams = it
        }
    }

    private fun onStateChanged() {
        val store = this.store ?: return
        val open = store.panelOpen
        val groupId = store.activePanelGroupId
        val side = store.panelSide

        if (side != lastPanelSide) {
            lastPanelSide = side
            applyPanelSideGravity()
        }

        if (open != lastPanelOpen) {
            if (open) showPanel() else hidePanel()
        }

        if (groupId != lastGroupId) {
            updateHeader(groupId)
            updateDetailContent(groupId)
        } else if (open && !lastPanelOpen) {
            // Panel just (re)opened with the same group id -- still resync the detail body.
            currentDetailBody?.refresh()
        }

        lastPanelOpen = open
        lastGroupId = groupId
        updateFooterText()
        masterAdapter?.notifyDataSetChanged()
        rail.refresh()
    }

    private fun updateHeader(groupId: String?) {
        val showBack = variant == FilterPanelVariant.DRILLDOWN && groupId != null
        backButton.visibility = if (showBack) VISIBLE else GONE
        titleLabel.text = if (showBack) store?.facet(groupId)?.label ?: strings.filter else strings.filter
    }

    private fun updateDetailContent(groupId: String?) {
        val store = this.store ?: return
        val targetContainer = if (variant == FilterPanelVariant.DRILLDOWN) drilldownDetailContainer else railDetailContainer

        if (groupId == null) {
            if (variant == FilterPanelVariant.DRILLDOWN) {
                masterList.visibility = VISIBLE
                drilldownDetailContainer.visibility = GONE
            }
            return
        }

        if (groupId != currentDetailFacetId) {
            targetContainer.removeAllViews()
            val facet = store.facet(groupId)
            val body = facet?.let { FacetBodyViewFactory.create(context, it) }
            currentDetailBody = body
            currentDetailFacetId = groupId
            if (body != null) {
                targetContainer.addView(body, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                body.bind(store, groupId, theme, strings)
            }
        } else {
            currentDetailBody?.refresh()
        }

        if (variant == FilterPanelVariant.DRILLDOWN) {
            masterList.visibility = GONE
            drilldownDetailContainer.visibility = VISIBLE
        }
    }

    private fun updateFooterText() {
        val store = this.store ?: return
        footer.text = strings.resultCount(store.resultCount.value.count ?: 0)
    }

    private fun showPanel() {
        visibility = VISIBLE
        if (!animated) {
            panelCard.translationX = 0f
            return
        }
        panelCard.animate().cancel()
        val closedTx = closedTranslationX()
        panelCard.translationX = closedTx
        ObjectAnimator.ofFloat(panelCard, "translationX", closedTx, 0f).apply {
            duration = ANIM_DURATION_MS
            start()
        }
    }

    private fun hidePanel() {
        if (!animated) {
            visibility = GONE
            return
        }
        panelCard.animate().cancel()
        val closedTx = closedTranslationX()
        ObjectAnimator.ofFloat(panelCard, "translationX", panelCard.translationX, closedTx).apply {
            duration = ANIM_DURATION_MS
            addListener(
                object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        visibility = GONE
                    }
                },
            )
            start()
        }
    }

    private fun animatePanelTo(translationX: Float) {
        panelCard.animate().cancel()
        ObjectAnimator.ofFloat(panelCard, "translationX", panelCard.translationX, translationX).apply {
            duration = SNAP_BACK_DURATION_MS
            start()
        }
    }

    private fun closedTranslationX(): Float {
        val side = store?.panelSide ?: PanelSide.RIGHT
        return if (side == PanelSide.RIGHT) panelWidthPx.toFloat() else -panelWidthPx.toFloat()
    }

    /**
     * Drag-to-dismiss: only active when [animated] (the slide-in/out presentation). Tracks
     * horizontal movement starting from the header ("handle") area; dragging in the closing
     * direction moves the panel 1:1 with the finger, and releasing past a distance or velocity
     * threshold closes the panel (snapping back otherwise).
     */
    private fun handleHeaderDrag(view: android.view.View, event: MotionEvent): Boolean {
        if (!animated) return false
        val store = this.store ?: return false
        val sideSign = if (store.panelSide == PanelSide.RIGHT) 1f else -1f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragStartRawX = event.rawX
                dragging = false
                velocityTracker = VelocityTracker.obtain().apply { addMovement(event) }
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                val dx = (event.rawX - dragStartRawX) * sideSign
                if (dragging || dx > DRAG_SLOP_PX) {
                    dragging = true
                    val clamped = dx.coerceIn(0f, panelWidthPx.toFloat())
                    panelCard.translationX = clamped * sideSign
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val wasDragging = dragging
                dragging = false
                velocityTracker?.addMovement(event)
                velocityTracker?.computeCurrentVelocity(1000)
                val velocityClosing = (velocityTracker?.xVelocity ?: 0f) * sideSign
                velocityTracker?.recycle()
                velocityTracker = null
                if (wasDragging) {
                    val draggedPx = abs(panelCard.translationX)
                    val shouldClose = draggedPx > panelWidthPx * CLOSE_DISTANCE_RATIO || velocityClosing > CLOSE_VELOCITY_THRESHOLD
                    if (shouldClose) {
                        store.closePanel()
                    } else {
                        animatePanelTo(0f)
                    }
                    return true
                }
            }
        }
        return false
    }

    private companion object {
        const val PANEL_WIDTH_DP = 320.0
        const val ANIM_DURATION_MS = 260L
        const val SNAP_BACK_DURATION_MS = 180L
        const val DRAG_SLOP_PX = 24f
        const val CLOSE_DISTANCE_RATIO = 0.3f
        const val CLOSE_VELOCITY_THRESHOLD = 800f
    }
}
