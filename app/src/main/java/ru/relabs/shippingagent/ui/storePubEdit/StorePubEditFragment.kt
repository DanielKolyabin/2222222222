package ru.relabs.shippingagent.ui.storePubEdit

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalTime
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.StorePublication
import ru.relabs.shippingagent.databinding.FragmentStorePubEditBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.utils.renderLoading

class StorePubEditFragment : Fragment {

    @Deprecated("Don't use", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_store_pub_edit)
    constructor(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        storePubID: StorePubID
    ) : super(R.layout.fragment_store_pub_edit) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "routeID" to tripID,
            "storeID" to storeID,
            "storePubID" to storePubID,
        )
    }

    private val viewModel: StorePubEditVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("routeID"),
            arguments?.getString("storeID"),
            arguments?.getInt("storePubID"),
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentStorePubEditBinding.bind(view)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.packs.editText?.addTextChangedListener { viewModel.onPacksChanged(it?.toString().orEmpty()) }
        bind.leftover.editText?.addTextChangedListener { viewModel.onLeftoverChanged(it?.toString().orEmpty()) }
        bind.auto.editText?.addTextChangedListener { viewModel.onAutoChanged(it?.toString().orEmpty()) }
        bind.timePlan.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(LocalTime.now().hour)
                .setMinute(LocalTime.now().minute)
                .build()
            picker.addOnPositiveButtonClickListener {
                viewModel.onPlanTimeChanged(
                    LocalTime.of(picker.hour, picker.minute).format(DateTimeFormatter.ofPattern("HH:mm"))
                )
            }
            picker.show(childFragmentManager, null)
        }
        bind.timeActual.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(LocalTime.now().hour)
                .setMinute(LocalTime.now().minute)
                .build()
            picker.addOnPositiveButtonClickListener {
                viewModel.onActualTimeChanged(
                    LocalTime.of(picker.hour, picker.minute).format(DateTimeFormatter.ofPattern("HH:mm"))
                )
            }
            picker.show(childFragmentManager, null)
        }
        bind.timeActualClr.setOnClickListener { viewModel.onTimeActualClear() }
        bind.timePlanClr.setOnClickListener { viewModel.onTimePlanClear() }
        bind.save.setOnClickListener { viewModel.onSave() }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.publication.collect { renderPublication(bind, it) } }
            launch { viewModel.progress.collect { bind.save.renderLoading(it, R.string.save) } }
            launch {
                viewModel.timePlan.collect {
                    renderTime(bind.timePlan, it)
                    bind.timePlanClr.isVisible = it.isNotBlank()
                }
            }
            launch {
                viewModel.timeActual.collect {
                    renderTime(bind.timeActual, it)
                    bind.timeActualClr.isVisible = it.isNotBlank()
                }
            }
        }
    }

    private fun renderPublication(bind: FragmentStorePubEditBinding, publication: StorePublication?) {
        bind.packs.editText?.setText(publication?.packCount?.toString().orEmpty())
        bind.leftover.editText?.setText(publication?.leftoverCount?.toString().orEmpty())
        bind.auto.editText?.setText(publication?.carNumber.orEmpty())
    }

    private fun renderTime(view: TextView, time: String) {
        view.text = time.takeIf { it.isNotBlank() } ?: view.resources.getString(R.string.choose_time)
        view.setTextColor(if (time.isNotBlank()) Colors.textPrimary() else Colors.textHint())
    }
}
