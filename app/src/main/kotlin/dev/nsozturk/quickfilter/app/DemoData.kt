package dev.nsozturk.quickfilter.app

import dev.nsozturk.quickfilter.core.ApplyMode
import dev.nsozturk.quickfilter.core.ChipBadge
import dev.nsozturk.quickfilter.core.ChipKind
import dev.nsozturk.quickfilter.core.ChipSpec
import dev.nsozturk.quickfilter.core.Facet
import dev.nsozturk.quickfilter.core.FacetKind
import dev.nsozturk.quickfilter.core.FacetOption
import dev.nsozturk.quickfilter.core.Presentation
import dev.nsozturk.quickfilter.core.RangePreset
import dev.nsozturk.quickfilter.core.Selection
import kotlin.math.max

/** Demo facets/chips shared by the Views and Compose example screens. Mirrors the Swift
 * example app's `DemoData.swift` so both native ports demo the same catalog. */
object DemoData {

    val facets: List<Facet> = listOf(
        Facet(
            id = "sort",
            label = "Sort",
            kind = FacetKind.SINGLE,
            options = listOf(
                FacetOption("recommended", "Recommended"),
                FacetOption("priceAsc", "Price: Low to High"),
                FacetOption("priceDesc", "Price: High to Low"),
            ),
        ),
        Facet(
            id = "category",
            label = "Category",
            kind = FacetKind.MULTI,
            options = listOf(
                FacetOption("shoes", "Shoes"),
                FacetOption("bags", "Bags"),
                FacetOption("clothing", "Clothing"),
                FacetOption("accessories", "Accessories"),
                FacetOption("sports", "Sports & Outdoor"),
            ),
            searchable = true,
            selectAll = true,
        ),
        Facet(
            id = "brand",
            label = "Brand",
            kind = FacetKind.MULTI,
            options = listOf(
                FacetOption("nike", "Nike"),
                FacetOption("adidas", "Adidas"),
                FacetOption("puma", "Puma"),
                FacetOption("newBalance", "New Balance"),
                FacetOption("converse", "Converse"),
                FacetOption("vans", "Vans"),
                FacetOption("reebok", "Reebok"),
                FacetOption("asics", "Asics"),
            ),
            searchable = true,
            selectAll = true,
            columns = 2,
        ),
        Facet(
            id = "price",
            label = "Price",
            kind = FacetKind.RANGE,
            min = 0.0,
            max = 5000.0,
            presets = listOf(
                RangePreset("p1", "$0 – $300", 0.0, 300.0),
                RangePreset("p2", "$300 – $600", 300.0, 600.0),
                RangePreset("p3", "$600+", 600.0, null),
            ),
        ),
        Facet(
            id = "express",
            label = "Express Delivery",
            kind = FacetKind.TOGGLE,
            options = listOf(FacetOption("on", "Express Delivery")),
        ),
    )

    val chips: List<ChipSpec> = listOf(
        ChipSpec(facetId = "filter", kind = ChipKind.ACTION, label = "Filter", opens = Presentation.SIDE_PANEL),
        ChipSpec(facetId = "sort", kind = ChipKind.DROPDOWN, label = "Sort"),
        ChipSpec(facetId = "category", kind = ChipKind.DROPDOWN),
        ChipSpec(facetId = "brand", kind = ChipKind.DROPDOWN),
        ChipSpec(facetId = "price", kind = ChipKind.DROPDOWN),
        ChipSpec(facetId = "express", kind = ChipKind.TOGGLE, removable = true),
    )

    val panelGroups = listOf("category", "brand", "price")

    fun fakeResultCount(selection: Selection): Int {
        var count = 12480
        selection.options["category"]?.let { if (it.isNotEmpty()) count /= (it.size + 1) }
        selection.options["brand"]?.let { if (it.isNotEmpty()) count /= (it.size + 1) }
        if (selection.ranges["price"] != null) count = (count * 0.6).toInt()
        selection.options["express"]?.let { if (it.isNotEmpty()) count = (count * 0.3).toInt() }
        return max(count, 1)
    }
}
