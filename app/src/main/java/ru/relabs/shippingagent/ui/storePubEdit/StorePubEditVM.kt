package ru.relabs.shippingagent.ui.storePubEdit

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.*
import ru.relabs.shippingagent.data.database.StorePublication
import ru.relabs.shippingagent.domain.usecase.StoreUC
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right

class StorePubEditVM(
    private val publicationID: PublicationID,
    private val tripID: TripID,
    private val storeID: StoreID,
    private val storePubID: StorePubID,
    private val storeUC: StoreUC
) : RouterVM() {

    val publication: Flow<StorePublication?> get() = _publication
    val progress: Flow<Boolean> get() = _progress
    val timePlan: Flow<String> get() = _timePlan
    val timeActual: Flow<String> get() = _timeActual

    private val _publication = MutableStateFlow<StorePublication?>(null)
    private val _progress = MutableStateFlow(false)

    private val _auto = MutableStateFlow("")
    private val _packs = MutableStateFlow("")
    private val _leftover = MutableStateFlow("")
    private val _timePlan = MutableStateFlow("")
    private val _timeActual = MutableStateFlow("")

    private val _edit = MutableSharedFlow<Unit>()

    init {
        viewModelScope.launch {
            launch {
                storeUC
                    .watchRouteStore(publicationID, tripID, storeID)
                    .mapNotNull {
//                        Timber.d("Map to pub with LocalPubId = $storePubID, publicationId = ${it?.first?.publicationID}, list of storePubIds  = ${it?.first?.publicationList?.map { it.id }}")
                        it?.first?.publicationList?.firstOrNull { p -> p.id == storePubID }
                    }
//                    .filter { _auto.value == "" && _packs.value == "" && _leftover.value == "" }
                    .collect {
//                        Timber.d("Collect with publication id = ${it.id}")
                        _publication.emit(it)
                        _timePlan.value = it.planTime.orEmpty()
                        _timeActual.value = it.actualTime.orEmpty()
                    }
            }
            launch { handleResultError(storeUC.fetchRouteStore(publicationID, tripID, storeID)) }
            launch {
                _edit
                    .filterNot { _progress.value }
                    .collect {
                        launch {
                            _progress.emit(true)
                            val update = StorePubUpdate(
                                packCount = _packs.value.toIntOrNull() ?: 0,
                                leftoverCount = _leftover.value.toIntOrNull() ?: 0,
                                carNumber = _auto.value,
                                timeActual = _timeActual.value,
                                timePlan = _timePlan.value,
                                storePubID = storePubID,
                            )
                            when (val r = storeUC.updateStorePub(publicationID, tripID, storeID, update)) {
                                is Left -> _error.emit(r.v)
                                is Right -> router.exit()
                            }
                            _progress.emit(false)
                        }
                    }
            }
        }
    }

    fun onAutoChanged(value: String) {
        _auto.value = value
    }

    fun onLeftoverChanged(value: String) {
        _leftover.value = value
    }

    fun onPacksChanged(value: String) {
        _packs.value = value
    }

    fun onPlanTimeChanged(value: String) {
        _timePlan.value = value
    }

    fun onActualTimeChanged(value: String) {
        _timeActual.value = value
    }

    fun onSave() {
        viewModelScope.launch { _edit.emit(Unit) }
    }

    fun onTimeActualClear() {
        _timeActual.value = ""
    }

    fun onTimePlanClear() {
        _timePlan.value = ""
    }


}
