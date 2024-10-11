package ru.relabs.shippingagent.ui.problemSolution

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.ProblemSolution
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.domain.usecase.ProblemsUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right
import ru.relabs.shippingagent.utils.bind
import java.util.*

class ProblemSolutionVM(
    private val publicationID: PublicationID,
    tripID: TripID,
    storeID: StoreID,
    problemID: String,
    problemsUC: ProblemsUC,
) : RouterVM() {

    val solutionType: Flow<Int> get() = _solutionType
    val progress: Flow<Boolean> get() = _progress
    val selectedStore: Flow<FilterSuggest?> get() = _selectedStore

    private val _solutionType = MutableStateFlow(1)
    private val _selectedStore = MutableStateFlow<FilterSuggest?>(null)

    private val _action = MutableSharedFlow<ProblemSolution>()
    private val _progress = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            launch {
                _action
                    .filterNot { _progress.value }
                    .collect { s ->
                        launch {
                            _progress.emit(true)
                            val r = problemsUC
                                .addProblemSolution(publicationID, tripID, storeID, problemID, s)
                                .bind { problemsUC.fetchProblems(publicationID, tripID, storeID) }
                            when (r) {
                                is Right -> router.exit()
                                is Left -> _error.emit(r.v)
                            }
                            _progress.emit(false)
                        }
                    }
            }
        }
    }

    fun onType(type: Int) {
        _solutionType.value = type
    }

    private var suggestRequestJob: Job? = null

    fun onStore() {
        suggestRequestJob?.cancel()
        suggestRequestJob = viewModelScope.launch {
            val suggest = router.awaitResult<List<FilterSuggest>>(UUID.randomUUID().toString()) { key ->
                router.navigateTo(MainScreen.routeFilterSuggest(key, publicationID, "store", false, listOf()))
            }
            _selectedStore.emit(suggest.firstOrNull())
        }
    }

    fun onSolveCall() {
        viewModelScope.launch { _action.emit(ProblemSolution.CallSuccessful) }
    }

    fun onSolvePhone(phone: String) {
        viewModelScope.launch { _action.emit(ProblemSolution.PhoneChanged(phone)) }
    }

    fun onSolveStoreExisting() {
        _selectedStore.value?.let { viewModelScope.launch { _action.emit(ProblemSolution.StoreChangedExisting(it.id)) } }
    }

    fun onSolveStoreNew(address: String, name: String, phone: String) {
        address
            .takeIf { it.isNotBlank() }
            ?.let { viewModelScope.launch { _action.emit(ProblemSolution.StoreChangedNew(address, name, phone)) } }
    }

    fun onSolveOther(comment: String) {
        viewModelScope.launch { _action.emit(ProblemSolution.Other(comment)) }
    }

}
