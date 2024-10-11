package ru.relabs.shippingagent.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Problem
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.StoreContacts
import ru.relabs.shippingagent.data.database.UpdateStore

@Dao
interface StoreDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addStore(vararg store: Store)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addStoreContacts(vararg contacts: StoreContacts)

    @Query("select * from storecontacts where storeID=:storeID")
    suspend fun getStoreContacts(storeID: StoreID): StoreContacts?

    @Query("select * from store where id=:storeID and publication_id=:publicationID and route_id=:tripID")
    fun watchStore(publicationID: PublicationID, tripID: TripID, storeID: StoreID): Flow<Store?>

    @Query("select * from store where publication_id=:publicationID and route_id=:tripID order by `order`")
    fun watchRouteStores(publicationID: PublicationID, tripID: TripID): Flow<List<Store>>

    @Query("select id from publication where id != :storeID")
    fun watchStorePublications(storeID: StoreID): Flow<List<PublicationID>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addUpdateStore(vararg update: UpdateStore)

    @Query("delete from updatestore where id=:id")
    suspend fun removeUpdateStore(id: String)

    @Query("select * from updatestore")
    fun watchAllUpdateStoreList(): Flow<List<UpdateStore>>

    @Query("select * from updatestore")
    suspend fun getAllUpdateStoreList(): List<UpdateStore>

    @Query("select * from updatestore where tryNumber < :maxTries order by timeSchedule limit 1")
    fun watchNextUpdate(maxTries: Int): Flow<UpdateStore>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addProblems(items: List<Problem>)

    @Query("select * from problem where publicationID=:publicationID and tripID=:tripID and storeID=:storeID")
    fun watchProblems(publicationID: PublicationID, tripID: TripID, storeID: StoreID): Flow<List<Problem>>

    @Query("delete from problem where publicationID=:publicationID and tripID=:tripID and storeID=:storeID and id=:id")
    suspend fun deleteProblem(publicationID: PublicationID, tripID: TripID, storeID: StoreID, id: String)

    @Query("delete from problem where publicationID=:publicationID and tripID=:tripID and storeID=:storeID")
    suspend fun deleteProblemsInStore(publicationID: PublicationID, tripID: TripID, storeID: StoreID)


}