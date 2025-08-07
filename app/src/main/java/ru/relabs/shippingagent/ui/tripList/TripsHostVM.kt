package ru.relabs.shippingagent.ui.tripList

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.data.database.daos.StoreDao
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.PermissionsUC
import ru.relabs.shippingagent.domain.usecase.PublicationInfoUC
import ru.relabs.shippingagent.domain.usecase.ReportUC
import ru.relabs.shippingagent.domain.usecase.TripInfoUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.ProgressTryLock
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.ui.map.YandexMapPoint
import ru.relabs.shippingagent.utils.Either
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right
import ru.relabs.shippingagent.utils.await
import ru.relabs.shippingagent.utils.bind
import ru.relabs.shippingagent.utils.fmap
import java.util.UUID

class TripsHostVM(
    filter: TripListFilter,
    date: LocalDate,
    private val askTime: suspend () -> LocalTime,
    private val infoUC: PublicationInfoUC,
    private val tripUC: TripInfoUC,
    private val reportUC: ReportUC,
    private val permissionsUC: PermissionsUC,
    private val locationClient: FusedLocationProviderClient,
    private val storeDao: StoreDao,
    private val context: android.content.Context

) : RouterVM() {

    val filter: StateFlow<TripListFilter> get() = _filter
    val routesState: StateFlow<RoutesState> get() = _routesState
    val downloadNotification: Flow<DownloadState> get() = _downloadNotification
    val dates: Flow<List<LocalDate>> get() = _dates
    val date: Flow<LocalDate> get() = _date
    val progress: Flow<Boolean> get() = _progress.state
    val selected: Flow<List<Trip>> get() = _selected
    val multiSelect: Flow<Boolean> get() = _multiSelect


    private val _filter = MutableStateFlow(filter)
    private val _dates = MutableStateFlow(listOf<LocalDate>())
    private val _date = MutableStateFlow<LocalDate>(LocalDate.now())
    private val _routesState = MutableStateFlow<RoutesState>(RoutesState.Default)
    private val _downloadNotification = MutableSharedFlow<DownloadState>()
    private val _progress = ProgressTryLock()
    private val _multiSelect = MutableStateFlow(false)
    private val _selected = MutableStateFlow<List<Trip>>(listOf())




    private var _screenRequest: Job? = null

    init {
        viewModelScope.launch {
            _date.emit(date)
            launchPubFlow(filter.publicationID)
            launch { _filter.map { tripUC.fetchTrips(it) }.collect { handleResultError(it) } }
            launch {
                _filter.flatMapLatest { f -> tripUC.watchTripsDates(f) }.collect { _dates.emit(it) }
            }
        }
    }

    private fun launchPubFlow(publicationID: PublicationID) {
        val state = RoutesState.Filter.Pub(null)
        _routesState.value = state
        viewModelScope.launch {
            launch {
                infoUC.watchPublication(publicationID)
                    .collect { _routesState.value = state.copy(entity = it) }
            }
        }
    }

    fun onShowFilters() {
        clearSelection()
        _screenRequest?.cancel()
        _screenRequest = viewModelScope.launch {
            val filter: TripListFilter = router.awaitResult("filter") { key ->
                router.navigateTo(MainScreen.routeFilter(key, filter.value))
            }
            _filter.emit(filter)
        }
    }


    fun onShowMap() {
        _screenRequest?.cancel()
        _screenRequest = viewModelScope.launch {
            selectTrips()?.let { trips ->
                router.navigateTo(
                    MainScreen.mapRoutes(filter.value.publicationID, _date.value, trips)
                )
            }
            clearSelection()
        }
    }

    fun onDownloadReport() {
        viewModelScope.launch {
//            _downloadNotification.emit(false)
            val filter = _filter.value
            val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            } else {
                listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            val r = permissionsUC
                .askPermission(permissions)
                .bind { reportUC.requestReportUrl(filter.publicationID, _date.value) }
                .bind { ps ->
                    ps.fold<String, EitherE<Boolean>>(Right(false)) { acc, p ->
                        acc.bind { reportUC.enqueueDownload(p).fmap { true } }
                    }
                }
            when (r) {
                is Right -> when (r.v) {
                    true -> _downloadNotification.emit(DownloadState.Start)
                    false -> _downloadNotification.emit(DownloadState.Empty)
                }
                is Left -> _error.emit(r.v)
            }
        }
    }

    fun onDateSelected(date: LocalDate) {
        _date.value = date
    }

    private suspend fun selectTrips(): List<TripID>? {
        return if (_selected.value.isNotEmpty()) {
            _selected.value.map { it.id }
        } else {
            val selected: Either<Unit, List<TripID>> =
                router.awaitResult(UUID.randomUUID().toString()) {
                    router.navigateTo(MainScreen.selectTrips(it, _filter.value, _date.value))
                }
            when (selected) {
                is Right -> selected.v
                else -> null
            }
        }
    }

    private fun clearSelection() {
        _multiSelect.value = false
        _selected.value = emptyList()
    }

    fun onShipByPlan() {
        viewModelScope.launch {
            _progress.withLock {
                selectTrips()
                    ?.let {
                        tripUC.shipByPlan(_filter.value.publicationID, _date.value, it)
                            .bind { tripUC.fetchTrips(_filter.value) }
                            .let { result -> handleResultError(result) }
                    }
            }
            clearSelection()
        }
    }

    fun onSetTimeLoad() {
        viewModelScope.launch {
            _progress.withLock {
                selectTrips()?.let { trips ->
                    val time = askTime()
                    tripUC.setTimeLoad(_filter.value.publicationID, _date.value, trips, time)
                        .bind { tripUC.fetchTrips(_filter.value) }
                        .let { handleResultError(it) }
                }
                clearSelection()
            }
        }
    }

    override fun onBack() {
        if (_multiSelect.value) {
            clearSelection()
        } else {
            super.onBack()
        }
    }

    fun onStartMultiSelect(trip: Trip) {
        _multiSelect.value = true
        onMultiSelect(trip)
    }

    fun onMultiSelect(trip: Trip) {
        if (_multiSelect.value) {
            val old = _selected.value
            _selected.value =
                if (old.any { it.id == trip.id }) old.filterNot { it.id == trip.id }
                else old + trip
            if (_selected.value.isEmpty()) clearSelection()
        }
    }

    fun onBuildRoute() {
        if (_selected.value.isEmpty()) return

        viewModelScope.launch {
            // 1. Получаем текущее местоположение
            val currentLocation = getCurrentLocation()

            // 2. Получаем отсортированные точки маршрута
            val (routePoints, isOverLimit) = prepareRoutePoints().first()

            // 3. Проверяем лимит точек
            if (isOverLimit) {
                _error.emit(Exception("Будут отображены только первые 20 точек"))
            }

            // 4. Открываем Яндекс.Навигатор
            openYandexNavigation(currentLocation, routePoints)
            clearSelection()
        }
    }

    private suspend fun getCurrentLocation(): Location? {
        return try {
            if (!checkLocationPermission()) {
                _error.emit(Exception("Необходимо разрешение на доступ к местоположению"))
                return null
            }

            val locationTask = locationClient.lastLocation
            withTimeoutOrNull(5000) { locationTask.await() } // Таймаут 5 сек
        } catch (e: Exception) {
            _error.emit(Exception("Ошибка получения местоположения", e))
            null
        }
    }


    private fun prepareRoutePoints(): Flow<Pair<List<YandexMapPoint>, Boolean>> {
        return _selected.flatMapLatest { trips ->
            // Для каждого маршрута получаем Flow списка точек
            val storeFlows = trips.map { trip ->
                storeDao.watchRouteStores(trip.id, TripID())
            }

            // Комбинируем все Flow
            combine(storeFlows) { allStores ->
                // Объединяем точки, сохраняя порядок выделения маршрутов
                val allPoints = allStores.flatMap { stores ->
                    stores.mapNotNull { store ->
                        // Используем latitude и longitude из Store


                        YandexMapPoint(
                            address = store.address,
                            lat = store.TripPoint.lat,
                            long = store.TripPoint.long
                        )
                    }
                }

                // Проверяем лимит и возвращаем результат
                val isOverLimit = allPoints.size > 20
                val limitedPoints = if (isOverLimit) allPoints.take(20) else allPoints
                Pair(limitedPoints, isOverLimit)
            }
        }
    }

    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun openYandexNavigation(
        currentLocation: Location?,
        points: List<YandexMapPoint>
    ) {
        try {
            val uri = buildYandexMapsUri(currentLocation, points)
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                `package` = "ru.yandex.yandexnavi"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) { // 👈 Здесь замена
                context.startActivity(intent)
            } else {
                // Альтернатива: веб-версия или предложение установки
                openYandexMapsWeb(currentLocation, points)
            }
        } catch (e: Exception) {
            _error.emit(Exception("Ошибка открытия навигатора: ${e.message}"))
        }
    }

    private fun buildYandexMapsUri(
        currentLocation: Location?,
        points: List<YandexMapPoint>
    ): Uri {
        return Uri.parse("yandexnavi://build_route_on_map").buildUpon().apply {
            currentLocation?.let {
                appendQueryParameter("lat_from", it.latitude.toString())
                appendQueryParameter("lon_from", it.longitude.toString())
            }

            points.forEachIndexed { index, point ->
                appendQueryParameter("lat_to_$index", point.lat.toString())
                appendQueryParameter("lon_to_$index", point.long.toString())
            }
        }.build()
    }

    private fun openYandexMapsWeb(
        currentLocation: Location?,
        points: List<YandexMapPoint>
    ) {
        val rtext = buildString {
            currentLocation?.let {
                append("${it.latitude},${it.longitude}")
            }
            points.forEach { point ->
                append("~${point.lat},${point.long}")
            }
        }

        val webUri = Uri.parse("https://yandex.ru/maps/?mode=routes&rtext=$rtext")
        context.startActivity(
            Intent(Intent.ACTION_VIEW, webUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }

    sealed class RoutesState {
        object Default : RoutesState()

        sealed class Filter : RoutesState() {
            data class Pub(val entity: Publication?) : Filter()
        }

    }

    enum class DownloadState {
        Start, Finish, Empty
    }

}
