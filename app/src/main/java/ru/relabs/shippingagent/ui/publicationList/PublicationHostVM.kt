package ru.relabs.shippingagent.ui.publicationList

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.UserID
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.fmap

class PublicationHostVM(
    private val authUC: AuthUC
) : RouterVM() {

    val query: StateFlow<String> get() = _query
    val publicationsState: Flow<PublicationsState> get() = _publicationsState
    val selectedDate: StateFlow<LocalDate> get() = _selectedDate
    val confirmLogout: Flow<Unit> get() = _confirmLogout
    val alerts: Flow<AlertType> get() = _alerts
    var currentUserID: UserID = ""

    private val _query: MutableStateFlow<String> = MutableStateFlow("")
    private val _publicationsState = MutableStateFlow<PublicationsState>(PublicationsState.Default)
    private val _selectedDate = MutableStateFlow<LocalDate>(LocalDate.now())
    private val _confirmLogout = MutableSharedFlow<Unit>()
    private val _alerts = MutableSharedFlow<AlertType>()

    init {
        viewModelScope.launch {
            launch { getCurrentLogin() }
            launch {
                authUC.watchCurrentUser().filter { it == null }.collect { router.newRootScreen(MainScreen.auth()) }
            }
            launch {
                authUC
                    .watchNotificationsChecked()
                    .filterNot { it }
                    .collect { _ ->
                        handleResultError(
                            authUC
                                .setNotificationsChecked()
                                .fmap { _alerts.emit(AlertType.NotificationsSound) }
                        )
                    }
            }
        }
    }

    private suspend fun getCurrentLogin() {
        currentUserID = authUC.getCurrentLogin()
    }

    fun onLogout() {
        if (_publicationsState.value == PublicationsState.Default) viewModelScope.launch { _confirmLogout.emit(Unit) }
        else _publicationsState.value = PublicationsState.Default
    }

    fun doLogout() {
        viewModelScope.launch { authUC.logout() }
    }

    fun onSearch() {
        _publicationsState.value = PublicationsState.Search
    }

    fun onSearchQuery(query: String) {
        _query.value = query
    }

    fun onChanges() {
        router.navigateTo(MainScreen.publicationChanges())
    }

    fun onProblems() {
        router.navigateTo(MainScreen.publicationProblems())
    }

    override fun onBack() {
        if (_publicationsState.value == PublicationsState.Default) router.exit()
        else _publicationsState.value = PublicationsState.Default
    }

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
    }

    sealed class PublicationsState {
        object Default : PublicationsState()
        object Search : PublicationsState()
    }
}
