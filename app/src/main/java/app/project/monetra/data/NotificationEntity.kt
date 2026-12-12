package app.project.monetra.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,

    // Detail transaksi untuk daftar notifikasi
    val description: String = "",
    val category: String = "",
    val amount: Long = 0,
    val type: String = TransactionEntity.TYPE_EXPENSE,
    val dateMillis: Long = 0
)