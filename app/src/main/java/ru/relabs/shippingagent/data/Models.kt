package ru.relabs.shippingagent.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

typealias UserID = String
typealias PublicationID = String
typealias TripID = String
typealias StoreID = String
typealias StorePubID = Int
typealias RouteStoreID = String

@Serializable
data class StorePubUpdate(
    @SerialName("pack_count") val packCount: Int,
    @SerialName("leftover_count") val leftoverCount: Int,
    @SerialName("carnumber") val carNumber: String?,
    @SerialName("plan_time") val timePlan: String?,
    @SerialName("actual_time") val timeActual: String?,
    @SerialName("store_publication_id") val storePubID: StorePubID,
)

@Serializable
data class TripPoint(
    val id: Int,
    val route_id: Int,
    val color: String,
    val icon: String?,
    val lat: Double?,
    val long: Double?,
    val label: String?,
    val sort: Int
)

enum class ProblemType {
    NotResponding, NotAvailable, RefuseAccept, Other
}

enum class PhotoOwner {
    CurrentUser, AnotherUser, None
}

sealed class ProblemSolution {
    object CallSuccessful : ProblemSolution()
    data class PhoneChanged(val phone: String) : ProblemSolution()
    data class StoreChangedExisting(val storeID: StoreID) : ProblemSolution()
    data class StoreChangedNew(val address: String, val name: String, val phone: String) : ProblemSolution()
    data class Other(val comment: String) : ProblemSolution()
}
