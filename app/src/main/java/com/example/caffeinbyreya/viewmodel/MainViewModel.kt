package com.example.caffeinbyreya.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.example.caffeinbyreya.R
import com.example.caffeinbyreya.data.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(AppDatabase.getDatabase(application).appDao())
    private val session = SessionManager(application)

    private val activeUserEmail = MutableLiveData<String>().apply {
        value = session.getUserEmail().trim()
    }

    private val _accessError = MutableLiveData<String?>()
    val accessError: LiveData<String?> = _accessError

    val allMenus: LiveData<List<Menu>> = repository.allMenus
    val popularMenus: LiveData<List<Menu>> = repository.getPopularMenus(5)

    val allOrders: LiveData<List<OrderEntity>> = activeUserEmail.switchMap { email ->
        repository.getOrdersByUserEmail(email)
    }

    val adminOrders: LiveData<List<OrderEntity>> = repository.allOrders

    val userOrderCount: LiveData<Int> = activeUserEmail.switchMap { email ->
        repository.getOrderCountByUserEmailLive(email)
    }

    val adminOrderCount: LiveData<Int> = repository.allOrderCount

    val latestProcessingOrder: LiveData<OrderEntity?> = activeUserEmail.switchMap { email ->
        val doneStatus = getApplication<Application>().getString(R.string.status_done)
        repository.getLatestProcessingOrderByUserEmail(email, doneStatus)
    }

    val allCartItems: LiveData<List<CartItemEntity>> = activeUserEmail.switchMap { email ->
        repository.getCartItemsByUserEmail(email)
    }

    val totalCartCount: LiveData<Int> = activeUserEmail.switchMap { email ->
        repository.getTotalCartCountByUserEmailLive(email)
    }

    // State UI bertahan saat rotasi layar
    var activeTabId: Int = R.id.nav_home
    var currentCategory: String = "Semua"
    var currentQuery: String = ""
    var currentSortIndex: Int = 0

    // MediatorLiveData otomatis memicu observer cartVersion setiap kali keranjang user aktif berubah
    val cartVersion: MediatorLiveData<Int> = MediatorLiveData<Int>().apply {
        value = 0
        addSource(allCartItems) {
            value = (value ?: 0) + 1
        }
    }

    init {
        ensureDefaultAdmin()
        initializeAndMigrateMenus()
    }

    fun clearAccessError() {
        _accessError.value = null
    }

    private fun ensureDefaultAdmin() {
        viewModelScope.launch {
            val adminEmail = "admin@caffeinbyreya.com"
            if (repository.getUserByEmail(adminEmail) == null) {
                val hashed = SecurityUtils.hashPasswordWithSalt("admin123", adminEmail)
                repository.insertUserIgnore(
                    User(
                        nama = "Admin Caffein",
                        email = adminEmail,
                        password = hashed,
                        role = UserRole.ADMIN
                    )
                )
            }
        }
    }

    fun refreshActiveUser() {
        val current = session.getUserEmail().trim()
        if (activeUserEmail.value != current) {
            activeUserEmail.value = current
        }
    }

    private fun currentEmail(): String {
        val fromSession = session.getUserEmail().trim()
        if (activeUserEmail.value != fromSession) {
            activeUserEmail.postValue(fromSession)
        }
        return fromSession
    }

    private fun localDrawableUri(drawableName: String): String {
        val pkg = getApplication<Application>().packageName
        return "android.resource://$pkg/drawable/$drawableName"
    }

    private fun defaultSeedPhotoMap(): Map<String, String> = mapOf(
        "Signature Purple Velvet Latte" to localDrawableUri("purple_velvet_latte"),
        "Kopi Susu Gula Aren Reya" to localDrawableUri("kopi_susu_gula_aren"),
        "Caramel Macchiato Iced" to localDrawableUri("caramel_macchiato"),
        "Espresso Tonic Berry" to localDrawableUri("espresso_tonic_berry"),
        "Biscoff Mocha Frappe" to localDrawableUri("biscoff_mocha_frappe"),
        "Matcha Berry Cloud" to localDrawableUri("matcha_berry_cloud"),
        "Dark Choco Hazelnut" to localDrawableUri("dark_choco_hazelnut"),
        "Almond Butter Croissant" to localDrawableUri("almond_butter_croissant"),
        "Pain au Chocolat" to localDrawableUri("pain_au_chocolat"),
        "Tiramisu Mille Crepe" to localDrawableUri("tiramisu_mille_crepe")
    )

    private fun initializeAndMigrateMenus() {
        viewModelScope.launch {
            val photoMap = defaultSeedPhotoMap()
            if (repository.getMenuCount() == 0) {
                val initialMenus = listOf(
                    Menu(
                        namaMenu = "Signature Purple Velvet Latte",
                        kategori = "Coffee",
                        harga = 28000,
                        deskripsi = "Perpaduan espresso house blend Caffein by Reya dengan krim taro velvet ungu lembut dan susu segar.",
                        fotoUri = photoMap.getValue("Signature Purple Velvet Latte")
                    ),
                    Menu(
                        namaMenu = "Kopi Susu Gula Aren Reya",
                        kategori = "Coffee",
                        harga = 20000,
                        deskripsi = "Kopi susu klasik favorit pelanggan dengan espresso Arabika Gayo dan gula aren organik pilihan.",
                        fotoUri = photoMap.getValue("Kopi Susu Gula Aren Reya")
                    ),
                    Menu(
                        namaMenu = "Caramel Macchiato Iced",
                        kategori = "Coffee",
                        harga = 26000,
                        deskripsi = "Espresso double shot dituang di atas susu dingin beraroma vanila dengan saus karamel.",
                        fotoUri = photoMap.getValue("Caramel Macchiato Iced")
                    ),
                    Menu(
                        namaMenu = "Espresso Tonic Berry",
                        kategori = "Coffee",
                        harga = 27000,
                        deskripsi = "Kesegaran tonic water berpadu dengan double shot espresso dan sirup wild berry ungu.",
                        fotoUri = photoMap.getValue("Espresso Tonic Berry")
                    ),
                    Menu(
                        namaMenu = "Biscoff Mocha Frappe",
                        kategori = "Coffee",
                        harga = 32000,
                        deskripsi = "Minuman kopi coklat dingin blended dengan selai Lotus Biscoff dan remahan biskuit karamel.",
                        fotoUri = photoMap.getValue("Biscoff Mocha Frappe")
                    ),
                    Menu(
                        namaMenu = "Matcha Berry Cloud",
                        kategori = "Non-Coffee",
                        harga = 25000,
                        deskripsi = "Pure Uji Matcha Jepang berpadu dengan selai stroberi homemade dan cold foam lembut.",
                        fotoUri = photoMap.getValue("Matcha Berry Cloud")
                    ),
                    Menu(
                        namaMenu = "Dark Choco Hazelnut",
                        kategori = "Non-Coffee",
                        harga = 24000,
                        deskripsi = "Coklat Belgia pekat dengan aroma kacang hazelnut panggang yang creamy dan hangat.",
                        fotoUri = photoMap.getValue("Dark Choco Hazelnut")
                    ),
                    Menu(
                        namaMenu = "Almond Butter Croissant",
                        kategori = "Pastry",
                        harga = 22000,
                        deskripsi = "Croissant renyah berlapis mentega Prancis dengan isian krim almond panggang.",
                        fotoUri = photoMap.getValue("Almond Butter Croissant")
                    ),
                    Menu(
                        namaMenu = "Pain au Chocolat",
                        kategori = "Pastry",
                        harga = 21000,
                        deskripsi = "Pastry klasik bertekstur flaky dengan batangan dark chocolate meleleh di bagian dalam.",
                        fotoUri = photoMap.getValue("Pain au Chocolat")
                    ),
                    Menu(
                        namaMenu = "Tiramisu Mille Crepe",
                        kategori = "Pastry",
                        harga = 30000,
                        deskripsi = "20 lapis crepe lembut dengan krim mascarpone kopi dan taburan bubuk kakao.",
                        fotoUri = photoMap.getValue("Tiramisu Mille Crepe")
                    )
                )
                initialMenus.forEach { repository.insertMenu(it) }
            } else {
                repository.migrateUnsplashMenusToLocal(photoMap)
            }
        }
    }

    // --- AUTENTIKASI (SHA-256 + SALT) ---
    fun register(nama: String, email: String, pass: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            if (repository.getUserByEmail(email) != null) {
                onResult(false)
            } else {
                val hashed = SecurityUtils.hashPasswordWithSalt(pass, email)
                repository.registerUser(
                    User(
                        nama = nama,
                        email = email,
                        password = hashed,
                        role = UserRole.PELANGGAN
                    )
                )
                onResult(true)
            }
        }
    }

    fun login(email: String, pass: String, onResult: (User?) -> Unit) {
        viewModelScope.launch {
            val hashed = SecurityUtils.hashPasswordWithSalt(pass, email)
            onResult(repository.loginUser(email, hashed))
        }
    }

    fun updateUserName(email: String, newName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.updateUserName(email, newName)
            onDone()
        }
    }

    // --- CRUD MENU (KHUSUS ADMIN) ---
    fun insertMenu(menu: Menu, onDone: () -> Unit) {
        if (!session.isAdmin()) {
            _accessError.value = getApplication<Application>().getString(R.string.err_admin_only_menu)
            return
        }
        viewModelScope.launch { repository.insertMenu(menu); onDone() }
    }

    fun updateMenu(menu: Menu, onDone: () -> Unit) {
        if (!session.isAdmin()) {
            _accessError.value = getApplication<Application>().getString(R.string.err_admin_only_menu)
            return
        }
        viewModelScope.launch { repository.updateMenu(menu); onDone() }
    }

    fun deleteMenu(menu: Menu, onDone: () -> Unit) {
        if (!session.isAdmin()) {
            _accessError.value = getApplication<Application>().getString(R.string.err_admin_only_menu)
            return
        }
        viewModelScope.launch { repository.deleteMenu(menu); onDone() }
    }

    suspend fun getMenuById(id: Int): Menu? = repository.getMenuById(id)

    // --- KERANJANG PERSISTEN (PER USER EMAIL) ---
    fun addToCart(
        menu: Menu,
        qty: Int,
        optionsSummary: String = "",
        optionsPrice: Int = 0,
        onDone: (totalCount: Int) -> Unit = {}
    ) {
        val email = currentEmail()
        if (email.isEmpty()) {
            onDone(0)
            return
        }
        viewModelScope.launch {
            val totalCount = repository.addOrUpdateCartItem(email, menu, qty, optionsSummary, optionsPrice)
            onDone(totalCount)
        }
    }

    fun getCartItems(): List<CartItem> {
        return allCartItems.value.orEmpty().map { it.toCartItem() }
    }

    fun getCartTotalPrice(): Int {
        return allCartItems.value.orEmpty().sumOf { (it.harga + it.optionsPrice) * it.qty }
    }

    fun getCartTotalCount(): Int {
        return allCartItems.value.orEmpty().sumOf { it.qty }
    }

    fun updateCartItemQty(cartId: Int, newQty: Int) {
        val email = currentEmail()
        if (email.isEmpty()) return
        viewModelScope.launch {
            repository.updateCartItemQty(cartId, newQty, email)
        }
    }

    fun deleteCartItem(cartId: Int) {
        val email = currentEmail()
        if (email.isEmpty()) return
        viewModelScope.launch {
            repository.deleteCartItem(cartId, email)
        }
    }

    fun clearCart() {
        val email = currentEmail()
        if (email.isEmpty()) return
        viewModelScope.launch {
            repository.clearCart(email)
        }
    }

    // --- CHECKOUT TRANSAKSIONAL PER USER EMAIL ---
    fun checkoutCartWithDetails(
        waktuPesan: String,
        statusAwal: String,
        tipeOrder: String,
        metodeBayar: String,
        kodePromo: String,
        onResult: (Boolean) -> Unit
    ) {
        val email = currentEmail()
        if (email.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val cartEntities = repository.getCartItemsByUserEmailSync(email)
            if (cartEntities.isEmpty()) {
                onResult(false)
                return@launch
            }

            val ctx = getApplication<Application>()
            val summaryLines = cartEntities.joinToString("\n") { item ->
                if (item.optionsSummary.isNotBlank()) {
                    ctx.getString(
                        R.string.order_summary_line_with_options_format,
                        item.qty,
                        item.namaMenu,
                        item.kategori,
                        item.optionsSummary
                    )
                } else {
                    ctx.getString(
                        R.string.order_summary_line_format,
                        item.qty,
                        item.namaMenu,
                        item.kategori
                    )
                }
            }

            val subtotal = cartEntities.sumOf { (it.harga + it.optionsPrice) * it.qty }
            val promoCheck = if (kodePromo.isNotBlank()) {
                PromoValidator.validate(kodePromo, subtotal)
            } else {
                null
            }
            val validPromoCode = if (promoCheck?.isValid == true) promoCheck.normalizedCode else ""
            val discount = if (promoCheck?.isValid == true) promoCheck.discountAmount else 0
            val grandTotal = (subtotal - discount).coerceAtLeast(0)

            val order = OrderEntity(
                userEmail = email,
                itemsSummary = summaryLines,
                totalHarga = grandTotal,
                waktuPesan = waktuPesan,
                status = statusAwal,
                subtotal = subtotal,
                diskon = discount,
                tipeOrder = tipeOrder,
                metodeBayar = metodeBayar,
                kodePromo = validPromoCode
            )
            val orderItems = cartEntities.map { item ->
                OrderItemEntity(
                    orderId = 0,
                    menuId = item.menuId,
                    namaMenu = item.namaMenu,
                    qty = item.qty,
                    hargaSatuan = item.harga + item.optionsPrice,
                    optionsSummary = item.optionsSummary
                )
            }
            repository.checkoutWithItems(order, orderItems)
            onResult(true)
        }
    }

    fun completeOrder(orderId: Int) {
        if (!session.isAdmin()) {
            _accessError.value = getApplication<Application>().getString(R.string.err_admin_only_complete_order)
            return
        }
        val doneStatus = getApplication<Application>().getString(R.string.status_done)
        viewModelScope.launch { repository.updateOrderStatusById(orderId, doneStatus) }
    }
}