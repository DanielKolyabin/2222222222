package ru.relabs.shippingagent.ui.versionUpdate

import android.content.Context
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.inject
import ru.relabs.shippingagent.ui.base.RouterVM
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class VersionUpdateVM(
    val version: Int,
    private val url: String,
    val force: Boolean
) : RouterVM() {

    val progress: Flow<Boolean> get() = _progress
    private val _progress: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val context: Context by inject()

    fun update(install: (File) -> Unit) {
        viewModelScope.launch {
            downloadUpdate(url).collect {
                when (it) {
                    is DownloadState.Failed -> {
                        _progress.value = false
                        _error.emit(it.e)
                    }
                    is DownloadState.Progress -> {
                        _progress.value = true
                    }
                    is DownloadState.Success -> {
                        _progress.value = false
                        withContext(Dispatchers.Main) { install(it.file) }
                    }
                }
            }
        }
    }

    @Suppress("BlockingMethodInNonBlockingContext")
    private suspend fun downloadUpdate(uri: String): Flow<DownloadState> = flow {
        val url = URL(uri)
        val file = File(context.filesDir, "update.apk")
        val connection = url.openConnection() as HttpURLConnection
        try {
            val stream = url.openStream()
            val fos = FileOutputStream(file)
            try {
                val fileSize = connection.contentLength
                val b = ByteArray(2048)
                var read = stream.read(b)
                var total = read
                while (read != -1) {
                    fos.write(b, 0, read)
                    read = stream.read(b)
                    total += read
                    emit(DownloadState.Progress(total, fileSize))
                }
                emit(DownloadState.Success(file))
            } catch (e: Exception) {
                emit(DownloadState.Failed(e))
            } finally {
                stream.close()
                connection.disconnect()
                fos.close()
            }
        } catch (e: Exception) {
            emit(DownloadState.Failed(e))
        }
    }.flowOn(Dispatchers.IO)


    sealed class DownloadState {
        data class Progress(val current: Int, val total: Int) : DownloadState()
        class Failed(val e: Exception) : DownloadState()
        data class Success(val file: File) : DownloadState()
    }


}