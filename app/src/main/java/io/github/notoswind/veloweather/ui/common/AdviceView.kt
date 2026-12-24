package io.github.notoswind.veloweather.ui.common

import android.view.LayoutInflater
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import io.github.notoswind.veloweather.databinding.ItemAdviceOptionBinding
import io.github.notoswind.veloweather.databinding.ViewAdviceBinding
import io.github.notoswind.veloweather.domain.RideAdvice

/** Показывает карточку совета: вывод, причину замены и оценку каждого транспорта. */
fun ViewAdviceBinding.show(windowLabel: String, advice: RideAdvice, formatter: AdviceFormatter) {
    val context = root.context
    window.text = windowLabel
    headline.text = formatter.headline(advice)
    summary.text = formatter.summary(advice.summary)
    replacement.text = formatter.replacement(advice)
    replacement.isVisible = replacement.text.isNotEmpty()

    options.removeAllViews()
    val inflater = LayoutInflater.from(context)
    advice.options.forEach { option ->
        val row = ItemAdviceOptionBinding.inflate(inflater, options, true)
        val color = ContextCompat.getColor(context, option.verdict.color)
        row.icon.setImageResource(option.transport.category.icon)
        row.model.text = option.transport.model
        row.reasons.text = formatter.reasons(option, advice.summary)
        row.reasons.isVisible = option.reasons.isNotEmpty()
        row.verdict.setText(option.verdict.label)
        row.verdict.setTextColor(color)
    }
}
