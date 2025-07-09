package ru.relabs.shippingagent.domain.usecase

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class NavigatorUC(
    private val context: Context,
    private val api: ApiClient,
    private val authManager: AuthManager
) {

    suspend fun launchNavigator(uri: String?) = io {
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_VIEW, uri?.toUri() ?: throw RuntimeException("В приложение не передан пункт вывоза")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    suspend fun getStoreNavigation(
        publicationID: PublicationID,
        routeID: TripID,
        storeID: StoreID
    ): EitherE<Pair<String?, String?>> = io {
        authManager
            .withCookieAuth { cookie ->
                api.getStoreNavigation(
                    cookie,
                    publicationID.toInt(),
                    routeID.toInt(),
                    storeID.toInt()
                )
            }
            .data
            .run { source to previous }
    }

}