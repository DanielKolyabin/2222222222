package ru.relabs.shippingagent.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.PublicationPhoto

@Dao
interface PhotoDao {
    @Query("select * from PublicationPhoto where publication_id in (:pubIds)")
    fun watchPhotos(pubIds: List<PublicationID>): Flow<List<PublicationPhoto>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPhoto(photo: PublicationPhoto)

    @Query("delete from PublicationPhoto")
    suspend fun clear()

}