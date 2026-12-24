package ru.zifurka.metersdiary.util

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Currency
import java.util.Locale

/**
 * Форматирование чисел, денег и месяцев для русского интерфейса.
 * Объект не хранит состояние, поэтому безопасен для вызовов из UI и тестов.
 */
object Formatters {

    private val RU: Locale = Locale.forLanguageTag("ru")
    private val RUB: Currency = Currency.getInstance("RUB")
    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", RU)

    /** Число с разделителями разрядов и без лишних нулей: 1234.5 -> «1 234,5». */
    fun formatNumber(value: Double, maxFractionDigits: Int = 3): String {
        val format = NumberFormat.getNumberInstance(RU).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = maxFractionDigits
            roundingMode = RoundingMode.HALF_UP
        }
        return format.format(value)
    }

    /** Сумма в рублях: 2550.19 -> «2 550,19 ₽». */
    fun formatMoney(value: Double): String {
        val format = NumberFormat.getCurrencyInstance(RU).apply {
            currency = RUB
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            roundingMode = RoundingMode.HALF_UP
        }
        return format.format(value)
    }

    /** Показание с единицей измерения: «152,7 м³». */
    fun formatReading(value: Double, unit: String): String =
        "${formatNumber(value, 3)} $unit"

    /** Значение для поля ввода: без группировки разрядов, с запятой. */
    fun formatInput(value: Double): String {
        val symbols = DecimalFormatSymbols.getInstance(RU)
        val format = DecimalFormat("0.######", symbols).apply {
            isGroupingUsed = false
        }
        return format.format(value)
    }

    /** Разбирает число из поля ввода: принимает и запятую, и точку. */
    fun parseInput(text: String): Double? {
        val normalized = text
            .filterNot { it.isWhitespace() }
            .replace(',', '.')
        if (normalized.isEmpty()) return null
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Дата в формате «24.12.2026». */
    fun formatDate(date: LocalDate): String = DATE_FORMAT.format(date)

    /** «Декабрь 2026». */
    fun formatMonth(month: YearMonth): String {
        val name = month.month.getDisplayName(TextStyle.FULL_STANDALONE, RU)
        return name.replaceFirstChar { it.titlecase(RU) } + " " + month.year
    }

    /** «декабрь 2026» — для использования внутри предложения. */
    fun formatMonthLower(month: YearMonth): String =
        formatMonth(month).replaceFirstChar { it.lowercase(RU) }

    /** Только название месяца в нижнем регистре: «декабрь». */
    fun monthNameLower(month: YearMonth): String =
        month.month.getDisplayName(TextStyle.FULL_STANDALONE, RU).lowercase(RU)

    /** Русская форма множественного числа: 1 счётчик, 2 счётчика, 5 счётчиков. */
    fun pluralRu(number: Int, one: String, few: String, many: String): String {
        val mod10 = number % 10
        val mod100 = number % 100
        return when {
            mod10 == 1 && mod100 != 11 -> one
            mod10 in 2..4 && mod100 !in 12..14 -> few
            else -> many
        }
    }
}
