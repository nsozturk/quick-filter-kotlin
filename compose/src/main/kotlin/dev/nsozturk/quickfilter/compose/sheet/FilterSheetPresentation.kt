package dev.nsozturk.quickfilter.compose.sheet

/** How [FilterSheet] presents itself. Pure UI-layer concern, mirrors the SwiftUI port's enum. */
enum class FilterSheetPresentation {
    /** A [androidx.compose.material3.ModalBottomSheet] the user can drag between partial and full height. */
    SHEET,

    /** A full-screen [androidx.compose.ui.window.Dialog] with no platform chrome/width constraint. */
    FULL_SCREEN,
}
