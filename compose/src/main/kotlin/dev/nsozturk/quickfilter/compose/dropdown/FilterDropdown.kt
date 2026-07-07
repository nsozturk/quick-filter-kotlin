package dev.nsozturk.quickfilter.compose.dropdown

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.bodies.FacetBody
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.compose.theme.quickFilterCornerShape
import dev.nsozturk.quickfilter.core.FilterStore

/**
 * Compose port of `<FilterDropdown>`: a card that drops down below the bar for whichever
 * facet's dropdown chip is open, with a Clear/Apply footer. Mount once per screen, below your
 * [dev.nsozturk.quickfilter.compose.bar.QuickFilterBar].
 *
 * [FilterStore.openDropdownFacetId] is nulled out the instant the dropdown starts closing (see
 * `FilterReducer.CloseDropdown`), which would otherwise blank [FacetBody]'s content mid
 * fade-out inside [AnimatedVisibility]. [lastFacetId] remembers the most recent non-null id so
 * the closing animation still has something to render.
 */
@Composable
fun FilterDropdown(store: FilterStore, modifier: Modifier = Modifier) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current
    val filterState by store.state.collectAsStateWithLifecycle()
    val openFacetId = filterState.ui.openDropdownFacetId

    var lastFacetId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(openFacetId) {
        if (openFacetId != null) lastFacetId = openFacetId
    }
    val displayedFacetId = openFacetId ?: lastFacetId

    AnimatedVisibility(
        visible = openFacetId != null,
        enter = fadeIn() + slideInVertically(initialOffsetY = { -it / 4 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { -it / 4 }),
        modifier = modifier,
    ) {
        val facetId = displayedFacetId
        if (facetId != null) {
            Surface(
                shape = quickFilterCornerShape(theme.radius.panel),
                color = theme.colors.surface.asQuickFilterColor(),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Column {
                    FacetBody(store = store, facetId = facetId, modifier = Modifier.padding(theme.spacing.panelPad.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { store.clearFacet(facetId) }) {
                            Text(strings.clear)
                        }
                        Button(
                            onClick = {
                                store.commitFacet(facetId)
                                store.closeDropdown()
                            },
                            shape = quickFilterCornerShape(theme.radius.button),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.colors.cta.asQuickFilterColor(),
                                contentColor = theme.colors.ctaText.asQuickFilterColor(),
                            ),
                        ) {
                            Text(strings.apply)
                        }
                    }
                }
            }
        }
    }
}
