package ru.relabs.shippingagent.ui.publicationList

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.BuildConfig
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.databinding.FragmentPagerHostBinding
import ru.relabs.shippingagent.ui.base.CalendarPagerAdapter
import ru.relabs.shippingagent.ui.host.BackPressed
import timber.log.Timber

class PublicationHostFragment : Fragment(R.layout.fragment_pager_host), BackPressed {

    private val viewModel: PublicationHostVM by viewModel()
    private var startDate: LocalDate = LocalDate.now()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentPagerHostBinding.bind(view)
        var query = ""
        val now = savedInstanceState?.getLong("scrolled")?.let { LocalDate.ofEpochDay(it) } ?: startDate
        Timber.d("#12 Now restored as $now; Start date is $startDate")
        val adapter = CalendarPagerAdapter(
            this,
            builder = { date -> PublicationListFragment(date, query) },
            now = now
        )
        adapter.setupForPager(bind.pager) { date ->
            adapter.getFragment(date.toEpochDay())?.setSearchQuery(query)
            viewModel.onDateSelected(date)
        }

        bind.fabMain.isVisible = false

        bind.toolbar.inflateMenu(R.menu.publications)
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_exit_to_app_24)
        bind.toolbar.setTitle(R.string.publications)
        bind.toolbar.setNavigationOnClickListener { viewModel.onLogout() }
        bind.toolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.menu_search -> viewModel.onSearch()
                R.id.menu_changes -> viewModel.onChanges()
                R.id.menu_problems -> viewModel.onProblems()
            }
            true
        }
        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.query.collect {
                    query = it
                    adapter.getFragment(adapter.getItemId(bind.pager.currentItem))?.setSearchQuery(query)
                }
            }
            launch { viewModel.publicationsState.collect { updateToolbar(bind, it) } }
            launch {
                viewModel.selectedDate.collect {
                    startDate = it
                    Timber.d("#12 Start date changed to $it")
                }
            }
            launch { viewModel.confirmLogout.collect { showLogoutConfirm(view) } }
            launch { viewModel.alerts.collect { showAlert(view, it) } }
        }
    }

    private fun showAlert(view: View, alertType: AlertType) {
        when (alertType) {
            AlertType.NotificationsSound -> {
                AlertDialog
                    .Builder(view.context)
                    .setTitle(R.string.alert_title_default)
                    .setMessage(R.string.alert_notification_sound_check)
                    .setPositiveButton(R.string.settings) { dialog, _ ->
                        val intent = Intent()
                        intent.action = "android.settings.APP_NOTIFICATION_SETTINGS"
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        intent.putExtra("app_package", view.context.packageName)
                        intent.putExtra("app_uid", view.context.applicationInfo.uid)
                        intent.putExtra("android.provider.extra.APP_PACKAGE", view.context.packageName)
                        view.context.startActivity(intent)
                        dialog.dismiss()
                    }
                    .show()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong("scrolled", viewModel.selectedDate.value.toEpochDay())
        Timber.d("#12 Scrolled saved as ${viewModel.selectedDate.value.toEpochDay()}")
    }

    private fun showLogoutConfirm(view: View) {
        val userID = viewModel.currentUserID
        AlertDialog
            .Builder(view.context)
            .setTitle(R.string.confirm_logout)
            .setMessage(view.resources.getString(R.string.confirm_logout_message, BuildConfig.VERSION_CODE, userID))
            .setPositiveButton(R.string.logout) { dialog, id -> viewModel.doLogout(); dialog.dismiss() }
            .setNegativeButton(R.string.cancel) { dialog, id -> dialog.dismiss() }
            .show()
    }

    private fun updateToolbar(bind: FragmentPagerHostBinding, state: PublicationHostVM.PublicationsState) {
        when (state) {
            PublicationHostVM.PublicationsState.Default -> renderDefaultToolbar(bind)
            PublicationHostVM.PublicationsState.Search -> renderSearchToolbar(bind)
        }
    }

    private fun renderDefaultToolbar(bind: FragmentPagerHostBinding) {
        bind.toolbar.menu.clear()
        bind.toolbar.inflateMenu(R.menu.publications)
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_exit_to_app_24)
        bind.toolbar.setTitle(R.string.publications)
        bind.toolbar.findViewById<View>(R.id.query)?.let { bind.toolbar.removeView(it) }
    }

    private fun renderSearchToolbar(bind: FragmentPagerHostBinding) {
        bind.toolbar.menu.clear()
        bind.toolbar.findViewById<View>(R.id.query)?.let { bind.toolbar.removeView(it) }
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_arrow_back_24)
        bind.toolbar.title = null
        val input = LayoutInflater.from(bind.root.context).inflate(R.layout.view_search, bind.toolbar, false)
        bind.toolbar.addView(input)
        (input as EditText).apply {
            doAfterTextChanged { viewModel.onSearchQuery(it.toString()) }
            requestFocus()
            context.getSystemService<InputMethodManager>()?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    override fun onBackPressed() {
        viewModel.onBack()
    }
}
