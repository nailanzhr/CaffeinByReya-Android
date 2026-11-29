package com.example.caffeinbyreya.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.net.toUri
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.caffeinbyreya.data.Menu
import com.example.caffeinbyreya.databinding.ItemPopularMenuBinding
import java.text.NumberFormat
import java.util.Locale

class PopularMenuAdapter(
    private val onItemClick: (Menu) -> Unit
) : ListAdapter<Menu, PopularMenuAdapter.PopularViewHolder>(PopularDiffCallback()) {

    class PopularViewHolder(val binding: ItemPopularMenuBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PopularViewHolder {
        val binding = ItemPopularMenuBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PopularViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PopularViewHolder, position: Int) {
        val item = getItem(position)
        val formatRp = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"))
            .format(item.harga).replace(",00", "")

        holder.binding.apply {
            tvPopularCategory.text = item.kategori
            tvPopularName.text = item.namaMenu
            tvPopularPrice.text = formatRp

            if (item.fotoUri.isNotEmpty()) {
                Glide.with(ivPopularPhoto.context)
                    .load(item.fotoUri.toUri())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(ivPopularPhoto)
            } else {
                ivPopularPhoto.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            root.setOnClickListener { onItemClick(item) }
        }
    }

    class PopularDiffCallback : DiffUtil.ItemCallback<Menu>() {
        override fun areItemsTheSame(oldItem: Menu, newItem: Menu): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Menu, newItem: Menu): Boolean = oldItem == newItem
    }
}