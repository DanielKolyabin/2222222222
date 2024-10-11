package ru.relabs.shippingagent.ui.tripFilter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.FilterUC
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.root.MainScreen

class TripFilterVM(
    private val key: String,
    filter: TripListFilter,
    private val router: MainRouter,
    private val filterUC: FilterUC
) : ViewModel() {

    val manager: Flow<List<FilterSuggest>> get() = _manager
    val store: Flow<List<FilterSuggest>> get() = _store
    val district: Flow<List<FilterSuggest>> get() = _district
    val region: Flow<List<FilterSuggest>> get() = _region

    private val _manager = MutableStateFlow<List<FilterSuggest>>(emptyList())
    private val _store = MutableStateFlow<List<FilterSuggest>>(emptyList())
    private val _district = MutableStateFlow<List<FilterSuggest>>(emptyList())
    private val _region = MutableStateFlow<List<FilterSuggest>>(emptyList())
    private val _filter = MutableStateFlow(filter)

    init {
        viewModelScope.launch {
            launch {
                _filter
                    .flatMapLatest { f -> filterUC.watchItems(f.managerID, "manager") }
                    .collect { _manager.emit(it) }
            }
            launch {
                _filter
                    .flatMapLatest { f -> filterUC.watchItems(f.storeID, "store") }
                    .collect { _store.emit(it) }
            }
            launch {
                _filter
                    .flatMapLatest { f -> filterUC.watchItems(f.districtID, "district") }
                    .collect { _district.emit(it) }
            }
            launch {
                _filter
                    .flatMapLatest { f -> filterUC.watchItems(f.regionID, "region") }
                    .collect { _region.emit(it) }
            }
        }
    }

    fun onApply() {
        router.sendResult(key, _filter.value)
        router.exit()
    }

    fun onClear() {
        _filter.value = _filter.value.clear()
    }

    private var suggestRequestJob: Job? = null

    private suspend fun requestSuggest(
        type: String,
        many: Boolean,
        selected: List<String>
    ): List<FilterSuggest> {
        return router.awaitResult("foo") { key ->
            router.navigateTo(
                MainScreen.routeFilterSuggest(
                    key,
                    _filter.value.publicationID,
                    type,
                    many,
                    selected
                )
            )
        }
    }

    fun onFilterManager() {
        suggestRequestJob?.cancel()
        suggestRequestJob = viewModelScope.launch {
            val suggest = requestSuggest("manager", true, _filter.value.managerID)
            _filter.value = _filter.value.run { copy(managerID = suggest.map { it.id }) }
        }
    }

    fun onFilterRegion() {
        suggestRequestJob?.cancel()
        suggestRequestJob = viewModelScope.launch {
            val suggest = requestSuggest("region", false, _filter.value.regionID)
            _filter.value = _filter.value.run { copy(regionID = suggest.map { it.id }) }
        }

    }

    fun onFilterDistrict() {
        suggestRequestJob?.cancel()
        suggestRequestJob = viewModelScope.launch {
            val suggest = requestSuggest("district", false, _filter.value.districtID)
            _filter.value = _filter.value.run { copy(districtID = suggest.map { it.id }) }
        }

    }

    fun onFilterStore() {
        suggestRequestJob?.cancel()
        suggestRequestJob = viewModelScope.launch {
            val suggest = requestSuggest("store", false, _filter.value.storeID)
            _filter.value = _filter.value.run { copy(storeID = suggest.map { it.id }) }
        }

    }

    fun onBack() {
        router.exit()
    }

}
