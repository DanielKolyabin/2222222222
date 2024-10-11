package ru.relabs.shippingagent.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ru.relabs.shippingagent.data.PublicationID
import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.data.database.Publication
import ru.relabs.shippingagent.data.database.PublicationPhoto
import ru.relabs.shippingagent.utils.EitherE
import ru.relabs.shippingagent.utils.io

class PublicationInfoUC : KoinComponent {
    private val db: Database by inject()

    suspend fun storeInfo(publication: Publication): EitherE<Unit> = io { db.pubDao.addPublication(publication) }

    fun watchPublication(id: PublicationID): Flow<Publication?> = db.pubDao.watchPublication(id)
}
