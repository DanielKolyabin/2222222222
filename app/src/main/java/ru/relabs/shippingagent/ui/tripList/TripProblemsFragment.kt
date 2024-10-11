package ru.relabs.shippingagent.ui.tripList

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.databinding.FragmentProblemRoutesBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.tripList.TripListFragment.Companion.RouteEntity

class TripProblemsFragment : Fragment(R.layout.fragment_problem_routes) {

    private val viewModel: TripProblemsVM by viewModel()
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentProblemRoutesBinding.bind(view)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }

        val adapter = ListDelegationAdapter(
                TripListFragment.delegateRouteItem({ viewModel.onRouteClick(it) }, null)
        )
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.items.collect { renderItems(adapter, it) } }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefresh()
    }

    private fun renderItems(adapter: ListDelegationAdapter<List<RouteEntity>>, items: List<Trip>) {
        adapter.items = items.map { RouteEntity.Item(it, false) }
        adapter.notifyDataSetChanged()
    }
}