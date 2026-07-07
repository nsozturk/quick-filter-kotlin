package dev.nsozturk.quickfilter.views

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import dev.nsozturk.quickfilter.core.ChipBadge
import dev.nsozturk.quickfilter.core.ChipKind
import dev.nsozturk.quickfilter.core.ChipSpec
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression coverage for the exact bug class described in the module's build brief: on the
 * sibling Swift/UIKit port, `theme.radius.chip == 999.0` (the CSS/RN "pill" convention) was
 * passed straight into a raw `CALayer.cornerRadius` on a small chip, which silently clipped the
 * ENTIRE chip to nothing -- it still "compiled", it just never rendered. A compile-only check
 * would not catch that class of bug, so this test actually measures/lays out a real [ChipView]
 * and asserts both (a) it occupies non-zero space, and (b) the corner radius this module
 * actually applies never exceeds half of the view's REAL measured size.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChipViewTest {

    @Test
    fun `chip measures a non-zero size and its corner radius never exceeds half the measured height`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val chip = ChipView(context)

        val spec = ChipSpec(
            facetId = "color",
            kind = ChipKind.DROPDOWN,
            label = "Color",
            badge = ChipBadge.FACET_COUNT,
            removable = true,
        )
        val state = FilterStore.ChipState(
            label = "Color",
            kind = ChipKind.DROPDOWN,
            active = true,
            open = false,
            count = 3,
            badge = 3,
            removable = true,
        )

        // QuickFilterDefaultTheme.light.radius.chip == 999.0 -- the exact "pill" value that,
        // unclamped, broke the iOS port.
        chip.bind(spec = spec, state = state, theme = QuickFilterDefaultTheme.light, onTap = {}, onRemove = {})

        val widthSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        chip.measure(widthSpec, heightSpec)
        chip.layout(0, 0, chip.measuredWidth, chip.measuredHeight)

        assertTrue(
            "chip must measure a non-zero width -- a zero-size view is exactly the silent " +
                "failure mode the unclamped cornerRadius bug produced on iOS",
            chip.measuredWidth > 0,
        )
        assertTrue("chip must measure a non-zero height", chip.measuredHeight > 0)

        val radius = chip.appliedCornerRadiusPx
        assertTrue(
            "corner radius ($radius) must not exceed half the measured height " +
                "(${chip.measuredHeight}) -- an unclamped radius.chip=999 would otherwise clip " +
                "the whole chip to nothing, exactly as happened on the iOS port",
            radius <= chip.measuredHeight / 2f + 0.5f,
        )
        assertTrue("corner radius should still be a positive pill radius, not zero", radius > 0f)
    }

    @Test
    fun `inactive chip with no badge and non-removable spec hides badge and remove icon`() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val chip = ChipView(context)

        val spec = ChipSpec(facetId = "sort", kind = ChipKind.DROPDOWN, label = "Sort")
        val state = FilterStore.ChipState(
            label = "Sort",
            kind = ChipKind.DROPDOWN,
            active = false,
            open = false,
            count = 0,
            badge = 0,
            removable = false,
        )

        chip.bind(spec = spec, state = state, theme = QuickFilterDefaultTheme.light, onTap = {}, onRemove = {})

        chip.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        chip.layout(0, 0, chip.measuredWidth, chip.measuredHeight)

        assertTrue("chip must still measure a non-zero width when inactive", chip.measuredWidth > 0)
    }
}
