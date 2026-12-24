package io.github.notoswind.veloweather.ui.common

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Общая логика форм: загрузить запись, один раз заполнить поля, сохранить или удалить. */
abstract class EditViewModel<T : Any>(protected val state: SavedStateHandle) : ViewModel() {

    protected val itemId: Long = state[ARG_ID] ?: NEW_ID

    val isNew: Boolean get() = itemId == NEW_ID

    /**
     * Поля заполняются из базы один раз. После поворота экрана или перезапуска процесса
     * текст восстанавливают сами поля, и правки пользователя не теряются.
     */
    var isFormFilled: Boolean
        get() = state[KEY_FORM_FILLED] ?: false
        set(value) {
            state[KEY_FORM_FILLED] = value
        }

    private val _isFinished = MutableStateFlow(false)

    /** true, когда запись сохранена или удалена и форму пора закрыть. */
    val isFinished: StateFlow<Boolean> = _isFinished.asStateFlow()

    private val original by lazy {
        viewModelScope.async { if (isNew) null else load(itemId) }
    }

    /** Запись из базы или null, если создаётся новая. */
    suspend fun original(): T? = original.await()

    fun delete() {
        viewModelScope.launch {
            original()?.let { remove(it) }
            finish()
        }
    }

    protected fun finish() {
        _isFinished.value = true
    }

    protected abstract suspend fun load(id: Long): T?

    protected abstract suspend fun remove(item: T)

    companion object {
        const val ARG_ID = "id"
        const val NEW_ID = 0L
        private const val KEY_FORM_FILLED = "form_filled"
    }
}
