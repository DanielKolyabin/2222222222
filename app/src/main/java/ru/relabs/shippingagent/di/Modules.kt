@file:Suppress("RemoveExplicitTypeArguments")

package ru.relabs.shippingagent.di

import android.app.Application
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.RoomDatabase
import com.github.terrakok.cicerone.Cicerone
import com.github.terrakok.cicerone.NavigatorHolder
import com.github.terrakok.cicerone.Router
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalTime
import retrofit2.Retrofit
import ru.relabs.shippingagent.BuildConfig
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.StorePubID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.NoContentSolveInterceptor
import ru.relabs.shippingagent.data.network.TimeSyncInterceptor
import ru.relabs.shippingagent.domain.TripListFilter
import ru.relabs.shippingagent.domain.usecase.AuthManager
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.domain.usecase.ChangesUC
import ru.relabs.shippingagent.domain.usecase.FilterUC
import ru.relabs.shippingagent.domain.usecase.LocalPhotosUC
import ru.relabs.shippingagent.domain.usecase.MapUC
import ru.relabs.shippingagent.domain.usecase.NavigatorUC
import ru.relabs.shippingagent.domain.usecase.PermissionsUC
import ru.relabs.shippingagent.domain.usecase.ProblemsUC
import ru.relabs.shippingagent.domain.usecase.PublicationInfoUC
import ru.relabs.shippingagent.domain.usecase.PublicationSearchUC
import ru.relabs.shippingagent.domain.usecase.ReportUC
import ru.relabs.shippingagent.domain.usecase.StoreUC
import ru.relabs.shippingagent.domain.usecase.TripInfoUC
import ru.relabs.shippingagent.domain.usecase.TripProblemsUC
import ru.relabs.shippingagent.domain.usecase.UploadPhotoUseCase
import ru.relabs.shippingagent.root.MainRouter
import ru.relabs.shippingagent.service.LoginWatcher
import ru.relabs.shippingagent.ui.auth.AuthVM
import ru.relabs.shippingagent.ui.base.ErrorRender
import ru.relabs.shippingagent.ui.base.ErrorRenderToast
import ru.relabs.shippingagent.ui.base.ErrorUI
import ru.relabs.shippingagent.ui.host.HostVM
import ru.relabs.shippingagent.ui.map.TripsMapVM
import ru.relabs.shippingagent.ui.problemList.ProblemListVM
import ru.relabs.shippingagent.ui.problemReport.ProblemReportVM
import ru.relabs.shippingagent.ui.problemSolution.ProblemSolutionVM
import ru.relabs.shippingagent.ui.publicationList.PublicationHostVM
import ru.relabs.shippingagent.ui.publicationList.PublicationListViewModel
import ru.relabs.shippingagent.ui.routeSelect.TripSelectVM
import ru.relabs.shippingagent.ui.storeInfo.StoreInfoVM
import ru.relabs.shippingagent.ui.storePubEdit.StorePubEditVM
import ru.relabs.shippingagent.ui.tripFilter.FilterSuggestVM
import ru.relabs.shippingagent.ui.tripFilter.TripFilterVM
import ru.relabs.shippingagent.ui.tripInfo.TripInfoVM
import ru.relabs.shippingagent.ui.tripList.TripListVM
import ru.relabs.shippingagent.ui.tripList.TripProblemsVM
import ru.relabs.shippingagent.ui.tripList.TripsHostVM
import ru.relabs.shippingagent.ui.updatesList.ChangesVM
import ru.relabs.shippingagent.ui.versionUpdate.VersionUpdateVM
import java.util.concurrent.TimeUnit


val Context.dataStore by preferencesDataStore(name = "settings")

object Modules {

    val data = module {

        single<DownloadManager> { androidContext().getSystemService<DownloadManager>()!! }
        single { androidContext().contentResolver }
        single {
            Room
                .databaseBuilder(androidApplication(), Database::class.java, "store.sql")
                .fallbackToDestructiveMigration()
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .build()
        }
        single { get<Database>().storeDao }
        single {
            OkHttpClient
                .Builder()
                .addNetworkInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                })
                .addNetworkInterceptor(TimeSyncInterceptor())
                .addNetworkInterceptor(NoContentSolveInterceptor())
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
        }
        single {
            @Suppress("EXPERIMENTAL_API_USAGE")
            Retrofit
                .Builder()
                .baseUrl(BuildConfig.BASE_URL)
                .client(get())
                .addConverterFactory(
                    Json {
                        ignoreUnknownKeys = true
                    }.asConverterFactory("application/json".toMediaType())
                )
                .build()
        }
        single<ApiClient> { get<Retrofit>().create(ApiClient::class.java) }
        single<AuthManager> { AuthManager() }
        single<DataStore<Preferences>> { androidApplication().dataStore }
        single<FusedLocationProviderClient> {
            LocationServices.getFusedLocationProviderClient(androidContext())
        }

    }

    val useCases = module {
        factory { PublicationSearchUC(api = get(), authManager = get(), db = get()) }
        factory { PublicationInfoUC() }
        factory { AuthUC(api = get(), db = get(), store = get()) }
        factory { TripInfoUC(api = get(), authManager = get(), db = get()) }
        factory { StoreUC(api = get(), authManager = get(), db = get()) }
        factory { MapUC(api = get(), db = get(), authManager = get()) }
        factory { FilterUC(api = get(), db = get(), authManager = get()) }
        factory { ReportUC() }
        factory { ChangesUC(api = get(), authManager = get()) }
        factory { ProblemsUC(api = get(), db = get(), authManager = get()) }
        factory { TripProblemsUC(api = get(), authManager = get()) }
        factory { NavigatorUC(context = androidContext(), api = get(), authManager = get()) }
        factory { UploadPhotoUseCase(ctx = androidContext()) }
        factory { LocalPhotosUC(db = get()) }
    }

    class App : Application() {
        companion object {

            const val NOTIFICATION_CHANNEL_ID = "YOUR_NOTIFICATION_CHANNEL_ID"
        }

        override fun onCreate() {
            super.onCreate()
            createNotificationChannel()
        }

        private fun createNotificationChannel() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val serviceChannel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Test Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                val notificationManager = getSystemService(NotificationManager::class.java)
                notificationManager.createNotificationChannel(serviceChannel)
            }
        }
    }


    val viewModels = module {
        viewModel { HostVM(authUC = get(), localPhotosUC = get(), router = get()) }
        viewModel { AuthVM(authUC = get()) }
        viewModel { (date: LocalDate, query: String?) ->
            PublicationListViewModel(
                date = date,
                query = query.orEmpty(),
                searchUC = get(),
                infoUC = get(),
                uploadPhotoUseCase = get()
            )
        }
        viewModel { (filter: TripListFilter, date: LocalDate) ->
            TripListVM(
                filter = filter,
                date = date,
                tripUC = get()
            )
        }
        viewModel { (tripID: TripID, publicationID: PublicationID, date: LocalDate) ->
            TripInfoVM(
                tripID = tripID,
                publicationID = publicationID,
                date = date,
                tripUC = get(),
                storeUC = get()
            )
        }
        viewModel { (publicationID: String, routeID: String, storeID: StoreID, date: LocalDate) ->
            StoreInfoVM(
                publicationID = publicationID,
                tripID = routeID,
                storeID = storeID,
                date = date
            )
        }
        viewModel { PublicationHostVM(authUC = get()) }
        viewModel { (filter: TripListFilter, date: LocalDate, permissionsUC: PermissionsUC, askTime: suspend () -> LocalTime) ->
            TripsHostVM(
                filter = filter,
                infoUC = get(),
                reportUC = get(),
                tripUC = get(),
                date = date,
                permissionsUC = permissionsUC,
                askTime = askTime,
                locationClient = get(),
                storeDao = get(),
                context = get<Context>()
            )
        }
        viewModel { (publicationID: String, routeID: String, storeID: StoreID, storePubID: StorePubID) ->
            StorePubEditVM(
                publicationID = publicationID,
                tripID = routeID,
                storeID = storeID,
                storePubID = storePubID,
                storeUC = get()
            )
        }
        viewModel { (publicationID: String, date: LocalDate, routes: List<TripID>, storeID: StoreID?) ->
            TripsMapVM(
                publicationID = publicationID,
                date = date,
                selected = routes,
                storeID = storeID
            )
        }
        viewModel { (key: String, filter: TripListFilter) ->
            TripFilterVM(
                key = key,
                filter = filter,
                router = get(),
                filterUC = get()
            )
        }
        viewModel { (key: String, publicationID: String, type: String, multiselect: Boolean, selected: List<String>) ->
            FilterSuggestVM(
                key = key,
                publicationID = publicationID,
                type = type,
                multiselect = multiselect,
                filterUC = get(),
                selected = selected
            )
        }
        viewModel { (key: String, filter: TripListFilter, date: LocalDate) ->
            TripSelectVM(
                key = key,
                filter = filter,
                tripUC = get(),
                date = date
            )
        }
        viewModel { ChangesVM(changesUC = get()) }
        viewModel { (publicationID: String, routeID: String, storeID: StoreID) ->
            ProblemListVM(
                publicationID = publicationID,
                tripID = routeID,
                storeID = storeID,
                problemUC = get()
            )
        }
        viewModel { (publicationID: String, routeID: String, storeID: StoreID) ->
            ProblemReportVM(
                publicationID = publicationID,
                tripID = routeID,
                storeID = storeID,
                problemsUC = get()
            )
        }
        viewModel { (publicationID: String, routeID: String, storeID: StoreID, problemID: String) ->
            ProblemSolutionVM(
                publicationID = publicationID,
                tripID = routeID,
                storeID = storeID,
                problemID = problemID,
                problemsUC = get(),
            )
        }
        viewModel { TripProblemsVM(tripsUC = get()) }
        viewModel { (version: Int, url: String, force: Boolean) ->
            VersionUpdateVM(
                version,
                url,
                force
            )
        }

    }


    val routers = module {
        single<Cicerone<Router>> { Cicerone.create() }
        single<Router> { get<Cicerone<Router>>().router }
        single<NavigatorHolder> { get<Cicerone<Router>>().getNavigatorHolder() }
        single<MainRouter> { MainRouter(get()).apply { start() } }
    }

    val support = module {
        single<ErrorRender> { ErrorRenderToast() }
        single<ErrorUI> { ErrorRenderToast() }
    }

    val services = module {
        single { LoginWatcher(get(), get()) }
    }
}
