package ru.relabs.shippingagent.data.database

import android.net.Uri
import ru.relabs.shippingagent.data.PublicationID

object PublicationImageHacker {
    var images: List<PublicationImage> = listOf()

    class PublicationImage(val dateAdded: Long, val publicationID: PublicationID, val uri: Uri)
}
