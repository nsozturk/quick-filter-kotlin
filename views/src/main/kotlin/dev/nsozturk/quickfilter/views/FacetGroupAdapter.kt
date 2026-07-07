package dev.nsozturk.quickfilter.views

import android.view.Gravity
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.nsozturk.quickfilter.core.FilterStore
import dev.nsozturk.quickfilter.core.QuickFilterTheme

/**
 * The DRILLDOWN master list row: facet label + active-facet count + a forward chevron. Tapping
 * a row calls [onGroupTapped] with that facet's id (the caller wires this to
 * `store.setPanelGroup(id)`).
 */
internal class FacetGroupAdapter(
    private val store: FilterStore,
    private val groupIds: List<String>,
    private val theme: QuickFilterTheme,
    private val onGroupTapped: (String) -> Unit,
) : RecyclerView.Adapter<FacetGroupAdapter.RowHolder>() {

    class RowHolder(val row: LinearLayout, val label: TextView, val count: TextView, val chevron: ImageView) :
        RecyclerView.ViewHolder(row)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowHolder {
        val context = parent.context
        val padX = dpToPxInt(16.0, context)
        val padY = dpToPxInt(14.0, context)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            setPadding(padX, padY, padX, padY)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val label = TextView(context).apply { setTextColor(parseThemeColor(theme.colors.text)) }
        val count = TextView(context).apply {
            setTextColor(parseThemeColor(theme.colors.textMuted))
            setPadding(dpToPxInt(8.0, context), 0, dpToPxInt(8.0, context), 0)
        }
        val chevron = ImageView(context).apply {
            setImageDrawable(ChevronDrawable(parseThemeColor(theme.colors.textMuted)))
            rotation = -90f // static "forward" nav indicator, not an open/closed toggle
        }
        row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(count)
        row.addView(chevron, LinearLayout.LayoutParams(dpToPxInt(12.0, context), dpToPxInt(12.0, context)))
        return RowHolder(row, label, count, chevron)
    }

    override fun onBindViewHolder(holder: RowHolder, position: Int) {
        val facetId = groupIds[position]
        val facet = store.facet(facetId)
        holder.label.text = facet?.label ?: facetId
        val count = facet?.let { store.facetCount(facetId) } ?: 0
        holder.count.text = if (count > 0) count.toString() else ""
        holder.row.setOnClickListener { onGroupTapped(facetId) }
    }

    override fun getItemCount(): Int = groupIds.size
}
