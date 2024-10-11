package ru.relabs.shippingagent.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Publication

@Dao
interface PublicationDao {

    @Query("select * from Publication")
    fun watchAllPublications(): Flow<List<Publication>>

    @Query("select * from Publication where id in (:pks)")
    fun watchPublications(pks: List<PublicationID>): Flow<List<Publication>>

    @Query("select * from Publication where id = :pk")
    fun watchPublication(pk: PublicationID): Flow<Publication?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPublication(vararg publication: Publication)

    @Query("update publication set photoUrl = :uri where id = :publicationId")
    suspend fun updatePhoto(publicationId: PublicationID, uri: String)

}
