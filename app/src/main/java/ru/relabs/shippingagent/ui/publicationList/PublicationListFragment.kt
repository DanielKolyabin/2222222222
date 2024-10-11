package ru.relabs.shippingagent.ui.publicationList

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.github.dhaval2404.imagepicker.ImagePicker
import com.hannesdorfmann.adapterdelegates4.ListDelegationAdapter
import com.hannesdorfmann.adapterdelegates4.dsl.adapterDelegate
import com.stfalcon.imageviewer.StfalconImageViewer
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PhotoOwner
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.databinding.FragmentPublicationListBinding
import ru.relabs.shippingagent.databinding.ItemPublicationBinding
import ru.relabs.shippingagent.databinding.ViewPublicationListPhotoOverlayBinding
import ru.relabs.shippingagent.ui.base.CoilCropTransformation
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors

class PublicationListFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_publication_list)

    constructor(date: LocalDate, query: String?) : super(R.layout.fragment_publication_list) {
        arguments = bundleOf("date" to date.toEpochDay(), "query" to query)
    }

    private var takePhotoLauncher: ActivityResultLauncher<Intent>? = null
    private var requestPermissionLauncher: ActivityResultLauncher<String>? = null
    private val viewModel: PublicationListViewModel by viewModel {
        val date = arguments?.getLong("date")?.let { LocalDate.ofEpochDay(it) }
        val query = arguments?.getString("query")
        parametersOf(date, query)
    }
    private val errorUI: ErrorUI by inject()
    private var publicationID: PublicationID? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentPublicationListBinding.bind(view)
        val adapter = ListDelegationAdapter(
            delegatePubItem { viewModel.onPubSelected(it) }
        )
        viewLifecycleOwner.lifecycleScope.launch {
            launch { viewModel.publications.collect { renderItems(adapter, it) } }
            launch { errorUI.processErrors(view, viewModel.error) }
            launch { viewModel.date.collect { bind.date.text = it.format(DateTimeFormatter.ISO_LOCAL_DATE) } }
        }

        bind.recycler.layoutManager = LinearLayoutManager(view.context, LinearLayoutManager.VERTICAL, false)
        bind.recycler.adapter = adapter
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        takePhotoLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { galleryUri ->
                    publicationID?.let { viewModel.onImageTaken(it, galleryUri) }
                    publicationID = null
                }
            }
        }
        requestPermissionLauncher = registerForActivityResult(RequestPermission()) {
        }
    }

    override fun onDetach() {
        super.onDetach()
        takePhotoLauncher?.unregister()
        requestPermissionLauncher?.unregister()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onRefresh()
    }

    private fun renderItems(adapter: ListDelegationAdapter<List<PubElement>>, items: List<Publication>) {
        adapter.items = items.map { PubElement.Item(it) }
        adapter.notifyDataSetChanged()
    }

    fun setSearchQuery(query: String) {
        viewModel.onQuery(query)
    }

    sealed class PubElement {
        data class Item(val v: Publication) : PubElement()
    }

    private fun delegatePubItem(
        onClick: (Publication) -> Unit,
    ) = adapterDelegate<PubElement.Item, PubElement>(R.layout.item_publication) {
        val binding = ItemPublicationBinding.bind(itemView)
        itemView.setOnClickListener { onClick(item.v) }
        bind {
            binding.name.text = item.v.name
            binding.name.setTextColor(Colors.normalize(item.v.color))
            binding.photo.isVisible = item.v.photoUrl != null || item.v.canPublishPhoto
            binding.photo.load(item.v.photoUrl) {
                fallback(R.mipmap.ic_camera)
                error(R.mipmap.ic_camera)
                transformations(CoilCropTransformation())
            }
            when (item.v.photoOwner) {
                PhotoOwner.CurrentUser -> {
                    with(binding.frame) {
                        visibility = View.VISIBLE
                        isActivated = true
                    }
                }

                PhotoOwner.AnotherUser -> {
                    with(binding.frame) {
                        visibility = View.VISIBLE
                        isActivated = false
                    }
                }

                PhotoOwner.None -> binding.frame.visibility = View.INVISIBLE
            }
            var lastClickMs: Long = 0
            binding.photo.setOnClickListener {
                if (System.currentTimeMillis() - lastClickMs < 200) {
                    when {
                        item.v.photoUrl != null -> startShowPhoto(item.v)
                        item.v.canPublishPhoto -> startTakePhoto(item.v)
                    }
                }
                lastClickMs = System.currentTimeMillis()
            }
        }
    }

    private fun startShowPhoto(publication: Publication) {
        context?.let { ctx ->
            val binding = ViewPublicationListPhotoOverlayBinding.inflate(LayoutInflater.from(ctx))
            binding.change.isVisible = publication.canPublishPhoto
            val viewer = StfalconImageViewer
                .Builder(ctx, listOf(publication.photoUrl)) { view, image ->
                    view.load(image) {
                        error(R.drawable.ic_white_broken_image_24)
                        placeholder(R.drawable.ic_baseline_image_24)
                    }
                }
                .apply { if (publication.canPublishPhoto) withOverlayView(binding.root) }
                .allowZooming(true)
                .build()
            binding.change.setOnClickListener {
                viewer.close()
                startTakePhoto(publication)
            }
            viewer.show()
        }
    }

    private fun startTakePhoto(publication: Publication) {
        takePhotoLauncher?.let { launcher ->
            activity?.let { activity ->
                publicationID = publication.id
                ImagePicker.with(activity)
                    .crop()
                    .cameraOnly()
                    .maxResultSize(1080, 1080)
                    .createIntent { intent -> launcher.launch(intent) }
//                ImagePicker
//                    .with(activity)
//                    .crop()
//                    .cropFreeStyle()
//                    .cameraOnly()
//                    .setOutputFormat(Bitmap.CompressFormat.JPEG)
//                    .maxResultSize(1080, 1080, true)
//                    .createIntent()
//                    .let { intent -> launcher.launch(intent) }
            }
        }
    }

}
