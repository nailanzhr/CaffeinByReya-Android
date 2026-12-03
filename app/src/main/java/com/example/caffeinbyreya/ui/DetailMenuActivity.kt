package com.example.caffeinbyreya.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.caffeinbyreya.R
import com.example.caffeinbyreya.data.Menu
import com.example.caffeinbyreya.data.ProductOptionCatalog
import com.example.caffeinbyreya.data.ProductOptionItem
import com.example.caffeinbyreya.data.SelectedProductOptions
import com.example.caffeinbyreya.data.SessionManager
import com.example.caffeinbyreya.databinding.ActivityDetailMenuBinding
import com.example.caffeinbyreya.databinding.BottomSheetOrderBinding
import com.example.caffeinbyreya.viewmodel.MainViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class DetailMenuActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailMenuBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var session: SessionManager
    private var currentMenu: Menu? = null
    private var menuId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        applyRoleVisibility()

        menuId = intent.getIntExtra("MENU_ID", -1)

        binding.btnEditMenu.setOnClickListener {
            if (!session.isAdmin()) {
                Toast.makeText(this, getString(R.string.err_admin_only_menu), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, FormMenuActivity::class.java)
            intent.putExtra("MENU_ID", menuId)
            startActivity(intent)
        }

        binding.btnDeleteMenu.setOnClickListener {
            if (!session.isAdmin()) {
                Toast.makeText(this, getString(R.string.err_admin_only_menu), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            currentMenu?.let { menu ->
                AlertDialog.Builder(this)
                    .setTitle(getString(R.string.dialog_delete_title))
                    .setMessage(getString(R.string.dialog_delete_msg, menu.namaMenu))
                    .setPositiveButton(getString(R.string.btn_delete)) { _, _ ->
                        viewModel.deleteMenu(menu) {
                            Toast.makeText(this, getString(R.string.msg_menu_deleted), Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                    .setNegativeButton(getString(R.string.btn_cancel), null)
                    .show()
            }
        }

        binding.btnOrder.setOnClickListener {
            currentMenu?.let { menu -> showOrderBottomSheet(menu) }
        }
    }

    private fun applyRoleVisibility() {
        val isAdmin = session.isAdmin()
        binding.layoutAdminMenuActions.visibility = if (isAdmin) View.VISIBLE else View.GONE
        binding.btnEditMenu.visibility = if (isAdmin) View.VISIBLE else View.GONE
        binding.btnDeleteMenu.visibility = if (isAdmin) View.VISIBLE else View.GONE

        binding.bottomDetailBar.visibility = if (isAdmin) View.GONE else View.VISIBLE
        binding.btnOrder.visibility = if (isAdmin) View.GONE else View.VISIBLE
    }

    private fun showOrderBottomSheet(menu: Menu) {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetOrderBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        var qty = 1
        var selectedIce: ProductOptionItem? = null
        var hasExtraShot = false

        val lessIceItem = ProductOptionCatalog.iceGroup.items[0]
        val normalIceItem = ProductOptionCatalog.iceGroup.items[1]
        val extraShotItem = ProductOptionCatalog.extraShotOption

        fun formatRupiah(amount: Int): String =
            NumberFormat.getCurrencyInstance(Locale("in", "ID")).format(amount).replace(",00", "")

        fun currentOptions(): SelectedProductOptions = SelectedProductOptions(
            selectedIce = selectedIce,
            hasExtraShot = hasExtraShot,
            extraShotItem = extraShotItem
        )

        fun updateBottomSheetUI() {
            val options = currentOptions()
            val unitTotal = menu.harga + options.totalExtraPrice()
            val grandTotal = unitTotal * qty

            sheetBinding.tvQty.text = qty.toString()
            sheetBinding.btnAddToCart.text = getString(
                R.string.btn_add_to_cart_price_format,
                formatRupiah(grandTotal)
            )

            // Perbarui radio & lencana grup Es
            sheetBinding.rbLessIce.isChecked = selectedIce?.id == lessIceItem.id
            sheetBinding.rbNormalIce.isChecked = selectedIce?.id == normalIceItem.id
            sheetBinding.tvIceBadge.text = if (selectedIce != null) {
                getString(R.string.option_badge_optional_one)
            } else {
                getString(R.string.option_badge_optional_zero)
            }

            // Perbarui checkbox & lencana grup Tambahan
            sheetBinding.cbExtraShot.isChecked = hasExtraShot
            sheetBinding.tvAddonBadge.text = if (hasExtraShot) {
                getString(R.string.option_badge_optional_one)
            } else {
                getString(R.string.option_badge_optional_zero)
            }
        }

        sheetBinding.tvSheetCategory.text = menu.kategori
        sheetBinding.tvSheetMenuName.text = menu.namaMenu
        sheetBinding.tvSheetUnitPrice.text =
            getString(R.string.sheet_unit_price_format, formatRupiah(menu.harga))

        // Tampilkan opsi sesuai kategori produk (Pastry disembunyikan)
        val showIce = ProductOptionCatalog.supportsIce(menu.kategori)
        val showAddon = ProductOptionCatalog.supportsAddon(menu.kategori)
        sheetBinding.layoutIceGroup.visibility = if (showIce) View.VISIBLE else View.GONE
        sheetBinding.layoutAddonGroup.visibility = if (showAddon) View.VISIBLE else View.GONE

        // Klik opsi Es (bisa toggle batal pilih agar tetap opsional 0/1)
        sheetBinding.rowLessIce.setOnClickListener {
            selectedIce = if (selectedIce?.id == lessIceItem.id) null else lessIceItem
            updateBottomSheetUI()
        }

        sheetBinding.rowNormalIce.setOnClickListener {
            selectedIce = if (selectedIce?.id == normalIceItem.id) null else normalIceItem
            updateBottomSheetUI()
        }

        // Klik opsi Tambahan Extra Shot (khusus Coffee)
        sheetBinding.rowExtraShot.setOnClickListener {
            hasExtraShot = !hasExtraShot
            updateBottomSheetUI()
        }

        sheetBinding.btnMinus.setOnClickListener {
            if (qty > 1) {
                qty--
                updateBottomSheetUI()
            }
        }

        sheetBinding.btnPlus.setOnClickListener {
            qty++
            updateBottomSheetUI()
        }

        updateBottomSheetUI()

        sheetBinding.btnAddToCart.setOnClickListener {
            sheetBinding.btnAddToCart.isEnabled = false
            val options = currentOptions()
            val summary = options.toSummaryString(this)
            val extraPrice = options.totalExtraPrice()

            viewModel.addToCart(
                menu = menu,
                qty = qty,
                optionsSummary = summary,
                optionsPrice = extraPrice
            ) { totalCount ->
                if (dialog.isShowing) {
                    dialog.dismiss()
                }
                Toast.makeText(
                    this,
                    getString(R.string.msg_added_to_cart, qty, menu.namaMenu, totalCount),
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }

        dialog.show()
    }

    override fun onResume() {
        super.onResume()
        applyRoleVisibility()
        if (menuId != -1) {
            lifecycleScope.launch {
                currentMenu = viewModel.getMenuById(menuId)
                currentMenu?.let { menu ->
                    val formatRp = NumberFormat.getCurrencyInstance(Locale("in", "ID")).format(menu.harga)
                    binding.tvDetailName.text = menu.namaMenu
                    binding.tvDetailCategory.text = menu.kategori
                    binding.tvDetailPrice.text = formatRp.replace(",00", "")
                    binding.tvDetailDesc.text = menu.deskripsi
                    if (menu.fotoUri.isNotEmpty()) {
                        Glide.with(this@DetailMenuActivity)
                            .load(Uri.parse(menu.fotoUri))
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .error(android.R.drawable.ic_menu_gallery)
                            .into(binding.ivDetailPhoto)
                    } else {
                        binding.ivDetailPhoto.setImageResource(android.R.drawable.ic_menu_gallery)
                    }
                }
            }
        }
    }
}