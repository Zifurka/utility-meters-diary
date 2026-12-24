package ru.zifurka.metersdiary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Локальное хранилище счётчиков в SharedPreferences (JSON).
 * Приложение не использует сеть и не отправляет данные за пределы устройства.
 */
class MeterStorage(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): List<Meter> {
        val raw = preferences.getString(KEY_METERS, null) ?: return emptyList()
        return runCatching { parse(raw) }.getOrDefault(emptyList())
    }

    fun save(meters: List<Meter>) {
        val json = JSONArray()
        meters.forEach { meter ->
            val readings = JSONObject()
            meter.readings.forEach { (month, value) ->
                readings.put(month, value)
            }
            json.put(
                JSONObject()
                    .put("id", meter.id)
                    .put("name", meter.name)
                    .put("type", meter.type.name)
                    .put("unit", meter.unit)
                    .put("tariff", meter.tariff)
                    .put("initialReading", meter.initialReading)
                    .put("serialNumber", meter.serialNumber)
                    .put("readings", readings),
            )
        }
        preferences.edit().putString(KEY_METERS, json.toString()).apply()
    }

    private fun parse(raw: String): List<Meter> {
        val array = JSONArray(raw)
        val result = mutableListOf<Meter>()

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = item.optString("name").takeIf { it.isNotBlank() } ?: continue
            val type = runCatching { MeterType.valueOf(item.optString("type")) }
                .getOrDefault(MeterType.OTHER)
            val tariff = item.optDouble("tariff", Double.NaN)
            val initialReading = item.optDouble("initialReading", Double.NaN)
            if (!tariff.isFinite() || !initialReading.isFinite()) continue

            val readings = mutableMapOf<String, Double>()
            val readingsJson = item.optJSONObject("readings")
            if (readingsJson != null) {
                val keys = readingsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (ru.zifurka.metersdiary.domain.MeterCalculator.parseMonthKey(key) == null) continue
                    val value = readingsJson.optDouble(key, Double.NaN)
                    if (value.isFinite()) readings[key] = value
                }
            }

            result += Meter(
                id = id,
                name = name,
                type = type,
                unit = item.optString("unit").ifBlank { type.defaultUnit },
                tariff = tariff,
                initialReading = initialReading,
                serialNumber = item.optString("serialNumber"),
                readings = readings,
            )
        }

        return result
    }

    private companion object {
        const val PREFS_NAME = "meter_diary"
        const val KEY_METERS = "meters_json"
    }
}
