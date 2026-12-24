package io.github.notoswind.veloweather.ui.common

import androidx.fragment.app.Fragment
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val TAG_TIME_PICKER = "time_picker"
private const val TAG_DATE_PICKER = "date_picker"
private const val MINUTES_IN_HOUR = 60

/** Показывает часы и возвращает выбранное время в минутах от полуночи. */
fun Fragment.pickTime(minutes: Int, onPicked: (Int) -> Unit) {
    val picker = MaterialTimePicker.Builder()
        .setTimeFormat(TimeFormat.CLOCK_24H)
        .setHour(minutes / MINUTES_IN_HOUR)
        .setMinute(minutes % MINUTES_IN_HOUR)
        .build()
    picker.addOnPositiveButtonClickListener {
        onPicked(picker.hour * MINUTES_IN_HOUR + picker.minute)
    }
    picker.show(childFragmentManager, TAG_TIME_PICKER)
}

/** Показывает календарь без будущих дат. Сам календарь считает дни в UTC. */
fun Fragment.pickPastDate(date: LocalDate, onPicked: (LocalDate) -> Unit) {
    val constraints = CalendarConstraints.Builder()
        .setValidator(DateValidatorPointBackward.now())
        .build()
    val picker = MaterialDatePicker.Builder.datePicker()
        .setCalendarConstraints(constraints)
        .setSelection(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        .build()
    picker.addOnPositiveButtonClickListener { millis ->
        onPicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
    }
    picker.show(childFragmentManager, TAG_DATE_PICKER)
}
