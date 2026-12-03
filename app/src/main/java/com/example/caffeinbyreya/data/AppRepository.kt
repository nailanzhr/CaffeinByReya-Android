package com.example.caffeinbyreya.data

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class AppRepository(private val dao: AppDao) {
    val allMenus: LiveData<List<Menu>> = dao.getAllMenus()
    val allOrders: LiveData<List<OrderEntity>> = dao.getAllOrders()
    val allOrderCount: LiveData<Int> = dao.getAllOrderCountLive()

    suspend fun getMenuCount(): Int = dao.getMenuCount()
    suspend fun getMenuById(id: Int): Menu? = dao.getMenuById(id)
    suspend fun insertMenu(menu: Menu) = dao.insertMenu(menu)
    suspend fun updateMenu(menu: Menu) = dao.updateMenu(menu)
    suspend fun deleteMenu(menu: Menu) = dao.deleteMenu(menu)

    suspend fun migrateUnsplashMenusToLocal(nameToLocalUriMap: Map<String, String>) {
        val legacyMenus = dao.getMenusByPhotoPrefix("https://images.unsplash.com/%")
        for (menu in legacyMenus) {
            val localUri = nameToLocalUriMap[menu.namaMenu]
            if (localUri != null) {
                dao.updateMenuPhotoUri(menu.id, localUri)
            }
        }
    }

    suspend fun getUserByEmail(email: String): User? = dao.getUserByEmail(email)
    suspend fun registerUser(user: User) = dao.registerUser(user)
    suspend fun insertUserIgnore(user: User): Long = dao.insertUserIgnore(user)
    suspend fun loginUser(email: String, hashedPass: String): User? = dao.loginUser(email, hashedPass)
    suspend fun updateUserName(email: String, nama: String) = dao.updateUserName(email, nama)

    // --- ORDERS (PER USER EMAIL & ADMIN) ---
    fun getOrdersByUserEmail(userEmail: String): LiveData<List<OrderEntity>> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return MutableLiveData(emptyList())
        return dao.getOrdersByUserEmail(cleanEmail)
    }

    fun getOrderCountByUserEmailLive(userEmail: String): LiveData<Int> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return MutableLiveData(0)
        return dao.getOrderCountByUserEmailLive(cleanEmail)
    }

    fun getLatestProcessingOrderByUserEmail(
        userEmail: String,
        doneStatus: String
    ): LiveData<OrderEntity?> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return MutableLiveData(null)
        return dao.getLatestProcessingOrderByUserEmail(cleanEmail, doneStatus)
    }

    suspend fun checkoutWithItems(order: OrderEntity, items: List<OrderItemEntity>) {
        if (order.userEmail.trim().isEmpty()) return
        dao.insertOrderWithItems(order, items)
    }

    suspend fun updateOrderStatus(orderId: Int, status: String, userEmail: String) {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return
        dao.updateOrderStatus(orderId, status, cleanEmail)
    }

    suspend fun updateOrderStatusById(orderId: Int, status: String) {
        dao.updateOrderStatusById(orderId, status)
    }

    suspend fun getOrderItemsByOrderId(orderId: Int): List<OrderItemEntity> =
        dao.getOrderItemsByOrderId(orderId)

    // --- RANKING POPULER (GLOBAL) ---
    suspend fun getPopularMenuRankings(limit: Int = 5): List<PopularMenuRanking> =
        dao.getPopularMenuRankings(limit)

    fun getPopularMenus(limit: Int = 5): LiveData<List<Menu>> = dao.getPopularMenus(limit)

    // --- KERANJANG PERSISTEN (PER USER EMAIL) ---
    fun getCartItemsByUserEmail(userEmail: String): LiveData<List<CartItemEntity>> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return MutableLiveData(emptyList())
        return dao.getCartItemsByUserEmail(cleanEmail)
    }

    suspend fun getCartItemsByUserEmailSync(userEmail: String): List<CartItemEntity> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return emptyList()
        return dao.getCartItemsByUserEmailSync(cleanEmail)
    }

    suspend fun getTotalCartCountByUserEmail(userEmail: String): Int {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return 0
        return dao.getTotalCartCountByUserEmail(cleanEmail)
    }

    fun getTotalCartCountByUserEmailLive(userEmail: String): LiveData<Int> {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return MutableLiveData(0)
        return dao.getTotalCartCountByUserEmailLive(cleanEmail)
    }

    suspend fun addOrUpdateCartItem(
        userEmail: String,
        menu: Menu,
        qtyToAdd: Int,
        optionsSummary: String = "",
        optionsPrice: Int = 0
    ): Int {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty() || qtyToAdd <= 0) return 0

        val normalizedOptions = optionsSummary.trim()
        val existing = dao.getCartItemByUserMenuAndOptions(cleanEmail, menu.id, normalizedOptions)
        if (existing != null) {
            dao.updateCartItemQty(existing.cartId, existing.qty + qtyToAdd, cleanEmail)
        } else {
            dao.insertCartItem(
                CartItemEntity(
                    userEmail = cleanEmail,
                    menuId = menu.id,
                    namaMenu = menu.namaMenu,
                    kategori = menu.kategori,
                    harga = menu.harga,
                    deskripsi = menu.deskripsi,
                    fotoUri = menu.fotoUri,
                    qty = qtyToAdd,
                    optionsSummary = normalizedOptions,
                    optionsPrice = optionsPrice
                )
            )
        }
        return dao.getTotalCartCountByUserEmail(cleanEmail)
    }

    suspend fun updateCartItemQty(cartId: Int, newQty: Int, userEmail: String) {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return
        if (newQty <= 0) {
            dao.deleteCartItemById(cartId, cleanEmail)
        } else {
            dao.updateCartItemQty(cartId, newQty, cleanEmail)
        }
    }

    suspend fun deleteCartItem(cartId: Int, userEmail: String) {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return
        dao.deleteCartItemById(cartId, cleanEmail)
    }

    suspend fun clearCart(userEmail: String) {
        val cleanEmail = userEmail.trim()
        if (cleanEmail.isEmpty()) return
        dao.clearCartByUserEmail(cleanEmail)
    }
}