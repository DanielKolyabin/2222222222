package ru.relabs.shippingagent.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.StoreContacts

typealias StoreWithContacts = Pair<Store, StoreContacts?>

@Parcelize
data class TripListFilter(
    val publicationID: PublicationID,
    val storeID: List<StoreID> = emptyList(),
    val managerID: List<String> = emptyList(),
    val districtID: List<String> = emptyList(),
    val regionID: List<String> = emptyList(),
) : Parcelable {

    fun clear(): TripListFilter {
        return copy(storeID = listOf(), managerID = listOf(), districtID = listOf(), regionID = listOf())
    }
}