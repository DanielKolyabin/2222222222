package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.TripPoint
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class MapUC(
    private val api: ApiClient,
    private val db: Database,
    private val authManager: AuthManager
) {

    private val items = MutableSharedFlow<List<TripPoint>>()

    suspend fun fetchPoints(
        publicationID: PublicationID,
        date: LocalDate,
        selected: List<TripID>,
        storeID: StoreID?
    ): EitherE<Unit> = io {
        val data = authManager.withCookieAuth { auth ->
            api
                .getPublicationRoutesMap(
                    auth,
                    publicationID.toInt(),
                    date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    storeID?.toInt(),
                    selected.takeIf { it.isNotEmpty() }?.joinToString(",")
                )
                .data
        }
        items.emit(data.flatten())
    }

    fun watchTrips(): Flow<List<TripPoint>> = items

}