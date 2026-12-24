package ru.zifurka.metersdiary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate
import java.util.UUID

/**
 * Сущность «Счётчик» (таблица meters).
 *
 * @param category тип: вода, электричество, газ или тепло
 * @param subtype подтип для воды (холодная/горячая), для остальных типов null
 * @param serialNumber заводской номер
 * @param unit единица измерения (м³, кВт·ч, Гкал)
 * @param initialReading начальное показание
 * @param installationDate дата установки
 * @param verificationDate дата следующей поверки
 * @param location место установки
 * @param photoUri путь к фотографии счётчика во внутреннем хранилище
 */
@Entity(tableName = "meters")
data class Meter(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: MeterCategory,
    val subtype: WaterSubtype? = null,
    val serialNumber: String = "",
    val unit: String,
    val initialReading: Double,
    val installationDate: LocalDate? = null,
    val verificationDate: LocalDate? = null,
    val location: String = "",
    val photoUri: String? = null,
)
