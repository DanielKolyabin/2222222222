package ru.relabs.shippingagent.ui.storeInfo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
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
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.ContactInfo
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.StorePublication
import ru.relabs.shippingagent.databinding.FabStoreInfoBinding
import ru.relabs.shippingagent.databinding.FragmentStoreInfoBinding
import ru.relabs.shippingagent.databinding.ItemStoreHeaderBinding
import ru.relabs.shippingagent.databinding.ItemStorePubBinding
import ru.relabs.shippingagent.domain.StoreWithContacts
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.ui.view.StoreContactView
import ru.relabs.shippingagent.ui.view.StorePubView
import ru.relabs.shippingagent.utils.dip

class StoreInfoFragment : Fragment {

    private val viewModel: StoreInfoVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("routeID"),
            arguments?.getString("storeID"),
            arguments?.getString("date")?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }
        )
    }
    private val errorUI: ErrorUI by inject()

    @Deprecated("Don't use default constructor")
    constructor() : super(R.layout.fragment_store_info)

    constructor(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        date: LocalDate
    ) : super(R.layout.fragment_store_info) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "routeID" to tripID,
            "storeID" to storeID,
            "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentStoreInfoBinding.bind(view)
        val fabOptionsBind = FabStoreInfoBinding.inflate(LayoutInflater.from(view.context))
        bind.fabMain.isVisible = true
        bind.fabOptions.addView(fabOptionsBind.root)
        bind.fabMain.setOnClickListener { bind.fabOptions.isVisible = !bind.fabOptions.isVisible }
        fabOptionsBind.fabProblem.setOnClickListener {
            bind.fabOptions.isVisible = false
            viewModel.onProblems()
        }
        fabOptionsBind.fabMap.setOnClickListener {
            bind.fabOptions.isVisible = false
            viewModel.onShowOnMap()
        }
        val adapter = ListDelegationAdapter(
            delegatePub(
                onClick = { viewModel.onClickPublication(it.id) },
                onEdit = { viewModel.onEditPublication(it.id) }
            ),
            delegateHeader(),
            delegateContacts()
        )
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        viewLifecycleOwner.lifecycleScope.launch {
            launch {
                viewModel.store.collect { renderPublications(adapter, it?.first?.publicationList.orEmpty(), it) }
            }
            launch { errorUI.processErrors(view, viewModel.error) }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefresh()
    }

    private fun renderPublications(
        adapter: ListDelegationAdapter<List<ListElement>>,
        items: List<StorePublication>,
        store: StoreWithContacts?
    ) {
        val elements = store?.let { (s, c) ->
            listOf(ListElement.Header(s)) +
                    items.map { ListElement.Pub(s, it) } +
                    listOf(ListElement.Contacts(c?.contacts.orEmpty()))
        }.orEmpty()
        adapter.items = elements
        adapter.notifyDataSetChanged()
    }

    private sealed class ListElement {
        data class Header(val v: Store) : ListElement()
        data class Pub(val store: Store, val publication: StorePublication) : ListElement()
        data class Contacts(val v: List<ContactInfo>) : ListElement()
    }

    private fun delegatePub(onClick: (StorePublication) -> Unit, onEdit: (StorePublication) -> Unit) =
        adapterDelegate<ListElement.Pub, ListElement>(R.layout.item_store_pub) {
            val binding = ItemStorePubBinding.bind(itemView)
            itemView.setOnClickListener { onClick(item.publication) }
            bind {
                binding.edit.setOnClickListener { onEdit(item.publication) }
                StorePubView.bindPublication(binding, item.publication)
            }
        }

    private fun delegateHeader() =
        adapterDelegate<ListElement.Header, ListElement>(R.layout.item_store_header) {
            val binding = ItemStoreHeaderBinding.bind(itemView)
            bind {
                binding.ishAddress.text = HtmlCompat.fromHtml(item.v.address, HtmlCompat.FROM_HTML_MODE_COMPACT)
                binding.ishAddress.setTextColor(Colors.normalize(item.v.problemColor))
                binding.contact.setContact(item.v.receiverContact)
            }
        }

    private fun delegateContacts() =
        adapterDelegate<ListElement.Contacts, ListElement>(R.layout.item_store_contacts) {
            bind {
                (itemView as ViewGroup).let { itemView ->
                    itemView.removeAllViews()
                    item.v
                        .map { it to StoreContactView(itemView.context) }
                        .forEach { (e, v) ->
                            val params = ViewGroup.MarginLayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            )
                                .also { it.bottomMargin = v.dip(8) }
                            itemView.addView(v, params)
                            v.setContact(e)
                        }
                }
            }
        }
}
