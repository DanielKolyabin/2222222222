package ru.relabs.shippingagent.ui.problemList

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import com.hannesdorfmann.adapterdelegates4.dsl.adapterDelegate
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.ProblemType
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Problem
import ru.relabs.shippingagent.databinding.FragmentProblemListBinding
import ru.relabs.shippingagent.databinding.ItemProblemBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.utils.replaceItems

class ProblemListFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_problem_list)

    constructor(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ) : super(R.layout.fragment_problem_list) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "routeID" to tripID,
            "storeID" to storeID,
        )
    }

    private val viewModel: ProblemListVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("routeID"),
            arguments?.getString("storeID"),
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentProblemListBinding.bind(view)
        val adapter = ListDelegationAdapter(
            delegateItem { viewModel.onProblemSelected(it) }
        )
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        bind.fabMain.setOnClickListener { viewModel.onAddProblem() }
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.items.collect { adapter.replaceItems(it) } }
        }
    }

    private fun delegateItem(
        onClick: (Problem) -> Unit
    ) = adapterDelegate<Problem, Problem>(R.layout.item_problem) {
        val binding = ItemProblemBinding.bind(itemView)
        binding.root.setOnClickListener { onClick(item) }
        bind {
            val type = itemView.resources.getString(
                when (item.type) {
                    ProblemType.NotResponding -> R.string.not_responding
                    ProblemType.NotAvailable -> R.string.not_available
                    ProblemType.RefuseAccept -> R.string.refuse_accept
                    ProblemType.Other -> R.string.other
                }
            )
            binding.type.text = "#${item.id} $type"
            binding.comment.text = item.comment
            binding.comment.isVisible = item.comment.isNotEmpty()
        }
    }
}