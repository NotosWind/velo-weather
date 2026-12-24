package io.github.notoswind.veloweather.ui.common

import android.content.Context
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Filter
import androidx.annotation.StringRes
import androidx.core.view.allViews
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout
import io.github.notoswind.veloweather.R

/** Убирает ошибку поля, как только пользователь начинает его исправлять. */
fun View.clearErrorsOnEdit() = allViews.filterIsInstance<TextInputLayout>().forEach { field ->
    field.editText?.doAfterTextChanged { field.error = null }
}

/** Читает обязательный текст. Если поле пустое, показывает ошибку и возвращает null. */
fun TextInputLayout.requireText(): String? {
    val text = editText?.text?.toString()?.trim().orEmpty()
    error = if (text.isEmpty()) context.getString(R.string.error_required) else null
    return text.ifEmpty { null }
}

/** Читает число с точкой или запятой. Вне диапазона показывает ошибку и возвращает null. */
fun TextInputLayout.requireNumber(range: ClosedFloatingPointRange<Double>): Double? {
    val number = editText?.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
    val valid = number != null && number in range
    error = if (valid) {
        null
    } else {
        context.getString(
            R.string.error_number_range, formatDecimal(range.start), formatDecimal(range.endInclusive)
        )
    }
    return number.takeIf { valid }
}

/** Выпадающий список для перечисления. */
class EnumDropdown<T : Enum<T>>(
    private val view: AutoCompleteTextView,
    private val items: List<T>,
    @StringRes label: (T) -> Int,
) {
    private val labels = items.map { view.context.getString(label(it)) }

    init {
        view.setAdapter(UnfilteredAdapter(view.context, labels))
    }

    /** Значение хранится в тексте поля, поэтому переживает поворот экрана. */
    var value: T
        get() = items[labels.indexOf(view.text.toString()).coerceAtLeast(0)]
        set(value) = view.setText(labels[items.indexOf(value)], false)

    fun onSelected(action: (T) -> Unit) {
        view.setOnItemClickListener { _, _, position, _ -> action(items[position]) }
    }
}

/** Обычный ArrayAdapter прячет пункты, не похожие на текст поля. Здесь нужны всегда все. */
private class UnfilteredAdapter(context: Context, private val labels: List<String>) :
    ArrayAdapter<String>(context, android.R.layout.simple_list_item_1, labels) {

    override fun getFilter() = object : Filter() {
        override fun performFiltering(constraint: CharSequence?) =
            FilterResults().apply {
                values = labels
                count = labels.size
            }

        override fun publishResults(constraint: CharSequence?, results: FilterResults?) =
            notifyDataSetChanged()
    }
}
