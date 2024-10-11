package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.ResponseChange
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class ChangesUC(
    private val api: ApiClient,
    private val authManager: AuthManager
) {

    private val _items = MutableSharedFlow<List<ResponseChange>>()

    suspend fun fetchChanges(): EitherE<Unit> = io {
        val r = authManager.withCookieAuth { auth -> api.getChanges(auth).data }
        _items.emit(r)
    }

    fun watchChanges(): Flow<List<ResponseChange>> = _items

}