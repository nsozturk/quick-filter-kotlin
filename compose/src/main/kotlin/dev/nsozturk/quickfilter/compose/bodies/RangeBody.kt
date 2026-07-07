package dev.nsozturk.quickfilter.compose.bodies

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.compose.theme.quickFilterCornerShape
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.RangeValue

/**
 * Compose port of `RangeBody`: Min/Max numeric fields + preset chips.
 *
 * The text fields are seeded from [FilterStore.rangeValue] once per [facetId] (mirroring the
 * SwiftUI port's `.onAppear`), then edited locally and pushed to the store on every keystroke
 * via [FilterStore.setRange] -- re-seeding on *every* store emission (rather than once per
 * facetId) would otherwise fight the user's own typing, since every keystroke itself triggers
 * a new emission.
 */
@Composable
fun RangeBody(store: FilterStore, facetId: String, modifier: Modifier = Modifier) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current

    val presets = remember(facetId) { store.facet(facetId)?.presets.orEmpty() }
    val seedRange = remember(facetId) { store.rangeValue(facetId) }

    var minText by rememberSaveable(facetId) { mutableStateOf(formatRangeNumber(seedRange.min)) }
    var maxText by rememberSaveable(facetId) { mutableStateOf(formatRangeNumber(seedRange.max)) }

    fun applyFields(newMin: String, newMax: String) {
        store.setRange(facetId, RangeValue(newMin.toDoubleOrNull(), newMax.toDoubleOrNull()))
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = minText,
                onValueChange = {
                    minText = it
                    applyFields(it, maxText)
                },
                label = { Text(strings.priceMin) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = maxText,
                onValueChange = {
                    maxText = it
                    applyFields(minText, it)
                },
                label = { Text(strings.priceMax) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        if (presets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets, key = { it.id }) { preset ->
                    val shape = quickFilterCornerShape(theme.radius.chip)
                    Text(
                        text = preset.label,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(shape)
                            .background(theme.colors.chipBg.asQuickFilterColor(), shape)
                            .clickable {
                                store.setRange(facetId, RangeValue(preset.min, preset.max))
                                minText = formatRangeNumber(preset.min)
                                maxText = formatRangeNumber(preset.max)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

private fun formatRangeNumber(value: Double?): String = value?.let {
    if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
} ?: ""
