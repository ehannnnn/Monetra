package app.project.monetra.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface NotificationDao {

    @Insert
    fun insert(notification: NotificationEntity): Long

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC, id DESC")
    fun getAll(): List<NotificationEntity>

    @Query("SELECT * FROM notifications WHERE isRead = 0 ORDER BY createdAt DESC")
    fun getUnread(): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadCount(): Int

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    fun markAsRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    fun markAllAsRead()

    @Query("DELETE FROM notifications")
    fun deleteAll()
}
