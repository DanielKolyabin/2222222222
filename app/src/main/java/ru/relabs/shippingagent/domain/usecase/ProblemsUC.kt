package ru.relabs.shippingagent.domain.usecase

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.relabs.shippingagent.data.*
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.Problem
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.RequestProblem
import ru.relabs.shippingagent.data.network.RequestProblemSolution
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.bind
import ru.relabs.shippingagent.utils.io

class ProblemsUC(
    private val api: ApiClient,
    private val db: Database,
    private val authManager: AuthManager
) : KoinComponent {

    private val tripInfoUC: TripInfoUC by inject()
    private val storeUC: StoreUC by inject()

    suspend fun fetchProblems(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth ->
            api.getStoreProblems(
                auth,
                publicationID.toInt(),
                tripID.toInt(),
                storeID.toInt()
            ).data
        }
        db.withTransaction {
            db.storeDao.deleteProblemsInStore(publicationID, tripID, storeID)
            db.storeDao.addProblems(r.map { p ->
                Problem(
                    p.id.toString(),
                    publicationID,
                    tripID,
                    storeID,
                    p.type,
                    p.comment.orEmpty()
                )
            })
        }
    }

    fun watchProblems(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ): Flow<List<Problem>> = db.storeDao.watchProblems(publicationID, tripID, storeID)

    suspend fun addProblem(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        type: ProblemType,
        comment: String
    ): EitherE<Unit> = io {
        authManager.withCookieAuth { auth ->
            api.addStoreProblem(
                auth,
                publicationID.toInt(),
                tripID.toInt(),
                storeID.toInt(),
                RequestProblem(type.ordinal + 1, comment.takeIf { it.isNotBlank() && type == ProblemType.Other })
            )
        }
    }
        .bind { fetchProblems(publicationID, tripID, storeID) }
        .bind { storeUC.fetchRouteStore(publicationID, tripID, storeID) }
        .bind { tripInfoUC.fetchTrips(TripListFilter(publicationID = publicationID)) }

    suspend fun addProblemSolution(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        problemID: String,
        solution: ProblemSolution
    ): EitherE<Unit> = io {
        authManager.withCookieAuth { auth ->
            val body = when (solution) {
                ProblemSolution.CallSuccessful -> RequestProblemSolution(1)
                is ProblemSolution.PhoneChanged -> RequestProblemSolution(2, phone = solution.phone)
                is ProblemSolution.StoreChangedExisting -> RequestProblemSolution(
                    type = 3,
                    storeID = solution.storeID.toInt()
                )

                is ProblemSolution.StoreChangedNew -> RequestProblemSolution(
                    type = 4,
                    address = solution.address,
                    name = solution.name,
                    phone = solution.phone
                )

                is ProblemSolution.Other -> RequestProblemSolution(type = 5, comment = solution.comment)
            }
            api.addStoreProblemSolution(
                auth, publicationID.toInt(), tripID.toInt(), storeID.toInt(), problemID.toInt(), body
            )
        }
    }
        .bind { fetchProblems(publicationID, tripID, storeID) }
        .bind { storeUC.fetchRouteStore(publicationID, tripID, storeID) }
        .bind { tripInfoUC.fetchTrips(TripListFilter(publicationID = publicationID)) }

}
