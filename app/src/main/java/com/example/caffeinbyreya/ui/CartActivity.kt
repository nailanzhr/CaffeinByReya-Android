package com.example.caffeinbyreya.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.caffeinbyreya.R
import com.example.caffeinbyreya.data.CartItemEntity
import com.example.caffeinbyreya.data.PromoValidator
import com.example.caffeinbyreya.databinding.ActivityCartBinding
import com.example.caffeinbyreya.viewmodel.MainViewModel
import com.google.android.material.snackbar.Snackbar
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCartBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var cartAdapter: CartAdapter

    private var currentItems: List<CartItemEntity> = emptyList()
    private var appliedPromoCode: String = ""

    companion object {
        private const val KEY_PROMO_CODE = "key_applied_promo_code"
        private const val KEY_PAYMENT_METHOD = "key_payment_method"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appliedPromoCode = savedInstanceState?.getString(KEY_PROMO_CODE).orEmpty()
        if (appliedPromoCode.isNotEmpty()) {
            binding.etPromoCode.setText(appliedPromoCode)
        }

        binding.btnBackCart.setOnClickListener { finish() }

        setupPaymentDropdown(savedInstanceState?.getString(KEY_PAYMENT_METHOD))
        setupOrderTypeChips()

        cartAdapter = CartAdapter(
            onIncreaseQty = { item ->
                viewModel.updateCartItemQty(item.cartId, item.qty + 1)
            },
            onDecreaseQty = { item ->
                if (item.qty > 1) {
                    viewModel.updateCartItemQty(item.cartId, item.qty - 1)
                } else {
                    confirmDeleteItem(item)
                }
            },
            onDeleteItem = { item ->
                confirmDeleteItem(item)
            }
        )

        binding.rvCartItems.layoutManager = LinearLayoutManager(this)
        binding.rvCartItems.adapter = cartAdapter

        binding.btnClearAllCart.setOnClickListener {
            if (currentItems.isEmpty()) return@setOnClickListener
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.dialog_clear_cart_title))
                .setMessage(getString(R.string.dialog_clear_cart_msg))
                .setPositiveButton(getString(R.string.btn_clear_cart)) { _, _ ->
                    viewModel.clearCart()
                    appliedPromoCode = ""
                    binding.etPromoCode.setText("")
                    binding.tilPromoCode.error = null
                    showFeedback(getString(R.string.msg_cart_cleared))
                }
                .setNegativeButton(getString(R.string.btn_cancel), null)
                .show()
        }

        binding.btnApplyPromo.setOnClickListener {
            val rawInput = binding.etPromoCode.text?.toString().orEmpty().trim()
            val subtotal = calculateSubtotal(currentItems)

            if (rawInput.isEmpty()) {
                appliedPromoCode = ""
                binding.tilPromoCode.error = getString(R.string.err_promo_empty)
                recalculateSummary()
                return@setOnClickListener
            }

            val validation = PromoValidator.validate(rawInput, subtotal)
            if (validation.isValid) {
                appliedPromoCode = validation.normalizedCode
                binding.etPromoCode.setText(appliedPromoCode)
                binding.tilPromoCode.error = null
                recalculateSummary()
                showFeedback(getString(R.string.msg_promo_applied, appliedPromoCode))
            } else {
                appliedPromoCode = ""
                binding.tilPromoCode.error = when (validation.errorType) {
                    PromoValidator.PromoErrorType.MIN_SPEND ->
                        getString(R.string.err_promo_min_spend, formatRupiah(validation.minSpendRequired))
                    else ->
                        getString(R.string.err_promo_invalid)
                }
                recalculateSummary()
            }
        }

        binding.btnProcessCheckout.setOnClickListener {
            if (currentItems.isEmpty()) {
                showFeedback(getString(R.string.msg_cart_empty_warn))
                return@setOnClickListener
            }

            binding.btnProcessCheckout.isEnabled = false
            val tipeOrder = if (binding.chipDelivery.isChecked) {
                getString(R.string.order_type_delivery_sim)
            } else {
                getString(R.string.order_type_dine_in)
            }
            val metodeBayar = binding.actvPaymentMethod.text?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: getString(R.string.payment_cash_sim)
            val timeNow = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(Date())

            viewModel.checkoutCartWithDetails(
                waktuPesan = timeNow,
                statusAwal = getString(R.string.status_preparing),
                tipeOrder = tipeOrder,
                metodeBayar = metodeBayar,
                kodePromo = appliedPromoCode
            ) { success ->
                if (success) {
                    setResult(RESULT_OK)
                    finish()
                } else {
                    binding.btnProcessCheckout.isEnabled = true
                    showFeedback(getString(R.string.msg_cart_empty_warn))
                }
            }
        }

        viewModel.allCartItems.observe(this) { items ->
            currentItems = items
            cartAdapter.submitList(items)

            val isEmpty = items.isEmpty()
            binding.cardCartEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            binding.rvCartItems.visibility = if (isEmpty) View.GONE else View.VISIBLE
            binding.layoutCheckoutOptions.visibility = if (isEmpty) View.GONE else View.VISIBLE
            binding.bottomCheckoutBar.visibility = if (isEmpty) View.GONE else View.VISIBLE
            binding.btnClearAllCart.visibility = if (isEmpty) View.GONE else View.VISIBLE

            recalculateSummary()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PROMO_CODE, appliedPromoCode)
        outState.putString(KEY_PAYMENT_METHOD, binding.actvPaymentMethod.text?.toString())
    }

    private fun setupOrderTypeChips() {
        binding.chipGroupOrderType.setOnCheckedStateChangeListener { _, checkedIds ->
            val isDelivery = checkedIds.firstOrNull() == R.id.chipDelivery
            binding.tvDeliverySimHint.visibility = if (isDelivery) View.VISIBLE else View.GONE
        }
    }

    private fun setupPaymentDropdown(restoredSelection: String?) {
        val methods = listOf(
            getString(R.string.payment_cash_sim),
            getString(R.string.payment_qris_sim),
            getString(R.string.payment_transfer_sim)
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, methods)
        binding.actvPaymentMethod.setAdapter(adapter)
        val initial = restoredSelection?.takeIf { it in methods } ?: methods.first()
        binding.actvPaymentMethod.setText(initial, false)
    }

    private fun confirmDeleteItem(item: CartItemEntity) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.dialog_delete_cart_item_title))
            .setMessage(getString(R.string.dialog_delete_cart_item_msg, item.namaMenu))
            .setPositiveButton(getString(R.string.btn_delete)) { _, _ ->
                viewModel.deleteCartItem(item.cartId)
                showFeedback(getString(R.string.msg_cart_item_removed, item.namaMenu))
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }

    private fun recalculateSummary() {
        val subtotal = calculateSubtotal(currentItems)
        var discount = 0

        if (appliedPromoCode.isNotEmpty()) {
            val check = PromoValidator.validate(appliedPromoCode, subtotal)
            if (check.isValid) {
                discount = check.discountAmount
                binding.tvPromoAppliedInfo.visibility = View.VISIBLE
                binding.tvPromoAppliedInfo.text = getString(
                    R.string.promo_applied_summary,
                    appliedPromoCode,
                    formatRupiah(discount)
                )
            } else {
                appliedPromoCode = ""
                binding.tvPromoAppliedInfo.visibility = View.GONE
                if (subtotal > 0 && check.errorType == PromoValidator.PromoErrorType.MIN_SPEND) {
                    binding.tilPromoCode.error = getString(
                        R.string.err_promo_min_spend,
                        formatRupiah(check.minSpendRequired)
                    )
                }
            }
        } else {
            binding.tvPromoAppliedInfo.visibility = View.GONE
        }

        val grandTotal = (subtotal - discount).coerceAtLeast(0)
        binding.tvCheckoutSubtotal.text = formatRupiah(subtotal)
        binding.tvCheckoutDiscount.text = getString(R.string.discount_amount_format, formatRupiah(discount))
        binding.tvCheckoutTotal.text = formatRupiah(grandTotal)
    }

    private fun calculateSubtotal(items: List<CartItemEntity>): Int =
        items.sumOf { (it.harga + it.optionsPrice) * it.qty }

    private fun formatRupiah(amount: Int): String =
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")).format(amount).replace(",00", "")

    private fun showFeedback(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT)
            .setAnchorView(binding.bottomCheckoutBar)
            .show()
    }
}