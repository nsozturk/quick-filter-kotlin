package dev.nsozturk.quickfilter.core

import java.util.Locale

/** Every user-visible string surfaced by the default UI, ready for i18n. */
data class QuickFilterStrings(
    val sort: String,
    val filter: String,
    val apply: String,
    val clear: String,
    val clearAll: String,
    val selectAll: String,
    val reset: String,
    val close: String,
    val back: String,
    val priceMin: String,
    val priceMax: String,
    val searchPlaceholder: (String) -> String,
    val resultCount: (Int) -> String,
    val facetCount: (Int) -> String,
    val removeLabel: (String) -> String,
)

object QuickFilterStringsEn {
    val strings = QuickFilterStrings(
        sort = "Sort",
        filter = "Filter",
        apply = "Apply",
        clear = "Clear",
        clearAll = "Clear all",
        selectAll = "Select all",
        reset = "Reset",
        close = "Close",
        back = "Back",
        priceMin = "Min",
        priceMax = "Max",
        searchPlaceholder = { "Search $it" },
        resultCount = { n -> "Show ${String.format(Locale.ROOT, "%,d", n)} results" },
        facetCount = { "$it" },
        removeLabel = { "Remove $it" },
    )
}

object QuickFilterStringsTr {
    val strings = QuickFilterStrings(
        sort = "Sırala",
        filter = "Filtrele",
        apply = "Uygula",
        clear = "Temizle",
        clearAll = "Tümünü temizle",
        selectAll = "Hepsini seç",
        reset = "Sıfırla",
        close = "Kapat",
        back = "Geri",
        priceMin = "Min",
        priceMax = "Maks",
        searchPlaceholder = { "$it ara" },
        resultCount = { n -> "${String.format(Locale.ROOT, "%,d", n)} sonucu göster" },
        facetCount = { "$it" },
        removeLabel = { "$it kaldır" },
    )
}
