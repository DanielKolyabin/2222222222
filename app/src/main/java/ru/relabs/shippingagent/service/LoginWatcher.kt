package ru.relabs.shippingagent.service

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import org.threeten.bp.LocalDateTime
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.root.MainScreen

class LoginWatcher(
    private val authUC: AuthUC,
    private val router: MainRouter
) : Application.ActivityLifecycleCallbacks {

    private val supervisor = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + supervisor)
    private val eventsPause = MutableSharedFlow<Boolean>()

    private var delayTask: Job? = null

    fun start() {
        scope.launch {
            eventsPause.collect { paused ->
                when (paused) {
                    true -> saveLastAccess()
                    false -> {
                        checkLastAccess()
//                        checkVersion()
                    }
                }
            }
        }
    }

    private suspend fun saveLastAccess() {
        authUC.saveLastAccess()
    }

    private suspend fun checkLastAccess() {
        if (!authUC.checkLastAccess(LocalDateTime.now())) {
            authUC.logout()
            router.newRootScreen(MainScreen.auth())
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
    }

    override fun onActivityStarted(activity: Activity) {
    }

    override fun onActivityResumed(activity: Activity) {
        delayTask
            ?.cancel()
            ?: kotlin.run { scope.launch { eventsPause.emit(false) } }
    }

    override fun onActivityPaused(activity: Activity) {
        delayTask = scope.launch {
            delay(5000)
            eventsPause.emit(true)
            delayTask = null
        }
    }

    override fun onActivityStopped(activity: Activity) {
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {
    }

    override fun onActivityDestroyed(activity: Activity) {
    }
}