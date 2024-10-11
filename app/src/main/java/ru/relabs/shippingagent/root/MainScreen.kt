package ru.relabs.shippingagent.root

import com.github.terrakok.cicerone.androidx.FragmentScreen
import org.threeten.bp.LocalDate
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.ui.auth.AuthFragment
import ru.relabs.shippingagent.ui.map.TripsMapFragment
import ru.relabs.shippingagent.ui.problemList.ProblemListFragment
import ru.relabs.shippingagent.ui.problemReport.ProblemReportFragment
import ru.relabs.shippingagent.ui.problemSolution.ProblemSolutionFragment
import ru.relabs.shippingagent.ui.publicationList.PublicationHostFragment
import ru.relabs.shippingagent.ui.routeSelect.TripSelectFragment
import ru.relabs.shippingagent.ui.storeInfo.StoreInfoFragment
import ru.relabs.shippingagent.ui.storePubEdit.StorePubEditFragment
import ru.relabs.shippingagent.ui.tripFilter.FilterSuggestFragment
import ru.relabs.shippingagent.ui.tripFilter.TripFilterFragment
import ru.relabs.shippingagent.ui.tripInfo.TripInfoFragment
import ru.relabs.shippingagent.ui.tripList.TripProblemsFragment
import ru.relabs.shippingagent.ui.tripList.TripsHostFragment
import ru.relabs.shippingagent.ui.updatesList.ChangesFragment
import ru.relabs.shippingagent.ui.versionUpdate.VersionUpdateFragment

object MainScreen {

    fun auth() = FragmentScreen { AuthFragment() }
    fun publicationList() = FragmentScreen { PublicationHostFragment() }

    fun routeList(filter: TripListFilter, date: LocalDate) = FragmentScreen { TripsHostFragment(filter, date) }

    fun tripInfo(publicationID: PublicationID, tripID: TripID, date: LocalDate) =
        FragmentScreen { TripInfoFragment(publicationID, tripID, date) }

    fun storeInfo(publicationID: PublicationID, tripID: TripID, storeID: StoreID, date: LocalDate) =
        FragmentScreen { StoreInfoFragment(publicationID, tripID, storeID, date) }

    fun storePubEdit(publicationID: PublicationID, tripID: TripID, storeID: StoreID, storePubID: StorePubID) =
        FragmentScreen { StorePubEditFragment(publicationID, tripID, storeID, storePubID) }

    fun mapRoutes(publicationID: PublicationID, date: LocalDate, routes: List<TripID>) =
        FragmentScreen { TripsMapFragment(publicationID, date, routes) }

    fun mapStore(publicationID: PublicationID, date: LocalDate, storeID: StoreID) =
        FragmentScreen { TripsMapFragment(publicationID, date, storeID) }

    fun publicationProblems() = FragmentScreen { TripProblemsFragment() }
    fun publicationChanges() = FragmentScreen { ChangesFragment() }

    fun routeFilter(key: String, value: TripListFilter) = FragmentScreen { TripFilterFragment(key, value) }
    fun routeFilterSuggest(
        key: String,
        publicationID: PublicationID,
        type: String,
        multiselect: Boolean,
        selected: List<String>
    ) = FragmentScreen { FilterSuggestFragment(key, publicationID, type, multiselect, selected) }

    fun selectTrips(key: String, filter: TripListFilter, date: LocalDate) =
        FragmentScreen { TripSelectFragment(key, filter, date) }

    fun problemsList(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ) = FragmentScreen { ProblemListFragment(publicationID, tripID, storeID) }

    fun problemsReport(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID
    ) = FragmentScreen { ProblemReportFragment(publicationID, tripID, storeID) }

    fun problemSolution(
        publicationID: PublicationID,
        tripID: TripID,
        storeID: StoreID,
        problemID: String,
    ) = FragmentScreen { ProblemSolutionFragment(publicationID, tripID, storeID, problemID) }

    fun update(version: Int, url: String, force: Boolean) =
        FragmentScreen { VersionUpdateFragment(version, url, force) }
}