package ru.relabs.shippingagent.ui.updatesList

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.data.network.ResponseChange
import ru.relabs.shippingagent.domain.usecase.ChangesUC
import ru.relabs.shippingagent.ui.base.RouterVM

class ChangesVM(
    private val changesUC: ChangesUC
) : RouterVM() {

    val items: Flow<List<ResponseChange>> get() = _items

    private val _items = MutableStateFlow(listOf<ResponseChange>())

    init {
        viewModelScope.launch {
            launch { changesUC.watchChanges().collect { _items.emit(it) } }
            launch { handleResultError(changesUC.fetchChanges()) }
        }
    }

}
