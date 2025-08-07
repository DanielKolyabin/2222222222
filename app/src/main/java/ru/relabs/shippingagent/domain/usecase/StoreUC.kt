package ru.relabs.shippingagent.domain.usecase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapLatest
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubUpdate
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.ContactInfo
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.StoreContacts
import ru.relabs.shippingagent.data.database.StorePublication
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.domain.StoreWithContacts
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.bind
import ru.relabs.shippingagent.utils.io

class StoreUC(
    private val api: ApiClient,
    private val authManager: AuthManager,
    private val db: Database
) {

    suspend fun fetchTripStores(publicationID: PublicationID, tripID: TripID): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth -> api.getRouteStores(auth, publicationID.toInt(), tripID.toInt()) }
        val stores = r.data
            .mapIndexed { i, e ->
                Store(
                    id = e.store.id.toString(),
                    publicationID = publicationID,
                    tripID = tripID,
                    address = e.store.address,
                    loadTime = e.store.load_time,
                    unloadTime = e.store.unload_time,
                    publicationList = e.publications.map { p ->
                        StorePublication(
                            id = p.id,
                            name = p.name,
                            editionCount = p.countEditionActual,
                            packCount = p.countPackActual,
                            leftoverCount = p.countLeftoverActual,
                            planTime = p.timePlan,
                            actualTime = p.timeActual,
                            carNumber = p.carNumber,
                            editionCountColor = p.editionCountColor,
                        )
                    },
                    receiverContact = ContactInfo(e.store.receiver_name, e.store.receiver_phone),
                    order = i,
                    problemColor = e.store.problemColor,
                    loadTimeColor = e.store.loadTimeColor,
                    unloadTimeColor = e.store.unloadTimeColor,
                    photos = e.store.photo.orEmpty(),
                    navigatePrevious = e.store.navigatePrevious.orEmpty(),
                    navigateSource = e.store.navigateSource.orEmpty(),
                    longitude = e.tripPoint.long,
                    latitude = e.tripPoint.lat)
            }
        db.storeDao.addStore(*stores.toTypedArray())
    }

    suspend fun fetchRouteStore(publicationID: PublicationID, tripID: TripID, storeID: StoreID): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth ->
            api.getRouteStore(
                auth,
                publicationID.toInt(),
                tripID.toInt(),
                storeID.toInt()
            )
                .data
        }
        val saved = db.storeDao.watchStore(publicationID, tripID, storeID).firstOrNull()
        val store = Store(
            id = r.store.id.toString(),
            publicationID = publicationID,
            tripID = tripID,
            address = r.store.address,
            loadTime = r.store.load_time,
            unloadTime = r.store.unload_time,
            publicationList = r.printings.map { p ->
                StorePublication(
                    id = p.id,
                    name = p.name,
                    editionCount = p.countEditionActual,
                    packCount = p.countPackActual,
                    leftoverCount = p.countLeftoverActual,
                    planTime = p.timePlan,
                    actualTime = p.timeActual,
                    carNumber = p.carNumber,
                    editionCountColor = p.editionCountColor,
                )
            },
            receiverContact = ContactInfo(r.store.receiver_name, r.store.receiver_phone),
            order = saved?.order ?: 0,
            problemColor = r.store.problemColor,
            loadTimeColor = r.store.loadTimeColor,
            unloadTimeColor = r.store.unloadTimeColor,
            photos = r.store.photo.orEmpty(),
            navigatePrevious = r.store.navigatePrevious.orEmpty(),
            navigateSource = r.store.navigateSource.orEmpty(),
            longitude = r.tripPoint.long,
            latitude = r.tripPoint.lat,
        )
        val contacts = r.contacts.map { ContactInfo(it.name, it.phone.orEmpty()) }
        val storeContacts = StoreContacts(store.id, contacts)
        db.withTransaction {
            db.storeDao.addStore(store)
            db.storeDao.addStoreContacts(storeContacts)
        }
    }

    suspend fun updateStorePub(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        update: StorePubUpdate
    ): EitherE<Unit> = io {
        authManager.withCookieAuth { auth ->
            api.updateStorePublication(
                auth,
                publicationID.toInt(),
                tripID.toInt(),
                storeID.toInt(),
                update
            )
        }
    }.bind { fetchRouteStore(publicationID, tripID, storeID) }

    fun watchRouteStores(publicationID: PublicationID, tripID: TripID): Flow<List<StoreWithContacts>> =
        db.storeDao
            .watchRouteStores(publicationID, tripID)
            .mapLatest { xs -> xs.map { x -> x to db.storeDao.getStoreContacts(x.id) } }

    fun watchRouteStore(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ): Flow<StoreWithContacts?> =
        db.storeDao
            .watchStore(publicationID, tripID, storeID)
            .mapLatest { mx -> mx?.let { x -> x to db.storeDao.getStoreContacts(x.id) } }

}
