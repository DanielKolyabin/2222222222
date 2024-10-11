package ru.relabs.shippingagent.root

import com.github.terrakok.cicerone.Router
import com.github.terrakok.cicerone.Screen
import com.github.terrakok.cicerone.androidx.AppScreen
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlin.coroutines.resume

typealias MainRouter = RouterChannel<AppScreen>

open class RouterChannel<S>(
    protected val router: Router,
    protected val channel: Channel<(Router) -> Unit> = Channel(Channel.BUFFERED)
) where S : Screen {

    protected val scope = CoroutineScope(Dispatchers.Main)
    protected var job: Job? = null

    fun start() {
        job = scope.launch { for (action in channel) action(router) }
    }

    fun stop() {
        job?.cancelChildren()
    }

    fun backTo(screen: S) {
        channel.trySend { it.backTo(screen) }
    }

    fun exit() {
        channel.trySend { it.exit() }
    }

    fun navigateTo(screen: S, clearContainer: Boolean = true) {
        channel.trySend { it.navigateTo(screen, clearContainer) }
    }

    fun replaceScreen(screen: S) {
        channel.trySend { it.replaceScreen(screen) }
    }

    fun newChain(vararg screens: S) {
        channel.trySend { it.newChain(*screens) }
    }

    fun newRootChain(vararg screens: S) {
        channel.trySend { it.newRootChain(*screens) }
    }

    fun newRootScreen(screen: S) {
        channel.trySend { it.newRootScreen(screen) }
    }

    fun sendResult(key: String, data: Any) {
        channel.trySend { it.sendResult(key, data) }
    }

    suspend fun <T> awaitResult(key: String, navigate: (String) -> Unit): T {
        return suspendCancellableCoroutine {
            val h = router.setResultListener(key) { r -> it.resume(r as T) }
            it.invokeOnCancellation { h.dispose() }
            navigate(key)
        }
    }

}
