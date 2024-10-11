package ru.relabs.shippingagent.ui.auth

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.ui.base.RouterVM
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right

@Suppress("EXPERIMENTAL_API_USAGE")
class AuthVM(
    private val authUC: AuthUC
) : RouterVM() {

    val loading: StateFlow<Boolean> get() = _loading

    private val _login = MutableSharedFlow<EventAuth>()
    private val _loading = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            launch { subscribeLogin() }
        }
    }

    private suspend fun subscribeLogin() = coroutineScope {
        _login
            .filterNot { _loading.value }
            .collect {
                launch {
                    when (val r = authUC.authLogin(it.login, it.password, it.save)) {
                        is Right -> {
                            authUC.registerNotificationToken()
                            router.newRootScreen(MainScreen.publicationList())
                        }
                        is Left -> _error.emit(r.v)
                    }
                }
            }
    }

    fun authenticate(login: String, password: String, save: Boolean) {
        viewModelScope.launch { _login.emit(EventAuth(login, password, save)) }
    }

    class EventAuth(val login: String, val password: String, val save: Boolean)

}