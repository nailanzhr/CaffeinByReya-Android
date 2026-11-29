package com.example.caffeinbyreya.data

data class CartItem(
    val menu: Menu,
    var qty: Int,
    val cartId: Int = 0,
    val optionsSummary: String = "",
    val optionsPrice: Int = 0
) {
    fun getUnitPrice(): Int = menu.harga + optionsPrice
    fun getSubtotal(): Int = getUnitPrice() * qty
}