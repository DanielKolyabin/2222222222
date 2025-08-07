package ru.relabs.shippingagent.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import ru.relabs.shippingagent.data.PhotoOwner
import ru.relabs.shippingagent.data.ProblemType
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.TripPoint
import ru.relabs.shippingagent.data.UserID

@Entity
data class User(
    @PrimaryKey val id: UserID,
    @ColumnInfo(name = "auth_token") val authToken: String?,
)

@Entity(primaryKeys = ["id", "publication_id", "date"])
data class Trip(
    @ColumnInfo(name = "id") val id: TripID,
    @ColumnInfo(name = "source_publication_id") val sourcePublicationID: PublicationID,
    @ColumnInfo(name = "publication_id") val publicationID: PublicationID,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "load_time") val loadTime: String?,
    @ColumnInfo(name = "unload_time") val unloadTime: String?,
    @ColumnInfo(name = "color") val color: Int?,
    val loadTimeColor: Int?,
    val unloadTimeColor: Int?,
    @ColumnInfo(name = "date") val date: LocalDate,
    val order: Int,
)

@Entity(primaryKeys = ["id", "publication_id", "route_id"])
data class Store(
    @ColumnInfo(name = "id") val id: StoreID,
    @ColumnInfo(name = "publication_id") val publicationID: PublicationID,
    @ColumnInfo(name = "route_id") val tripID: TripID,
    @ColumnInfo(name = "address") val address: String,
    @ColumnInfo(name = "load_time") val loadTime: String?,
    @ColumnInfo(name = "unload_time") val unloadTime: String?,
    @ColumnInfo(name = "publication_list") val publicationList: List<StorePublication>,
    @ColumnInfo(name = "receiver_contact") val receiverContact: ContactInfo,
    val problemColor: Int,
    val loadTimeColor: Int?,
    val unloadTimeColor: Int?,
    val order: Int,
    val photos: List<String>,
    val navigateSource: String,
    val navigatePrevious: String,
    val TripPoint: TripPoint
) {

}

@Entity(primaryKeys = ["storeID"])
data class StoreContacts(
    val storeID: StoreID,
    val contacts: List<ContactInfo>,
)

@Entity
data class UpdateStore(
    @PrimaryKey val id: String,
    val storeID: StoreID,
    val timeCreated: Long,
    val timeSchedule: Long,
    val tryNumber: Int,
    val payload: JsonElement,
)

@Serializable
data class ContactInfo(
    val name: String,
    val phone: String,
)

@Serializable
data class StorePublication(
    val id: StorePubID,
    val name: String,
    val editionCount: Int,
    val packCount: Int,
    val leftoverCount: Int,
    val planTime: String?,
    val actualTime: String?,
    val carNumber: String?,
    val editionCountColor: Int?,
)

@Serializable
data class TripPublication(
    val id: StorePubID,
    val name: String,
    val color: Int,
)

@Entity
data class Publication(
    @PrimaryKey
    val id: PublicationID,
    @ColumnInfo(name = "name")
    val name: String,
    val color: Int,
    val canPublishPhoto: Boolean,
    val photoUrl: String?,
    val requestedAt: Long?,
    val version: LocalDateTime?,
    val photoOwner: PhotoOwner
)

@Entity
data class PublicationPhoto(
    @PrimaryKey
    @ColumnInfo(name = "publication_id")
    val publicationId: PublicationID,
    @ColumnInfo(name = "photo_url")
    val photoUrl: String,
    val version: LocalDateTime,
    val photoOwner: PhotoOwner
)

@Entity(primaryKeys = ["id", "type"])
data class FilterSuggest(
    val id: String,
    val type: String,
    val name: String,
)

@Entity(primaryKeys = ["id", "publicationID", "tripID", "storeID"])
data class Problem(
    val id: String,
    val publicationID: PublicationID,
    val tripID: TripID,
    val storeID: StoreID,
    val type: ProblemType,
    val comment: String,
)
