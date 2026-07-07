package dev.nsozturk.quickfilter.views

import android.content.Context
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatTextView

/**
 * A [LinearLayout] that notifies [onSizeChangedListener] with its REAL, final measured size.
 * Used anywhere a theme corner-radius needs to be clamped against a container's actual bounds
 * (see [clampCornerRadiusPx]) instead of guessing a size at construction time, when a view may
 * still be laid out at 0x0.
 */
internal class RadiusAwareLinearLayout(context: Context) : LinearLayout(context) {
    var onSizeChangedListener: ((width: Int, height: Int) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        onSizeChangedListener?.invoke(w, h)
    }
}

/** Same as [RadiusAwareLinearLayout], for the (typically CTA-button-shaped) [TextView] cases. */
internal class RadiusAwareTextView(context: Context) : AppCompatTextView(context) {
    var onSizeChangedListener: ((width: Int, height: Int) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        onSizeChangedListener?.invoke(w, h)
    }
}
