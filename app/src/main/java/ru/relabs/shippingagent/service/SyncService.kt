package ru.relabs.shippingagent.service


import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri

import android.os.IBinder
import android.util.Base64
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.threeten.bp.LocalDateTime
import ru.relabs.shippingagent.R
import ru.relabs.shippingagent.data.PhotoOwner
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.PublicationImageHacker
import ru.relabs.shippingagent.data.database.PublicationPhoto
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.data.network.UploadPhotoBody
import ru.relabs.shippingagent.di.Modules
import ru.relabs.shippingagent.domain.usecase.AuthManager
import kotlinx.coroutines.launch
import ru.relabs.shippingagent.utils.io
import timber.log.Timber
import java.io.ByteArrayOutputStream


@Suppress("NAME_SHADOWING")
class SyncService : Service(), KoinComponent {

    private val job: Job = SupervisorJob()
    private val scope: CoroutineScope = CoroutineScope(job + Dispatchers.Default)
    private val db: Database by inject()
    private val context: Context by inject()
    private val api: ApiClient by inject()
    private val authManager: AuthManager by inject()


    //private val repository: UploadPhotoUseCase by inject()


    companion object {
        fun startUpload(ctx: Context, publicationID: PublicationID, uri: Uri) {
            ctx.startService(
                Intent(ctx, SyncService::class.java).putExtra("publicationID", publicationID)
                    .putExtra("uri", uri.toString())
            )
        }

        var isServiceRunning = false

        private const val ACTION_START = ACTION_VIEW
        private const val ACTION_STOP = "ACTION_STOP_FOREGROUND_SERVICE_DATA_SYNC"
        const val MAX_SIZE = 1080
        const val QUALITY = 80


    }


    override fun onBind(intent: Intent): IBinder? {
        return null
    }


    private fun startForegroundService() {

        val notification =
            NotificationCompat.Builder(this, Modules.App.NOTIFICATION_CHANNEL_ID).setOngoing(true)
                .setSmallIcon(R.mipmap.ic_launcher_round).setContentTitle("Upload Photo")
                .setContentText("").build()




        startForeground(1, notification)

    }


    override fun onCreate() {
        super.onCreate()
        scope.launch {
            launch { startForegroundService() }

        }

    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancelChildren()
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Timber.d(intent?.extras?.getString("publicationID"))
        Timber.d(intent?.extras?.getString("uri"))
        val uri = Uri.parse(intent?.extras?.getString("uri"))
        val publicationID = (intent?.extras?.getString("publicationID"))
        val intent = Intent(ACTION_VIEW)

        Timber.d("launched71")


        when (intent.action) {
            ACTION_START -> {
                isServiceRunning = true
                Timber.d("launched72")


                scope.launch {
                    Timber.d("launched73")

                    io {
                        PublicationImageHacker.apply {
                            images =
                                images.filter { img -> img.publicationID != publicationID } +
                                        PublicationImageHacker.PublicationImage(
                                            System.currentTimeMillis(),
                                            publicationID.toString(),
                                            uri
                                        )
                        }
                        Timber.d("launched74")
                        db.pubDao.updatePhoto(publicationID.toString(), uri.toString())
                        db.photoDao.addPhoto(
                            PublicationPhoto(
                                publicationId = publicationID.toString(),
                                photoUrl = uri.toString(),
                                version = LocalDateTime.now(),
                                photoOwner = PhotoOwner.CurrentUser
                            )
                        )
                        Timber.d("launched75")
                        val out = ByteArrayOutputStream()
                        context
                            .contentResolver
                            .openInputStream(uri)
                            ?.use { stream ->
                                val img = BitmapFactory.decodeStream(stream)
                                val aspect = img.width / img.height.toFloat()
                                val multiplier = (img.width.takeIf { aspect > 1 } ?: img.height)
                                    .let { size -> if (size > MAX_SIZE) MAX_SIZE / size.toFloat() else 1.0 }
                                    .toFloat()
                                val scaled = Bitmap.createScaledBitmap(
                                    img,
                                    (img.width * multiplier).toInt(),
                                    (img.height * multiplier).toInt(),
                                    false,
                                )
                                Timber.d("launched76")
                                scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
                            }

                        val base64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)

                        authManager.withCookieAuth { cookie ->

                            publicationID?.let {
                                api.uploadPhoto(

                                    cookie,
                                    it.toInt(),
                                    UploadPhotoBody(data = base64)
                                )
                            }
                            Timber.d("launched77")
                        }
                    }
                }

            }




                    ACTION_STOP -> {
                isServiceRunning = false
                stopForeground(true)
                stopSelf()
            }
        }
        return START_NOT_STICKY

    }

}


