package ru.relabs.shippingagent.data.network

import okhttp3.Interceptor
import okhttp3.Response
import org.threeten.bp.Instant
import kotlin.math.abs

class TimeSyncInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val localTime = Instant.now().epochSecond
        val time = response.header("X-Request-Time")?.toLong() ?: localTime
        if (abs(time - localTime) > 60 * 10) {
            throw TimeSyncException()
        }
        return response
    }
}