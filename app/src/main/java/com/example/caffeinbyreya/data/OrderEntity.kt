package com.example.caffeinbyreya.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "orders",
    indices = [Index(value = ["userEmail"])]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(defaultValue = "''")
    val userEmail: String = "",
    val itemsSummary: String,
    val totalHarga: Int,
    val waktuPesan: String,
    val status: String,
    val subtotal: Int = 0,
    val diskon: Int = 0,
    val tipeOrder: String = "",
    val metodeBayar: String = "",
    val kodePromo: String = ""
)