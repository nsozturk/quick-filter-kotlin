package dev.nsozturk.quickfilter.compose.bar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.nsozturk.quickfilter.core.ChipBadge
import dev.nsozturk.quickfilter.core.ChipKind
import dev.nsozturk.quickfilter.core.ChipSpec
import dev.nsozturk.quickfilter.core.Facet
import dev.nsozturk.quickfilter.core.FacetKind
import dev.nsozturk.quickfilter.core.FacetOption
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.Selection
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Regression guard proving [QuickFilterChip] actually RENDERS (not merely compiles) against a
 * real [FilterStore] -- the equivalent iOS/UIKit port of this library had code that type-checked
 * fine but rendered nothing at runtime because of an oversized-corner-radius mask bug, and that
 * bug was only caught by an instrumented/visual check, never by the compiler. These assertions
 * are that check for the Compose port.
 *
 * Pinned to API 34 via `@Config`: Robolectric 4.16.1 has no shadow support yet for the module's
 * compileSdk 36, which otherwise fails at test runtime with
 * `UnsupportedOperationException` from `DefaultSdkProvider` before a single test body runs.
 */
@Config(sdk = [34])
@RunWith(AndroidJUnit4::class)
class QuickFilterChipTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val colorFacet = Facet(
        id = "color",
        label = "Color",
        kind = FacetKind.MULTI,
        options = listOf(FacetOption("red", "Red"), FacetOption("blue", "Blue")),
    )

    private fun newStore(defaultSelection: Selection? = null): FilterStore {
        val dispatcher = StandardTestDispatcher()
        val scope = TestScope(dispatcher)
        return FilterStore(facets = listOf(colorFacet), chips = emptyList(), defaultSelection = defaultSelection, scope = scope)
    }

    @Test
    fun chipRendersItsLabelOnScreen() {
        val store = newStore()
        val spec = ChipSpec(facetId = "color", kind = ChipKind.DROPDOWN, label = "Color")

        composeRule.setContent {
            QuickFilterChip(store = store, spec = spec)
        }

        composeRule.onNodeWithText("Color").assertIsDisplayed()
    }

    @Test
    fun chipRendersItsBadgeCountAlongsideItsLabel() {
        val committed = Selection(options = mapOf("color" to listOf("red", "blue")))
        val store = newStore(defaultSelection = committed)
        val spec = ChipSpec(facetId = "color", kind = ChipKind.DROPDOWN, label = "Color", badge = ChipBadge.FACET_COUNT)

        composeRule.setContent {
            QuickFilterChip(store = store, spec = spec)
        }

        composeRule.onNodeWithText("Color").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertIsDisplayed()
    }

    @Test
    fun tappingDropdownChipOpensItsFacetDropdown() {
        val store = newStore()
        val spec = ChipSpec(facetId = "color", kind = ChipKind.DROPDOWN, label = "Color")

        composeRule.setContent {
            QuickFilterChip(store = store, spec = spec)
        }

        assertNull(store.openDropdownFacetId)

        composeRule.onNodeWithText("Color").performClick()
        composeRule.waitForIdle()

        assertEquals("color", store.openDropdownFacetId)
    }
}
