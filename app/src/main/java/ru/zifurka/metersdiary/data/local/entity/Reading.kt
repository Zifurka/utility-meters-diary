package ru.zifurka.metersdiary.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Сущность «Показание» (таблица readings).
 *
 * @param consumption расход с предыдущего показания; пересчитывается репозиторием
 * @param photoUri путь к фотографии показаний/счётчика
 * @param confirmed подтверждено ли показание пользователем
 */
@Entity(
    tableName = "readings",
    foreignKeys = [
        ForeignKey(
            entity = Meter::class,
            parentColumns = ["id"],
            childColumns = ["meterId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("meterId"),
        Index(value = ["meterId", "date"], unique = true),
    ],
)
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meterId: String,
    val date: LocalDate,
    val value: Double,
    val consumption: Double = 0.0,
    val photoUri: String? = null,
    val confirmed: Boolean = false,
)
