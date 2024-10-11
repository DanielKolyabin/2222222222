package ru.relabs.shippingagent.ui.updatesList

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.text.HtmlCompat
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
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.network.ResponseChange
import ru.relabs.shippingagent.databinding.FragmentChangesBinding
import ru.relabs.shippingagent.databinding.ItemChangeBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.utils.replaceItems

class ChangesFragment : Fragment(R.layout.fragment_changes) {

    private val viewModel: ChangesVM by viewModel()
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentChangesBinding.bind(view)
        val adapter = ListDelegationAdapter(
            delegateItem()
        )
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        viewLifecycleOwner.lifecycleScope.launch {
            launch { viewModel.items.collect { adapter.replaceItems(it) } }
            launch { errorUI.processErrors(view, viewModel.error) }
        }
    }

    private fun delegateItem() = adapterDelegate<ResponseChange, ResponseChange>(R.layout.item_change) {
        val binding = ItemChangeBinding.bind(itemView)
        bind {
            binding.value.text = HtmlCompat.fromHtml(item.message, HtmlCompat.FROM_HTML_MODE_COMPACT)
            binding.flag.isVisible = item.isNew
            binding.value.setOnLongClickListener { v ->
                val intent = Intent()
                    .apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, binding.value.text.toString())
                        type = "text/plain"
                    }
                val shareIntent = Intent.createChooser(intent, null)
                binding.root.context.startActivity(shareIntent)
                true
            }
        }
    }
}
