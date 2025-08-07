package ru.relabs.shippingagent.ui.tripList

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.florent37.runtimepermission.kotlin.coroutines.experimental.askPermission
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.databinding.FabRouteListBinding
import ru.relabs.shippingagent.databinding.FragmentPagerHostBinding
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.PermissionsUC
import ru.relabs.shippingagent.ui.base.DatePagerAdapter
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.host.BackPressed
import kotlin.coroutines.resume

class TripsHostFragment : Fragment, BackPressed {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_pager_host)

    constructor(filter: TripListFilter, date: LocalDate) : super(R.layout.fragment_pager_host) {
        arguments =
            bundleOf("filter" to filter, "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE))
    }

    private val permissionUC by lazy { PermissionsUC { askPermission(*it.toTypedArray()) } }
    private val viewModel: TripsHostVM by viewModel {
        val filter = arguments?.getParcelable<TripListFilter>("filter")
        val date = arguments?.getString("date")
            ?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }
        val askTime: suspend () -> LocalTime = provideAskTime()
        parametersOf(filter, date, permissionUC, askTime)
    }

    private fun provideAskTime(): suspend () -> LocalTime {
        return suspend {
            suspendCancellableCoroutine { cont ->
                lifecycleScope.launchWhenResumed {
                    val picker = MaterialTimePicker.Builder()
                        .setTimeFormat(TimeFormat.CLOCK_24H)
                        .setHour(LocalTime.now().hour)
                        .setMinute(LocalTime.now().minute)
                        .build()
                    picker.addOnPositiveButtonClickListener { cont.resume(LocalTime.of(picker.hour, picker.minute)) }
                    picker.addOnCancelListener { cont.cancel() }
                    picker.addOnDismissListener { cont.cancel() }
                    picker.addOnNegativeButtonClickListener { cont.cancel() }
                    picker.show(childFragmentManager, null)
                }
            }
        }
    }

    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val bind = FragmentPagerHostBinding.bind(view)

        bind.toolbar.setTitle(R.string.routes)
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_arrow_back_24)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }

        val adapter = DatePagerAdapter(
            this,
            builder = { date -> TripListFragment(viewModel.filter.value, date) },
        )
        adapter.setupForPager(bind.pager) { date, f ->
            f.updateFilter(viewModel.filter.value)
            viewModel.onDateSelected(date)
        }

        val optionsBind =
            FabRouteListBinding.inflate(LayoutInflater.from(view.context), bind.fabOptions, false)
        bind.fabOptions.addView(optionsBind.root)
        bind.fabMain.isVisible = true
        bind.fabMain.setOnClickListener { bind.fabOptions.isVisible = !bind.fabOptions.isVisible }
        optionsBind.fabMenu.setOnClickListener {
            viewModel.onBuildRoute()
            bind.fabOptions.isVisible = false
        }
        optionsBind.fabMap.setOnClickListener {
            viewModel.onShowMap()
            bind.fabOptions.isVisible = false
        }
        optionsBind.fabFilter.setOnClickListener {
            viewModel.onShowFilters()
            bind.fabOptions.isVisible = false
        }
        optionsBind.fabDownload.setOnClickListener {
            viewModel.onDownloadReport()
            bind.fabOptions.isVisible = false
        }
        optionsBind.fabPlan.setOnClickListener {
            viewModel.onShipByPlan()
            bind.fabOptions.isVisible = false
        }
        optionsBind.fabPlanLoad.setOnClickListener {
            viewModel.onSetTimeLoad()
            bind.fabOptions.isVisible = false
        }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { viewModel.routesState.collect { renderToolbar(bind, it) } }
            launch {
                viewModel.filter.collect {
                    val position = bind.pager.currentItem
                    val itemID = adapter.getItemId(position)
                    adapter.getFragment(itemID)?.updateFilter(it)
                }
            }
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.downloadNotification.collect { showDownload(view.context, it) } }
            launch {
                viewModel.dates
                    .combine(viewModel.date) { ds, d -> ds to d }
                    .distinctUntilChangedBy { (ds, _) -> ds }
                    .collect { (ds, d) ->
                        adapter.setItems(ds)
                        bind.pager.setCurrentItem(ds.indexOf(d), false)
                    }
            }
            launch {
                viewModel.selected
                    .combine(viewModel.multiSelect) { ts, ms -> ts to ms }
                    .collect { (ts, ms) ->
                        (0..adapter.itemCount)
                            .map { adapter.getItemId(it) }
                            .mapNotNull { adapter.getFragment(it) }
                            .forEach { f -> f.syncSelected(ms, ts) }
                    }
            }
        }
    }

    fun onTripLongClick(trip: Trip) {
        viewModel.onStartMultiSelect(trip)
    }

    fun onTripClick(trip: Trip) {
        viewModel.onMultiSelect(trip)
    }

    private fun renderToolbar(bind: FragmentPagerHostBinding, state: TripsHostVM.RoutesState) {
        when (state) {
            TripsHostVM.RoutesState.Default -> renderToolbarDefault(bind)
            is TripsHostVM.RoutesState.Filter.Pub -> renderToolbarPub(bind, state.entity)
        }
    }

    private fun renderToolbarPub(bind: FragmentPagerHostBinding, entity: Publication?) {
        bind.toolbar.title = entity?.name ?: bind.root.resources.getString(R.string.routes)
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_arrow_back_24)
    }

    private fun renderToolbarDefault(bind: FragmentPagerHostBinding) {
        bind.toolbar.setTitle(R.string.routes)
        bind.toolbar.setNavigationIcon(R.drawable.ic_baseline_arrow_back_24)
    }

    private fun showDownload(context: Context, state: TripsHostVM.DownloadState) {
        val text = when (state) {
            TripsHostVM.DownloadState.Start -> R.string.download_started
            TripsHostVM.DownloadState.Finish -> R.string.download_finished
            TripsHostVM.DownloadState.Empty -> R.string.download_empty
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    override fun onBackPressed() {
        viewModel.onBack()
    }
}
