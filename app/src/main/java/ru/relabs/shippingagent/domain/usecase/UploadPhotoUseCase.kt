package ru.relabs.shippingagent.domain.usecase

import android.content.Context
import android.content.Intent
import android.net.Uri


import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.service.SyncService



class UploadPhotoUseCase(

    private val ctx: Context
) : KoinComponent {

    private val authManager: AuthManager by inject()

    suspend operator fun invoke( publicationID: PublicationID, uri: Uri) {


        SyncService.startUpload(ctx, publicationID, uri)

    }



    /*
    : EitherE<Unit> = io {
        PublicationImageHacker.apply {
            images = images.filter { img -> img.publicationID != publicationID } +
                    PublicationImageHacker.PublicationImage(
                        System.currentTimeMillis(),
                        publicationID,
                        uri
                    )
        }
        db.pubDao.updatePhoto(publicationID, uri.toString())
        db.photoDao.addPhoto(
            PublicationPhoto(
                publicationId = publicationID,
                photoUrl = uri.toString(),
                version = LocalDateTime.now(),
                photoOwner = PhotoOwner.CurrentUser
            )
        )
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
                scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
            }
        val base64 = Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
        authManager.withCookieAuth { cookie ->
            api.uploadPhoto(
                cookie,
                publicationID.toInt(),
                UploadPhotoBody(data = base64)
            )
        }
    }

    private companion object {
        const val MAX_SIZE = 1080
        const val QUALITY = 80
    }

     */

}
