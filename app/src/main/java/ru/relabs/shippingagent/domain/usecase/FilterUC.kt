package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.map
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.RequestSuggest
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class FilterUC(
    private val api: ApiClient,
    private val db: Database,
    private val authManager: AuthManager
) {

    private val flow = MutableSharedFlow<List<FilterSuggest>>()

    fun watchSearch(): Flow<List<FilterSuggest>> = flow

    suspend fun fetchQuery(publicationID: PublicationID, query: String, type: String): EitherE<Unit> = io {
        val resp = authManager.withCookieAuth { auth ->
            val request = RequestSuggest(publicationID.toInt(), query, 0)
            api.getFilterSuggests(auth, type, request).data
        }
        val items = resp.map { FilterSuggest(it.id.toString(), type, it.name) }
        db.filterDao.addSuggest(*items.toTypedArray())
        flow.emit(items)
    }

    fun watchItems(ids: List<String>, type: String): Flow<List<FilterSuggest>> =
        db.filterDao.watchItems(ids, type).map { it.orEmpty() }

}