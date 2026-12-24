package ru.zifurka.metersdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.zifurka.metersdiary.data.local.entity.Tariff

@Dao
interface TariffDao {

    @Query("SELECT * FROM tariffs ORDER BY category ASC, startDate DESC, id DESC")
    fun observeAll(): Flow<List<Tariff>>

    @Query("SELECT * FROM tariffs ORDER BY category ASC, startDate DESC, id DESC")
    suspend fun getAll(): List<Tariff>

    @Query("SELECT * FROM tariffs WHERE id = :id")
    suspend fun getById(id: Long): Tariff?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tariff: Tariff): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(tariffs: List<Tariff>): List<Long>

    @Update
    suspend fun update(tariff: Tariff)

    @Delete
    suspend fun delete(tariff: Tariff)

    @Query("DELETE FROM tariffs")
    suspend fun deleteAll()
}
