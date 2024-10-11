package ru.relabs.shippingagent.ui.routeSelect

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.TripInfoUC
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right

class TripSelectVM(
    private val key: String,
    filter: TripListFilter,
    date: LocalDate,
    private val tripUC: TripInfoUC
) : RouterVM() {

    val selected: Flow<List<TripID>> get() = _selected
    val all: Flow<List<Trip>> get() = _all

    private val _all = MutableStateFlow(listOf<Trip>())
    private val _selected = MutableStateFlow(listOf<TripID>())

    init {
        viewModelScope.launch {
            launch { tripUC.watchTripsByDate(filter, date).collect { _all.emit(it) } }
        }
    }

    fun onConfirm() {
        val trips: List<TripID> = _selected.value
            .takeIf { it.isNotEmpty() }
            ?: _all.value.map { it.id }
        router.sendResult(key, Right(trips))
        router.exit()
    }

    fun onCancel() {
        router.sendResult(key, Left(Unit))
        router.exit()
    }

    fun onSelect(trip: Trip) {
        viewModelScope.launch {
            val old = _selected.value
            val new =
                if (old.any { it == trip.id }) old.filterNot { it == trip.id } else old + trip.id
            _selected.emit(new)
        }
    }

}
