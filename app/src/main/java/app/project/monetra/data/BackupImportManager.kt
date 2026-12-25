package app.project.monetra.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupImportManager(context: Context) {

    private val appContext = context.applicationContext
    private val jsonManager = BackupJsonManager()

    private val database = MonetraDatabase.get(appContext)
    private val transactionDao = database.transactionDao()

    private val categoryPrefs = appContext.getSharedPreferences(
        "monetra_custom_cats",
        Context.MODE_PRIVATE
    )

    enum class ImportMode {
        MERGE,
        REPLACE
    }

    data class ImportResult(
        val transactionsAdded: Int,
        val categoriesAdded: Int,
        val categoriesSkipped: Int
    )

    suspend fun readBackup(uri: Uri): Result<BackupData> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val json = appContext.contentResolver
                    .openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: throw Exception("File backup tidak dapat dibaca.")

                val backup = jsonManager.fromJson(json)

                validateBackup(backup)

                backup
            }
        }
    }

    suspend fun importBackup(
        backup: BackupData,
        mode: ImportMode
    ): Result<ImportResult> {
        return withContext(Dispatchers.IO) {
            runCatching {
                validateBackup(backup)

                val oldCategories = categoryPrefs
                    .getStringSet("saved_cats", emptySet())
                    ?.toSet() ?: emptySet()

                val importedCategories = backup.customCategories
                    .map { category ->
                        val iconRes = BackupCategoryMapper
                            .iconFromKey(category.icon)!!

                        val colorRes = BackupCategoryMapper
                            .colorFromKey(category.color)!!

                        "${category.name}|$iconRes|$colorRes|${category.isIncome}"
                    }

                val finalCategories: Set<String>
                val categoriesAdded: Int
                val categoriesSkipped: Int

                if (mode == ImportMode.REPLACE) {
                    finalCategories = importedCategories.toSet()
                    categoriesAdded = finalCategories.size
                    categoriesSkipped =
                        importedCategories.size - categoriesAdded
                } else {
                    val merged = oldCategories.toMutableSet()
                    var added = 0
                    var skipped = 0

                    importedCategories.forEach { imported ->
                        val importedName = imported.substringBefore("|")

                        val alreadyExists = merged.any { existing ->
                            existing.substringBefore("|")
                                .equals(importedName, ignoreCase = true)
                        }

                        if (alreadyExists) {
                            skipped++
                        } else {
                            merged.add(imported)
                            added++
                        }
                    }

                    finalCategories = merged
                    categoriesAdded = added
                    categoriesSkipped = skipped
                }

                val preferencesUpdated = categoryPrefs.edit()
                    .putStringSet("saved_cats", finalCategories)
                    .commit()

                if (!preferencesUpdated) {
                    throw Exception("Kategori gagal disimpan.")
                }

                try {
                    database.withTransaction {
                        if (mode == ImportMode.REPLACE) {
                            transactionDao.deleteAll()
                        }

                        backup.transactions.forEach { transaction ->
                            transactionDao.insert(
                                BackupMapper.toTransactionEntity(transaction)
                            )
                        }
                    }
                } catch (e: Exception) {
                    categoryPrefs.edit()
                        .putStringSet("saved_cats", oldCategories)
                        .commit()

                    throw e
                }

                ImportResult(
                    transactionsAdded = backup.transactions.size,
                    categoriesAdded = categoriesAdded,
                    categoriesSkipped = categoriesSkipped
                )
            }
        }
    }

    private fun validateBackup(backup: BackupData) {
        require(backup.appIdentifier == "Monetra") {
            "File bukan backup dari aplikasi Monetra."
        }

        require(backup.backupVersion == 1) {
            "Versi file backup tidak didukung."
        }

        requireNotNull(backup.transactions) {
            "Data transaksi tidak ditemukan."
        }

        requireNotNull(backup.customCategories) {
            "Data kategori tidak ditemukan."
        }

        backup.transactions.forEach { transaction ->
            require(
                transaction.type == TransactionEntity.TYPE_EXPENSE ||
                        transaction.type == TransactionEntity.TYPE_INCOME
            ) {
                "Tipe transaksi tidak valid."
            }

            require(transaction.amount > 0) {
                "Nominal transaksi tidak valid."
            }

            require(transaction.category.isNotBlank()) {
                "Kategori transaksi tidak valid."
            }

            require(transaction.source.isNotBlank()) {
                "Sumber transaksi tidak valid."
            }
        }

        backup.customCategories.forEach { category ->
            require(category.name.isNotBlank()) {
                "Nama kategori tidak valid."
            }

            require(!category.name.contains("|")) {
                "Nama kategori mengandung karakter yang tidak didukung."
            }

            require(
                BackupCategoryMapper.iconFromKey(category.icon) != null
            ) {
                "Ikon kategori tidak dikenali."
            }

            require(
                BackupCategoryMapper.colorFromKey(category.color) != null
            ) {
                "Warna kategori tidak dikenali."
            }
        }
    }
}
