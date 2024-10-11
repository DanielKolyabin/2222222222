package ru.relabs.shippingagent.ui.problemReport

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.razir.progressbutton.bindProgressButton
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
import ru.relabs.shippingagent.databinding.FragmentReportProblemBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.utils.renderLoading

class ProblemReportFragment : Fragment {

    @Deprecated("", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_report_problem)

    constructor(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ) : super(R.layout.fragment_report_problem) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "routeID" to tripID,
            "storeID" to storeID,
        )
    }

    private val viewModel: ProblemReportVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("routeID"),
            arguments?.getString("storeID"),
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentReportProblemBinding.bind(view)
        bindProgressButton(bind.save)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.type.adapter = ArrayAdapter(
            view.context,
            R.layout.item_suggest,
            R.id.name,
            ProblemType
                .values()
                .map {
                    when (it) {
                        ProblemType.NotResponding -> R.string.not_responding
                        ProblemType.NotAvailable -> R.string.not_available
                        ProblemType.RefuseAccept -> R.string.refuse_accept
                        ProblemType.Other -> R.string.other
                    }
                }
                .map { view.resources.getString(it) }
        ).also { it.setDropDownViewResource(R.layout.item_suggest) }
        bind.type.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.onTypeSelected(ProblemType.values()[position])
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                viewModel.onTypeSelected(ProblemType.Other)
            }
        }
        bind.save.setOnClickListener { viewModel.onSave(bind.comment.editText?.text?.toString().orEmpty()) }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.type.collect { bind.comment.isVisible = it == ProblemType.Other } }
            launch { viewModel.progress.collect { bind.save.renderLoading(it, R.string.save) } }
        }
    }
}