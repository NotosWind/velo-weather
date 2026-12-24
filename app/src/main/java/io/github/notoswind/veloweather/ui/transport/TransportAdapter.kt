package io.github.notoswind.veloweather.ui.transport

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import io.github.notoswind.veloweather.data.local.entity.Transport
import io.github.notoswind.veloweather.databinding.ItemTransportBinding
import io.github.notoswind.veloweather.ui.common.WeatherFormatter
import io.github.notoswind.veloweather.ui.common.icon
import io.github.notoswind.veloweather.ui.common.label
import java.io.File

class TransportAdapter(
    private val photoFile: (String) -> File,
    private val onClick: (Transport) -> Unit,
) : ListAdapter<Transport, TransportAdapter.TransportViewHolder>(TransportDiff) {

    lateinit var formatter: WeatherFormatter

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransportViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val holder = TransportViewHolder(ItemTransportBinding.inflate(inflater, parent, false))
        holder.itemView.setOnClickListener { holder.transport?.let(onClick) }
        return holder
    }

    override fun onBindViewHolder(holder: TransportViewHolder, position: Int) =
        holder.bind(getItem(position), formatter, photoFile)

    class TransportViewHolder(private val binding: ItemTransportBinding) :
        RecyclerView.ViewHolder(binding.root) {

        var transport: Transport? = null
            private set

        fun bind(
            transport: Transport,
            formatter: WeatherFormatter,
            photoFile: (String) -> File,
        ) = with(binding) {
            this@TransportViewHolder.transport = transport
            photo.isVisible = transport.photoFileName != null
            photo.load(transport.photoFileName?.let(photoFile))
            categoryIcon.setImageResource(transport.category.icon)
            category.setText(transport.category.label)
            model.text = transport.model
            description.text = transport.description
            description.isVisible = transport.description.isNotEmpty()
            conditions.text = formatter.conditions(transport.conditions)
        }
    }

    private object TransportDiff : DiffUtil.ItemCallback<Transport>() {
        override fun areItemsTheSame(oldItem: Transport, newItem: Transport) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Transport, newItem: Transport) =
            oldItem == newItem
    }
}
