package ru.relabs.shippingagent.ui.publicationList

import android.net.Uri
import android.util.Log
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.data.database.PublicationPhoto
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.PublicationInfoUC
import ru.relabs.shippingagent.domain.usecase.PublicationSearchUC
import ru.relabs.shippingagent.domain.usecase.UploadPhotoUseCase
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.bind
import ru.relabs.shippingagent.utils.debounceAfter

class PublicationListViewModel(
    date: LocalDate,
    query: String,
    private val searchUC: PublicationSearchUC,
    private val infoUC: PublicationInfoUC,
    private val uploadPhotoUseCase: UploadPhotoUseCase,
) : RouterVM() {

    val publications: StateFlow<List<Publication>> get() = _publications
    val date: StateFlow<LocalDate> get() = _date

    private val _publications = MutableStateFlow<List<Publication>>(listOf())
    private val _date = MutableStateFlow(date)
    private val _query = MutableStateFlow(query)
    private val _selected = MutableSharedFlow<Publication>()

    init {
        viewModelScope.launch {

            launch { searchUC.watchSearchResults().collect { _publications.value = it } }
            launch {
                _query.debounceAfter(1, 600)
                    .collect { q -> handleResultError(searchUC.search(_date.value, q)) }
            }
            launch {
                _selected
                    .onEach { infoUC.storeInfo(it) }
                    .collect { p ->
                        router.navigateTo(
                            MainScreen.routeList(
                                TripListFilter(p.id),
                                date
                            )
                        )
                    }
            }
        }
    }

    fun onRefresh() {
        viewModelScope.launch { handleResultError(searchUC.search(_date.value, _query.value)) }
    }

    fun onPubSelected(pub: Publication) {
        viewModelScope.launch {
            uploadPhotoUseCase("123", Uri.EMPTY)
            _selected.emit(pub)
        }

    }

    fun onQuery(query: String) {
        viewModelScope.launch { _query.emit(query) }
    }

    fun onImageTaken(publicationID: PublicationID, galleryUri: Uri) {

        viewModelScope.launch {
            uploadPhotoUseCase(publicationID, galleryUri)
            handleResultError(
                searchUC.search(_date.value, _query.value)
            )
        }
    }

}
