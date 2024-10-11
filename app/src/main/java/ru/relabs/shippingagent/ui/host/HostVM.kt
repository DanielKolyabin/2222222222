package ru.relabs.shippingagent.ui.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.domain.usecase.LocalPhotosUC
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.root.MainScreen
import ru.relabs.shippingagent.service.NotificationsService
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right
import timber.log.Timber

class HostVM(
    private val authUC: AuthUC,
    private val localPhotosUC: LocalPhotosUC,
    private val router: MainRouter
) : ViewModel() {

    private var startRoute: ((MainRouter) -> Unit)? = null

    fun onStart(isCreated: Boolean) {
        if (!isCreated) return
        viewModelScope.launch {
            localPhotosUC.clearLocalPhotos()
            processAuth()
            when (val r = authUC.checkVersion()) {
                is Right -> r.v?.let { (v, url, force) ->
                    if (force) router.newRootScreen(MainScreen.update(v, url, force))
                    else router.navigateTo(MainScreen.update(v, url, force))
                }
                is Left -> Timber.d("Fail on check version")
            }
        }
    }

    private suspend fun processAuth() {
        when (authUC.watchCurrentUser().first()) {
            null -> router.newRootScreen(MainScreen.auth())
            else -> startRoute
                ?.let { it(router) }
                ?: run { router.newRootScreen(MainScreen.publicationList()) }
        }
    }

    fun onNotificationRoute(route: NotificationsService.NotificationRoute) {
        startRoute = when (route) {
            NotificationsService.NotificationRoute.Generic -> null
            is NotificationsService.NotificationRoute.Store -> { router ->
                route.data.apply {
                    router.newRootChain(
                        MainScreen.publicationList(),
                        MainScreen.routeList(TripListFilter(publicationID = publicationID), date = date),
                        MainScreen.tripInfo(publicationID = publicationID, tripID = tripID, date = date),
                        MainScreen.storeInfo(
                            publicationID = publicationID,
                            tripID = tripID,
                            storeID = storeID,
                            date = date
                        )
                    )
                }
            }
        }
    }

}
