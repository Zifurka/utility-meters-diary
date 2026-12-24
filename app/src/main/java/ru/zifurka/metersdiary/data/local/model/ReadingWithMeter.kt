package ru.zifurka.metersdiary.data.local.model

import androidx.room.Embedded
import androidx.room.Relation
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading

/** Показание вместе со своим счётчиком — удобно для истории и списков. */
data class ReadingWithMeter(
    @Embedded val reading: Reading,
    @Relation(
        parentColumn = "meterId",
        entityColumn = "id",
    )
    val meter: Meter,
)
