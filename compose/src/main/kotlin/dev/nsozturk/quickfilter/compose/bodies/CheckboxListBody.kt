package dev.nsozturk.quickfilter.compose.bodies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.core.FacetKind
import dev.nsozturk.quickfilter.core.FacetOption
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * Compose port of `CheckboxListBody` / `RadioListBody`: an optional search field, an optional
 * select-all/clear-all toggle (multi facets only), and the option rows themselves -- laid out
 * in 1 or [dev.nsozturk.quickfilter.core.Facet.columns] columns. Works for both `SINGLE`
 * (exclusive, rendered with [RadioButton]) and `MULTI` (additive, rendered with [Checkbox])
 * facets -- exclusivity itself is entirely [FilterStore.toggleOption]'s responsibility, this
 * composable just renders whatever [FilterStore.isOptionSelected] reports.
 */
@Composable
fun CheckboxListBody(store: FilterStore, facetId: String, modifier: Modifier = Modifier) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current
    val filterState by store.state.collectAsStateWithLifecycle()

    var searchQuery by rememberSaveable(facetId) { mutableStateOf("") }

    val facet = remember(filterState, facetId) { store.facet(facetId) }
    val visibleOptions = remember(filterState, facetId, searchQuery) {
        store.visibleOptions(facetId, searchQuery)
    }
    val selectedValues = remember(filterState, facetId) { store.optionValue(facetId) }

    Column(modifier = modifier) {
        if (facet?.searchable == true) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchPlaceholder(facet.label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(Modifier.height(10.dp))
        }

        if (facet?.selectAll == true && facet.kind == FacetKind.MULTI) {
            val total = facet.options?.size ?: 0
            val allSelected = total > 0 && selectedValues.size >= total
            TextButton(onClick = {
                if (allSelected) store.clearFacet(facetId) else store.selectAll(facetId)
            }) {
                Text(
                    text = if (allSelected) strings.clearAll else strings.selectAll,
                    color = theme.colors.accent.asQuickFilterColor(),
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Box(Modifier.height(4.dp))
        }

        val columns = facet?.columns ?: 1
        if (columns == 2) {
            visibleOptions.chunked(2).forEach { rowOptions ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowOptions.forEach { option ->
                        Box(modifier = Modifier.weight(1f)) {
                            OptionRow(store, facetId, option, selectedValues.contains(option.id), facet?.kind, theme)
                        }
                    }
                    if (rowOptions.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
                Box(Modifier.height(12.dp))
            }
        } else {
            visibleOptions.forEach { option ->
                OptionRow(store, facetId, option, selectedValues.contains(option.id), facet?.kind, theme)
                Box(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun OptionRow(
    store: FilterStore,
    facetId: String,
    option: FacetOption,
    selected: Boolean,
    kind: FacetKind?,
    theme: QuickFilterTheme,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { store.toggleOption(facetId, option.id) }
            .padding(vertical = 4.dp),
    ) {
        if (kind == FacetKind.SINGLE) {
            RadioButton(selected = selected, onClick = { store.toggleOption(facetId, option.id) })
        } else {
            Checkbox(checked = selected, onCheckedChange = { store.toggleOption(facetId, option.id) })
        }
        Box(Modifier.width(6.dp))
        Text(
            text = option.count?.let { "${option.label} ($it)" } ?: option.label,
            color = theme.colors.text.asQuickFilterColor(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
