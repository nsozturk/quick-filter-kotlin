package dev.nsozturk.quickfilter.compose.bar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterStrings
import dev.nsozturk.quickfilter.compose.theme.LocalQuickFilterTheme
import dev.nsozturk.quickfilter.compose.theme.asQuickFilterColor
import dev.nsozturk.quickfilter.compose.theme.quickFilterCornerShape
import dev.nsozturk.quickfilter.core.ChipActiveStyle
import dev.nsozturk.quickfilter.core.ChipKind
import dev.nsozturk.quickfilter.core.ChipSpec
import dev.nsozturk.quickfilter.core.FilterStore

/**
 * Compose port of `<Chip>`: renders one [ChipSpec], styled by its derived
 * [FilterStore.ChipState]. Reactivity note: [FilterStore.chipState] reads the store's current
 * `_state.value` synchronously (it is a plain function, not itself a Flow) -- collecting
 * [FilterStore.state] here via [collectAsStateWithLifecycle] is what actually subscribes this
 * composable to recomposition on every relevant state change; `chipState` is then recomputed
 * from that fresh, observed value on every such recomposition.
 */
@Composable
fun QuickFilterChip(store: FilterStore, spec: ChipSpec, modifier: Modifier = Modifier) {
    val theme = LocalQuickFilterTheme.current
    val strings = LocalQuickFilterStrings.current

    val filterState by store.state.collectAsStateWithLifecycle()
    val chipState = remember(filterState, spec) { store.chipState(spec) }

    val fillStyle = theme.chipActiveStyle == ChipActiveStyle.FILL
    val active = chipState.active

    val backgroundColor = when {
        !active -> theme.colors.chipBg.asQuickFilterColor()
        fillStyle -> theme.colors.chipActiveBorder.asQuickFilterColor()
        else -> theme.colors.chipActiveBg.asQuickFilterColor()
    }
    val textColor = when {
        !active -> theme.colors.chipText.asQuickFilterColor()
        fillStyle -> theme.colors.accentText.asQuickFilterColor()
        else -> theme.colors.chipActiveBorder.asQuickFilterColor()
    }
    val borderColor = if (active && !fillStyle) {
        theme.colors.chipActiveBorder.asQuickFilterColor()
    } else {
        Color.Transparent
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (chipState.open) 180f else 0f,
        label = "quickFilterChipChevronRotation",
    )

    val shape = quickFilterCornerShape(theme.radius.chip)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(1.dp, borderColor, shape)
            .clickable { store.chipTapped(spec) }
            .padding(horizontal = theme.spacing.chipPadX.dp, vertical = theme.spacing.chipPadY.dp),
    ) {
        Text(
            text = chipState.label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )

        if (spec.kind == ChipKind.DROPDOWN || spec.kind == ChipKind.SEGMENT) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation),
            )
        }

        if (chipState.badge > 0) {
            Text(
                text = "${chipState.badge}",
                color = theme.colors.badgeText.asQuickFilterColor(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(theme.colors.badgeBg.asQuickFilterColor())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        if (spec.removable && chipState.active && spec.kind == ChipKind.TOGGLE) {
            IconButton(
                onClick = { store.chipRemoved(spec) },
                modifier = Modifier.size(20.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = strings.removeLabel(chipState.label),
                    tint = textColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
