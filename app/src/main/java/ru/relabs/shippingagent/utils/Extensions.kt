package ru.relabs.shippingagent.utils

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException


inline fun <T> Flow<T>.debounceAfter(num: Int, timeout: Long): Flow<T> {
    var counter = 0
    return onEach { counter++ }.debounce(timeoutMillis = { if (counter > num) timeout else 0 })
}

suspend fun <T> Task<T>.await(): T {
    return suspendCancellableCoroutine { cnt ->
        addOnCanceledListener { cnt.cancel() }
        addOnFailureListener { cnt.resumeWithException(it) }
        addOnSuccessListener { it?.let { cnt.resume(it) } ?: cnt.resumeWithException(NullPointerException()) }
    }
}