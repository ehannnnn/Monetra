package app.project.monetra.data

import com.google.gson.annotations.SerializedName

data class BackupData(
    @SerializedName("appIdentifier")
    val appIdentifier: String = "Monetra",

    @SerializedName("backupVersion")
    val backupVersion: Int = 1,

    @SerializedName("exportedAt")
    val exportedAt: Long = System.currentTimeMillis(),

    @SerializedName("transactions")
    val transactions: List<BackupTransaction>,

    @SerializedName("customCategories")
    val customCategories: List<BackupCategory>
)

data class BackupTransaction(
    val type: String,
    val amount: Long,
    val category: String,
    val description: String,
    val dateMillis: Long,
    val source: String,
    val createdAt: Long
)

data class BackupCategory(
    val name: String,
    val icon: String,
    val color: String,
    val isIncome: Boolean
)
