package com.example.caffeinbyreya.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "order_items",
    indices = [Index(value = ["orderId"])]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val orderId: Int,
    val menuId: Int,
    val namaMenu: String,
    val qty: Int,
    val hargaSatuan: Int,
    @ColumnInfo(defaultValue = "")
    val optionsSummary: String = ""
)