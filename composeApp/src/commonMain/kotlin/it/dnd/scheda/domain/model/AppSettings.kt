package it.dnd.scheda.domain.model

import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class AppLanguage(
    val code: String,
    val nativeName: String
) {
    ENGLISH("en", "English"),
    ITALIAN("it", "Italiano");

    fun toLocale(): Locale = when (this) {
        ENGLISH -> Locale.ENGLISH
        ITALIAN -> Locale.ITALIAN
    }
}

@Serializable
enum class DistanceUnit(
    val perCell: Double
) {
    CELLS(1.0),
    METERS(1.5),
    FEET(5.0);

    fun format(
        cells: Int,
        includeUnit: Boolean = true,
        strings: AppStrings = StringsEn
    ): String {
        val safeCells = maxOf(0, cells)
        val value = safeCells * perCell
        val formattedNumber = formatNumber(value, strings.locale)
        return if (includeUnit) {
            val unitText = strings.distanceUnitShort(this, singular = (this == CELLS && safeCells == 1))
            "$formattedNumber $unitText"
        } else {
            formattedNumber
        }
    }

    fun parseToCells(input: String): Int? {
        val normalized = input.trim().replace(",", ".").toDoubleOrNull() ?: return null
        if (normalized <= 0.0) return 0
        return (normalized / perCell).roundToInt()
    }

    fun formatSigned(
        cells: Int,
        includeUnit: Boolean = true,
        strings: AppStrings = StringsEn
    ): String {
        val sign = when {
            cells > 0 -> "+"
            cells < 0 -> "-"
            else -> ""
        }
        val absCells = kotlin.math.abs(cells)
        val num = format(absCells, includeUnit = false, strings = strings)
        return if (includeUnit) {
            val unitText = strings.distanceUnitShort(this, singular = (this == CELLS && absCells == 1))
            "$sign$num $unitText"
        } else {
            "$sign$num"
        }
    }

    fun parseSignedToCells(input: String): Int? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return 0
        val normalized = trimmed.replace(",", ".").toDoubleOrNull() ?: return null
        return (normalized / perCell).roundToInt()
    }

    /**
     * Converts a string stored as cell count (e.g. "1" or "16/64")
     * into the representation in the active distance unit.
     */
    fun formatCellRangeString(
        rawCells: String,
        includeUnit: Boolean = true,
        strings: AppStrings = StringsEn
    ): String {
        val trimmed = rawCells.trim()
        if (trimmed.isEmpty()) return ""
        val parts = trimmed.split("/").map { it.trim() }
        val cellValues = parts.map { it.toIntOrNull() }
        if (cellValues.any { it == null }) {
            return trimmed
        }
        val formattedParts = cellValues.map { format(it!!, includeUnit = false, strings = strings) }
        val joined = formattedParts.joinToString("/")
        if (!includeUnit) return joined
        val singleOneCell = this == CELLS && cellValues.size == 1 && cellValues[0] == 1
        val unitText = strings.distanceUnitShort(this, singular = singleOneCell)
        return "$joined $unitText"
    }

    /**
     * Converts user input in the active unit (e.g. "1,5", "30", "24/96")
     * into a cell string stored internally (e.g. "1", "6", "16/64").
     */
    fun parseRangeStringToCells(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val cleaned = trimmed
            .replace(Regex("(?i)\\b(celle|cella|cells|cell|metri|metro|meters|meter|piedi|piede|feet|foot|ft\\.?|m)\\b"), "")
            .trim()
        val parts = cleaned.split("/").map { it.trim() }
        val parsedCells = parts.map { parseToCells(it) }
        if (parsedCells.any { it == null }) {
            return trimmed
        }
        return parsedCells.joinToString("/") { it.toString() }
    }

    /**
     * Converts distance measurements inside free-text descriptions (e.g. spell
     * ranges and areas of effect) into this [DistanceUnit] for display.
     */
    fun formatTextDistances(
        text: String,
        strings: AppStrings = StringsEn
    ): String = DistanceTextFormatter.format(text, this, strings)

    private fun formatNumber(value: Double, locale: Locale): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(locale, "%.1f", rounded)
        }
    }
}

@Serializable
enum class WeightUnit(
    val poundsPerUnit: Double
) {
    POUNDS(1.0),
    KILOGRAMS(2.0);

    fun format(
        pounds: Double,
        includeUnit: Boolean = true,
        strings: AppStrings = StringsEn
    ): String {
        val safePounds = maxOf(0.0, pounds)
        val value = safePounds / poundsPerUnit
        val formattedNumber = formatNumber(value, strings.locale)
        return if (includeUnit) "$formattedNumber ${strings.weightUnitShort(this)}" else formattedNumber
    }

    fun format(pounds: Long, includeUnit: Boolean = true, strings: AppStrings = StringsEn): String =
        format(pounds.toDouble(), includeUnit, strings)

    fun format(pounds: Int, includeUnit: Boolean = true, strings: AppStrings = StringsEn): String =
        format(pounds.toDouble(), includeUnit, strings)

    fun parseToPounds(input: String): Int? {
        val normalized = input.trim().replace(",", ".").toDoubleOrNull() ?: return null
        if (normalized <= 0.0) return 0
        return (normalized * poundsPerUnit).roundToInt()
    }

    private fun formatNumber(value: Double, locale: Locale): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(locale, "%.1f", rounded)
        }
    }
}

@Serializable
data class AppSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val distanceUnit: DistanceUnit = DistanceUnit.FEET,
    val weightUnit: WeightUnit = WeightUnit.POUNDS,
    val compendiumsEnabled: Boolean = true
)
