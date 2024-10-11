package ru.relabs.shippingagent.ui.storeInfo

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.core.component.inject
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.domain.StoreWithContacts
import ru.relabs.shippingagent.domain.usecase.StoreUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM

class StoreInfoVM(
    private val publicationID: PublicationID,
    private val tripID: TripID,
    private val storeID: StoreID,
    private val date: LocalDate
) : RouterVM() {

    private val storeUC: StoreUC by inject()

    val store: Flow<StoreWithContacts?> get() = _store

    private val _store: MutableStateFlow<StoreWithContacts?> = MutableStateFlow(null)

    init {
        viewModelScope.launch {
            launch { storeUC.watchRouteStore(publicationID, tripID, storeID).collect { _store.emit(it) } }
            launch { handleResultError(storeUC.fetchRouteStore(publicationID, tripID, storeID)) }
        }
    }

    fun onRefresh() {
//        viewModelScope.launch { storeUC.fetchRouteStore(publicationID, tripID, storeID) }
    }

    fun onClickPublication(storePubID: StorePubID) {

    }

    fun onEditPublication(storePubID: StorePubID) {
        router.navigateTo(MainScreen.storePubEdit(publicationID, tripID, storeID, storePubID))
    }

    fun onProblems() {
        router.navigateTo(MainScreen.problemsList(publicationID, tripID, storeID))
    }

    fun onShowOnMap() {
        router.navigateTo(MainScreen.mapStore(publicationID, date, storeID))
    }

}
