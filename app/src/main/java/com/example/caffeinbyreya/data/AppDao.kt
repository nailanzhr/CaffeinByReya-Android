package com.example.caffeinbyreya.data

import androidx.lifecycle.LiveData
import androidx.room.*

data class PopularMenuRanking(
    val menuId: Int,
    val totalQty: Int
)

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun registerUser(user: User)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserIgnore(user: User): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?

    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    suspend fun loginUser(email: String, password: String): User?

    @Query("UPDATE users SET nama = :nama WHERE email = :email")
    suspend fun updateUserName(email: String, nama: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenu(menu: Menu)

    @Update
    suspend fun updateMenu(menu: Menu)

    @Delete
    suspend fun deleteMenu(menu: Menu)

    @Query("SELECT * FROM menus ORDER BY id DESC")
    fun getAllMenus(): LiveData<List<Menu>>

    @Query("SELECT * FROM menus WHERE id = :id LIMIT 1")
    suspend fun getMenuById(id: Int): Menu?

    @Query("SELECT COUNT(*) FROM menus")
    suspend fun getMenuCount(): Int

    @Query("SELECT * FROM menus WHERE fotoUri LIKE :prefix")
    suspend fun getMenusByPhotoPrefix(prefix: String): List<Menu>

    @Query("UPDATE menus SET fotoUri = :newFotoUri WHERE id = :menuId")
    suspend fun updateMenuPhotoUri(menuId: Int, newFotoUri: String)

    // --- ORDERS & ORDER ITEMS (PER USER EMAIL & ADMIN) ---
    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Transaction
    suspend fun insertOrderWithItems(order: OrderEntity, items: List<OrderItemEntity>) {
        val ownerEmail = order.userEmail.trim()
        if (ownerEmail.isEmpty()) return
        val newOrderId = insertOrder(order.copy(userEmail = ownerEmail)).toInt()
        if (items.isNotEmpty()) {
            val mappedItems = items.map { it.copy(orderId = newOrderId) }
            insertOrderItems(mappedItems)
        }
        clearCartByUserEmail(ownerEmail)
    }

    @Query("UPDATE orders SET status = :newStatus WHERE id = :orderId AND userEmail = :userEmail")
    suspend fun updateOrderStatus(orderId: Int, newStatus: String, userEmail: String)

    @Query("UPDATE orders SET status = :newStatus WHERE id = :orderId")
    suspend fun updateOrderStatusById(orderId: Int, newStatus: String)

    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun getAllOrders(): LiveData<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders")
    fun getAllOrderCountLive(): LiveData<Int>

    @Query("SELECT * FROM orders WHERE userEmail = :userEmail AND userEmail != '' ORDER BY id DESC")
    fun getOrdersByUserEmail(userEmail: String): LiveData<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders WHERE userEmail = :userEmail AND userEmail != ''")
    fun getOrderCountByUserEmailLive(userEmail: String): LiveData<Int>

    @Query(
        """
        SELECT * FROM orders
        WHERE userEmail = :userEmail
          AND userEmail != ''
          AND status != :doneStatus
        ORDER BY id DESC
        LIMIT 1
        """
    )
    fun getLatestProcessingOrderByUserEmail(userEmail: String, doneStatus: String): LiveData<OrderEntity?>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id ASC")
    suspend fun getOrderItemsByOrderId(orderId: Int): List<OrderItemEntity>

    // --- POPULAR MENUS (SENGAJA GLOBAL DARI SELURUH ORDER_ITEMS) ---
    @Query(
        """
        SELECT menuId, SUM(qty) AS totalQty
        FROM order_items
        GROUP BY menuId
        ORDER BY totalQty DESC
        LIMIT :limit
        """
    )
    suspend fun getPopularMenuRankings(limit: Int = 5): List<PopularMenuRanking>

    @Query(
        """
        SELECT m.* FROM menus m
        INNER JOIN order_items oi ON m.id = oi.menuId
        GROUP BY m.id
        ORDER BY SUM(oi.qty) DESC
        LIMIT :limit
        """
    )
    fun getPopularMenus(limit: Int = 5): LiveData<List<Menu>>

    // --- KERANJANG PERSISTEN (PER USER EMAIL) ---
    @Query("SELECT * FROM cart_items WHERE userEmail = :userEmail AND userEmail != '' ORDER BY cartId ASC")
    fun getCartItemsByUserEmail(userEmail: String): LiveData<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE userEmail = :userEmail AND userEmail != '' ORDER BY cartId ASC")
    suspend fun getCartItemsByUserEmailSync(userEmail: String): List<CartItemEntity>

    @Query(
        """
        SELECT * FROM cart_items
        WHERE userEmail = :userEmail
          AND userEmail != ''
          AND menuId = :menuId
          AND optionsSummary = :optionsSummary
        LIMIT 1
        """
    )
    suspend fun getCartItemByUserMenuAndOptions(
        userEmail: String,
        menuId: Int,
        optionsSummary: String
    ): CartItemEntity?

    @Query("SELECT COALESCE(SUM(qty), 0) FROM cart_items WHERE userEmail = :userEmail AND userEmail != ''")
    fun getTotalCartCountByUserEmailLive(userEmail: String): LiveData<Int>

    @Query("SELECT COALESCE(SUM(qty), 0) FROM cart_items WHERE userEmail = :userEmail AND userEmail != ''")
    suspend fun getTotalCartCountByUserEmail(userEmail: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartItemEntity)

    @Query("UPDATE cart_items SET qty = :newQty WHERE cartId = :cartId AND userEmail = :userEmail")
    suspend fun updateCartItemQty(cartId: Int, newQty: Int, userEmail: String)

    @Query("DELETE FROM cart_items WHERE cartId = :cartId AND userEmail = :userEmail")
    suspend fun deleteCartItemById(cartId: Int, userEmail: String)

    @Query("DELETE FROM cart_items WHERE userEmail = :userEmail AND userEmail != ''")
    suspend fun clearCartByUserEmail(userEmail: String)
}