package com.example.caffeinbyreya

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SearchView
import androidx.core.net.toUri
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.caffeinbyreya.data.Menu
import com.example.caffeinbyreya.data.OrderEntity
import com.example.caffeinbyreya.data.SessionManager
import com.example.caffeinbyreya.databinding.ActivityMainBinding
import com.example.caffeinbyreya.ui.CartActivity
import com.example.caffeinbyreya.ui.DetailMenuActivity
import com.example.caffeinbyreya.ui.FormMenuActivity
import com.example.caffeinbyreya.ui.LoginActivity
import com.example.caffeinbyreya.ui.MenuAdapter
import com.example.caffeinbyreya.ui.OrderAdapter
import com.example.caffeinbyreya.ui.PopularMenuAdapter
import com.example.caffeinbyreya.viewmodel.MainViewModel
import com.google.android.material.snackbar.Snackbar
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var session: SessionManager
    private lateinit var menuAdapter: MenuAdapter
    private lateinit var popularMenuAdapter: PopularMenuAdapter
    private lateinit var orderAdapter: OrderAdapter

    private var fullList: List<Menu> = emptyList()
    private var isCurrentAdmin: Boolean = false

    private val ordersObserver = Observer<List<OrderEntity>> { orders ->
        orderAdapter.submitList(orders)
        binding.tvEmptyOrders.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
    }

    private val orderCountObserver = Observer<Int> { count ->
        binding.tvProfileOrderCount.text = (count ?: 0).toString()
    }

    private val cartLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                binding.bottomNav.selectedItemId = R.id.nav_orders
                showFeedback(getString(R.string.msg_order_created))
            }
        }

    private val pickProfilePhotoLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                session.saveProfilePhoto(uri.toString())
                Glide.with(this)
                    .load(uri)
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .circleCrop()
                    .into(binding.ivProfilePhoto)
            } else {
                showFeedback(getString(R.string.msg_no_photo_selected))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        isCurrentAdmin = session.isAdmin()
        viewModel.refreshActiveUser()
        refreshProfileLabels()

        val savedPhoto = session.getProfilePhoto()
        if (savedPhoto.isNotEmpty()) {
            Glide.with(this)
                .load(savedPhoto.toUri())
                .placeholder(R.drawable.ic_default_avatar)
                .error(R.drawable.ic_default_avatar)
                .circleCrop()
                .into(binding.ivProfilePhoto)
        } else {
            binding.ivProfilePhoto.setImageResource(R.drawable.ic_default_avatar)
        }

        binding.btnChangeProfilePhoto.setOnClickListener {
            pickProfilePhotoLauncher.launch(arrayOf("image/*"))
        }

        binding.btnEditProfileName.setOnClickListener {
            showEditProfileNameDialog()
        }

        val isNight =
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        binding.switchDarkMode.isChecked = isNight
        binding.switchDarkMode.setOnCheckedChangeListener { _, checked ->
            AppCompatDelegate.setDefaultNightMode(
                if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
        binding.rowProfileCart.setOnClickListener {
            openCartScreen()
        }
        binding.rowProfileOrders.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_orders
        }
        binding.rowProfileOutlet.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_outlet
        }

        popularMenuAdapter = PopularMenuAdapter { menu ->
            openDetailMenu(menu.id)
        }
        binding.rvPopularMenus.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvPopularMenus.adapter = popularMenuAdapter

        menuAdapter = MenuAdapter { menu ->
            openDetailMenu(menu.id)
        }
        binding.rvMenu.layoutManager = GridLayoutManager(this, 2)
        binding.rvMenu.adapter = menuAdapter

        setupOrderAdapterForRole(isCurrentAdmin)
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = orderAdapter

        binding.btnHeaderCart.setOnClickListener { openCartScreen() }
        binding.cardHomePromo.setOnClickListener { openCartScreen() }
        binding.btnPromoBannerAction.setOnClickListener { openCartScreen() }
        binding.cardCartSummaryShortcut.setOnClickListener { openCartScreen() }
        binding.btnOpenCartScreen.setOnClickListener { openCartScreen() }

        applyRoleVisibilityAndObservers()

        viewModel.accessError.observe(this) { errMsg ->
            if (!errMsg.isNullOrBlank()) {
                showFeedback(errMsg)
                viewModel.clearAccessError()
            }
        }

        binding.progressBar.visibility = View.VISIBLE
        // Katalog menu & Varian Menu tetap global
        viewModel.allMenus.observe(this) { list ->
            binding.progressBar.visibility = View.GONE
            fullList = list
            binding.tvProfileMenuCount.text = list.size.toString()
            applyFilter()
        }

        // Menu Populer tetap dihitung global dari seluruh order_items
        viewModel.popularMenus.observe(this) { popular ->
            popularMenuAdapter.submitList(popular)
            binding.layoutPopularSection.visibility =
                if (popular.isEmpty()) View.GONE else View.VISIBLE
        }

        // Kartu status pesanan terakhir yang masih diproses di Beranda per akun (khusus pelanggan)
        viewModel.latestProcessingOrder.observe(this) { activeOrder ->
            if (!isCurrentAdmin && activeOrder != null) {
                binding.cardHomeActiveOrder.visibility = View.VISIBLE
                binding.tvHomeActiveOrderTitle.text =
                    getString(R.string.order_title_format, activeOrder.id)
                binding.tvHomeActiveOrderStatus.text = activeOrder.status
                binding.tvHomeActiveOrderSummary.text = activeOrder.itemsSummary
                binding.cardHomeActiveOrder.setOnClickListener {
                    binding.bottomNav.selectedItemId = R.id.nav_orders
                }
            } else {
                binding.cardHomeActiveOrder.visibility = View.GONE
            }
        }

        viewModel.cartVersion.observe(this) {
            refreshCartSummary()
        }

        if (viewModel.currentQuery.isNotEmpty()) {
            binding.searchView.setQuery(viewModel.currentQuery, false)
        }
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.currentQuery = query.orEmpty()
                applyFilter()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.currentQuery = newText.orEmpty()
                applyFilter()
                return true
            }
        })

        updateSortButtonText()
        binding.btnSort.setOnClickListener {
            val options = arrayOf(
                getString(R.string.sort_newest),
                getString(R.string.sort_cheapest),
                getString(R.string.sort_expensive),
                getString(R.string.sort_az)
            )
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.sort_dialog_title))
                .setItems(options) { _, which ->
                    viewModel.currentSortIndex = which
                    updateSortButtonText()
                    applyFilter()
                }
                .show()
        }

        when (viewModel.currentCategory) {
            "Coffee" -> binding.chipCoffee.isChecked = true
            "Non-Coffee" -> binding.chipNonCoffee.isChecked = true
            "Pastry" -> binding.chipPastry.isChecked = true
            else -> binding.chipAll.isChecked = true
        }
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, checkedIds ->
            viewModel.currentCategory = when (checkedIds.firstOrNull()) {
                R.id.chipCoffee -> "Coffee"
                R.id.chipNonCoffee -> "Non-Coffee"
                R.id.chipPastry -> "Pastry"
                else -> "Semua"
            }
            applyFilter()
        }

        setupOutletMap()
        binding.btnRetryMap.setOnClickListener { loadOutletMap() }

        binding.btnOpenMaps.setOnClickListener {
            try {
                val gmmIntentUri =
                    "geo:5.1801,97.1507?q=5.1801,97.1507(Caffein+by+Reya)".toUri()
                startActivity(Intent(Intent.ACTION_VIEW, gmmIntentUri))
            } catch (_: ActivityNotFoundException) {
                showFeedback(getString(R.string.err_no_maps_app))
            }
        }

        binding.btnLogout.setOnClickListener {
            session.logout()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    viewModel.activeTabId = R.id.nav_home
                    showPage(catalog = true)
                    true
                }

                R.id.nav_add -> {
                    if (session.isAdmin()) {
                        startActivity(Intent(this, FormMenuActivity::class.java))
                    } else {
                        showFeedback(getString(R.string.err_admin_only_menu))
                    }
                    false
                }

                R.id.nav_orders -> {
                    viewModel.activeTabId = R.id.nav_orders
                    refreshCartSummary()
                    showPage(orders = true)
                    true
                }

                R.id.nav_outlet -> {
                    viewModel.activeTabId = R.id.nav_outlet
                    loadOutletMap()
                    showPage(outlet = true)
                    true
                }

                R.id.nav_profile -> {
                    viewModel.activeTabId = R.id.nav_profile
                    showPage(profile = true)
                    true
                }

                else -> false
            }
        }

        val targetTab = if (!isCurrentAdmin && viewModel.activeTabId == R.id.nav_add) {
            R.id.nav_home
        } else {
            viewModel.activeTabId
        }
        viewModel.activeTabId = targetTab
        binding.bottomNav.selectedItemId = targetTab
    }

    private fun setupOrderAdapterForRole(isAdmin: Boolean) {
        orderAdapter = OrderAdapter(isAdmin = isAdmin) { order ->
            viewModel.completeOrder(order.id)
            showFeedback(getString(R.string.msg_order_completed, order.id))
        }
        binding.rvOrders.adapter = orderAdapter
    }

    private fun applyRoleVisibilityAndObservers() {
        val isAdmin = session.isAdmin()
        isCurrentAdmin = isAdmin

        binding.bottomNav.menu.findItem(R.id.nav_add)?.isVisible = isAdmin

        if (isAdmin) {
            binding.btnHeaderCart.visibility = View.GONE
            binding.tvCartBadge.visibility = View.GONE
            binding.btnPromoBannerAction.visibility = View.GONE
            binding.cardCartSummaryShortcut.visibility = View.GONE
            binding.rowProfileCart.visibility = View.GONE
            binding.cardHomeActiveOrder.visibility = View.GONE

            binding.tvProfileBadge.text = getString(R.string.badge_admin)
            binding.tvOrdersTitle.text = getString(R.string.title_orders_incoming)
            binding.tvStatOrdersLabel.text = getString(R.string.stat_orders_incoming_label)
        } else {
            binding.btnHeaderCart.visibility = View.VISIBLE
            binding.btnPromoBannerAction.visibility = View.VISIBLE
            binding.cardCartSummaryShortcut.visibility = View.VISIBLE
            binding.rowProfileCart.visibility = View.VISIBLE

            binding.tvProfileBadge.text = getString(R.string.badge_member)
            binding.tvOrdersTitle.text = getString(R.string.title_orders)
            binding.tvStatOrdersLabel.text = getString(R.string.stat_orders_label)
        }

        viewModel.allOrders.removeObserver(ordersObserver)
        viewModel.adminOrders.removeObserver(ordersObserver)
        viewModel.userOrderCount.removeObserver(orderCountObserver)
        viewModel.adminOrderCount.removeObserver(orderCountObserver)

        if (isAdmin) {
            viewModel.adminOrders.observe(this, ordersObserver)
            viewModel.adminOrderCount.observe(this, orderCountObserver)
        } else {
            viewModel.allOrders.observe(this, ordersObserver)
            viewModel.userOrderCount.observe(this, orderCountObserver)
        }
    }

    private fun refreshProfileLabels() {
        val displayName = session.getUserName().trim().ifEmpty {
            getString(R.string.default_user_name)
        }
        val displayEmail = session.getUserEmail().trim().ifEmpty {
            getString(R.string.default_user_email)
        }
        binding.tvGreeting.text = getString(R.string.greeting_format, displayName)
        binding.tvProfileName.text = displayName
        binding.tvProfileEmail.text = displayEmail
    }

    private fun showEditProfileNameDialog() {
        val currentName = session.getUserName().trim()
        val input = EditText(this).apply {
            setText(currentName)
            hint = getString(R.string.hint_full_name)
            setSelection(text.length)
            setPadding(48, 32, 48, 24)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_edit_profile_title))
            .setView(input)
            .setPositiveButton(getString(R.string.btn_save)) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    val currentEmail = session.getUserEmail().trim()
                    if (currentEmail.isNotEmpty()) {
                        viewModel.updateUserName(currentEmail, newName) {
                            session.saveSession(newName, currentEmail, session.getUserRole())
                            refreshProfileLabels()
                            showFeedback(getString(R.string.msg_profile_updated))
                        }
                    } else {
                        session.saveSession(newName, currentEmail, session.getUserRole())
                        refreshProfileLabels()
                        showFeedback(getString(R.string.msg_profile_updated))
                    }
                } else {
                    showFeedback(getString(R.string.err_empty_name))
                }
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }

    private fun openDetailMenu(menuId: Int) {
        val intent = Intent(this, DetailMenuActivity::class.java)
        intent.putExtra("MENU_ID", menuId)
        startActivity(intent)
    }

    private fun openCartScreen() {
        if (session.isAdmin()) {
            showFeedback(getString(R.string.err_admin_no_cart))
            return
        }
        cartLauncher.launch(Intent(this, CartActivity::class.java))
    }

    private fun showFeedback(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setAnchorView(binding.bottomNav)
            .show()
    }

    private fun setupOutletMap() {
        binding.webViewMap.settings.javaScriptEnabled = true
        binding.webViewMap.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.pbMapLoading.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    binding.pbMapLoading.visibility = View.GONE
                    binding.webViewMap.visibility = View.GONE
                    binding.layoutMapError.visibility = View.VISIBLE
                }
            }
        }
        loadOutletMap()
    }

    private fun loadOutletMap() {
        if (!isNetworkAvailable()) {
            binding.pbMapLoading.visibility = View.GONE
            binding.webViewMap.visibility = View.GONE
            binding.layoutMapError.visibility = View.VISIBLE
            return
        }
        binding.layoutMapError.visibility = View.GONE
        binding.webViewMap.visibility = View.VISIBLE
        binding.pbMapLoading.visibility = View.VISIBLE
        binding.webViewMap.loadUrl("https://www.openstreetmap.org/export/embed.html?bbox=97.1300%2C5.1700%2C97.1600%2C5.1900&layer=mapnik&marker=5.1801%2C97.1507")
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun updateSortButtonText() {
        binding.btnSort.text = when (viewModel.currentSortIndex) {
            1 -> getString(R.string.sort_cheapest)
            2 -> getString(R.string.sort_expensive)
            3 -> getString(R.string.sort_az)
            else -> getString(R.string.btn_sort)
        }
    }

    override fun onResume() {
        super.onResume()
        val latestAdmin = session.isAdmin()
        if (latestAdmin != isCurrentAdmin) {
            setupOrderAdapterForRole(latestAdmin)
        }
        viewModel.refreshActiveUser()
        refreshProfileLabels()
        applyRoleVisibilityAndObservers()
        refreshCartSummary()
    }

    private fun showPage(
        catalog: Boolean = false,
        orders: Boolean = false,
        outlet: Boolean = false,
        profile: Boolean = false
    ) {
        binding.layoutCatalog.visibility = if (catalog) View.VISIBLE else View.GONE
        binding.layoutOrders.visibility = if (orders) View.VISIBLE else View.GONE
        binding.layoutOutlet.visibility = if (outlet) View.VISIBLE else View.GONE
        binding.layoutProfile.visibility = if (profile) View.VISIBLE else View.GONE
    }

    private fun refreshCartSummary() {
        if (session.isAdmin()) {
            binding.tvCartBadge.visibility = View.GONE
            return
        }

        val totalCount = viewModel.getCartTotalCount()
        val formatRp = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"))
            .format(viewModel.getCartTotalPrice()).replace(",00", "")

        if (totalCount > 0) {
            binding.tvCartBadge.visibility = View.VISIBLE
            binding.tvCartBadge.text =
                if (totalCount > 99) getString(R.string.badge_max_99) else totalCount.toString()
        } else {
            binding.tvCartBadge.visibility = View.GONE
        }

        binding.tvCartShortcutTitle.text = getString(R.string.cart_shortcut_title_format, totalCount)
        binding.tvCartShortcutSubtitle.text = if (totalCount > 0) {
            getString(R.string.cart_shortcut_filled_format, formatRp)
        } else {
            getString(R.string.cart_shortcut_empty_desc)
        }
    }

    private fun applyFilter() {
        val filtered = fullList.filter { menu ->
            val matchCat = viewModel.currentCategory == "Semua" ||
                    menu.kategori.equals(viewModel.currentCategory, ignoreCase = true)
            val matchQuery = menu.namaMenu.contains(viewModel.currentQuery, ignoreCase = true)
            matchCat && matchQuery
        }
        val sorted = when (viewModel.currentSortIndex) {
            1 -> filtered.sortedBy { it.harga }
            2 -> filtered.sortedByDescending { it.harga }
            3 -> filtered.sortedBy { it.namaMenu.lowercase() }
            else -> filtered
        }
        menuAdapter.submitList(sorted)
        binding.tvEmptyState.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
    }
}