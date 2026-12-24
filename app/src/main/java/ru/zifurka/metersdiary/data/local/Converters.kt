package ru.zifurka.metersdiary.data.local

import androidx.room.TypeConverter
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import java.time.LocalDate
import java.time.YearMonth

/** Преобразователи типов для Room: даты, месяцы и enum-значения. */
class Converters {

    @TypeConverter
    fun localDateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun yearMonthToString(value: YearMonth?): String? = value?.toString()

    @TypeConverter
    fun stringToYearMonth(value: String?): YearMonth? =
        value?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

    @TypeConverter
    fun categoryToString(value: MeterCategory?): String? = value?.name

    @TypeConverter
    fun stringToCategory(value: String?): MeterCategory? =
        value?.let { runCatching { MeterCategory.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun subtypeToString(value: WaterSubtype?): String? = value?.name

    @TypeConverter
    fun stringToSubtype(value: String?): WaterSubtype? =
        value?.let { runCatching { WaterSubtype.valueOf(it) }.getOrNull() }
}
