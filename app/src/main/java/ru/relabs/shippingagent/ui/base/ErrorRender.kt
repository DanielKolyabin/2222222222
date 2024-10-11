package ru.relabs.shippingagent.ui.base

import android.view.View
import android.widget.Toast
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.network.TimeSyncException
import ru.relabs.shippingagent.domain.usecase.AuthUC
import timber.log.Timber

interface ErrorRender {
    fun show(view: View, error: Exception)
}

interface ErrorUI {
    suspend fun processErrors(view: View, flow: Flow<Exception>)
}

class ErrorRenderToast : ErrorRender, ErrorUI {
    override fun show(view: View, error: Exception) {
        val message = when (error) {
            is AuthUC.AuthExceptionIncorrect -> view.resources.getString(R.string.error_wrong_password)
            is AuthUC.AuthExceptionThrottle -> view.resources.getString(R.string.error_too_many_attempts)
            is TimeSyncException -> view.resources.getString(R.string.error_time_sync)
            else -> error.message
        }
        Toast.makeText(view.context, message ?: view.resources.getString(R.string.error_unknown), Toast.LENGTH_LONG).show()
        Timber.e(error)
        Firebase.crashlytics.recordException(error)
    }

    override suspend fun processErrors(view: View, flow: Flow<Exception>) {
        flow.collect { show(view, it) }
    }
}