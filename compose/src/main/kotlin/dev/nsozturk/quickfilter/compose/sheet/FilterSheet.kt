package dev.nsozturk.quickfilter.compose.sheet

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.bodies.FacetBody
import dev.nsozturk.quickfilter.compose.internal.FilterFooterButton
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.core.FilterAction
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import kotlinx.coroutines.launch

private val DefaultSectionMaxHeight = 280.dp

/**
 * Compose port of `<FilterSheet>`: every facet in [groupIds] rendered as its own section, all
 * presented at once (unlike [dev.nsozturk.quickfilter.compose.panel.FilterSidePanel], which
 * shows one facet group at a time). Mount as a sibling anywhere in your screen -- it manages
 * its own visibility off `store.state.ui.panel.open`.
 *
 * ## Presentation choice
 * [FilterSheetPresentation.SHEET] uses Material3's [ModalBottomSheet] with
 * `skipPartiallyExpanded = false`, so the sheet starts partially expanded and the user can drag
 * it open to full height -- the Compose equivalent of the SwiftUI port's
 * `.presentationDetents([.medium, .large])`. [FilterSheetPresentation.FULL_SCREEN] uses a plain
 * [Dialog] with `usePlatformDefaultWidth = false` filling the screen -- the Compose equivalent
 * of `.fullScreenCover`; a full-screen `ModalBottomSheet` variant was the other option
 * considered, but a bare [Dialog] avoids inheriting any bottom-sheet-specific drag/scrim
 * behavior that a "full screen" presentation shouldn't have.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    store: FilterStore,
    groupIds: List<String>,
    presentation: FilterSheetPresentation = FilterSheetPresentation.SHEET,
    sectionMaxHeight: Dp = DefaultSectionMaxHeight,
    modifier: Modifier = Modifier,
) {
    val filterState by store.state.collectAsStateWithLifecycle()
    val panelOpen = filterState.ui.panel.open
    if (!panelOpen) return

    when (presentation) {
        FilterSheetPresentation.SHEET -> {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
            val scope = rememberCoroutineScope()

            ModalBottomSheet(
                onDismissRequest = { store.closePanel() },
                sheetState = sheetState,
                modifier = modifier,
            ) {
                FilterSheetContent(
                    store = store,
                    groupIds = groupIds,
                    sectionMaxHeight = sectionMaxHeight,
                    onApply = {
                        store.commitAll()
                        scope.launch { sheetState.hide() }.invokeOnCompletion { store.closePanel() }
                    },
                )
            }
        }

        FilterSheetPresentation.FULL_SCREEN -> {
            Dialog(
                onDismissRequest = { store.closePanel() },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(modifier = modifier.fillMaxSize()) {
                    FilterSheetContent(
                        store = store,
                        groupIds = groupIds,
                        sectionMaxHeight = sectionMaxHeight,
                        onApply = {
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
private fun FilterSheetContent(
    store: FilterStore,
    groupIds: List<String>,
    sectionMaxHeight: Dp,
    onApply: () -> Unit,
) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current
    val resultCountState by store.resultCount.collectAsStateWithLifecycle()

    // Seed every group's draft from committed the first time the sheet appears -- unlike
    // FilterDropdown/FilterSidePanel (which each seed exactly one facet's draft as part of
    // opening), the sheet shows every group in `groupIds` at once, so it needs all of them
    // seeded together up front.
    LaunchedEffect(Unit) {
        store.dispatch(FilterAction.SeedDrafts(groupIds))
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        FilterSheetHeader(store = store, strings = strings)

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
        ) {
            groupIds.forEach { facetId ->
                val facet = remember(facetId) { store.facet(facetId) }
                if (facet != null) {
                    Column(modifier = Modifier.padding(theme.spacing.panelPad.dp)) {
                        Text(text = facet.label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Column(Modifier.padding(top = 6.dp)) {
                            FacetBody(
                                store = store,
                                facetId = facetId,
                                modifier = Modifier
                                    .heightIn(max = sectionMaxHeight)
                                    .verticalScroll(rememberScrollState()),
                            )
                        }
                    }
                    HorizontalDivider(color = theme.colors.border.asQuickFilterColor())
                }
            }
        }

        FilterFooterButton(
            theme = theme,
            label = strings.resultCount(resultCountState.count ?: 0),
            onClick = onApply,
        )
    }
}

@Composable
private fun FilterSheetHeader(store: FilterStore, strings: QuickFilterStrings) {
    val theme = LocalQuickFilterTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(theme.spacing.panelPad.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
