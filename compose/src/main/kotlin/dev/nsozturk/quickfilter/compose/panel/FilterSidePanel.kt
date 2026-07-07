package dev.nsozturk.quickfilter.compose.panel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.bodies.FacetBody
import dev.nsozturk.quickfilter.compose.internal.FilterFooterButton
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.PanelSide
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterTheme

private val MasterDetailPanelWidth = 420.dp
private val DrilldownPanelWidth = 320.dp
private const val DragDismissThresholdPx = 100f

/**
 * Compose port of `<FilterSidePanel>`. Mount once per screen as an overlay (e.g. inside a `Box`
 * on top of your screen's content) -- it manages its own visibility off
 * `store.state.ui.panel.open` and never needs to be told to open/close directly.
 *
 * Unlike [dev.nsozturk.quickfilter.compose.dropdown.FilterDropdown]'s `openDropdownFacetId`,
 * `FilterReducer.ClosePanel` deliberately leaves `ui.panel.activeGroupId` untouched when
 * closing (see its "Cancel semantics" doc comment in `:core`) -- so, unlike the dropdown, this
 * composable does not need a "remember the last non-null id" workaround for its closing
 * animation.
 */
@Composable
fun FilterSidePanel(
    store: FilterStore,
    groupIds: List<String>,
    variant: FilterPanelVariant = FilterPanelVariant.DRILLDOWN,
    side: PanelSide = PanelSide.RIGHT,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current
    val filterState by store.state.collectAsStateWithLifecycle()
    val resultCountState by store.resultCount.collectAsStateWithLifecycle()

    val panelOpen = filterState.ui.panel.open
    val activeGroupId = filterState.ui.panel.activeGroupId

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = panelOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.colors.backdrop.asQuickFilterColor())
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ) { store.closePanel() },
            )
        }

        val panelWidth = if (variant == FilterPanelVariant.MASTER_DETAIL) MasterDetailPanelWidth else DrilldownPanelWidth
        val alignment = if (side == PanelSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd
        val edgeSign = if (side == PanelSide.LEFT) -1 else 1

        val enterTransition = if (animated) {
            slideInHorizontally(animationSpec = tween(280)) { it * edgeSign }
        } else {
            EnterTransition.None
        }
        val exitTransition = if (animated) {
            slideOutHorizontally(animationSpec = tween(280)) { it * edgeSign }
        } else {
            ExitTransition.None
        }

        AnimatedVisibility(
            visible = panelOpen,
            enter = enterTransition,
            exit = exitTransition,
            modifier = Modifier.align(alignment),
        ) {
            var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

            Surface(
                color = theme.colors.surface.asQuickFilterColor(),
                modifier = Modifier
                    .width(panelWidth)
                    .fillMaxHeight()
                    .pointerInput(side) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulatedPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumulatedPx += dragAmount
                            },
                            onDragEnd = {
                                val towardEdge = if (side == PanelSide.LEFT) -dragAccumulatedPx else dragAccumulatedPx
                                if (towardEdge > DragDismissThresholdPx) store.closePanel()
                                dragAccumulatedPx = 0f
                            },
                        )
                    },
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    FilterSidePanelHeader(
                        store = store,
                        variant = variant,
                        activeGroupId = activeGroupId,
                        strings = strings,
                        theme = theme,
                    )
                    HorizontalDivider(color = theme.colors.border.asQuickFilterColor())

                    Box(modifier = Modifier.weight(1f)) {
                        if (variant == FilterPanelVariant.MASTER_DETAIL) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                SidePanelRail(store = store, groupIds = groupIds)
                                val detailGroupId = activeGroupId ?: groupIds.firstOrNull()
                                if (detailGroupId != null) {
                                    FacetBody(
                                        store = store,
                                        facetId = detailGroupId,
                                        modifier = Modifier
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState())
                                            .padding(theme.spacing.panelPad.dp),
                                    )
                                }
                            }
                        } else if (activeGroupId != null) {
                            FacetBody(
                                store = store,
                                facetId = activeGroupId,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(theme.spacing.panelPad.dp),
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(groupIds, key = { it }) { facetId ->
                                    DrilldownMasterRow(store = store, facetId = facetId)
                                }
                            }
                        }
                    }

                    FilterFooterButton(
                        theme = theme,
                        label = strings.resultCount(resultCountState.count ?: 0),
                        onClick = {
                            store.commitAll()
                            store.closePanel()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSidePanelHeader(
    store: FilterStore,
    variant: FilterPanelVariant,
    activeGroupId: String?,
    strings: QuickFilterStrings,
    theme: QuickFilterTheme,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(theme.spacing.panelPad.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (variant == FilterPanelVariant.DRILLDOWN && activeGroupId != null) {
            IconButton(onClick = { store.setPanelGroup(null) }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = strings.back)
            }
        } else {
            IconButton(onClick = { store.closePanel() }) {
                Icon(Icons.Filled.Close, contentDescription = strings.close)
            }
        }
        Text(
            text = strings.filter,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { store.clearAll() }) {
            Text(strings.clear)
        }
    }
}

@Composable
private fun DrilldownMasterRow(store: FilterStore, facetId: String) {
    val theme = LocalQuickFilterTheme.current
    val filterState by store.state.collectAsStateWithLifecycle()
    val facet = remember(filterState, facetId) { store.facet(facetId) }
    val count = remember(filterState, facetId) { store.facetCount(facetId) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { store.setPanelGroup(facetId) }
            .padding(horizontal = theme.spacing.panelPad.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = facet?.label ?: facetId,
            color = theme.colors.text.asQuickFilterColor(),
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Text(
                text = "$count",
                color = theme.colors.textMuted.asQuickFilterColor(),
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = theme.colors.textMuted.asQuickFilterColor(),
        )
    }
}
