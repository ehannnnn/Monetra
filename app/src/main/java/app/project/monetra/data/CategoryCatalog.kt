package app.project.monetra.data

import android.content.Context
import app.project.monetra.R

object CategoryCatalog {
    val expense = listOf(
        "Makanan & Minuman",
        "Transportasi",
        "Belanja",
        "Tagihan",
        "Kesehatan",
        "Pendidikan",
        "Lainnya"
    )

    val income = listOf(
        "Gaji Bulanan",
        "Freelance",
        "Kontrakan",
        "Hadiah",
        "Lainnya"
    )

    val all: List<String> = (expense + income).distinct()

    fun customExpense(context: Context?): List<String> {
        if (context == null) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences("monetra_custom_cats", Context.MODE_PRIVATE)
        val set = prefs.getStringSet("saved_cats", emptySet()) ?: emptySet()
        val list = mutableListOf<String>()
        for (item in set) {
            val parts = item.split("|")
            if (parts.size == 4) {
                val name = parts[0]
                val isIncome = parts[3].toBoolean()
                if (!isIncome) {
                    list.add(name)
                }
            }
        }
        return list
    }

    fun customIncome(context: Context?): List<String> {
        if (context == null) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences("monetra_custom_cats", Context.MODE_PRIVATE)
        val set = prefs.getStringSet("saved_cats", emptySet()) ?: emptySet()
        val list = mutableListOf<String>()
        for (item in set) {
            val parts = item.split("|")
            if (parts.size == 4) {
                val name = parts[0]
                val isIncome = parts[3].toBoolean()
                if (isIncome) {
                    list.add(name)
                }
            }
        }
        return list
    }

    fun expense(context: Context? = null): List<String> = (expense + customExpense(context)).distinct()
    fun income(context: Context? = null): List<String> = (income + customIncome(context)).distinct()

    fun forType(type: String, context: Context? = null): List<String> =
        if (type == TransactionEntity.TYPE_INCOME) income(context) else expense(context)

    fun all(context: Context? = null): List<String> = (expense(context) + income(context)).distinct()

    fun iconFor(category: String): Int = iconFor(null, category)

    fun iconFor(context: Context?, category: String): Int {
        val defaultIcon = when (category) {
            "Makanan & Minuman" -> R.drawable.ic_mod_food
            "Transportasi" -> R.drawable.ic_mod_transport
            "Belanja" -> R.drawable.ic_mod_shopping
            "Tagihan" -> R.drawable.ic_mod_bills
            "Kesehatan" -> R.drawable.ic_mod_health
            "Pendidikan" -> R.drawable.ic_mod_bills
            "Kontrakan" -> R.drawable.ic_mod_store
            "Hadiah" -> R.drawable.ic_mod_gift
            "Gaji Bulanan" -> R.drawable.ic_mod_wallet
            "Freelance" -> R.drawable.ic_mod_bonus
            else -> null
        }
        if (defaultIcon != null) return defaultIcon

        if (context != null) {
            val prefs = context.applicationContext.getSharedPreferences("monetra_custom_cats", Context.MODE_PRIVATE)
            val set = prefs.getStringSet("saved_cats", emptySet()) ?: emptySet()
            for (item in set) {
                val parts = item.split("|")
                if (parts.size == 4) {
                    val name = parts[0]
                    val iconRes = parts[1].toIntOrNull() ?: R.drawable.ic_mod_more_purple
                    if (name.equals(category, ignoreCase = true)) {
                        return iconRes
                    }
                }
            }
        }
        return R.drawable.ic_mod_more_purple
    }

    fun colorFor(category: String): Int = when (category) {
        "Makanan & Minuman" -> R.color.monetra_purple
        "Transportasi" -> R.color.monetra_green
        "Belanja" -> R.color.monetra_yellow
        "Tagihan" -> R.color.monetra_red
        "Kesehatan" -> R.color.monetra_purple
        "Pendidikan" -> R.color.monetra_green
        "Kontrakan" -> R.color.monetra_blue
        "Hadiah" -> R.color.monetra_yellow
        "Gaji Bulanan" -> R.color.monetra_green
        "Freelance" -> R.color.monetra_blue
        else -> R.color.monetra_gray_text
    }
}
