package app.project.monetra.data

import app.project.monetra.R

object BackupCategoryMapper {

    private val iconMap = mapOf(
        R.drawable.ic_mod_food to "ic_mod_food",
        R.drawable.ic_mod_transport to "ic_mod_transport",
        R.drawable.ic_mod_shopping to "ic_mod_shopping",
        R.drawable.ic_mod_bills to "ic_mod_bills",
        R.drawable.ic_mod_health to "ic_mod_health",
        R.drawable.ic_mod_more_purple to "ic_mod_more_purple",
        R.drawable.ic_mod_wallet to "ic_mod_wallet",
        R.drawable.ic_mod_bonus to "ic_mod_bonus",
        R.drawable.ic_mod_store to "ic_mod_store",
        R.drawable.ic_mod_gift to "ic_mod_gift",
        R.drawable.ic_mod_more_green to "ic_mod_more_green"
    )

    private val colorMap = mapOf(
        R.color.monetra_green to "monetra_green",
        R.color.monetra_red to "monetra_red",
        R.color.monetra_purple to "monetra_purple",
        R.color.monetra_yellow to "monetra_yellow"
    )

    fun iconToKey(resourceId: Int): String? {
        return iconMap[resourceId]
    }

    fun colorToKey(resourceId: Int): String? {
        return colorMap[resourceId]
    }

    fun iconFromKey(key: String): Int? {
        return iconMap.entries
            .firstOrNull { it.value == key }
            ?.key
    }

    fun colorFromKey(key: String): Int? {
        return colorMap.entries
            .firstOrNull { it.value == key }
            ?.key
    }
}
