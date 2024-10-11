package ru.relabs.shippingagent.ui.tripList

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.AsyncListDiffer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import com.hannesdorfmann.adapterdelegates4.dsl.adapterDelegate
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.databinding.FragmentRouteListBinding
import ru.relabs.shippingagent.databinding.ItemRouteBinding
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.ui.base.ErrorRender
import ru.relabs.shippingagent.ui.design.Colors

class TripListFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_route_list)

    constructor(filter: TripListFilter, date: LocalDate) : super(R.layout.fragment_route_list) {
        arguments = bundleOf("filter" to filter, "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE))
    }

    private val viewModel: TripListVM by viewModel {
        parametersOf(
                arguments?.getParcelable<TripListFilter>("filter"),
                arguments?.getString("date")?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }
        )
    }
    private val errorRender: ErrorRender by inject()

    fun updateFilter(filter: TripListFilter) {
        viewModel.onFilterUpdated(filter)
    }

    fun syncSelected(mode: Boolean, selected: List<Trip>) {
        viewModel.syncSelected(mode, selected)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentRouteListBinding.bind(view)
        val adapter = ListDelegationAdapter(
                delegateRouteItem(
                        {
                            viewModel.onRouteSelected(it)
                            (parentFragment as? TripsHostFragment)?.onTripClick(it)
                        },
                        {
                            (parentFragment as? TripsHostFragment)?.onTripLongClick(it)
                        }
                )
        )
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)

        val differ = AsyncListDiffer(adapter, object : DiffUtil.ItemCallback<RouteEntity>() {
            override fun areItemsTheSame(oldItem: RouteEntity, newItem: RouteEntity): Boolean {
                return when {
                    oldItem is RouteEntity.Item && newItem is RouteEntity.Item -> oldItem.v.id == newItem.v.id
                    else -> false
                }
            }

            override fun areContentsTheSame(oldItem: RouteEntity, newItem: RouteEntity): Boolean {
                return when {
                    oldItem is RouteEntity.Item && newItem is RouteEntity.Item -> oldItem == newItem
                    else -> false
                }
            }
        })
        differ.addListListener { _, items -> adapter.items = items }

        viewLifecycleOwner.lifecycleScope.launch {
            launch { viewModel.error.collect { errorRender.show(bind.root, it) } }
            launch {
                viewModel.routes
                        .combine(viewModel.selected) { i, s -> i to s }
                        .collect { (i, s) -> renderItems(differ, i, s) }
            }
            launch { viewModel.date.collect { bind.date.text = it.format(DateTimeFormatter.ISO_LOCAL_DATE) } }
            launch { viewModel.downloadNotification.collect { showDownloadStarted(view.context) } }
        }
    }

    private fun showDownloadStarted(context: Context) {
        Toast.makeText(context, R.string.download_started, Toast.LENGTH_LONG).show()
    }

    private fun renderItems(differ: AsyncListDiffer<RouteEntity>, items: List<Trip>, selected: List<Trip>) {
        differ.submitList(items.map { x -> RouteEntity.Item(x, selected = selected.any { it.id == x.id }) })
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefresh()
    }

    companion object {

        fun delegateRouteItem(
                onClick: (Trip) -> Unit,
                onLongClick: ((Trip) -> Unit)?
        ) = adapterDelegate<RouteEntity.Item, RouteEntity>(R.layout.item_route) {
            val binding = ItemRouteBinding.bind(itemView)
            itemView.setOnClickListener { onClick(item.v) }
            onLongClick?.let { f -> itemView.setOnLongClickListener { f(item.v); true } }
            bind {
                val trip = item.v
                val selected = item.selected
                binding.root.backgroundTintList =
                        ColorStateList.valueOf(if (selected) Colors.selection() else Colors.white())
                binding.name.text = trip.name
                binding.loadTime.text = trip.loadTime
                binding.unloadTime.text = trip.unloadTime
                binding.name.setTextColor(Colors.normalize(trip.color ?: Colors.textPrimary()))
                binding.loadTime.setTextColor(Colors.normalize(trip.loadTimeColor
                        ?: Colors.textPrimary()))
                binding.loadTimeLb.setTextColor(Colors.normalize(trip.loadTimeColor
                        ?: Colors.textPrimary()))
                binding.unloadTime.setTextColor(Colors.normalize(trip.unloadTimeColor
                        ?: Colors.textPrimary()))
                binding.unloadTimeLb.setTextColor(Colors.normalize(trip.unloadTimeColor
                        ?: Colors.textPrimary()))
            }
        }

        sealed class RouteEntity {
            class Item(val v: Trip, val selected: Boolean) : RouteEntity()
        }

    }
}
