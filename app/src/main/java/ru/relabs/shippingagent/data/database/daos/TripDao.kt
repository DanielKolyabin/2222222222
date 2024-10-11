package ru.relabs.shippingagent.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Trip

@Dao
interface TripDao {

    @Query("select * from Trip")
    fun watchRouteList(): Flow<List<Trip>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrip(vararg trip: Trip)

    @Query("delete from Trip where source_publication_id=:publicationID")
    suspend fun clearFor(publicationID: PublicationID)

    @Query("select * from Trip where id=:tripID and publication_id=:publicationID and date=:date limit 1")
    fun watchTrip(tripID: TripID, publicationID: PublicationID, date: LocalDate): Flow<Trip?>

    @Query("select * from Trip where source_publication_id=:sourcePublicationID and date=:date order by `order`")
    fun watchTripsFilterDate(sourcePublicationID: PublicationID, date: LocalDate): Flow<List<Trip>>

    @Query("select * from Trip where publication_id=:sourcePublicationID order by `order`")
    fun watchTripsFilter(sourcePublicationID: PublicationID): Flow<List<Trip>>

}