package ru.zifurka.metersdiary.data

/**
 * Тип коммунального счётчика. Для каждого типа есть название по умолчанию
 * и единица измерения, которые подставляются в форму нового счётчика.
 */
enum class MeterType(
    val label: String,
    val defaultName: String,
    val defaultUnit: String,
) {
    COLD_WATER(
        label = "Холодная вода",
        defaultName = "Холодная вода",
        defaultUnit = "м³",
    ),
    HOT_WATER(
        label = "Горячая вода",
        defaultName = "Горячая вода",
        defaultUnit = "м³",
    ),
    ELECTRICITY(
        label = "Электричество",
        defaultName = "Электроэнергия",
        defaultUnit = "кВт·ч",
    ),
    GAS(
        label = "Газ",
        defaultName = "Газ",
        defaultUnit = "м³",
    ),
    HEATING(
        label = "Отопление",
        defaultName = "Отопление",
        defaultUnit = "Гкал",
    ),
    OTHER(
        label = "Другое",
        defaultName = "Другой счётчик",
        defaultUnit = "ед.",
    ),
}
