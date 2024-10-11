package ru.relabs.shippingagent.ui.routeSelect

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import com.hannesdorfmann.adapterdelegates4.dsl.adapterDelegate
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.databinding.FragmentRouteSelectBinding
import ru.relabs.shippingagent.databinding.ItemRouteBinding
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.ui.host.BackPressed

private typealias RouteS = Pair<Trip, Boolean>

class TripSelectFragment : Fragment, BackPressed {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_route_select)

    constructor(
        key: String, filter: TripListFilter, date: LocalDate
    ) : super(R.layout.fragment_route_select) {
        arguments = bundleOf(
            "key" to key, "filter" to filter, "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }

    private val viewModel: TripSelectVM by viewModel {
        parametersOf(arguments?.getString("key"),
            arguments?.getParcelable<TripListFilter>("filter"),
            arguments?.getString("date")?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) })
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentRouteSelectBinding.bind(view)
        val adapter = ListDelegationAdapter(itemDelegate { viewModel.onSelect(it) })
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        bind.toolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.menu_apply -> {
                    viewModel.onConfirm()
                    true
                }
                else -> false
            }
        }
        bind.toolbar.setNavigationOnClickListener { viewModel.onCancel() }
        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.all.combine(viewModel.selected) { items, s -> items.map { r -> r to s.any { it == r.id } } }
                    .collect {
                        adapter.items = it
                        adapter.notifyDataSetChanged()
                    }
            }
            launch {
                viewModel.selected.collect { s ->
                    bind.selected.text = when (s.isNotEmpty()) {
                        true -> view.resources.getString(R.string.selected_num, s.count())
                        false -> view.resources.getString(R.string.selected_all)
                    }
                }
            }
        }
    }

    override fun onBackPressed() {
        viewModel.onCancel()
    }

    private fun itemDelegate(onSelect: (Trip) -> Unit) = adapterDelegate<RouteS, RouteS>(R.layout.item_route) {
        val binding = ItemRouteBinding.bind(itemView)
        itemView.setOnClickListener { onSelect(item.first) }
        bind {
            val (route, selected) = item
            binding.name.text = route.name
            binding.loadTime.text = route.loadTime
            binding.unloadTime.text = route.unloadTime
            binding.name.setTextColor(Colors.normalize(route.color ?: Colors.textPrimary()))
            binding.loadTime.setTextColor(Colors.normalize(route.loadTimeColor ?: Colors.textPrimary()))
            binding.loadTimeLb.setTextColor(Colors.normalize(route.loadTimeColor ?: Colors.textPrimary()))
            binding.unloadTime.setTextColor(Colors.normalize(route.unloadTimeColor ?: Colors.textPrimary()))
            binding.unloadTimeLb.setTextColor(Colors.normalize(route.unloadTimeColor ?: Colors.textPrimary()))

            binding.root.backgroundTintList =
                ColorStateList.valueOf(if (selected) Colors.selection() else Colors.white())
        }
    }
}
