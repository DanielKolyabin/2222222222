package ru.relabs.shippingagent.ui.host

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.github.terrakok.cicerone.NavigatorHolder
import com.github.terrakok.cicerone.androidx.AppNavigator
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.service.NotificationsService

class HostActivity : AppCompatActivity() {

    private val router: MainRouter by inject()
    private val navHolder: NavigatorHolder by inject()

    private val viewModel: HostVM by viewModel { parametersOf(savedStateRegistry.isRestored) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_host)
        viewModel.onStart(savedInstanceState == null)
        NotificationsService.getRouteFromIntent(intent)?.let { viewModel.onNotificationRoute(it) }
    }

    override fun onResumeFragments() {
        super.onResumeFragments()
        navHolder.setNavigator(object : AppNavigator(this, R.id.container) {})
    }

    override fun onPause() {
        navHolder.removeNavigator()
        super.onPause()
    }

    override fun onBackPressed() {
        (supportFragmentManager.findFragmentById(R.id.container) as? BackPressed)
            ?.onBackPressed()
            ?: router.exit()
    }
}