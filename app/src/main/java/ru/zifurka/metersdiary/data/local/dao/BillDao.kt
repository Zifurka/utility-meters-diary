package ru.zifurka.metersdiary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.zifurka.metersdiary.data.local.entity.Bill

@Dao
interface BillDao {

    @Query("SELECT * FROM bills ORDER BY period DESC, id DESC")
    fun observeAll(): Flow<List<Bill>>

    @Query("SELECT * FROM bills ORDER BY period DESC, id DESC")
    suspend fun getAll(): List<Bill>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun getById(id: Long): Bill?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bill: Bill): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(bills: List<Bill>): List<Long>

    @Update
    suspend fun update(bill: Bill)

    @Delete
    suspend fun delete(bill: Bill)

    @Query("DELETE FROM bills")
    suspend fun deleteAll()
}
