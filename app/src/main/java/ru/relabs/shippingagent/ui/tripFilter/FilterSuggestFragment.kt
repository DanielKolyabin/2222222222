package ru.relabs.shippingagent.ui.tripFilter

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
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
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.databinding.FragmentFilterSuggestBinding
import ru.relabs.shippingagent.databinding.ItemSuggestBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.ui.host.BackPressed

private typealias FilterSuggestS = Pair<FilterSuggest, Boolean>

class FilterSuggestFragment : Fragment, BackPressed {

    constructor() : super(R.layout.fragment_filter_suggest)
    constructor(
        key: String,
        publicationID: PublicationID,
        type: String,
        multiselect: Boolean,
        selectedID: List<String>
    ) : super(R.layout.fragment_filter_suggest) {
        arguments = bundleOf(
            "key" to key,
            "publicationID" to publicationID,
            "type" to type,
            "multiselect" to multiselect,
            "selected" to selectedID.toTypedArray()
        )
    }

    private val viewModel: FilterSuggestVM by viewModel {
        parametersOf(
            arguments?.getString("key"),
            arguments?.getString("publicationID"),
            arguments?.getString("type"),
            arguments?.getBoolean("multiselect"),
            arguments?.getStringArray("selected")?.toList().orEmpty()
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentFilterSuggestBinding.bind(view)
        val adapter = ListDelegationAdapter(
            itemDelegate { viewModel.onSelect(it) }
        )
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.toolbar.setOnMenuItemClickListener { viewModel.onConfirm(); true }
        bind.search.doOnTextChanged { text, start, before, count ->
            viewModel.onQuery(text?.toString().orEmpty())
            bind.searchClear.isVisible = !text?.toString().isNullOrEmpty()
        }
        bind.searchClear.setOnClickListener {
            bind.search.setText("")
        }
        bind.searchClear.isVisible = !bind.search.text.isNullOrEmpty()
        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.items.collect {
                    adapter.items = it
                    adapter.notifyDataSetChanged()
                }
            }
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.selectedCount.collect { showSelected(bind, viewModel.type, it) } }
            launch { viewModel.loading.collect { bind.toolbar.menu.getItem(0).isVisible = !it } }
        }
    }

    private fun showSelected(bind: FragmentFilterSuggestBinding, type: String, count: Int) {
        bind.toolbar.title = when (type) {
            "manager" -> R.string.select_manager
            "district" -> R.string.select_district
            "store" -> R.string.select_store
            else -> R.string.select_region
        }
            .let { resId -> bind.root.resources.getString(resId) }
            .takeIf { count <= 1 }
        bind.selected.text = bind.root.resources.getString(R.string.selected_num, count)
        bind.selected.isVisible = count > 1
    }

    private fun itemDelegate(onClick: (FilterSuggest) -> Unit) =
        adapterDelegate<FilterSuggestS, FilterSuggestS>(R.layout.item_suggest) {
            val binding = ItemSuggestBinding.bind(itemView)
            binding.root.setOnClickListener { onClick(item.first) }
            bind {
                binding.name.text = item.first.name
                binding.root.setBackgroundColor(if (item.second) Colors.selection() else Colors.white())
            }
        }

    override fun onBackPressed() {
        viewModel.onBack()
    }
}
