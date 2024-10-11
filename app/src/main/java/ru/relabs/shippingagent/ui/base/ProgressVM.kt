package ru.relabs.shippingagent.ui.base

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface ProgressLock {
    val state: StateFlow<Boolean>

    suspend fun withLock(block: suspend () -> Unit)
}

class ProgressTryLock : ProgressLock {

    override val state: StateFlow<Boolean>
        get() = _progress

    private val _progress = MutableStateFlow(false)

    override suspend fun withLock(block: suspend () -> Unit) {
        if (_progress.value) return
        try {
            _progress.emit(true)
            block()
        } finally {
            _progress.emit(false)
        }
    }

}