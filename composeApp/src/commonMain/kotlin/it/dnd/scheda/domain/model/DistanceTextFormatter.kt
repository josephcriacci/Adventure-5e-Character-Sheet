package it.dnd.scheda.domain.model

import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dynamically converts distances (ranges, radii, cones, cubes, lines, etc.)
 * found inside free-text descriptions (such as spells) into the user's selected
 * [DistanceUnit], without mutating stored text.
 *
 * Uses the standard D&D 5e tabletop conversion scale:
 * 1 cell = 5 feet = 1.5 meters (1 foot = 0.3 meters), and 1 mile = 1.5 km.
 */
internal object DistanceTextFormatter {

    private val TACTICAL_REGEX = Regex(
        pattern = """(?<![\p{L}\p{N}.,])(?:(\d+(?:[.,]\d+)*)(\s*(?:to|or|by|a|o|per|-by-|-to-|x|×)\s*))?(\d+(?:[.,]\d+)*)(-|\s+)(feet|foot|ft\.?|piedi|piede|meters|meter|metri|metro|m|cells|cell|celle|cella|quadretti|quadretto)(?![\p{L}\p{N}])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val LONG_DISTANCE_REGEX = Regex(
        pattern = """(?<![\p{L}\p{N}.,])(?:(\d+(?:[.,]\d+)*)(\s*(?:to|or|a|o|-to-)\s*))?(\d+(?:[.,]\d+)*)(-|\s+)(miles|mile|miglia|miglio|kilometers|kilometer|chilometri|chilometro|km)(?![\p{L}\p{N}])""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    fun format(
        text: String,
        targetUnit: DistanceUnit,
        strings: AppStrings = StringsEn
    ): String {
        if (text.isBlank()) return text

        var result = TACTICAL_REGEX.replace(text) { match ->
            replaceTacticalMatch(match, targetUnit, strings)
        }

        if (targetUnit != DistanceUnit.CELLS) {
            result = LONG_DISTANCE_REGEX.replace(result) { match ->
                replaceLongDistanceMatch(match, targetUnit, strings)
            }
        }

        return result
    }

    private fun replaceTacticalMatch(
        match: MatchResult,
        targetUnit: DistanceUnit,
        strings: AppStrings
    ): String {
        val rawFirst = match.groupValues[1]
        val connector = match.groupValues[2]
        val rawMain = match.groupValues[3]
        val separator = match.groupValues[4]
        val rawUnit = match.groupValues[5]

        val sourceUnit = detectTacticalUnit(rawUnit) ?: return match.value
        if (sourceUnit == targetUnit) return match.value

        val mainVal = parseNumber(rawMain) ?: return match.value
        if (mainVal <= 0.0) return match.value

        val firstVal = if (rawFirst.isNotEmpty()) {
            parseNumber(rawFirst)?.takeIf { it > 0.0 } ?: return match.value
        } else {
            null
        }

        val mainFeet = toFeet(mainVal, sourceUnit)
        val firstFeet = firstVal?.let { toFeet(it, sourceUnit) }

        // Keep very small measurements (< half a cell, e.g. 1-foot wall thickness)
        // readable instead of turning them into awkward fractions of a cell.
        if (targetUnit == DistanceUnit.CELLS && (mainFeet < 2.5 || (firstFeet != null && firstFeet < 2.5))) {
            return match.value
        }

        val convertedMain = fromFeet(mainFeet, targetUnit)
        val convertedFirst = firstFeet?.let { fromFeet(it, targetUnit) }

        val isHyphenated = separator == "-"
        val isShortUnit = rawUnit.equals("ft", ignoreCase = true) ||
            rawUnit.equals("ft.", ignoreCase = true) ||
            rawUnit.equals("m", ignoreCase = true)

        val formattedMain = formatNumber(convertedMain, strings.locale)
        val formattedFirst = convertedFirst?.let { formatNumber(it, strings.locale) }
        val singular = abs(convertedMain - 1.0) < 0.05 && formattedFirst == null
        val unitLabel = formatTacticalUnitLabel(
            targetUnit = targetUnit,
            language = strings.language,
            singular = singular,
            hyphenated = isHyphenated,
            shortStyle = isShortUnit
        )

        return buildString {
            if (formattedFirst != null) {
                append(formattedFirst)
                append(connector)
            }
            append(formattedMain)
            append(if (isHyphenated) "-" else " ")
            append(unitLabel)
        }
    }

    private fun replaceLongDistanceMatch(
        match: MatchResult,
        targetUnit: DistanceUnit,
        strings: AppStrings
    ): String {
        val rawFirst = match.groupValues[1]
        val connector = match.groupValues[2]
        val rawMain = match.groupValues[3]
        val separator = match.groupValues[4]
        val rawUnit = match.groupValues[5]

        val sourceIsMiles = isMilesUnit(rawUnit)
        val targetIsMiles = targetUnit == DistanceUnit.FEET
        if (sourceIsMiles == targetIsMiles) return match.value

        val mainVal = parseNumber(rawMain) ?: return match.value
        if (mainVal <= 0.0) return match.value

        val firstVal = if (rawFirst.isNotEmpty()) {
            parseNumber(rawFirst)?.takeIf { it > 0.0 } ?: return match.value
        } else {
            null
        }

        // Standard D&D 5e IT SRD scale: 1 mile = 1.5 km (e.g. 500 miles = 750 km).
        val factor = if (targetIsMiles) (1.0 / 1.5) else 1.5
        val convertedMain = mainVal * factor
        val convertedFirst = firstVal?.let { it * factor }

        val isHyphenated = separator == "-"
        val formattedMain = formatNumber(convertedMain, strings.locale)
        val formattedFirst = convertedFirst?.let { formatNumber(it, strings.locale) }
        val singular = abs(convertedMain - 1.0) < 0.05 && formattedFirst == null

        val unitLabel = if (targetIsMiles) {
            when (strings.language) {
                AppLanguage.ITALIAN -> if (singular) "miglio" else "miglia"
                AppLanguage.ENGLISH -> if (isHyphenated || singular) "mile" else "miles"
            }
        } else {
            "km"
        }

        return buildString {
            if (formattedFirst != null) {
                append(formattedFirst)
                append(connector)
            }
            append(formattedMain)
            append(if (isHyphenated) "-" else " ")
            append(unitLabel)
        }
    }

    private fun detectTacticalUnit(rawUnit: String): DistanceUnit? = when (rawUnit.lowercase(Locale.ROOT).trimEnd('.')) {
        "feet", "foot", "ft", "piedi", "piede" -> DistanceUnit.FEET
        "meters", "meter", "metri", "metro", "m" -> DistanceUnit.METERS
        "cells", "cell", "celle", "cella", "quadretti", "quadretto" -> DistanceUnit.CELLS
        else -> null
    }

    private fun isMilesUnit(rawUnit: String): Boolean = when (rawUnit.lowercase(Locale.ROOT)) {
        "mile", "miles", "miglio", "miglia" -> true
        else -> false
    }

    private fun toFeet(value: Double, unit: DistanceUnit): Double = when (unit) {
        DistanceUnit.FEET -> value
        DistanceUnit.METERS -> value * (5.0 / 1.5)
        DistanceUnit.CELLS -> value * 5.0
    }

    private fun fromFeet(feet: Double, unit: DistanceUnit): Double = when (unit) {
        DistanceUnit.FEET -> feet
        DistanceUnit.METERS -> feet * 0.3
        DistanceUnit.CELLS -> feet / 5.0
    }

    private fun formatTacticalUnitLabel(
        targetUnit: DistanceUnit,
        language: AppLanguage,
        singular: Boolean,
        hyphenated: Boolean,
        shortStyle: Boolean
    ): String = when (targetUnit) {
        DistanceUnit.FEET -> when {
            shortStyle -> "ft"
            language == AppLanguage.ITALIAN -> if (singular) "piede" else "piedi"
            hyphenated || singular -> "foot"
            else -> "feet"
        }

        DistanceUnit.METERS -> when {
            shortStyle -> "m"
            language == AppLanguage.ITALIAN -> if (hyphenated) "m" else if (singular) "metro" else "metri"
            hyphenated || singular -> "meter"
            else -> "meters"
        }

        DistanceUnit.CELLS -> when (language) {
            AppLanguage.ITALIAN -> if (singular) "cella" else "celle"
            AppLanguage.ENGLISH -> if (hyphenated || singular) "cell" else "cells"
        }
    }

    /**
     * Parses numbers in both English (e.g. "1,000", "4.5") and Italian
     * (e.g. "1.000", "4,5", "1,5") formats.
     */
    private fun parseNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val hasComma = ',' in trimmed
        val hasDot = '.' in trimmed
        val normalized = when {
            hasComma && hasDot -> {
                if (trimmed.lastIndexOf(',') > trimmed.lastIndexOf('.')) {
                    trimmed.replace(".", "").replace(",", ".")
                } else {
                    trimmed.replace(",", "")
                }
            }
            hasComma -> {
                val parts = trimmed.split(",")
                if (parts.size > 2 || (parts.size == 2 && parts[1].length == 3)) {
                    trimmed.replace(",", "")
                } else {
                    trimmed.replace(",", ".")
                }
            }
            hasDot -> {
                val parts = trimmed.split(".")
                if (parts.size > 2 || (parts.size == 2 && parts[1].length == 3)) {
                    trimmed.replace(".", "")
                } else {
                    trimmed
                }
            }
            else -> trimmed
        }
        return normalized.toDoubleOrNull()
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
