package ru.zifurka.metersdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.zifurka.metersdiary.data.local.entity.Meter

@Dao
interface MeterDao {

    @Query("SELECT * FROM meters ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Meter>>

    @Query("SELECT * FROM meters WHERE id = :id")
    suspend fun getById(id: String): Meter?

    @Query("SELECT * FROM meters ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<Meter>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(meter: Meter)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(meters: List<Meter>)

    @Update
    suspend fun update(meter: Meter)

    @Delete
    suspend fun delete(meter: Meter)

    @Query("DELETE FROM meters WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM meters")
    suspend fun deleteAll()
}
