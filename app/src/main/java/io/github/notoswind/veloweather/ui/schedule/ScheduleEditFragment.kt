package io.github.notoswind.veloweather.ui.schedule

import android.os.Bundle
import android.view.View
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.lifecycle.createSavedStateHandle
import com.google.android.material.chip.Chip
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.databinding.FragmentScheduleEditBinding
import io.github.notoswind.veloweather.ui.common.EditFragment
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatMinutes
import io.github.notoswind.veloweather.ui.common.pickTime
import io.github.notoswind.veloweather.ui.common.requireText
import io.github.notoswind.veloweather.ui.common.shortName
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek

/** Форма смены: имя курьера, часы и дни недели. */
class ScheduleEditFragment : EditFragment<WorkSchedule>(R.layout.fragment_schedule_edit) {

    override val viewModel by appViewModels {
        ScheduleEditViewModel(createSavedStateHandle(), it.scheduleRepository)
    }
    override val deleteQuestion = R.string.schedule_delete_question

    private lateinit var binding: FragmentScheduleEditBinding

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding = FragmentScheduleEditBinding.bind(view)
        addDayChips()
        super.onViewCreated(view, savedInstanceState)

        binding.startButton.setOnClickListener {
            pickTime(viewModel.startMinutes.value, viewModel::setStart)
        }
        binding.endButton.setOnClickListener {
            pickTime(viewModel.endMinutes.value, viewModel::setEnd)
        }
        binding.saveButton.setOnClickListener { save() }

        val hours = combine(viewModel.startMinutes, viewModel.endMinutes) { start, end -> start to end }
        collectWhenStarted(hours) { (start, end) ->
            binding.startButton.text = formatMinutes(start)
            binding.endButton.text = formatMinutes(end)
            binding.overnightHint.isVisible = end <= start
        }
    }

    override suspend fun fillForm(item: WorkSchedule?) {
        val days = item?.workDays ?: WEEKDAYS
        dayChips().forEach { it.isChecked = it.tag in days }
        if (item == null) return
        binding.userName.setText(item.userName)
        viewModel.setStart(item.startMinutes)
        viewModel.setEnd(item.endMinutes)
    }

    private fun addDayChips() = DayOfWeek.entries.forEach { day ->
        val chip = layoutInflater.inflate(R.layout.chip_day, binding.daysGroup, false) as Chip
        // Постоянный id нужен, чтобы выбор дней пережил поворот экрана.
        chip.id = DAY_CHIP_IDS[day.ordinal]
        chip.tag = day
        chip.text = day.shortName()
        binding.daysGroup.addView(chip)
    }

    private fun dayChips(): Sequence<Chip> = binding.daysGroup.children.filterIsInstance<Chip>()

    private fun save() {
        val userName = binding.userNameLayout.requireText()
        val days = dayChips().filter { it.isChecked }.mapTo(mutableSetOf()) { it.tag as DayOfWeek }
        binding.daysError.isVisible = days.isEmpty()
        if (userName == null || days.isEmpty()) return
        viewModel.save(userName, days)
    }

    private companion object {
        val WEEKDAYS = DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val DAY_CHIP_IDS = intArrayOf(
            R.id.day_monday, R.id.day_tuesday, R.id.day_wednesday, R.id.day_thursday,
            R.id.day_friday, R.id.day_saturday, R.id.day_sunday,
        )
    }
}
