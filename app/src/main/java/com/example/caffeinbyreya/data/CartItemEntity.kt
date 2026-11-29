package com.example.caffeinbyreya.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cart_items",
    indices = [Index(value = ["userEmail"])]
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true)
    val cartId: Int = 0,
    @ColumnInfo(defaultValue = "''")
    val userEmail: String = "",
    val menuId: Int,
    val namaMenu: String,
    val kategori: String,
    val harga: Int,
    val deskripsi: String,
    val fotoUri: String,
    val qty: Int,
    val optionsSummary: String = "",
    val optionsPrice: Int = 0
) {
    fun toCartItem(): CartItem {
        return CartItem(
            menu = Menu(
                id = menuId,
                namaMenu = namaMenu,
                kategori = kategori,
                harga = harga,
                deskripsi = deskripsi,
                fotoUri = fotoUri
            ),
            qty = qty,
            cartId = cartId,
            optionsSummary = optionsSummary,
            optionsPrice = optionsPrice
        )
    }
}