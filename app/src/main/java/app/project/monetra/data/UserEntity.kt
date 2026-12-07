package app.project.monetra.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pinHash: String,
    val pinSalt: String,
    val initialBalance: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)