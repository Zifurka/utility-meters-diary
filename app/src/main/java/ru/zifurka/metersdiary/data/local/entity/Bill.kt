package ru.zifurka.metersdiary.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.YearMonth

/**
 * Сущность «Квитанция» (таблица bills).
 *
 * @param period расчётный период (месяц)
 * @param totalAmount общая сумма к оплате
 * @param paid оплачена ли квитанция
 */
@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val period: YearMonth,
    val totalAmount: Double,
    val paid: Boolean = false,
)
