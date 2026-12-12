package app.project.monetra.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface UserDao {
    @Insert
    fun insert(user: UserEntity): Long

    @Update
    fun update(user: UserEntity)

    @Query("SELECT * FROM users LIMIT 1")
    fun getUser(): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    fun count(): Int

    @Query("DELETE FROM users")
    fun deleteAll()
}