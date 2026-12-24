package io.github.notoswind.veloweather.ui.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.data.repository.ScheduleRepository
import io.github.notoswind.veloweather.ui.common.EditViewModel
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class ScheduleEditViewModel(
    state: SavedStateHandle,
    private val repository: ScheduleRepository,
) : EditViewModel<WorkSchedule>(state) {

    // Время выбирается в диалоге, а не в поле ввода, поэтому хранится здесь.
    val startMinutes = state.getStateFlow(KEY_START, DEFAULT_START)
    val endMinutes = state.getStateFlow(KEY_END, DEFAULT_END)

    fun setStart(minutes: Int) {
        state[KEY_START] = minutes
    }

    fun setEnd(minutes: Int) {
        state[KEY_END] = minutes
    }

    fun save(userName: String, workDays: Set<DayOfWeek>) {
        viewModelScope.launch {
            repository.save(
                WorkSchedule(itemId, userName, startMinutes.value, endMinutes.value, workDays)
            )
            finish()
        }
    }

    override suspend fun load(id: Long) = repository.getById(id)

    override suspend fun remove(item: WorkSchedule) = repository.delete(item)

    private companion object {
        const val KEY_START = "start"
        const val KEY_END = "end"
        const val DEFAULT_START = 9 * 60
        const val DEFAULT_END = 18 * 60
    }
}
