package app.project.monetra.data

import android.content.Context

class BackupRepository(private val context: Context) {

    private val transactionDao =
        MonetraDatabase.get(context).transactionDao()

    fun getAllTransactions(): List<TransactionEntity> {
        return transactionDao.getAll()
    }

    fun getAllCustomCategories(): List<BackupCategory> {
        val prefs = context.getSharedPreferences(
            "monetra_custom_cats",
            Context.MODE_PRIVATE
        )

        val savedCategories = prefs.getStringSet("saved_cats", emptySet())
            ?: emptySet()

        return savedCategories.mapNotNull { item ->
            val parts = item.split("|")

            if (parts.size != 4) return@mapNotNull null

            val iconRes = parts[1].toIntOrNull()
                ?: return@mapNotNull null

            val colorRes = parts[2].toIntOrNull()
                ?: return@mapNotNull null

            val iconKey = BackupCategoryMapper.iconToKey(iconRes)
                ?: return@mapNotNull null

            val colorKey = BackupCategoryMapper.colorToKey(colorRes)
                ?: return@mapNotNull null

            BackupCategory(
                name = parts[0],
                icon = iconKey,
                color = colorKey,
                isIncome = parts[3].toBoolean()
            )
        }
    }

    fun createBackupData(): BackupData {
        return BackupData(
            transactions = getAllTransactions().map {
                BackupMapper.toBackupTransaction(it)
            },
            customCategories = getAllCustomCategories()
        )
    }
}