package dev.nsozturk.quickfilter.views

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

/** Minimal `afterTextChanged`-only listener helper, to avoid repeating the 3-method TextWatcher
 * boilerplate at every EditText call site in this module. */
internal inline fun EditText.onTextChanged(crossinline action: (String) -> Unit) {
    addTextChangedListener(
        object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = action(s?.toString().orEmpty())
        },
    )
}
