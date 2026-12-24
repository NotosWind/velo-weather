package io.github.notoswind.veloweather.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.notoswind.veloweather.R
import io.github.notoswind.veloweather.databinding.ItemEntryBinding

/** Строка простого списка: город, смена или замер. */
data class ListEntry(
    val id: Long,
    @DrawableRes val icon: Int,
    val title: String,
    val subtitle: String,
    val trailing: String? = null,
    val isSelected: Boolean = false,
)

/**
 * Список карточек [ListEntry].
 *
 * @param onEdit если задан, справа появляется кнопка правки, а нажатие на карточку вызывает [onClick]
 */
class EntryAdapter(
    private val onClick: (ListEntry) -> Unit,
    private val onEdit: ((ListEntry) -> Unit)? = null,
) : ListAdapter<ListEntry, EntryAdapter.EntryViewHolder>(EntryDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder {
        val binding = ItemEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        val holder = EntryViewHolder(binding)
        binding.root.setOnClickListener { holder.entry?.let(onClick) }
        binding.editButton.isVisible = onEdit != null
        binding.editButton.setOnClickListener { holder.entry?.let { onEdit?.invoke(it) } }
        return holder
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) =
        holder.bind(getItem(position))

    class EntryViewHolder(private val binding: ItemEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        var entry: ListEntry? = null
            private set

        fun bind(entry: ListEntry) = with(binding) {
            this@EntryViewHolder.entry = entry
            icon.setImageResource(entry.icon)
            title.text = entry.title
            subtitle.text = entry.subtitle
            trailing.text = entry.trailing
            trailing.isVisible = entry.trailing != null
            root.isChecked = entry.isSelected
            editButton.contentDescription =
                root.context.getString(R.string.action_edit_named, entry.title)
        }
    }

    private object EntryDiff : DiffUtil.ItemCallback<ListEntry>() {
        override fun areItemsTheSame(oldItem: ListEntry, newItem: ListEntry) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ListEntry, newItem: ListEntry) =
            oldItem == newItem
    }
}
