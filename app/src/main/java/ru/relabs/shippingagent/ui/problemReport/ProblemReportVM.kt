package ru.relabs.shippingagent.ui.problemReport

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.koin.core.component.inject
import ru.relabs.shippingagent.data.ProblemType
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.domain.usecase.ProblemsUC
import ru.relabs.shippingagent.domain.usecase.StoreUC
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right

class ProblemReportVM(
    publicationID: PublicationID,
    tripID: TripID,
    storeID: StoreID,
    private val problemsUC: ProblemsUC,
) : RouterVM() {

    private val storeUC: StoreUC by inject()

    val type: Flow<ProblemType> get() = _type
    val progress: Flow<Boolean> get() = _progress

    private val _progress = MutableStateFlow(false)
    private val _type = MutableStateFlow(ProblemType.RefuseAccept)
    private val _save = MutableSharedFlow<String>()

    init {
        viewModelScope.launch {
            launch {
                _save
                    .filterNot { _progress.value }
                    .collect { c ->
                        launch {
                            _progress.emit(true)
                            when (val r = problemsUC.addProblem(publicationID, tripID, storeID, _type.value, c)) {
                                is Left -> _error.emit(r.v)
                                is Right -> {
                                    storeUC.fetchRouteStore(publicationID, tripID, storeID)
                                    router.exit()
                                }
                            }
                            _progress.emit(false)
                        }
                    }
            }
        }
    }

    fun onSave(comment: String) {
        viewModelScope.launch { _save.emit(comment) }
    }

    fun onTypeSelected(type: ProblemType) {
        _type.value = type
    }

}
