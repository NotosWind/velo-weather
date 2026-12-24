package io.github.notoswind.veloweather.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.remote.LoadError
import io.github.notoswind.veloweather.databinding.ViewLoadStateBinding

@get:StringRes
val LoadError.message: Int
    get() = when (this) {
        LoadError.NO_CONNECTION -> R.string.error_no_connection
        LoadError.SERVER -> R.string.error_server
    }

fun ViewLoadStateBinding.showLoading() {
    root.isVisible = true
    progress.isVisible = true
    message.isVisible = false
}

fun ViewLoadStateBinding.showError(error: LoadError, onRetry: () -> Unit) = showMessage(
    R.drawable.ic_cloud_off, R.string.error_title, error.message, R.string.action_retry, onRetry
)

/** Сообщение на весь экран с одной кнопкой. */
fun ViewLoadStateBinding.showMessage(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes text: Int,
    @StringRes action: Int?,
    onAction: () -> Unit = {},
) {
    root.isVisible = true
    progress.isVisible = false
    message.isVisible = true
    messageIcon.setImageResource(icon)
    messageTitle.setText(title)
    messageText.setText(text)
    messageButton.isVisible = action != null
    action?.let(messageButton::setText)
    messageButton.setOnClickListener { onAction() }
}

fun ViewLoadStateBinding.hide() {
    root.isVisible = false
}
