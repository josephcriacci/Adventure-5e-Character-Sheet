package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.ActiveSpellEffect
import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.model.SpellSlot
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import java.util.Locale
import java.util.UUID

sealed interface SpellCastMethod {
    data class StandardSlot(val slotLevel: Int) : SpellCastMethod
    data object PactSlot : SpellCastMethod
    data class MysticArcanum(val level: Int) : SpellCastMethod
    data object Ritual : SpellCastMethod
}

data class ParsedSpellDuration(
    val label: String,
    val rounds: Int,
    val isInstantaneous: Boolean
)

object SpellDurationRules {
    private val DURATION_LINE_REGEX = Regex("(?:Duration|Durata)\\s*:\\s*([^\\n]+)", RegexOption.IGNORE_CASE)
    private val INSTANT_REGEX = Regex("\\b(?:instantaneous|instant|istantanea|istantaneo)\\b", RegexOption.IGNORE_CASE)
    private val TIMED_DURATION_REGEX = Regex(
        "(?:up\\s+to|fino\\s+a|for|per)?\\s*(?:(\\d+|one|uno|una|a|an)\\s+|(un['’])\\s*|(un)\\s+)(rounds?|round|minutes?|minut[oi]|min|hours?|or[ae]|h|days?|giorn[oi])\\b",
        RegexOption.IGNORE_CASE
    )

    fun extractDurationLine(description: String): String {
        val match = DURATION_LINE_REGEX.find(description) ?: return ""
        return match.groupValues[1].trim().trimEnd('.')
    }

    fun parseDuration(rawDuration: String, description: String = ""): ParsedSpellDuration {
        val clean = rawDuration.trim().ifBlank { extractDurationLine(description) }.trimEnd('.')
        if (clean.isEmpty()) {
            return ParsedSpellDuration(label = "", rounds = -1, isInstantaneous = false)
        }
        if (INSTANT_REGEX.containsMatchIn(clean)) {
            return ParsedSpellDuration(label = clean, rounds = 0, isInstantaneous = true)
        }
        val match = TIMED_DURATION_REGEX.find(clean)
        if (match != null) {
            val rawNum = match.groupValues[1].trim().lowercase(Locale.ROOT)
            val qty = rawNum.toIntOrNull() ?: 1
            val unit = match.groupValues[4].trim().lowercase(Locale.ROOT)
            val multiplier = when {
                unit.startsWith("round") -> 1
                unit.startsWith("min") -> 10
                unit.startsWith("hour") || unit.startsWith("or") || unit == "h" -> 600
                unit.startsWith("day") || unit.startsWith("giorn") -> 14400
                else -> -1
            }
            if (multiplier > 0) {
                return ParsedSpellDuration(
                    label = clean,
                    rounds = (qty.coerceAtLeast(1) * multiplier).coerceAtMost(Int.MAX_VALUE / 2),
                    isInstantaneous = false
                )
            }
        }
        return ParsedSpellDuration(label = clean, rounds = -1, isInstantaneous = false)
    }

    fun formatRemainingRounds(rounds: Int, strings: AppStrings = StringsEn): String {
        if (rounds <= 0) return ""
        val days = rounds / 14400
        val remAfterDays = rounds % 14400
        if (days > 0) {
            val hours = remAfterDays / 600
            return if (hours > 0) {
                "${strings.daysShort(days)} ${strings.hoursShort(hours)}"
            } else {
                strings.daysShort(days)
            }
        }
        val hours = rounds / 600
        val remAfterHours = rounds % 600
        if (hours > 0) {
            val mins = remAfterHours / 10
            return if (mins > 0) {
                "${strings.hoursShort(hours)} ${strings.minutesShort(mins)}"
            } else {
                strings.hoursShort(hours)
            }
        }
        val mins = rounds / 10
        val remRounds = rounds % 10
        if (mins > 0) {
            return if (remRounds > 0) {
                "${strings.minutesShort(mins)} ${strings.roundsShort(remRounds)}"
            } else {
                strings.minutesShort(mins)
            }
        }
        return strings.roundsShort(rounds)
    }

    fun isTrackableSpell(spell: SpellItem): Boolean {
        if (spell.concentration) return true
        val parsed = parseDuration(spell.duration, spell.description)
        return parsed.label.isNotBlank() && !parsed.isInstantaneous
    }

    fun isSpellActive(sheet: CharacterSheet, spell: SpellItem): Boolean {
        val cleanName = spell.name.trim()
        return sheet.activeSpells.any { eff ->
            (spell.id.isNotBlank() && eff.spellId == spell.id) ||
                (cleanName.isNotEmpty() && eff.spellName.equals(cleanName, ignoreCase = true))
        }
    }

    fun startTrackingSpell(
        sheet: CharacterSheet,
        spell: SpellItem,
        asConcentration: Boolean = spell.concentration
    ): CharacterSheet {
        val parsed = parseDuration(spell.duration, spell.description)
        val cleanName = spell.name.trim()
        val filtered = sheet.activeSpells.filterNot { eff ->
            (asConcentration && eff.isConcentration) ||
                (spell.id.isNotBlank() && eff.spellId == spell.id) ||
                (cleanName.isNotEmpty() && eff.spellName.equals(cleanName, ignoreCase = true))
        }
        val effect = ActiveSpellEffect(
            id = UUID.randomUUID().toString(),
            spellId = spell.id,
            spellName = cleanName,
            isConcentration = asConcentration,
            durationLabel = parsed.label,
            totalRounds = parsed.rounds,
            remainingRounds = parsed.rounds
        )
        return sheet.copy(activeSpells = filtered + effect)
    }

    fun advanceActiveSpells(
        sheet: CharacterSheet,
        deltaRounds: Int,
        dropConcentration: Boolean = false
    ): CharacterSheet {
        if (sheet.activeSpells.isEmpty()) return sheet
        val safeDelta = maxOf(0, deltaRounds)
        val next = sheet.activeSpells.mapNotNull { rawEff ->
            if (dropConcentration && rawEff.isConcentration) {
                null
            } else {
                val eff = if (rawEff.totalRounds < 0 && rawEff.durationLabel.isNotBlank()) {
                    val reparsed = parseDuration(rawEff.durationLabel)
                    if (reparsed.rounds > 0) {
                        rawEff.copy(totalRounds = reparsed.rounds, remainingRounds = reparsed.rounds)
                    } else {
                        rawEff
                    }
                } else {
                    rawEff
                }
                if (eff.totalRounds > 0 && safeDelta > 0) {
                    val remaining = eff.remainingRounds - safeDelta
                    if (remaining <= 0) null else eff.copy(remainingRounds = remaining)
                } else {
                    eff
                }
            }
        }
        return if (next != sheet.activeSpells) sheet.copy(activeSpells = next) else sheet
    }

    fun stopActiveSpell(sheet: CharacterSheet, effectId: String): CharacterSheet {
        val next = sheet.activeSpells.filterNot { it.id == effectId }
        return if (next.size != sheet.activeSpells.size) sheet.copy(activeSpells = next) else sheet
    }

    fun stopTrackingSpell(sheet: CharacterSheet, spell: SpellItem): CharacterSheet {
        val cleanName = spell.name.trim()
        val next = sheet.activeSpells.filterNot { eff ->
            (spell.id.isNotBlank() && eff.spellId == spell.id) ||
                (cleanName.isNotEmpty() && eff.spellName.equals(cleanName, ignoreCase = true))
        }
        return if (next.size != sheet.activeSpells.size) sheet.copy(activeSpells = next) else sheet
    }

    fun dropConcentration(sheet: CharacterSheet): CharacterSheet {
        val next = sheet.activeSpells.filterNot { it.isConcentration }
        return if (next.size != sheet.activeSpells.size) sheet.copy(activeSpells = next) else sheet
    }

    fun concentrationSaveDc(damage: Int): Int = maxOf(10, maxOf(0, damage) / 2)

    fun castSpell(
        sheet: CharacterSheet,
        spell: SpellItem,
        method: SpellCastMethod,
        catalog: MergedCharacterCatalog? = null
    ): CharacterSheet {
        val afterSlot = when (method) {
            is SpellCastMethod.StandardSlot -> {
                val lvlKey = method.slotLevel.coerceIn(1, 9).toString()
                val slot = sheet.slots[lvlKey] ?: SpellSlot()
                val max = maxOf(0, slot.max)
                val nextUsed = (slot.used + 1).coerceIn(0, max)
                val nextSlots = sheet.slots.toMutableMap().apply {
                    put(lvlKey, slot.copy(used = nextUsed))
                }
                sheet.copy(slots = nextSlots)
            }
            SpellCastMethod.PactSlot -> {
                val pactInfo = SpellcastingProgression.pactMagicInfo(sheet.effectiveHitDice, catalog)
                if (pactInfo != null) {
                    sheet.copy(pactSlotUsed = (sheet.pactSlotUsed + 1).coerceIn(0, pactInfo.maxSlots))
                } else {
                    sheet
                }
            }
            is SpellCastMethod.MysticArcanum -> {
                val nextArc = sheet.mysticArcanumUsed.toMutableMap().apply {
                    put(method.level, true)
                }
                sheet.copy(mysticArcanumUsed = nextArc)
            }
            SpellCastMethod.Ritual -> sheet
        }
        return if (isTrackableSpell(spell)) {
            startTrackingSpell(afterSlot, spell, asConcentration = spell.concentration)
        } else {
            afterSlot
        }
    }
}
