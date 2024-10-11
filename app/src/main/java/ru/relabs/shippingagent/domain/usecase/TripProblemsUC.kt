package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class TripProblemsUC(
    private val api: ApiClient,
    private val authManager: AuthManager
) {

    private val data = MutableSharedFlow<List<Trip>>()

    fun watchProblemRoutes(): Flow<List<Trip>> = data

    suspend fun fetchProblemRoutes(): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth -> api.getProblemTrips(auth).data }
        data.emit(r.mapIndexed { i, t ->
            Trip(
                id = t.id.toString(),
                sourcePublicationID = t.publicationID.toString(),
                publicationID = t.publicationID.toString(),
                name = t.name,
                loadTime = t.loadTime,
                unloadTime = t.unloadTime,
                date = t.date,
                color = t.color,
                loadTimeColor = t.loadTimeColor,
                unloadTimeColor = t.unloadTimeColor,
                order = i,
            )
        })
    }

}