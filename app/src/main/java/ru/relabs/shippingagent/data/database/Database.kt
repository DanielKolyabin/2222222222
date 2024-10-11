package ru.relabs.shippingagent.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.format.DateTimeFormatter
import ru.relabs.shippingagent.data.PhotoOwner
import ru.relabs.shippingagent.data.ProblemType
import ru.relabs.shippingagent.data.database.daos.FilterDao
import ru.relabs.shippingagent.data.database.daos.PhotoDao
import ru.relabs.shippingagent.data.database.daos.PublicationDao
import ru.relabs.shippingagent.data.database.daos.StoreDao
import ru.relabs.shippingagent.data.database.daos.TripDao
import ru.relabs.shippingagent.data.database.daos.UserDao

@Database(
    entities = [User::class, Publication::class, Trip::class, Store::class, UpdateStore::class, FilterSuggest::class,
        Problem::class, StoreContacts::class, PublicationPhoto::class],
    version = 33
)
@TypeConverters(Converters::class)
abstract class Database : RoomDatabase() {
    abstract val userDao: UserDao
    abstract val pubDao: PublicationDao
    abstract val tripDao: TripDao
    abstract val storeDao: StoreDao
    abstract val filterDao: FilterDao
    abstract val photoDao: PhotoDao
}

object Converters {

    @TypeConverter
    @JvmStatic
    fun fromProblemType(data: ProblemType?): String? {
        return data?.name
    }

    @TypeConverter
    @JvmStatic
    fun toProblemType(data: String?): ProblemType? {
        return data?.let { ProblemType.valueOf(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromPhotoOwner(data: PhotoOwner?): String? {
        return data?.name
    }

    @TypeConverter
    @JvmStatic
    fun toPhotoOwner(data: String?): PhotoOwner? {
        return data?.let { PhotoOwner.valueOf(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromLocalDate(date: LocalDate?): String? {
        return date?.let { DateTimeFormatter.ISO_LOCAL_DATE.format(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toLocalDate(date: String?): LocalDate? {
        return date?.let { DateTimeFormatter.ISO_LOCAL_DATE.parse(it, LocalDate::from) }
    }

    @TypeConverter
    @JvmStatic
    fun fromLocalDateTime(date: LocalDateTime?): String? {
        return date?.let { DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toLocalDateTime(date: String?): LocalDateTime? {
        return date?.let { DateTimeFormatter.ISO_LOCAL_DATE_TIME.parse(it, LocalDateTime::from) }
    }

    @TypeConverter
    @JvmStatic
    fun toContactInfo(data: String?): ContactInfo? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromContactInfo(data: ContactInfo?): String? {
        return data?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toContactInfoList(data: String?): List<ContactInfo>? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromContactInfoList(data: List<ContactInfo>?): String? {
        return data?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toStorePublicationList(data: String?): List<StorePublication>? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromStorePublicationList(data: List<StorePublication>?): String? {
        return data?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toTripPublicationList(data: String?): List<TripPublication>? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromTripPublicationList(data: List<TripPublication>?): String? {
        return data?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromJsonElement(data: JsonElement?): String? {
        return data?.let { Json.encodeToString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toJsonElement(data: String?): JsonElement? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun toStringList(data: String?): List<String>? {
        return data?.let { Json.decodeFromString(it) }
    }

    @TypeConverter
    @JvmStatic
    fun fromStringList(data: List<String>?): String? {
        return data?.let { Json.encodeToString(it) }
    }


}
