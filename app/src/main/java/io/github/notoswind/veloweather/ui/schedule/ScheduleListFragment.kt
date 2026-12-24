package io.github.notoswind.veloweather.ui.schedule

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.navigation.fragment.findNavController
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.data.local.entity.WorkSchedule
import io.github.notoswind.veloweather.data.repository.ScheduleRepository
import io.github.notoswind.veloweather.databinding.FragmentListBinding
import io.github.notoswind.veloweather.ui.common.EditViewModel
import io.github.notoswind.veloweather.ui.common.EntryAdapter
import io.github.notoswind.veloweather.ui.common.ListEntry
import io.github.notoswind.veloweather.ui.common.appViewModels
import io.github.notoswind.veloweather.ui.common.collectWhenStarted
import io.github.notoswind.veloweather.ui.common.formatShift
import io.github.notoswind.veloweather.ui.common.formatWorkDays
import io.github.notoswind.veloweather.ui.common.setEmptyState

class ScheduleListViewModel(repository: ScheduleRepository) : ViewModel() {
    val schedules = repository.schedules
}

/** Список рабочих смен. */
class ScheduleListFragment : Fragment(R.layout.fragment_list) {

    private val viewModel by appViewModels { ScheduleListViewModel(it.scheduleRepository) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        binding.setEmptyState(
            R.drawable.ic_schedule, R.string.schedules_empty_title, R.string.schedules_empty_text
        )
        val adapter = EntryAdapter(onClick = { openEditor(it.id) })
        binding.list.adapter = adapter
        binding.addButton.setOnClickListener { openEditor(EditViewModel.NEW_ID) }

        collectWhenStarted(viewModel.schedules) { schedules ->
            adapter.submitList(schedules.map { it.toEntry() })
            binding.emptyState.isVisible = schedules.isEmpty()
        }
    }

    private fun WorkSchedule.toEntry() = ListEntry(
        id = id,
        icon = R.drawable.ic_schedule,
        title = requireContext().formatShift(this),
        subtitle = getString(
            R.string.schedule_subtitle, userName, requireContext().formatWorkDays(workDays)
        ),
    )

    private fun openEditor(id: Long) = findNavController()
        .navigate(R.id.scheduleEditFragment, bundleOf(EditViewModel.ARG_ID to id))
}
