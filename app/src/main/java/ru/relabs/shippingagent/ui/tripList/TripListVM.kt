package ru.relabs.shippingagent.ui.tripList

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.TripInfoUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM

class TripListVM(
        filter: TripListFilter,
        date: LocalDate,
        private val tripUC: TripInfoUC
) : RouterVM() {

    val routes: StateFlow<List<Trip>> get() = _routes
    val filter: StateFlow<TripListFilter> get() = _filter
    val date: StateFlow<LocalDate> get() = _date
    val downloadNotification: Flow<Unit> get() = _downloadNotification
    val selected: Flow<List<Trip>> get() = _selected

    private val _routes = MutableStateFlow<List<Trip>>(listOf())
    private val _filter = MutableStateFlow(filter)
    private val _date = MutableStateFlow(LocalDate.now())
    private val _downloadNotification = MutableSharedFlow<Unit>()
    private val _selected = MutableStateFlow<List<Trip>>(listOf())
    private val _multiSelect = MutableStateFlow(false)

    init {
        _date.value = date
        _filter.value = filter
        viewModelScope.launch {
            launch {
                _filter
                        .combine(_date) { a, b -> a to b }
                        .onEach { (f, _) -> launch { handleResultError(tripUC.fetchTrips(f)) } }
                        .flatMapLatest { (f, d) -> tripUC.watchTripsByDate(f, d) }
                        .collect { _routes.emit(it) }
            }
            launch { handleResultError(tripUC.fetchTrips(filter)) }
        }
    }

    fun onRouteSelected(trip: Trip) {
        if (!_multiSelect.value) {
            router.navigateTo(MainScreen.tripInfo(trip.publicationID, trip.id, _date.value))
        }
    }

    fun onFilterUpdated(filter: TripListFilter) {
        _filter.value = filter
    }

    fun onRefresh() {
        viewModelScope.launch { handleResultError(tripUC.fetchTrips(_filter.value)) }
    }

    fun syncSelected(mode: Boolean, selected: List<Trip>) {
        _multiSelect.value = mode
        _selected.value = selected
    }

}
