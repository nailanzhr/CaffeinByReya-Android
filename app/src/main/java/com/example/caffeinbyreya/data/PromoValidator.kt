package com.example.caffeinbyreya.data

import java.util.Locale

object PromoValidator {

    enum class PromoErrorType {
        NONE,
        INVALID_CODE,
        MIN_SPEND
    }

    data class PromoValidationResult(
        val isValid: Boolean,
        val normalizedCode: String = "",
        val discountAmount: Int = 0,
        val minSpendRequired: Int = 0,
        val errorType: PromoErrorType = PromoErrorType.NONE
    )

    fun validate(rawCode: String, subtotal: Int): PromoValidationResult {
        val code = rawCode.trim().uppercase(Locale.ROOT)
        if (code.isEmpty()) {
            return PromoValidationResult(
                isValid = false,
                normalizedCode = "",
                errorType = PromoErrorType.INVALID_CODE
            )
        }

        val safeSubtotal = subtotal.coerceAtLeast(0)
        return when (code) {
            "REYA10" -> {
                val discount = (safeSubtotal * 10) / 100
                PromoValidationResult(
                    isValid = true,
                    normalizedCode = "REYA10",
                    discountAmount = discount
                )
            }

            "NGOPI5" -> {
                val minSpend = 25000
                if (safeSubtotal < minSpend) {
                    PromoValidationResult(
                        isValid = false,
                        normalizedCode = "NGOPI5",
                        minSpendRequired = minSpend,
                        errorType = PromoErrorType.MIN_SPEND
                    )
                } else {
                    PromoValidationResult(
                        isValid = true,
                        normalizedCode = "NGOPI5",
                        discountAmount = 5000,
                        minSpendRequired = minSpend
                    )
                }
            }

            else -> PromoValidationResult(
                isValid = false,
                normalizedCode = code,
                errorType = PromoErrorType.INVALID_CODE
            )
        }
    }
}