package com.example.caffeinbyreya.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.caffeinbyreya.R
import com.example.caffeinbyreya.data.OrderEntity
import com.example.caffeinbyreya.databinding.ItemOrderBinding
import java.text.NumberFormat
import java.util.Locale

class OrderAdapter(
    private val isAdmin: Boolean = false,
    private val onMarkDone: (OrderEntity) -> Unit
) : ListAdapter<OrderEntity, OrderAdapter.ViewHolder>(OrderDiffCallback()) {

    class ViewHolder(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context
        val idLocale = Locale.forLanguageTag("id-ID")
        val formatRp = NumberFormat.getCurrencyInstance(idLocale)
            .format(item.totalHarga).replace(",00", "")

        holder.binding.apply {
            tvOrderTitle.text = ctx.getString(R.string.order_title_format, item.id)
            tvOrderTime.text = item.waktuPesan

            if (isAdmin && item.userEmail.isNotBlank()) {
                tvOrderCustomerEmail.visibility = View.VISIBLE
                tvOrderCustomerEmail.text = ctx.getString(R.string.order_customer_email_format, item.userEmail)
            } else {
                tvOrderCustomerEmail.visibility = View.GONE
            }

            tvOrderItems.text = item.itemsSummary
            tvOrderTotal.text = ctx.getString(R.string.order_total_format, formatRp)
            tvOrderStatus.text = item.status

            // Tampilkan Tipe Pesanan & Metode Bayar bila tersedia (pesanan lama aman disembunyikan)
            val metaParts = listOf(item.tipeOrder, item.metodeBayar).filter { it.isNotBlank() }
            if (metaParts.isNotEmpty()) {
                tvOrderMeta.visibility = View.VISIBLE
                tvOrderMeta.text = metaParts.joinToString(" • ")
            } else {
                tvOrderMeta.visibility = View.GONE
            }

            // Tampilkan Diskon bila ada
            if (item.diskon > 0) {
                val formattedDisc = NumberFormat.getCurrencyInstance(idLocale)
                    .format(item.diskon).replace(",00", "")
                tvOrderDiscountInfo.visibility = View.VISIBLE
                tvOrderDiscountInfo.text = if (item.kodePromo.isNotBlank()) {
                    ctx.getString(R.string.order_discount_with_code_format, item.kodePromo, formattedDisc)
                } else {
                    ctx.getString(R.string.order_discount_format, formattedDisc)
                }
            } else {
                tvOrderDiscountInfo.visibility = View.GONE
            }

            val isDone = item.status == ctx.getString(R.string.status_done)
            if (isDone) {
                tvOrderStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_success))
                btnMarkDone.visibility = View.GONE
                btnMarkDone.setOnClickListener(null)
            } else {
                tvOrderStatus.setTextColor(ContextCompat.getColor(ctx, R.color.navy_primary))
                if (isAdmin) {
                    btnMarkDone.visibility = View.VISIBLE
                    btnMarkDone.setOnClickListener { onMarkDone(item) }
                } else {
                    btnMarkDone.visibility = View.GONE
                    btnMarkDone.setOnClickListener(null)
                }
            }
        }
    }

    class OrderDiffCallback : DiffUtil.ItemCallback<OrderEntity>() {
        override fun areItemsTheSame(oldItem: OrderEntity, newItem: OrderEntity): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: OrderEntity, newItem: OrderEntity): Boolean = oldItem == newItem
    }
}