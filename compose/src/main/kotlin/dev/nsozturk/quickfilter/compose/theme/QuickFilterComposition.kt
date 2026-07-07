package dev.nsozturk.quickfilter.compose.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import dev.nsozturk.quickfilter.core.QuickFilterDefaultTheme
import dev.nsozturk.quickfilter.core.QuickFilterStrings
import dev.nsozturk.quickfilter.core.QuickFilterStringsEn
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * Theme/strings are threaded through as [androidx.compose.runtime.CompositionLocal]s (the
 * idiomatic Compose analogue of the SwiftUI port's `EnvironmentValues` extension), rather than
 * as explicit parameters on every composable in this module. Both locals carry sensible
 * defaults (light theme / English strings), so every `QuickFilter*` composable renders
 * correctly even without wrapping the tree in [QuickFilterThemeProvider].
 */
val LocalQuickFilterTheme = staticCompositionLocalOf { QuickFilterDefaultTheme.light }

val LocalQuickFilterStrings = staticCompositionLocalOf { QuickFilterStringsEn.strings }

/**
 * Provides a [QuickFilterTheme] + [QuickFilterStrings] pair to every `QuickFilter*` composable
 * below it in the tree. Wrap your screen's content in this once; omit it entirely to fall back
 * to the light theme + English strings defaults.
 */
@Composable
fun QuickFilterThemeProvider(
    theme: QuickFilterTheme = QuickFilterDefaultTheme.light,
    strings: QuickFilterStrings = QuickFilterStringsEn.strings,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalQuickFilterTheme provides theme,
        LocalQuickFilterStrings provides strings,
        content = content,
    )
}
