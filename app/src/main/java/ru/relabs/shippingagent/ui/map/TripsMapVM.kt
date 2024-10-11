package ru.relabs.shippingagent.ui.map

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.core.component.inject
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.TripPoint
import ru.relabs.shippingagent.domain.usecase.MapUC
import ru.relabs.shippingagent.ui.base.RouterVM
import timber.log.Timber

class TripsMapVM(
    publicationID: PublicationID,
    date: LocalDate,
    selected: List<TripID>,
    storeID: StoreID?
) : RouterVM() {

    private val mapUC: MapUC by inject()

    val points: Flow<List<TripPoint>> get() = _points
    val icons: Flow<List<Pair<Int, Bitmap>>> get() = _icons

    private val _points = MutableStateFlow<List<TripPoint>>(listOf())
    private val _icons = MutableStateFlow<List<Pair<Int, Bitmap>>>(listOf())

    init {
        viewModelScope.launch {
            launch { handleResultError(mapUC.fetchPoints(publicationID, date, selected, storeID)) }
            launch {
                mapUC.watchTrips()
                    .onEach { launch { _icons.emit(fetchIcons(it)) } }
                    .collect { _points.emit(it) }
            }
        }
    }

    private suspend fun fetchIcons(points: List<TripPoint>): List<Pair<Int, Bitmap>> {
        return withContext(Dispatchers.IO) {
            coroutineScope {
                val f = points
                    .mapNotNull { p -> p.icon?.let { p.id to it } }
                    .distinctBy { (id, _) -> id }
                val urls = f.map { (_, u) -> u }.distinct()
                val icons = urls.map { async { it to fetchIcon(it) } }.awaitAll()
                f.mapNotNull { (id, u) -> icons.firstOrNull { (iu, _) -> iu == u }?.second?.let { id to it } }
            }
        }
    }

    private fun fetchIcon(url: String): Bitmap? {
        return try {
            val request = Request.Builder().url(url).get().build()
            val client: OkHttpClient by inject()
            val call = client.newCall(request)
            val response = call.execute()
            val stream = response.body?.byteStream()
            stream?.let { BitmapFactory.decodeStream(it) }
        } catch (ex: Exception) {
            Timber.e(ex)
            null
        }
    }

}
