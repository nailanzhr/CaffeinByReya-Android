package com.example.caffeinbyreya.data

import android.content.Context
import com.example.caffeinbyreya.R

data class ProductOptionItem(
    val id: String,
    val labelResId: Int,
    val extraPrice: Int = 0
)

data class ProductOptionGroup(
    val groupId: String,
    val titleResId: Int,
    val maxSelection: Int = 1,
    val items: List<ProductOptionItem>
)

data class SelectedProductOptions(
    val selectedIce: ProductOptionItem? = null,
    val hasExtraShot: Boolean = false,
    val extraShotItem: ProductOptionItem? = null
) {
    fun totalExtraPrice(): Int {
        val icePrice = selectedIce?.extraPrice ?: 0
        val shotPrice = if (hasExtraShot) (extraShotItem?.extraPrice ?: 0) else 0
        return icePrice + shotPrice
    }

    fun toSummaryString(context: Context): String {
        val parts = mutableListOf<String>()
        selectedIce?.let { parts.add(context.getString(it.labelResId)) }
        if (hasExtraShot && extraShotItem != null) {
            parts.add(context.getString(extraShotItem.labelResId))
        }
        return parts.joinToString(", ")
    }
}

object ProductOptionCatalog {
    val iceGroup = ProductOptionGroup(
        groupId = "ice",
        titleResId = R.string.option_group_ice,
        maxSelection = 1,
        items = listOf(
            ProductOptionItem(id = "less_ice", labelResId = R.string.option_less_ice, extraPrice = 0),
            ProductOptionItem(id = "normal_ice", labelResId = R.string.option_normal_ice, extraPrice = 0)
        )
    )

    val extraShotOption = ProductOptionItem(
        id = "extra_shot",
        labelResId = R.string.option_extra_shot,
        extraPrice = 3000
    )

    fun supportsIce(category: String): Boolean {
        return category.equals("Coffee", ignoreCase = true) ||
                category.equals("Non-Coffee", ignoreCase = true)
    }

    fun supportsAddon(category: String): Boolean {
        return category.equals("Coffee", ignoreCase = true)
    }
}