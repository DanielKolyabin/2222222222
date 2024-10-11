package ru.relabs.shippingagent.data.database.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.relabs.shippingagent.data.database.FilterSuggest

@Dao
interface FilterDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSuggest(vararg items: FilterSuggest)

    @Query("delete from FilterSuggest")
    suspend fun clear()

    @Query("select * from FilterSuggest where id in (:ids) and type=:type")
    fun watchItems(ids: List<String>, type: String): Flow<List<FilterSuggest>?>
}
