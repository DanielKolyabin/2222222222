package ru.relabs.shippingagent.domain.usecase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.RequestSetLoadTime
import ru.relabs.shippingagent.data.network.RequestSetUnloadTime
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class TripInfoUC(
    private val api: ApiClient,
    private val authManager: AuthManager,
    private val db: Database
) {

    suspend fun shipByPlan(
        publicationID: PublicationID,
        date: LocalDate,
        routes: List<TripID>
    ): EitherE<Unit> = io {
        if (routes.isEmpty()) return@io
        authManager.withCookieAuth { cookie ->
            val body = RequestSetUnloadTime(
                date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                routes.joinToString()
            )
            api.shipByPlan(cookie, publicationID.toInt(), body)
        }
    }

    suspend fun setTimeLoad(
        publicationID: PublicationID /* = kotlin.String */,
        date: LocalDate,
        routes: List<TripID>,
        time: LocalTime
    ): EitherE<Unit> = io {
        if (routes.isEmpty()) return@io
        authManager.withCookieAuth { cookie ->
            val body = RequestSetLoadTime(
                date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                routes.joinToString(),
                time.format(DateTimeFormatter.ofPattern("HH:mm"))
            )
            api.setTimeLoad(cookie, publicationID.toInt(), body)
        }
    }

    suspend fun fetchTrips(filter: TripListFilter): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth ->
            api.getPublicationTrips(
                auth,
                filter.publicationID.toInt(),
                filter.storeID.takeIf { it.isNotEmpty() }?.map { it.toInt() }?.joinToString(),
                filter.managerID.takeIf { it.isNotEmpty() }?.map { it.toInt() }?.joinToString(),
                filter.districtID.takeIf { it.isNotEmpty() }?.map { it.toInt() }?.joinToString(),
                filter.regionID.takeIf { it.isNotEmpty() }?.map { it.toInt() }?.joinToString(),
            )
        }
            .data
            .mapIndexed { i, e ->
                Trip(
                    id = e.id.toString(),
                    sourcePublicationID = filter.publicationID,
                    publicationID = e.publicationID.toString(),
                    name = e.name,
                    loadTime = e.loadTime,
                    unloadTime = e.unloadTime,
                    date = e.date,
                    color = e.color,
                    loadTimeColor = e.loadTimeColor,
                    unloadTimeColor = e.unloadTimeColor,
                    order = i,
                )
            }
        db.withTransaction {
            db.tripDao.clearFor(filter.publicationID)
            db.tripDao.addTrip(*r.toTypedArray())
        }
    }

    fun watchTripsByDate(filter: TripListFilter, date: LocalDate): Flow<List<Trip>> =
        db.tripDao.watchTripsFilterDate(filter.publicationID, date)

    fun watchTripsDates(filter: TripListFilter): Flow<List<LocalDate>> =
        db.tripDao
            .watchTripsFilter(filter.publicationID)
            .map { ts -> ts.map { t -> t.date }.distinct().sorted() }

    fun watchTrip(tripID: TripID, publicationID: PublicationID, date: LocalDate): Flow<Trip?> =
        db.tripDao.watchTrip(tripID, publicationID, date)

}
