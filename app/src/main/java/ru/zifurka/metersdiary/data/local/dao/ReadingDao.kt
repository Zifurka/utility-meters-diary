package ru.zifurka.metersdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter

@Dao
interface ReadingDao {

    @Transaction
    @Query("SELECT * FROM readings ORDER BY date DESC, id DESC")
    fun observeAllWithMeter(): Flow<List<ReadingWithMeter>>

    @Query("SELECT * FROM readings WHERE meterId = :meterId ORDER BY date ASC, id ASC")
    suspend fun getForMeter(meterId: String): List<Reading>

    @Query("SELECT * FROM readings WHERE meterId = :meterId ORDER BY date ASC, id ASC")
    fun observeForMeter(meterId: String): Flow<List<Reading>>

    @Query("SELECT * FROM readings WHERE id = :id")
    suspend fun getById(id: Long): Reading?

    @Query("SELECT * FROM readings")
    suspend fun getAll(): List<Reading>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reading: Reading): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(readings: List<Reading>): List<Long>

    @Update
    suspend fun update(reading: Reading)

    @Delete
    suspend fun delete(reading: Reading)

    @Query("UPDATE readings SET consumption = :consumption WHERE id = :id")
    suspend fun updateConsumption(id: Long, consumption: Double)

    @Query("DELETE FROM readings")
    suspend fun deleteAll()
}
