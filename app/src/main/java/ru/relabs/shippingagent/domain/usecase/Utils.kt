package ru.relabs.shippingagent.domain.usecase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.network.TimeSyncException
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.root.MainScreen
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class AuthManager : KoinComponent {

    private val db: Database by inject()
    private val router: MainRouter by inject()
    private val store: DataStore<Preferences> by inject()

    private val supervisor = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + supervisor)

    private var synced = false
    private val listeners: MutableList<() -> Unit> = mutableListOf()

    private var token: String? = null

    init {
        scope.launch {
            db.userDao.watchCurrentUser()
                .collect {
                    token = it?.authToken
                    if (!synced) {
                        synced = true
                        listeners.forEach { it() }
                        listeners.clear()
                    }
                }
        }
    }

    suspend fun <T> withToken(block: suspend (String) -> T): T {
        suspendCoroutine<Unit> {
            if (synced) it.resume(Unit)
            else listeners.add { it.resume(Unit) }
        }
        val token = token ?: throw RuntimeException("Not Authorized")
        return try {
            block(token)
        } catch (ex: TimeSyncException) {
            db.clearAllTables()
            store.edit { it.clear() }
            router.newRootScreen(MainScreen.auth())
            throw ex
        }
    }

    suspend fun <T> withCookieAuth(block: suspend (String) -> T): T {
        return withToken { token -> block("token=$token") }
    }
}