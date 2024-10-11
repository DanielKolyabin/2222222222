package ru.relabs.shippingagent.ui.tripFilter

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.databinding.FragmentRouteFilterBinding
import ru.relabs.shippingagent.domain.TripListFilter

class TripFilterFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_route_filter)
    constructor(key: String, filter: TripListFilter) : super(R.layout.fragment_route_filter) {
        arguments = bundleOf("key" to key, "filter" to filter)
    }

    private val viewModel: TripFilterVM by viewModel {
        parametersOf(
            arguments?.getString("key"),
            arguments?.getParcelable<TripListFilter>("filter")
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentRouteFilterBinding.bind(view)
        binding.apply.setOnClickListener { viewModel.onApply() }
        binding.clear.setOnClickListener { viewModel.onClear() }
        binding.manager.setOnClickListener { viewModel.onFilterManager() }
        binding.store.setOnClickListener { viewModel.onFilterStore() }
        binding.district.setOnClickListener { viewModel.onFilterDistrict() }
        binding.region.setOnClickListener { viewModel.onFilterRegion() }
        binding.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.manager.collect { fss ->
                    binding.manager.text = fss.takeIf { it.isNotEmpty() }?.joinToString { fs -> fs.name }
                        ?: view.resources.getString(R.string.select_manager)
                }
            }
            launch {
                viewModel.store.collect { fss ->
                    binding.store.text = fss.takeIf { it.isNotEmpty() }?.joinToString { fs -> fs.name }
                        ?: view.resources.getString(R.string.select_store)
                }
            }
            launch {
                viewModel.district.collect { fss ->
                    binding.district.text = fss.takeIf { it.isNotEmpty() }?.joinToString { fs -> fs.name }
                        ?: view.resources.getString(R.string.select_district)
                }
            }
            launch {
                viewModel.region.collect { fss ->
                    binding.region.text = fss.takeIf { it.isNotEmpty() }?.joinToString { fs -> fs.name }
                        ?: view.resources.getString(R.string.select_region)
                }
            }
        }
    }

}