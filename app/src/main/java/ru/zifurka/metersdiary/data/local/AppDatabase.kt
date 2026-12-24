package ru.zifurka.metersdiary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import ru.zifurka.metersdiary.data.local.dao.BillDao
import ru.zifurka.metersdiary.data.local.dao.MeterDao
import ru.zifurka.metersdiary.data.local.dao.ReadingDao
import ru.zifurka.metersdiary.data.local.dao.TariffDao
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff

/**
 * Локальная база данных Room: счётчики, показания, тарифы и квитанции.
 */
@Database(
    entities = [
        Meter::class,
        Reading::class,
        Tariff::class,
        Bill::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun meterDao(): MeterDao
    abstract fun readingDao(): ReadingDao
    abstract fun tariffDao(): TariffDao
    abstract fun billDao(): BillDao

    companion object {
        const val DATABASE_NAME = "meter_diary.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
