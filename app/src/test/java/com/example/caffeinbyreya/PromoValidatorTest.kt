package com.example.caffeinbyreya

import com.example.caffeinbyreya.data.CartItem
import com.example.caffeinbyreya.data.Menu
import com.example.caffeinbyreya.data.PromoValidator
import com.example.caffeinbyreya.data.PromoValidator.PromoErrorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromoValidatorTest {

    @Test
    fun validate_reya10_returnsTenPercentDiscount() {
        val result = PromoValidator.validate("REYA10", 50000)

        assertTrue(result.isValid)
        assertEquals("REYA10", result.normalizedCode)
        assertEquals(5000, result.discountAmount)
        assertEquals(PromoValidator.PromoErrorType.NONE, result.errorType)
    }

    @Test
    fun validate_lowercaseAndSpaces_normalizesAndAppliesDiscount() {
        val reyaResult = PromoValidator.validate("  reya10  ", 28000)
        assertTrue(reyaResult.isValid)
        assertEquals("REYA10", reyaResult.normalizedCode)
        assertEquals(2800, reyaResult.discountAmount)

        val ngopiResult = PromoValidator.validate("  ngopi5 ", 30000)
        assertTrue(ngopiResult.isValid)
        assertEquals("NGOPI5", ngopiResult.normalizedCode)
        assertEquals(5000, ngopiResult.discountAmount)
    }

    @Test
    fun validate_ngopi5_belowMinimumSpend_returnsMinSpendError() {
        val result = PromoValidator.validate("NGOPI5", 24999)

        assertFalse(result.isValid)
        assertEquals("NGOPI5", result.normalizedCode)
        assertEquals(0, result.discountAmount)
        assertEquals(25000, result.minSpendRequired)
        assertEquals(PromoValidator.PromoErrorType.MIN_SPEND, result.errorType)
    }

    @Test
    fun validate_ngopi5_exactMinimumSpendBoundary_returnsFiveThousandDiscount() {
        val result = PromoValidator.validate("NGOPI5", 25000)

        assertTrue(result.isValid)
        assertEquals("NGOPI5", result.normalizedCode)
        assertEquals(5000, result.discountAmount)
        assertEquals(PromoValidator.PromoErrorType.NONE, result.errorType)
    }

    @Test
    fun validate_unknownCode_returnsInvalidCodeError() {
        val result = PromoValidator.validate("DISKON99", 40000)

        assertFalse(result.isValid)
        assertEquals("DISKON99", result.normalizedCode)
        assertEquals(0, result.discountAmount)
        assertEquals(PromoValidator.PromoErrorType.INVALID_CODE, result.errorType)
    }

    @Test
    fun validate_emptyCode_returnsInvalidCodeError() {
        val emptyResult = PromoValidator.validate("", 40000)
        assertFalse(emptyResult.isValid)
        assertEquals(PromoValidator.PromoErrorType.INVALID_CODE, emptyResult.errorType)

        val blankResult = PromoValidator.validate("   ", 40000)
        assertFalse(blankResult.isValid)
        assertEquals(PromoValidator.PromoErrorType.INVALID_CODE, blankResult.errorType)
    }

    @Test
    fun validate_zeroSubtotal_handlesBothCodesSafely() {
        val reyaZero = PromoValidator.validate("REYA10", 0)
        assertTrue(reyaZero.isValid)
        assertEquals(0, reyaZero.discountAmount)

        val ngopiZero = PromoValidator.validate("NGOPI5", 0)
        assertFalse(ngopiZero.isValid)
        assertEquals(PromoValidator.PromoErrorType.MIN_SPEND, ngopiZero.errorType)
    }

    @Test
    fun cartItem_unitPriceAndSubtotal_calculatesBasePlusOptionsCorrectly() {
        val sampleMenu = Menu(
            id = 1,
            namaMenu = "Signature Purple Velvet Latte",
            kategori = "Coffee",
            harga = 28000,
            deskripsi = "Espresso dan krim taro velvet",
            fotoUri = ""
        )
        val cartItem = CartItem(
            menu = sampleMenu,
            qty = 3,
            cartId = 10,
            optionsSummary = "Less Ice, Extra Shot",
            optionsPrice = 3000
        )

        assertEquals(31000, cartItem.getUnitPrice())
        assertEquals(93000, cartItem.getSubtotal())
    }
}