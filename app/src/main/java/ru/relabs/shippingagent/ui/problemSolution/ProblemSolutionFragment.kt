package ru.relabs.shippingagent.ui.problemSolution

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.FilterSuggest
import ru.relabs.shippingagent.databinding.FragmentProblemSolutionBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.utils.renderLoading

class ProblemSolutionFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_problem_solution)

    constructor(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        problemID: String,
    ) : super(R.layout.fragment_problem_solution) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "routeID" to tripID,
            "storeID" to storeID,
            "problemID" to problemID,
        )
    }

    private val viewModel: ProblemSolutionVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("routeID"),
            arguments?.getString("storeID"),
            arguments?.getString("problemID"),
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentProblemSolutionBinding.bind(view)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.type.adapter = ArrayAdapter(
            view.context,
            R.layout.item_suggest,
            R.id.name,
            (1..5).map {
                when (it) {
                    1 -> R.string.call_success
                    2 -> R.string.phone_changed
                    3 -> R.string.store_changed_existing
                    4 -> R.string.store_changed_new
                    else -> R.string.other
                }
            }
                .map { view.resources.getString(it) }
        ).also { it.setDropDownViewResource(R.layout.item_suggest) }
        bind.type.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.onType(position + 1)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                viewModel.onType(0)
            }
        }
        bind.store.setOnClickListener { viewModel.onStore() }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch {
                viewModel.solutionType
                    .combine(viewModel.selectedStore) { t, s -> t to s }
                    .collect { (t, s) -> updateType(bind, t, s) }
            }
            launch { viewModel.progress.collect { bind.save.renderLoading(it, R.string.save) } }
        }
    }

    private fun setTypeCall(binding: FragmentProblemSolutionBinding) {
        binding.store.isVisible = false
        binding.phone.isVisible = false
        binding.address.isVisible = false
        binding.comment.isVisible = false
        binding.name.isVisible = false
        binding.save.isEnabled = true
        binding.save.setOnClickListener { viewModel.onSolveCall() }
    }

    private fun setTypePhone(binding: FragmentProblemSolutionBinding) {
        binding.store.isVisible = false
        binding.phone.isVisible = true
        binding.phone.editText?.setText("")
        binding.address.isVisible = false
        binding.comment.isVisible = false
        binding.name.isVisible = false
        binding.save.isEnabled = true
        binding.save.setOnClickListener { viewModel.onSolvePhone(binding.phone.editText?.text?.toString().orEmpty()) }
    }

    private fun setTypeStoreExisting(binding: FragmentProblemSolutionBinding, store: FilterSuggest?) {
        binding.store.isVisible = true
        binding.store.text = store?.name ?: binding.store.resources.getString(R.string.select_store)
        binding.phone.isVisible = false
        binding.address.isVisible = false
        binding.comment.isVisible = false
        binding.name.isVisible = false
        binding.save.isEnabled = true
        binding.save.setOnClickListener { viewModel.onSolveStoreExisting() }
    }

    private fun setTypeStoreNew(binding: FragmentProblemSolutionBinding) {
        binding.store.isVisible = false
        binding.phone.isVisible = true
        binding.address.isVisible = true
        binding.name.isVisible = true
        binding.phone.editText?.setText("")
        binding.address.editText?.setText("")
        binding.name.editText?.setText("")
        binding.comment.isVisible = false
        binding.save.isEnabled = true
        binding.save.setOnClickListener {
            viewModel.onSolveStoreNew(
                binding.address.editText?.text?.toString().orEmpty(),
                binding.name.editText?.text?.toString().orEmpty(),
                binding.phone.editText?.text?.toString().orEmpty(),
            )
        }
    }

    private fun setTypeOther(binding: FragmentProblemSolutionBinding) {
        binding.store.isVisible = false
        binding.phone.isVisible = false
        binding.address.isVisible = false
        binding.comment.isVisible = true
        binding.comment.editText?.setText("")
        binding.name.isVisible = false
        binding.save.isEnabled = true
        binding.save.setOnClickListener { viewModel.onSolveOther(binding.comment.editText?.text?.toString().orEmpty()) }
    }

    private fun updateType(binding: FragmentProblemSolutionBinding, type: Int, store: FilterSuggest?) {
        if (binding.type.selectedItemPosition + 1 != type) {
            binding.type.setSelection(type - 1)
        }
        when (type) {
            1 -> setTypeCall(binding)
            2 -> setTypePhone(binding)
            3 -> setTypeStoreExisting(binding, store)
            4 -> setTypeStoreNew(binding)
            else -> setTypeOther(binding)
        }
    }
}