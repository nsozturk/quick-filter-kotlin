# quick-filter (Kotlin)

<p align="center">
  <img src="https://img.shields.io/badge/version-v0.1.0-7F52FF" alt="version v0.1.0">
  <img src="https://img.shields.io/badge/license-MIT-7F52FF" alt="license MIT">
  <img src="https://img.shields.io/badge/Kotlin-2.4%2B-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.4+">
  <img src="https://img.shields.io/badge/platform-Android%20minSdk%2024-3DDC84?logo=android&logoColor=white" alt="platform Android minSdk 24">
  <img src="https://img.shields.io/badge/Views%20%7C%20Compose-included-7F52FF" alt="Views and Compose included">
</p>

<p align="center">
  <img src="docs/media/hero.png" alt="quick-filter — chip bar, dropdowns and a slide-in filter panel for Views and Jetpack Compose" width="100%">
</p>

The **Kotlin/Android port** of [`react-native-quick-filter`](https://github.com/nsozturk/react-native-quick-filter) —
a quick-filter flow (chip bar, dropdowns, and a slide-in filter panel/sheet) for
native Android apps. Ships **both** a classic Android Views UI and a Jetpack
Compose UI on top of one shared, headless core — pick whichever your app uses,
or mix both (see the example app, which does exactly that).

## Screenshots

| Views: drilldown master list | Views: drilldown detail | Compose: master-detail | Compose: bottom sheet |
|---|---|---|---|
| ![Views drilldown master](docs/media/views-drilldown-master.png) | ![Views drilldown detail](docs/media/views-drilldown-detail.png) | ![Compose master-detail](docs/media/compose-master-detail.png) | ![Compose sheet](docs/media/compose-sheet.png) |

## Modules

| Module | What |
|---|---|
| `:core` | Headless state machine: `Facet`/`ChipSpec`/`Selection` data classes, `FilterReducer`, `FilterSelectors`, `FilterStore` (a `StateFlow`-based orchestrator), theme + i18n data types. Pure Kotlin/JVM — no Android dependency. |
| `:views` | Classic Android View components: `QuickFilterBarView`, `FilterDropdownView`, `FilterSidePanelView` (drilldown + master-detail), `FilterSheetFragment` (+ `FilterSheetPresenter` coordinator, a `BottomSheetDialogFragment`), facet body views. |
| `:compose` | Jetpack Compose components: `QuickFilterBar`, `FilterDropdown`, `FilterSidePanel` (drilldown + master-detail), `FilterSheet` (Material3 `ModalBottomSheet` / full-screen `Dialog`), facet body composables, `QuickFilterThemeProvider`. |
| `:app` | Example app: a launcher screen picking between a Views demo and a Compose demo, both built against `DemoData` (the same catalog as the Swift and React Native ports). |

## Install

Not yet published to Maven Central — consume as a local Gradle module (`includeBuild` /
`include(":core", ":views", ":compose")` in `settings.gradle.kts`) until it is.

Requires **minSdk 24**, **compileSdk 37** (`androidx.lifecycle:lifecycle-runtime-compose:2.11.0`,
pulled in transitively by `:compose`, requires compileSdk 37+ — see "Gotchas" below), Kotlin 2.4+.

## Quick start — Jetpack Compose

```kotlin
val store = FilterStore(
    facets = facets, chips = chips,
    resolveResultCount = { selection -> fetchCount(selection) },
    scope = rememberCoroutineScope(), // or a ViewModel's viewModelScope
)

QuickFilterThemeProvider {
    Column {
        QuickFilterBar(store = store)
        // your product grid, filtered by `store.state.value.committed`
    }
    FilterSidePanel(store = store, groupIds = listOf("brand", "price"), variant = FilterPanelVariant.MASTER_DETAIL)
}
```

## Quick start — Views

```kotlin
val store = FilterStore(facets = facets, chips = chips, resolveResultCount = { fetchCount(it) }, scope = lifecycleScope)

val barView = QuickFilterBarView(context)
val panelView = FilterSidePanelView(context)
barView.bind(store = store, lifecycleOwner = this)
panelView.bind(store = store, groupIds = listOf("brand", "price"), lifecycleOwner = this, variant = FilterPanelVariant.DRILLDOWN)
// add both as views, pin with your layout of choice -- see app/.../views/ViewsDemoActivity.kt
```

## The three detailed-filter presentations

All share one `FilterStore` — mount whichever fits your screen (render exactly
one at a time, matching the RN/Swift ports' contract):

```kotlin
FilterSidePanelView(...).bind(store, groups, lifecycleOwner, variant = FilterPanelVariant.DRILLDOWN)      // Trendyol-style
FilterSidePanelView(...).bind(store, groups, lifecycleOwner, variant = FilterPanelVariant.MASTER_DETAIL)  // Amazon-style
FilterSheetFragment().apply { bind(store, groups) }.show(supportFragmentManager, "sheet")                 // MediaMarkt-style
```

## ⚠️ Gotchas

- **`theme.radius.chip` = 999** (the "pill" convention). Both `:views`' `ChipView`
  and `:compose`'s `QuickFilterChip` **clamp** this to `min(radius, height/2)` before
  applying it — never pass a raw theme radius straight into a `GradientDrawable`/
  `RoundedCornerShape` without checking against the equivalent iOS/UIKit bug this
  library's Swift port hit (an unclamped 999px corner radius on a small view produced
  a fully-degenerate CALayer mask, making the chip invisible at runtime despite
  compiling cleanly — the exact kind of bug a type checker can't catch).
- **Edge-to-edge / status bar insets.** `targetSdk 35+` enforces edge-to-edge
  display; if your Activity draws content under the status bar without consuming
  window insets, **the status bar's own window intercepts touches in that strip**,
  silently breaking taps on anything positioned there (this bit the `ViewsDemoActivity`
  example — chip taps produced zero effect until `ViewCompat.setOnApplyWindowInsetsListener`
  padded the content down by `systemBars().top`). Compose: use `Modifier.statusBarsPadding()`
  (or scaffold with proper insets) on your root content.
- **`FilterStore`'s `scope` constructor param has no default** — pass `lifecycleScope`
  (Views/Activity), `rememberCoroutineScope()` (Compose, screen-scoped), or a
  `ViewModel`'s `viewModelScope` (survives configuration changes — preferred for real apps).
- **Robolectric + very new `compileSdk`**: if you add Compose UI tests via
  `createComposeRule()` + Robolectric against a compileSdk newer than Robolectric's
  latest shadow support, pin the test with `@Config(sdk = [34])` (or whatever the
  latest Robolectric-supported API level is) — otherwise tests fail at runtime with
  `UnsupportedOperationException` from `DefaultSdkProvider` before any test body runs.

## Example app

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.nsozturk.quickfilter.app/.MainActivity
```

Launcher screen → **Views Demo** (drilldown + master-detail, switchable at
runtime) or **Compose Demo** (master-detail + Material3 bottom sheet, switchable
at runtime).

## Development

```sh
./gradlew build                      # all modules, debug + release, lint, unit tests
./gradlew :core:test                 # headless core (24 tests)
./gradlew :views:test                # Robolectric-backed View render checks
./gradlew :compose:testDebugUnitTest # Robolectric-backed Compose UI tests
```

## Sibling ports

Part of the `quick-filter` family — the same headless model, three platforms:

- [`react-native-quick-filter`](https://github.com/nsozturk/react-native-quick-filter) — React Native / Expo
- [`quick-filter-swift`](https://github.com/nsozturk/quick-filter-swift) — iOS (UIKit + SwiftUI)

## License

MIT — same as the parent [`react-native-quick-filter`](https://github.com/nsozturk/react-native-quick-filter) project.
