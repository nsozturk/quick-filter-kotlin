package dev.nsozturk.quickfilter.app.compose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.nsozturk.quickfilter.app.DemoData
import dev.nsozturk.quickfilter.compose.bar.QuickFilterBar
import dev.nsozturk.quickfilter.compose.dropdown.FilterDropdown
import dev.nsozturk.quickfilter.compose.panel.FilterPanelVariant
import dev.nsozturk.quickfilter.compose.panel.FilterSidePanel
import dev.nsozturk.quickfilter.compose.sheet.FilterSheet
import dev.nsozturk.quickfilter.compose.sheet.FilterSheetPresentation
import dev.nsozturk.quickfilter.compose.theme.QuickFilterThemeProvider
import dev.nsozturk.quickfilter.core.FilterStore
import kotlinx.coroutines.delay

private enum class DetailMode { MASTER_DETAIL, SHEET }

/**
 * Jetpack Compose demo: [QuickFilterBar] + [FilterDropdown] + a toggle between
 * [FilterSidePanel] (MASTER_DETAIL variant) and [FilterSheet] (SHEET presentation), proving
 * both the panel and the Material3 bottom-sheet flow work against the same [FilterStore].
 */
class ComposeDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    QuickFilterThemeProvider {
                        ComposeDemoScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeDemoScreen() {
    val scope = rememberCoroutineScope()
    val store = remember {
        FilterStore(
            facets = DemoData.facets,
            chips = DemoData.chips,
            resolveResultCount = { selection ->
                delay(200)
                DemoData.fakeResultCount(selection)
            },
            scope = scope,
        )
    }
    var mode by remember { mutableStateOf(DetailMode.MASTER_DETAIL) }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        QuickFilterBar(store = store)

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
            Button(onClick = { mode = DetailMode.MASTER_DETAIL }, modifier = Modifier.padding(end = 8.dp)) {
                Text("Master-detail")
            }
            Button(onClick = { mode = DetailMode.SHEET }) {
                Text("Sheet")
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            ProductGrid()
            FilterDropdown(store = store)
        }
    }

    when (mode) {
        DetailMode.MASTER_DETAIL -> FilterSidePanel(
            store = store,
            groupIds = DemoData.panelGroups,
            variant = FilterPanelVariant.MASTER_DETAIL,
        )
        DetailMode.SHEET -> FilterSheet(
            store = store,
            groupIds = DemoData.panelGroups,
            presentation = FilterSheetPresentation.SHEET,
        )
    }
}

@Composable
private fun ProductGrid() {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(12) { index ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Product #${index + 1}", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Text("$${199 + index * 60}", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
