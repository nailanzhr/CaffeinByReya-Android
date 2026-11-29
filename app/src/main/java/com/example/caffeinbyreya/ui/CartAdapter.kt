package com.example.caffeinbyreya.ui

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.caffeinbyreya.R
import com.example.caffeinbyreya.data.CartItemEntity
import com.example.caffeinbyreya.databinding.ItemCartBinding
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val onIncreaseQty: (CartItemEntity) -> Unit,
    private val onDecreaseQty: (CartItemEntity) -> Unit,
    private val onDeleteItem: (CartItemEntity) -> Unit
) : ListAdapter<CartItemEntity, CartAdapter.ViewHolder>(CartDiffCallback()) {

    inner class ViewHolder(val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val lineTotal = (item.harga + item.optionsPrice) * item.qty
        val formattedPrice = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
            .format(lineTotal).replace(",00", "")

        holder.binding.apply {
            tvCartMenuName.text = item.namaMenu
            tvCartQty.text = item.qty.toString()
            tvCartSubtotal.text = formattedPrice

            if (item.optionsSummary.isNotBlank()) {
                tvCartOptions.visibility = View.VISIBLE
                tvCartOptions.text = item.optionsSummary
            } else {
                tvCartOptions.visibility = View.VISIBLE
                tvCartOptions.text = ctx.getString(R.string.cart_no_options)
            }

            if (item.fotoUri.isNotEmpty()) {
                Glide.with(ctx)
                    .load(Uri.parse(item.fotoUri))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(ivCartImage)
            } else {
                ivCartImage.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            btnCartPlus.setOnClickListener { onIncreaseQty(item) }
            btnCartMinus.setOnClickListener { onDecreaseQty(item) }
            btnRemoveCart.setOnClickListener { onDeleteItem(item) }
        }
    }

    class CartDiffCallback : DiffUtil.ItemCallback<CartItemEntity>() {
        override fun areItemsTheSame(oldItem: CartItemEntity, newItem: CartItemEntity): Boolean =
            oldItem.cartId == newItem.cartId

        override fun areContentsTheSame(oldItem: CartItemEntity, newItem: CartItemEntity): Boolean =
            oldItem == newItem
    }
}