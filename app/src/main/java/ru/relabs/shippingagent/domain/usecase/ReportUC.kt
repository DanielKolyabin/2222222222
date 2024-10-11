package ru.relabs.shippingagent.domain.usecase

import android.app.DownloadManager
import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.*
import okio.sink
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.utils.Either
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ReportUC : KoinComponent {

    private val client: OkHttpClient by inject()
    private val contentResolver: ContentResolver by inject()
    private val api: ApiClient by inject()
    private val authManager: AuthManager by inject()
    private val downloadManager: DownloadManager by inject()

    suspend fun requestReportUrl(publicationID: PublicationID, date: LocalDate): EitherE<List<String>> = io {
        val resp = authManager.withCookieAuth { auth ->
            api
                .getReportUrl(
                    auth,
                    publicationID.toInt(),
                    date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                )
                .data.path
        }
        resp.orEmpty()
    }

    suspend fun enqueueDownload(path: String): EitherE<Unit> = Either.of {
        withContext(Dispatchers.Main) {
            val uri = Uri.parse(path)
            val request = DownloadManager.Request(uri)
                .setTitle(uri.lastPathSegment)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, uri.lastPathSegment)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            downloadManager.enqueue(request)
        }
    }

    suspend fun downloadReport(url: String): EitherE<Unit> = io {
        val uri = Uri.parse(url)
        val request = Request.Builder().url(url).get().build()
        suspendCancellableCoroutine<Unit> { cont ->
            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    try {
                        if (!response.isSuccessful) {
                            throw RuntimeException("${response.code} ${response.message}")
                        }
                        val body = response.body ?: throw RuntimeException("Empty Response")
                        val mimeType = body.contentType()?.let { "${it.type}/${it.subtype}" }
                        val outputStream: OutputStream? = when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> makeDownloadStream(uri, mimeType)
                            else -> makeDownloadStreamLegacy(uri)
                        }
                        val sink = outputStream?.sink() ?: throw RuntimeException("Can't create file")
                        body.source().readAll(sink)
                        sink.flush()
                        sink.close()
                        outputStream.close()
                        body.source().close()
                        cont.resume(Unit)
                    } catch (ex: Throwable) {
                        cont.resumeWithException(ex)
                    }
                }
            })
            cont.invokeOnCancellation { call.cancel() }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun makeDownloadStream(uri: Uri, mimeType: String?): OutputStream? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, uri.lastPathSegment)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        return contentResolver
            .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?.let { contentResolver.openOutputStream(it) }
    }

    private fun makeDownloadStreamLegacy(uri: Uri): OutputStream? {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val output = File(dir, uri.lastPathSegment ?: UUID.randomUUID().toString())
        return FileOutputStream(output)
    }

}