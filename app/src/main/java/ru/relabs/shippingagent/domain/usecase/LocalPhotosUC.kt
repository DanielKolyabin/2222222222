package ru.relabs.shippingagent.domain.usecase

import ru.relabs.shippingagent.data.database.Database
import ru.relabs.shippingagent.utils.io

class LocalPhotosUC(private val db: Database) {
    suspend fun clearLocalPhotos() = io {
        db.photoDao.clear()
    }
}