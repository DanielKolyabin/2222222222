package ru.relabs.shippingagent.ui.base

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.koin.core.component.KoinComponent
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.Left

abstract class BaseVM : ViewModel(), KoinComponent {

    val error: Flow<Exception> get() = _error
    protected val _error: MutableSharedFlow<Exception> = MutableSharedFlow()

    protected suspend fun handleResultError(result: EitherE<Unit>) {
        if (result is Left) _error.emit(result.v)
    }

}