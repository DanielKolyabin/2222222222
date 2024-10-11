package ru.relabs.shippingagent.ui.tripFilter

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.domain.usecase.FilterUC
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.debounceAfter

class FilterSuggestVM(
    private val key: String,
    private val publicationID: PublicationID,
    selected: List<String>,
    val type: String,
    val multiselect: Boolean,
    private val filterUC: FilterUC,
) : RouterVM() {

    val items: Flow<List<Pair<FilterSuggest, Boolean>>>
        get() = _items.combine(_selected) { es, ids -> es.map { e -> e to ids.any { id -> e.id == id } } }
    val loading: Flow<Boolean> get() = _loading
    val selectedCount: Flow<Int> get() = _selected.map { it.count() }

    private val _query = MutableStateFlow("")
    private val _items = MutableStateFlow(listOf<FilterSuggest>())
    private val _selected = MutableStateFlow(listOf<String>())
    private val _loading = MutableStateFlow(false)

    init {
        _selected.value = selected
        viewModelScope.launch {
            launch {
                _query
                    .filterNot { _loading.value }
                    .debounceAfter(1, 1000)
                    .collect {
                        launch {
                            _loading.emit(true)
                            handleResultError(filterUC.fetchQuery(publicationID, it, type))
                            _loading.emit(false)
                        }
                    }
            }
            launch { filterUC.watchSearch().collect { _items.emit(it) } }
        }
    }

    fun onQuery(query: String) {
        _query.value = query
    }

    fun onSelect(item: FilterSuggest) {
        viewModelScope.launch {
            val ids = _selected.value
            val contains = ids.any { it == item.id }
            _selected.value = when (contains) {
                true -> ids.filterNot { it == item.id }
                false -> ids.takeIf { multiselect }.orEmpty() + item.id
            }
        }
    }

    fun onConfirm() {
        exitWithResult(_items.value.filter { e -> _selected.value.any { id -> e.id == id } })
    }

    override fun onBack() {
        if (multiselect && _selected.value.isNotEmpty()) {
            _selected.value = listOf()
        } else {
            super.onBack()
        }
    }

    private fun exitWithResult(result: List<FilterSuggest>) {
        router.sendResult(key, result)
        router.exit()
    }

}
