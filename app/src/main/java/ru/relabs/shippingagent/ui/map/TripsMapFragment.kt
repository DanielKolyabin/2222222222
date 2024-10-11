package ru.relabs.shippingagent.ui.map

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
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
import ru.relabs.shippingagent.data.TripPoint
import ru.relabs.shippingagent.databinding.FragmentMapBinding
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.design.Colors
import ru.relabs.shippingagent.utils.dip

class TripsMapFragment : Fragment {

    @Deprecated("Don't use default constructor", level = DeprecationLevel.ERROR)
    constructor() : super(R.layout.fragment_map)

    constructor(publicationID: PublicationID, date: LocalDate, routes: List<TripID>) : super(R.layout.fragment_map) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE),
            "routes" to routes.toTypedArray(),
            "storeID" to null
        )
    }

    constructor(publicationID: PublicationID, date: LocalDate, storeID: StoreID) : super(R.layout.fragment_map) {
        arguments = bundleOf(
            "publicationID" to publicationID,
            "date" to date.format(DateTimeFormatter.ISO_LOCAL_DATE),
            "routes" to emptyArray<TripID>(),
            "storeID" to storeID
        )
    }

    private val viewModel: TripsMapVM by viewModel {
        parametersOf(
            arguments?.getString("publicationID"),
            arguments?.getString("date")?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) },
            arguments?.getStringArray("routes")?.asList(),
            arguments?.getString("storeID")
        )
    }
    private val errorUI: ErrorUI by inject()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bind = FragmentMapBinding.bind(view)
        bind.toolbar.setNavigationOnClickListener { viewModel.onBack() }
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync { map ->
            val shownMarkers = mutableListOf<Marker>()
            val shownLines = mutableListOf<Polyline>()
            val iwAdapter = object : GoogleMap.InfoWindowAdapter {
                override fun getInfoWindow(p0: Marker): View? {
                    return null
                }

                override fun getInfoContents(marker: Marker): View {
                    return TextView(view.context).apply {
                        text = marker.title
                        textSize = 14f
                        setTextColor(Colors.textPrimary())
                        layoutParams = ViewGroup.LayoutParams(
                            dip(240),
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                }

            }
            map.setInfoWindowAdapter(iwAdapter)
            viewLifecycleOwner.lifecycleScope.launch {
                launch {
                    viewModel
                        .points
                        .combine(viewModel.icons) { ts, ics -> ts to ics }
                        .collect { (ts, ics) -> renderPoints(map, shownMarkers, shownLines, ts, ics) }
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            launch { errorUI.processErrors(view, viewModel.error) }
        }
    }

    private fun renderPoints(
        map: GoogleMap,
        shownMarkers: MutableList<Marker>,
        shownLines: MutableList<Polyline>,
        points: List<TripPoint>,
        icons: List<Pair<Int, Bitmap>>
    ) {
        shownMarkers.forEach { it.remove() }
        shownMarkers.clear()
        shownLines.forEach { it.remove() }
        shownLines.clear()
        points
            .groupBy { r -> r.route_id }
            .mapValues { (i, ps) ->
                val color = ps.firstOrNull()?.color?.let { Color.parseColor(it) }
                ps.mapNotNull { r -> r.latLng()?.let { r.sort to it } }
                    .takeIf { it.count() > 1 }
                    ?.let { points ->
                        PolylineOptions()
                            .addAll(points.sortedBy { it.first }.map { it.second })
                            .color(color ?: Color.GREEN).visible(true)
                    }
            }
            .forEach { (_, mo) -> mo?.let { o -> shownLines.add(map.addPolyline(o)) } }
        points
            .mapNotNull { point -> point.latLng()?.let { point to it } }
            .map { (point, loc) -> point to createMarker(point, loc, icons) }
            .forEach { (_, m) -> shownMarkers.add(map.addMarker(m)) }
        points
            .mapNotNull { it.latLng() }
            .takeIf { it.count() > 0 }
            ?.let { xs -> LatLngBounds.builder().also { b -> xs.forEach { b.include(it) } }.build() }
            ?.let { map.moveCamera(CameraUpdateFactory.newLatLngBounds(it, 100)) }
    }

    private fun createMarker(point: TripPoint, position: LatLng, icons: List<Pair<Int, Bitmap>>): MarkerOptions {
        return MarkerOptions().apply {
            position(position)
            title(point.label ?: "Unknown")
            icons
                .firstOrNull { (id, _) -> id == point.id }
                ?.let { (_, b) -> icon(BitmapDescriptorFactory.fromBitmap(b)) }
        }
    }

    private fun TripPoint.latLng(): LatLng? = when {
        lat != null && long != null -> LatLng(lat, long)
        else -> null
    }
}