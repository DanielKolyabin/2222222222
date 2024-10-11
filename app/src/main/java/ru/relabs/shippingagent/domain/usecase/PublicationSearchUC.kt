package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.data.PhotoOwner
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.data.database.PublicationImageHacker
import ru.relabs.shippingagent.data.network.ApiClient
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class PublicationSearchUC(
    private val api: ApiClient,
    private val authManager: AuthManager,
    private val db: Database,
) {

    private val results: MutableSharedFlow<List<PublicationID>> = MutableSharedFlow()
    private val localPhotos = results.flatMapLatest { db.photoDao.watchPhotos(it) }

    suspend fun search(date: LocalDate, query: String?): EitherE<Unit> = io {
        val requestDate = System.currentTimeMillis()
        authManager
            .withToken { token ->
                api.getPublicationsList(
                    "token=$token",
                    date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    query
                )

            }
            .let { r ->
                val userId = db.userDao.getCurrentUser()?.id?.toInt()
                r.data.map {
                    Publication(
                        id = it.id.toString(),
                        name = it.name,
                        color = it.color,
                        canPublishPhoto = it.canPublishPhoto,
                        photoUrl = it.photoUrl,
                        requestedAt = requestDate,
                        version = it.version,
                        photoOwner = when (it.photo_owner_id) {
                            null -> PhotoOwner.None
                            userId -> PhotoOwner.CurrentUser
                            else -> PhotoOwner.AnotherUser
                        }
                    )
                }
            }
            .also { db.pubDao.addPublication(*it.toTypedArray()) }
            .also { results.emit(it.map { p -> p.id }) }
    }

    fun watchSearchResults(): Flow<List<Publication>> = results
        .flatMapLatest { ids ->
            db.pubDao.watchPublications(ids).map { pks ->
                ids.map { id ->
                    pks.first { it.id == id }
                }
            }
        }
        .map { ps ->
            ps.map { p ->
                val image = PublicationImageHacker
                    .images
                    .firstOrNull { img ->
                        img.publicationID == p.id && img.dateAdded > (p.requestedAt ?: 0)
                    }
                image
                    ?.let { p.copy(photoUrl = it.uri.toString()) }
                    ?: p
            }
        }.combine(localPhotos) { pubs, photos ->
            pubs.map { pub ->
                val photo = photos.firstOrNull { it.publicationId == pub.id }
                if (photo != null && (pub.version == null || pub.version < photo.version)) {
                    pub.copy(
                        photoUrl = photo.photoUrl,
                        version = photo.version,
                        photoOwner = photo.photoOwner
                    )
                } else {
                    pub
                }
            }
        }

}
