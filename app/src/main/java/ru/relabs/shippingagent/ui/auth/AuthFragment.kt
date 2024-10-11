package ru.relabs.shippingagent.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.razir.progressbutton.BuildConfig
import com.github.razir.progressbutton.bindProgressButton
import com.github.razir.progressbutton.hideProgress
import com.github.razir.progressbutton.showProgress
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.databinding.FragmentAuthBinding
import ru.relabs.shippingagent.service.SyncService

import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors

class AuthFragment : Fragment(R.layout.fragment_auth) {

    private val viewModel: AuthVM by viewModel()
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentAuthBinding.bind(view)
        bindProgressButton(bind.auth)
        bind.version.text = "Build #${BuildConfig.VERSION_CODE}"
        bind.auth.setOnClickListener {
            viewModel.authenticate(
                bind.login.text.toString(),
                bind.password.text.toString(),
                bind.saveLogin.isChecked

            )
        }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.loading.collect { renderLoading(bind, it) } }

        }

      /* context?.startService(
            Intent(context, SyncService::class.java)
                .putExtra("1","2")
        )*/
    }

    private fun renderLoading(bind: FragmentAuthBinding, isLoading: Boolean) {
        if (isLoading) {
            bind.auth.showProgress {
                progressColor = Colors.white()
                buttonTextRes = R.string.loading
            }
        } else {
            bind.auth.hideProgress(R.string.login)
        }
    }

}