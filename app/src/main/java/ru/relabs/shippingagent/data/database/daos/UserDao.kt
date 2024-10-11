package ru.relabs.shippingagent.data.database.daos

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.relabs.shippingagent.data.UserID
import ru.relabs.shippingagent.data.database.User

@Dao
interface UserDao {

    @Query("select * from User where auth_token != ''")
    suspend fun getCurrentUser(): User?

    @Query("select * from User where auth_token != ''")
    fun watchCurrentUser(): Flow<User?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addUser(user: User)

    @Update()
    suspend fun updateUser(user: User)

    @Query("delete from user where id=:id")
    suspend fun deleteUser(id: UserID)

}