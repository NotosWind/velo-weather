package io.github.notoswind.veloweather.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.notoswind.veloweather.databinding.FragmentListBinding

/** Заполняет пустое состояние общего макета списка. */
fun FragmentListBinding.setEmptyState(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes text: Int,
) {
    emptyIcon.setImageResource(icon)
    emptyTitle.setText(title)
    emptyText.setText(text)
}
