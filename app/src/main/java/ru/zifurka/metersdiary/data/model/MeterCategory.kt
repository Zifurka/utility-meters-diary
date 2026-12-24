package ru.zifurka.metersdiary.data.model

import androidx.annotation.StringRes
import ru.zifurka.metersdiary.R

/**
 * Тип коммунального ресурса (поле type сущности Meter).
 * Подтип есть только у воды — см. [WaterSubtype].
 */
enum class MeterCategory(
    @StringRes val labelRes: Int,
    @StringRes val defaultNameRes: Int,
    @StringRes val defaultUnitRes: Int,
) {
    WATER(
        labelRes = R.string.meter_category_water,
        defaultNameRes = R.string.meter_default_water,
        defaultUnitRes = R.string.unit_cubic_meter,
    ),
    ELECTRICITY(
        labelRes = R.string.meter_category_electricity,
        defaultNameRes = R.string.meter_default_electricity,
        defaultUnitRes = R.string.unit_kwh,
    ),
    GAS(
        labelRes = R.string.meter_category_gas,
        defaultNameRes = R.string.meter_default_gas,
        defaultUnitRes = R.string.unit_cubic_meter,
    ),
    HEAT(
        labelRes = R.string.meter_category_heat,
        defaultNameRes = R.string.meter_default_heat,
        defaultUnitRes = R.string.unit_gcal,
    ),
}

/** Подтип счётчика воды: холодная или горячая. */
enum class WaterSubtype(
    @StringRes val labelRes: Int,
    @StringRes val defaultNameRes: Int,
) {
    COLD(
        labelRes = R.string.water_subtype_cold,
        defaultNameRes = R.string.meter_default_cold_water,
    ),
    HOT(
        labelRes = R.string.water_subtype_hot,
        defaultNameRes = R.string.meter_default_hot_water,
    ),
}
