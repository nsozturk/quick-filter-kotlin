package dev.nsozturk.quickfilter.compose.bar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.core.FilterStore

/**
 * Compose port of `<QuickFilterBar>`: a horizontally scrolling row of chips, one per
 * [FilterStore.chips]. `chips` is a static config list handed to the store at construction
 * time (never reordered/mutated at runtime), so its index is a stable, collision-free
 * [LazyRow] key.
 *
 * Each [QuickFilterChip] subscribes to [FilterStore.state] independently, so this composable
 * itself does not need to collect the store's state -- Compose's fine-grained recomposition
 * means only the chip(s) whose derived [FilterStore.ChipState] actually changed will recompose,
 * not the whole bar.
 */
@Composable
fun QuickFilterBar(
    store: FilterStore,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
) {
    val theme = LocalQuickFilterTheme.current

    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(theme.spacing.chipGapX.dp),
    ) {
        itemsIndexed(store.chips, key = { index, _ -> index }) { _, spec ->
            QuickFilterChip(store = store, spec = spec)
        }
    }
}
