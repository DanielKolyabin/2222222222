package ru.relabs.shippingagent.domain.usecase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.ktx.messaging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import retrofit2.HttpException
import ru.relabs.shippingagent.BuildConfig
import ru.relabs.shippingagent.data.UserID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.User
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.RequestPushToken
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right
import ru.relabs.shippingagent.utils.await
import ru.relabs.shippingagent.utils.fmap
import ru.relabs.shippingagent.utils.io

class AuthUC(
    private val api: ApiClient,
    private val db: Database,
    private val store: DataStore<Preferences>
) : KoinComponent {

    private val authManager: AuthManager by inject()

    private val keySaveLogin = booleanPreferencesKey("save_login")
    private val keyLastAccess = stringPreferencesKey("last_access")
    private val keyNotificationsChecked = booleanPreferencesKey("notifications_checked")

    suspend fun authLogin(login: String, password: String, save: Boolean): EitherE<Unit> = io {
        api.authLogin(mapOf("login" to login, "password" to password))
    }
        .let { r ->
            when (r) {
                is Right -> r
                is Left -> when (val e = r.v) {
                    is HttpException -> when (e.code()) {
                        400 -> Left(AuthExceptionIncorrect())
                        401 -> Left(AuthExceptionThrottle())
                        else -> r
                    }

                    else -> r
                }
            }
        }
        .fmap { r -> r.also { store.edit { it[keySaveLogin] = save } } }
        .fmap { r -> db.userDao.addUser(User(r.data.user.id.toString(), r.data.token)) }

    fun watchCurrentUser(): Flow<User?> = db.userDao.watchCurrentUser()

    suspend fun setNotificationsChecked(): EitherE<Unit> = io {
        store.edit { it[keyNotificationsChecked] = true }
    }

    fun watchNotificationsChecked(): Flow<Boolean> = store.data.map { it[keyNotificationsChecked] ?: false }

    suspend fun logout(): EitherE<Unit> = io { db.clearAllTables() }

    suspend fun saveLastAccess() {
        store.edit { it[keyLastAccess] = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
    }

    suspend fun checkLastAccess(time: LocalDateTime): Boolean {
        return store.data
            .map { prefs ->
                prefs[keySaveLogin] == true ||
                        prefs[keyLastAccess]
                            ?.let { LocalDateTime.parse(it, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
                            ?.isAfter(time.minusMinutes(1))
                        ?: true
            }
            .first()
    }

    suspend fun checkVersion(): EitherE<Triple<Int, String, Boolean>?> = io {
        api.getUpdate()
            .let {
                val required = it.data.required
                val optional = it.data.optional
                val current = BuildConfig.VERSION_CODE

                if (required != null && current < required.version) {
                    Triple(required.version, required.url, true)
                } else if (optional != null && current < optional.version) {
                    Triple(optional.version, optional.url, false)
                } else {
                    null
                }
            }
    }

    suspend fun registerNotificationTokenUpdate(token: String): EitherE<Unit> = io {
        authManager.withCookieAuth { cookie -> api.addPushToken(cookie, RequestPushToken(token = token)) }
    }

    suspend fun registerNotificationToken(): EitherE<Unit> = io {
        registerNotificationTokenUpdate(Firebase.messaging.token.await())
    }

    suspend fun getCurrentLogin(): UserID =
        db.userDao.getCurrentUser()?.id ?: ""


    class AuthExceptionIncorrect : RuntimeException("Incorrect credentials")
    class AuthExceptionThrottle : RuntimeException("Too many requests")

}