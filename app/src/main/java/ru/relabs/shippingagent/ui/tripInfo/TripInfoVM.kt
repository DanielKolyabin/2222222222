package ru.relabs.shippingagent.ui.tripInfo

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.core.component.inject
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.domain.StoreWithContacts
import ru.relabs.shippingagent.domain.usecase.NavigatorUC
import ru.relabs.shippingagent.domain.usecase.StoreUC
import ru.relabs.shippingagent.domain.usecase.TripInfoUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.bind

class TripInfoVM(
    private val publicationID: PublicationID,
    private val tripID: TripID,
    private val date: LocalDate,
    private val tripUC: TripInfoUC,
    private val storeUC: StoreUC,
) : RouterVM() {

    private val navigatorUC: NavigatorUC by inject()

    val stores: StateFlow<List<StoreWithContacts>> get() = _stores
    val trip: StateFlow<Trip?> get() = _route
    val viewer: Flow<List<String>> get() = _viewer
    val progress: Flow<Boolean> get() = _progress

    private val _stores = MutableStateFlow<List<StoreWithContacts>>(listOf())
    private val _route = MutableStateFlow<Trip?>(null)
    private val _viewer = MutableSharedFlow<List<String>>()
    private val _progress = MutableStateFlow(false)

    private val _actions = MutableSharedFlow<suspend () -> Unit>()

    init {
        viewModelScope.launch {
            launch { tripUC.watchTrip(tripID, publicationID, date).collect { _route.emit(it) } }
            launch { storeUC.watchRouteStores(publicationID, tripID).collect { _stores.emit(it) } }
            launch { handleResultError(storeUC.fetchTripStores(publicationID, tripID)) }
            launch {
                _actions
                    .filterNot { _progress.value }
                    .collect {
                        launch {
                            _progress.value = true
                            it()
                            _progress.value = false
                        }
                    }
            }
        }
    }

    fun onStoreSelected(store: Store) {
        router.navigateTo(MainScreen.storeInfo(publicationID, tripID, store.id, date))
    }

    fun onPhotos(store: Store) {
        viewModelScope.launch { _viewer.emit(store.photos) }
    }

    fun onNavigateSource(store: Store) {
        viewModelScope.launch {
            _actions.emit {
                handleResultError(
                    navigatorUC.getStoreNavigation(publicationID, tripID, store.id)
                        .bind { (source, _) -> navigatorUC.launchNavigator(source) }
                )
            }
        }
    }

    fun onNavigatePrevious(store: Store) {
        viewModelScope.launch {
            _actions.emit {
                handleResultError(
                    navigatorUC.getStoreNavigation(publicationID, tripID, store.id)
                        .bind { (_, previous) -> navigatorUC.launchNavigator(previous) }
                )
            }
        }
    }

    fun onNavigateEdit(store: Store) {
        store.publicationList.firstOrNull()?.let { storePub ->
            router.navigateTo(MainScreen.storePubEdit(store.publicationID, store.tripID, store.id, storePub.id))
        }
    }

}
