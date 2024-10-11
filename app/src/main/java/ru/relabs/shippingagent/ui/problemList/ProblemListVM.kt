package ru.relabs.shippingagent.ui.problemList

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Problem
import ru.relabs.shippingagent.domain.usecase.ProblemsUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM

class ProblemListVM(
    private val publicationID: PublicationID,
    private val tripID: TripID,
    private val storeID: StoreID,
    private val problemUC: ProblemsUC
) : RouterVM() {

    val items: Flow<List<Problem>> get() = _items

    private val _items = MutableStateFlow(listOf<Problem>())

    init {
        viewModelScope.launch {
            launch { problemUC.watchProblems(publicationID, tripID, storeID).collect { _items.emit(it) } }
            launch { handleResultError(problemUC.fetchProblems(publicationID, tripID, storeID)) }
        }
    }

    fun onProblemSelected(problem: Problem) {
        router.navigateTo(MainScreen.problemSolution(publicationID, tripID, storeID, problem.id))
    }

    fun onAddProblem() {
        router.navigateTo(MainScreen.problemsReport(publicationID, tripID, storeID))
    }

}
