package ru.relabs.shippingagent.ui.tripList

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.domain.usecase.TripProblemsUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM

class TripProblemsVM(
    private val tripsUC: TripProblemsUC
) : RouterVM() {

    val items: Flow<List<Trip>> get() = _items
    private val _items = MutableStateFlow<List<Trip>>(listOf())

    init {
        viewModelScope.launch {
            launch { tripsUC.watchProblemRoutes().collect { _items.emit(it) } }
            launch { handleResultError(tripsUC.fetchProblemRoutes()) }
        }
    }

    fun onRouteClick(trip: Trip) {
        router.navigateTo(MainScreen.tripInfo(trip.publicationID, trip.id, trip.date))
    }

    fun onRefresh() {
        viewModelScope.launch { handleResultError(tripsUC.fetchProblemRoutes()) }
    }

}
