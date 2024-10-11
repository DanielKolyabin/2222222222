package ru.relabs.shippingagent.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Parcelable
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.bundleOf
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import org.koin.android.ext.android.inject
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.StoreID
import ru.relabs.shippingagent.data.TripID
import ru.relabs.shippingagent.domain.usecase.AuthUC
import ru.relabs.shippingagent.ui.host.HostActivity
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.Left
import ru.relabs.shippingagent.utils.Right
import ru.relabs.shippingagent.utils.fmap
import timber.log.Timber
import kotlin.random.Random

class NotificationsService : FirebaseMessagingService() {

    private val authUC: AuthUC by inject()

    private val supervisor = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + supervisor)

    private val channelID = "notifications_1"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        mapMessageEvent(message)
            .also {
                if (it is Left) {
                    Timber.e(it.v)
                    Firebase.crashlytics.recordException(it.v)
                }
            }
            .let { (it as? Right)?.v }
            ?.let { event ->
                val intent = Intent(this, HostActivity::class.java)
                    .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }
                    .apply {
                        when (event) {
                            NotificationEvent.Generic -> putExtras(bundleOf("route_type" to "generic"))
                            is NotificationEvent.StoreCountInconsistent -> putExtras(
                                bundleOf(
                                    "route_type" to "store",
                                    "data" to event.storeData
                                )
                            )

                            is NotificationEvent.StoreProblemNew -> putExtras(
                                bundleOf(
                                    "route_type" to "store",
                                    "data" to event.storeData
                                )
                            )

                            is NotificationEvent.StoreProblemSolved -> putExtras(
                                bundleOf(
                                    "route_type" to "store",
                                    "data" to event.storeData
                                )
                            )
                        }
                        Timber.d("Received $event")
                    }
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                    PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                else
                    PendingIntent.FLAG_ONE_SHOT
                val pending = PendingIntent.getActivity(this, Random.nextInt(), intent, flags)
                NotificationCompat
                    .Builder(this, channelID)
                    .setContentTitle(event.getTitle(resources))
                    .setContentText(event.getText(resources))
                    .setContentIntent(pending)
                    .setSound(Uri.parse("android.resource://${packageName}/${R.raw.push}"))
                    .setVibrate(longArrayOf(1000, 1000, 1000, 1000, 1000))
                    .setAutoCancel(true)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .let { NotificationManagerCompat.from(this).notify(event.messageID(), it.build()) }
            }
    }

    private fun createNotificationChannel() {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.channel_name)
            val descriptionText = getString(R.string.channel_description)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(channelID, name, importance).apply {
                description = descriptionText
                setSound(
                    Uri.parse("android.resource://${packageName}/${R.raw.push}"),
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(1000, 1000, 1000, 1000, 1000)
            }
            // Register the channel with the system
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.deleteNotificationChannel("notifications")
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onNewToken(token: String) {
        Timber.d("New token generated: $token")
        scope.launch { authUC.registerNotificationTokenUpdate(token) }
    }

    private fun mapMessageEvent(input: RemoteMessage): EitherE<NotificationEvent> = when (input.data["type"]) {
        "store_problem" -> mapStoreData(input.data).fmap { NotificationEvent.StoreProblemNew(it) }
        "store_problem_resolved" -> mapStoreData(input.data).fmap { NotificationEvent.StoreProblemSolved(it) }
        "store_problem_printing" -> mapStoreData(input.data).fmap { NotificationEvent.StoreCountInconsistent(it) }
        else -> Right(NotificationEvent.Generic)
    }

    private fun mapStoreData(input: Map<String, String?>): EitherE<StoreData> = EitherE.of {
        StoreData(
            date = LocalDate.parse(input["date"], DateTimeFormatter.ISO_LOCAL_DATE),
            publicationID = input["publication_id"]!!,
            tripID = input["route_id"]!!,
            storeID = input["store_id"]!!,
        )
    }

    companion object {
        fun getRouteFromIntent(intent: Intent?): NotificationRoute? = intent?.extras?.let { bundle ->
            when (bundle.getString("route_type")) {
                "generic" -> NotificationRoute.Generic
                "store" -> bundle.getParcelable<StoreData>("data")?.let { NotificationRoute.Store(it) }
                else -> NotificationRoute.Generic
            }
        }
    }

    @Parcelize
    data class StoreData(
        val date: LocalDate,
        val publicationID: PublicationID,
        val tripID: TripID,
        val storeID: StoreID,
    ) : Parcelable

    interface IDisplayNotification {
        fun getTitle(resources: Resources): String
        fun getText(resources: Resources): String
        fun messageID(): Int
    }

    sealed class NotificationRoute {
        object Generic : NotificationRoute()
        data class Store(val data: StoreData) : NotificationRoute()
    }

    sealed class NotificationEvent : IDisplayNotification {

        data class StoreProblemNew(val storeData: StoreData) : NotificationEvent() {
            override fun getTitle(resources: Resources): String = resources.getString(R.string.title_store_problem_new)
            override fun getText(resources: Resources): String = resources.getString(R.string.text_store_problem_new)
            override fun messageID(): Int = storeData.hashCode()
        }

        data class StoreProblemSolved(val storeData: StoreData) : NotificationEvent() {
            override fun getTitle(resources: Resources): String = resources.getString(R.string.title_problem_solved)
            override fun getText(resources: Resources): String = resources.getString(R.string.text_problem_solved)
            override fun messageID(): Int = storeData.hashCode()
        }

        data class StoreCountInconsistent(val storeData: StoreData) : NotificationEvent() {
            override fun getTitle(resources: Resources): String = resources.getString(R.string.title_store_problem_new)
            override fun getText(resources: Resources): String = resources.getString(R.string.text_count_inconsistent)
            override fun messageID(): Int = storeData.hashCode()
        }

        object Generic : NotificationEvent() {
            override fun getTitle(resources: Resources): String = resources.getString(R.string.title_generic)
            override fun getText(resources: Resources): String = resources.getString(R.string.text_generic)
            override fun messageID(): Int = 0
        }
    }
}
