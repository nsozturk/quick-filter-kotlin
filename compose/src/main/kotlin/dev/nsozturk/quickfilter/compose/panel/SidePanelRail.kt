package dev.nsozturk.quickfilter.compose.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.core.FilterStore

/** The Amazon-style ~96dp left navigation rail used by [FilterSidePanel]'s master-detail variant. */
internal val SidePanelRailWidth = 96.dp

/**
 * Compose port of `<SidePanelRail>`. Two-line, ellipsized labels (rather than a manually
 * shrinking font, per this module's documented choice) plus an active-state accent bar/text
 * and a facet-count badge.
 */
@Composable
fun SidePanelRail(store: FilterStore, groupIds: List<String>, modifier: Modifier = Modifier) {
    val theme = LocalQuickFilterTheme.current
    val filterState by store.state.collectAsStateWithLifecycle()
    val activeGroupId = filterState.ui.panel.activeGroupId

    Column(
        modifier = modifier
            .width(SidePanelRailWidth)
            .fillMaxHeight()
            .background(theme.colors.surfaceAlt.asQuickFilterColor())
            .verticalScroll(rememberScrollState()),
    ) {
        groupIds.forEach { facetId ->
            val facet = remember(filterState, facetId) { store.facet(facetId) }
            val count = remember(filterState, facetId) { store.facetCount(facetId) }
            val active = facetId == activeGroupId

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { store.setPanelGroup(facetId) }
                    .padding(vertical = 14.dp, horizontal = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(28.dp)
                        .background(if (active) theme.colors.accent.asQuickFilterColor() else Color.Transparent),
                )
                Box(Modifier.width(4.dp))
                Text(
                    text = facet?.label ?: facetId,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) theme.colors.accent.asQuickFilterColor() else theme.colors.text.asQuickFilterColor(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (count > 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(theme.colors.badgeBg.asQuickFilterColor()),
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.colors.badgeText.asQuickFilterColor(),
                        )
                    }
                }
            }
        }
    }
}
