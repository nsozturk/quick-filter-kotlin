package dev.nsozturk.quickfilter.compose.internal

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.compose.theme.quickFilterCornerShape
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * The sticky "Show N results" / apply CTA shared by [dev.nsozturk.quickfilter.compose.panel.FilterSidePanel]
 * and [dev.nsozturk.quickfilter.compose.sheet.FilterSheet]. `internal` (module-scoped, not
 * package-scoped) so both sibling packages can reuse it without a public API surface.
 */
@Composable
internal fun FilterFooterButton(
    theme: QuickFilterTheme,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = quickFilterCornerShape(theme.radius.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = theme.colors.cta.asQuickFilterColor(),
            contentColor = theme.colors.ctaText.asQuickFilterColor(),
        ),
        // padding MUST be outermost: padding-then-fillMaxWidth gives the button a true outer
        // margin (background/ripple sized to parentWidth - 2*pad); fillMaxWidth-then-padding
        // would instead stretch the clickable background edge-to-edge and only inset the text.
        modifier = modifier
            .padding(theme.spacing.panelPad.dp)
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Text(text = label, fontWeight = FontWeight.Bold)
    }
}
