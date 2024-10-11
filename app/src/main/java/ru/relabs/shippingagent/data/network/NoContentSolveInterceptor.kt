package ru.relabs.shippingagent.data.network

import okhttp3.Interceptor
import okhttp3.Response

class NoContentSolveInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        return chain.proceed(chain.request()).let {
            if (it.code == 204) it.newBuilder().code(200).build()
            else it
        }
    }
}