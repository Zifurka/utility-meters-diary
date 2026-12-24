package ru.zifurka.metersdiary.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate

/**
 * Сущность «Тариф» (таблица tariffs).
 *
 * @param category тип счётчика, к которому применяется тариф
 * @param subtype подтип для воды (холодная/горячая); null — общий тариф на воду
 * @param rate тариф за единицу измерения
 * @param startDate дата начала действия тарифа
 * @param endDate дата окончания действия; null — действует бессрочно
 */
@Entity(
    tableName = "tariffs",
    indices = [Index("category")],
)
data class Tariff(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: MeterCategory,
    val rate: Double,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val subtype: WaterSubtype? = null,
)
