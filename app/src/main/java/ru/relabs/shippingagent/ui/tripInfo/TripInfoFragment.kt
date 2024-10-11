package ru.relabs.shippingagent.ui.tripInfo

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.core.os.bundleOf
import androidx.core.text.HtmlCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import com.hannesdorfmann.adapterdelegates4.dsl.adapterDelegate
import com.stfalcon.imageviewer.StfalconImageViewer
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Store
import ru.relabs.shippingagent.data.database.Trip
import ru.relabs.shippingagent.databinding.FragmentRouteInfoBinding
import ru.relabs.shippingagent.databinding.ItemRouteStoreBinding
import ru.relabs.shippingagent.databinding.ItemRouteStorePublicationBinding
import ru.relabs.shippingagent.databinding.MenuItemBinding
import ru.relabs.shippingagent.domain.StoreWithContacts
import ru.relabs.shippingagent.ui.base.ErrorRender
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.utils.dip
import timber.log.Timber

class TripInfoFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_route_info)

    constructor(publicationID: PublicationID, tripID: TripID, date: LocalDate) : super(R.layout.fragment_route_info) {
        arguments = bundleOf(
            "tripID" to tripID,
            "publicationID" to publicationID,
            "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }

    private val viewModel: TripInfoVM by viewModel {
        parametersOf(
            arguments?.getString("tripID"),
            arguments?.getString("publicationID"),
            arguments?.getString("date")?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }
        )
    }
    private val errorRender: ErrorRender by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentRouteInfoBinding.bind(view)
        val adapter = ListDelegationAdapter(
            delegateStore(
                { viewModel.onStoreSelected(it) },
                { viewModel.onPhotos(it) },
                { viewModel.onNavigateSource(it) },
                { viewModel.onNavigatePrevious(it) },
                { viewModel.onNavigateEdit(it) }
            )
        )
        bind.recycler.adapter = adapter
        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }

        viewLifecycleOwner.lifecycleScope.launch {
            launch { viewModel.error.collect { errorRender.show(view, it) } }
            launch { viewModel.stores.collect { updateItems(adapter, it) } }
            launch { viewModel.trip.collect { updateRoute(bind, it) } }
            launch { viewModel.viewer.collect { displayPhotos(bind, it) } }
            launch { viewModel.progress.collect { bind.progress.isVisible = it } }
        }
    }

    private fun updateRoute(bind: FragmentRouteInfoBinding, trip: Trip?) {
        bind.toolbar.title = trip?.name ?: bind.root.resources.getString(R.string.route_info)
    }

    private fun updateItems(adapter: ListDelegationAdapter<List<StoreElement>>, items: List<StoreWithContacts>) {
        adapter.items = items.map { StoreElement.Item(it) }
        adapter.notifyDataSetChanged()
    }

    private fun displayPhotos(bind: FragmentRouteInfoBinding, photos: List<String>) {
        StfalconImageViewer
            .Builder(bind.root.context, photos) { view, image ->
                view.load(image) {
                    error(R.drawable.ic_white_broken_image_24)
                    placeholder(R.drawable.ic_baseline_image_24)
                }
            }
            .build()
            .show()
    }

    private fun delegateStore(
        onClick: (Store) -> Unit,
        onPhotos: (Store) -> Unit,
        onNavigateSource: (Store) -> Unit,
        onNavigatePrevious: (Store) -> Unit,
        onNavigateEdit: (Store) -> Unit
    ) = adapterDelegate<StoreElement.Item, StoreElement>(R.layout.item_route_store) {
        val binding = ItemRouteStoreBinding.bind(itemView)
        val popupBind = MenuItemBinding.inflate(LayoutInflater.from(itemView.context))
        val popup = PopupWindow(popupBind.root, itemView.dip(208), itemView.dip(104))
            .apply { isFocusable = true }
        bind {
            val (store, contacts) = item.v
            itemView.setOnClickListener { onClick(store) }
            popupBind.photos.setOnClickListener {
                onPhotos(store)
                popup.dismiss()
            }
            popupBind.navigateSource.setOnClickListener {
                onNavigateSource(store)
                popup.dismiss()
            }
            popupBind.navigatePrevious.setOnClickListener {
                onNavigatePrevious(store)
                popup.dismiss()
            }
            popupBind.edit.setOnClickListener {
                onNavigateEdit(store)
                popup.dismiss()
            }
            popupBind.photos.isVisible = store.photos.isNotEmpty()
            popup.height = listOf(
                popupBind.navigateSource,
                popupBind.navigatePrevious,
                popupBind.photos,
                popupBind.edit
            )
                .filter { it.isVisible }
                .count() * itemView.dip(48) + itemView.dip(8) + itemView.dip(20)

            binding.address.text = HtmlCompat.fromHtml(store.address, HtmlCompat.FROM_HTML_MODE_COMPACT)
            binding.loadTime.text = store.loadTime
            binding.unloadTime.text = store.unloadTime

            binding.address.setTextColor(Colors.normalize(store.problemColor))
            binding.loadTimeLb.setTextColor(Colors.normalize(store.loadTimeColor ?: Colors.textPrimary()))
            binding.unloadTimeLb.setTextColor(Colors.normalize(store.unloadTimeColor ?: Colors.textPrimary()))
            binding.loadTime.setTextColor(Colors.normalize(store.loadTimeColor ?: Colors.textPrimary()))
            binding.unloadTime.setTextColor(Colors.normalize(store.unloadTimeColor ?: Colors.textPrimary()))

            binding.contact.setContact(store.receiverContact)
            binding.more.setOnClickListener { popup.showAsDropDown(binding.more, 0, 0) }
            binding.publications.removeAllViews()
            store.publicationList
                .map {
                    it to ItemRouteStorePublicationBinding.inflate(
                        LayoutInflater.from(itemView.context),
                        null,
                        false
                    )
                }
                .forEach { (p, v) ->
                    binding.publications.addView(
                        v.root,
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        )
                    )
                    v.pubName.text = HtmlCompat.fromHtml(p.name, HtmlCompat.FROM_HTML_MODE_COMPACT)
                    v.total.text = p.editionCount.toString()
                    v.leftover.text = p.leftoverCount.toString()
                    v.packs.text = p.packCount.toString()

                    v.packs.setTextColor(Colors.normalize(p.editionCountColor ?: Colors.textPrimary()))
                    v.total.setTextColor(Colors.normalize(p.editionCountColor ?: Colors.textPrimary()))
                    v.leftover.setTextColor(Colors.normalize(p.editionCountColor ?: Colors.textPrimary()))
                }
        }
    }

    sealed class StoreElement {
        data class Item(val v: StoreWithContacts) : StoreElement()
    }
}
