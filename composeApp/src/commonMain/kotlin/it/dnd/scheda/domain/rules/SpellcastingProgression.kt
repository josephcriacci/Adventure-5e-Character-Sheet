package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellSlot
import java.util.Locale

data class ClassSpellLimits(
    val cantrips: Int,
    val knownSpells: Int? // null for prepared casters (computed dynamically from level + ability mod)
)

data class PactMagicInfo(
    val slotLevel: Int,
    val maxSlots: Int
)

object SpellcastingProgression {
    // Standard 5e Spell Slots per Spell Level (1..9) indexed by effective caster level 0..20
    private val STANDARD_SLOTS: Array<IntArray> = arrayOf(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0), // 0
        intArrayOf(2, 0, 0, 0, 0, 0, 0, 0, 0), // 1
        intArrayOf(3, 0, 0, 0, 0, 0, 0, 0, 0), // 2
        intArrayOf(4, 2, 0, 0, 0, 0, 0, 0, 0), // 3
        intArrayOf(4, 3, 0, 0, 0, 0, 0, 0, 0), // 4
        intArrayOf(4, 3, 2, 0, 0, 0, 0, 0, 0), // 5
        intArrayOf(4, 3, 3, 0, 0, 0, 0, 0, 0), // 6
        intArrayOf(4, 3, 3, 1, 0, 0, 0, 0, 0), // 7
        intArrayOf(4, 3, 3, 2, 0, 0, 0, 0, 0), // 8
        intArrayOf(4, 3, 3, 3, 1, 0, 0, 0, 0), // 9
        intArrayOf(4, 3, 3, 3, 2, 0, 0, 0, 0), // 10
        intArrayOf(4, 3, 3, 3, 2, 1, 0, 0, 0), // 11
        intArrayOf(4, 3, 3, 3, 2, 1, 0, 0, 0), // 12
        intArrayOf(4, 3, 3, 3, 2, 1, 1, 0, 0), // 13
        intArrayOf(4, 3, 3, 3, 2, 1, 1, 0, 0), // 14
        intArrayOf(4, 3, 3, 3, 2, 1, 1, 1, 0), // 15
        intArrayOf(4, 3, 3, 3, 2, 1, 1, 1, 0), // 16
        intArrayOf(4, 3, 3, 3, 2, 1, 1, 1, 1), // 17
        intArrayOf(4, 3, 3, 3, 3, 1, 1, 1, 1), // 18
        intArrayOf(4, 3, 3, 3, 3, 2, 1, 1, 1), // 19
        intArrayOf(4, 3, 3, 3, 3, 2, 2, 1, 1)  // 20
    )

    private val CANTRIPS_BY_CLASS: Map<String, IntArray> = mapOf(
        "bard"             to intArrayOf(2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4),
        "cleric"           to intArrayOf(3, 3, 3, 4, 4, 4, 4, 4, 4, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5),
        "druid"            to intArrayOf(2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4),
        "paladin"          to intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        "ranger"           to intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        "sorcerer"         to intArrayOf(4, 4, 4, 5, 5, 5, 5, 5, 5, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6),
        "warlock"          to intArrayOf(2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4),
        "wizard"           to intArrayOf(3, 3, 3, 4, 4, 4, 4, 4, 4, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 5),
        "artificer"        to intArrayOf(2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4),
        "eldritch_knight"  to intArrayOf(0, 0, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3),
        "arcane_trickster" to intArrayOf(0, 0, 3, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4)
    )

    private val KNOWN_SPELLS_BY_CLASS: Map<String, IntArray> = mapOf(
        "bard"             to intArrayOf(4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 15, 16, 18, 19, 19, 20, 22, 22, 22),
        "ranger"           to intArrayOf(0, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11),
        "sorcerer"         to intArrayOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 12, 13, 13, 14, 14, 15, 15, 15, 15),
        "warlock"          to intArrayOf(2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 11, 11, 12, 12, 13, 13, 14, 14, 15, 15),
        "eldritch_knight"  to intArrayOf(0, 0, 3, 4, 4, 4, 5, 6, 6, 7, 8, 8, 9, 10, 10, 11, 11, 11, 12, 13),
        "arcane_trickster" to intArrayOf(0, 0, 3, 4, 4, 4, 5, 6, 6, 7, 8, 8, 9, 10, 10, 11, 11, 11, 12, 13)
    )

    private val CLASS_ALIASES: Map<String, String> = mapOf(
        "artificer" to "artificer", "artefice" to "artificer",
        "barbarian" to "barbarian", "barbaro" to "barbarian",
        "bard" to "bard", "bardo" to "bard",
        "cleric" to "cleric", "chierico" to "cleric",
        "druid" to "druid", "druido" to "druid",
        "fighter" to "fighter", "guerriero" to "fighter",
        "monk" to "monk", "monaco" to "monk",
        "paladin" to "paladin", "paladino" to "paladin",
        "ranger" to "ranger",
        "rogue" to "rogue", "ladro" to "rogue",
        "sorcerer" to "sorcerer", "stregone" to "sorcerer",
        "warlock" to "warlock",
        "wizard" to "wizard", "mago" to "wizard"
    )

    fun canonicalClassId(className: String, catalog: MergedCharacterCatalog? = null): String {
        val clean = className.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty()) return ""
        CLASS_ALIASES[clean]?.let { return it }
        catalog?.findClassByName(className)?.id?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }?.let {
            return CLASS_ALIASES[it] ?: it
        }
        return clean
    }

    fun thirdCasterKey(subclassName: String): String? {
        val clean = subclassName.trim().lowercase(Locale.ROOT)
        return when {
            clean == "eldritch knight" || clean == "eldritch_knight" || clean == "cavaliere mistico" -> "eldritch_knight"
            clean == "arcane trickster" || clean == "arcane_trickster" || clean == "mistificatore arcano" -> "arcane_trickster"
            else -> null
        }
    }

    fun isThirdCasterSubclass(subclassName: String): Boolean = thirdCasterKey(subclassName) != null

    fun hasAutoTrackedSpellSlots(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog
    ): Boolean = hasAutoTrackedSpellSlots(sheet.effectiveHitDice, catalog, sheet.autoSyncCompendium)

    fun hasAutoTrackedSpellSlots(
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog,
        autoSyncCompendium: Boolean
    ): Boolean {
        if (!autoSyncCompendium || catalog.classes.isEmpty()) return false
        val casters = classEntries.filter { it.isSpellcaster }
        if (casters.isEmpty()) return false
        return casters.none { it.isCustomClass || catalog.findClassByName(it.className) == null }
    }

    /**
     * Returns standard 5e cantrips & known spells limits for a spellcasting class entry at its current level,
     * or null if the class is not a recognized standard caster (so custom classes keep user values).
     */
    fun computeClassSpellLimits(
        entry: HitDieEntry,
        catalog: MergedCharacterCatalog? = null
    ): ClassSpellLimits? {
        if (!entry.isSpellcaster || entry.isCustomClass) return null
        val lvl = entry.count.coerceIn(1, 20)
        val thirdKey = thirdCasterKey(entry.subclassName)
        val key = thirdKey ?: canonicalClassId(entry.className, catalog)
        val cantripTable = CANTRIPS_BY_CLASS[key] ?: return null
        val cantrips = cantripTable[lvl - 1]
        val known = if (entry.isPreparedCaster) null else KNOWN_SPELLS_BY_CLASS[key]?.get(lvl - 1)
        return ClassSpellLimits(cantrips = cantrips, knownSpells = known)
    }

    fun pactMagicInfo(
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog? = null
    ): PactMagicInfo? {
        val totalWarlockLevel = classEntries
            .filter { it.isSpellcaster && !it.isCustomClass && canonicalClassId(it.className, catalog) == "warlock" }
            .sumOf { it.count.coerceIn(1, 20) }
            .coerceIn(0, 20)
        if (totalWarlockLevel <= 0) return null
        val pactCount = when {
            totalWarlockLevel == 1 -> 1
            totalWarlockLevel <= 10 -> 2
            totalWarlockLevel <= 16 -> 3
            else -> 4
        }
        val pactSlotLevel = when {
            totalWarlockLevel <= 2 -> 1
            totalWarlockLevel <= 4 -> 2
            totalWarlockLevel <= 6 -> 3
            totalWarlockLevel <= 8 -> 4
            else -> 5
        }
        return PactMagicInfo(slotLevel = pactSlotLevel, maxSlots = pactCount)
    }

    fun effectivePactMagicInfo(
        sheet: CharacterSheet,
        catalog: MergedCharacterCatalog? = null
    ): PactMagicInfo? {
        val base = pactMagicInfo(sheet.effectiveHitDice, catalog) ?: return null
        val useDelta = if (catalog != null) {
            hasAutoTrackedSpellSlots(sheet, catalog)
        } else {
            sheet.autoSyncCompendium && sheet.spellcastingClasses.none { it.isCustomClass }
        }
        return when {
            useDelta && sheet.pactSlotMaxBonus != 0 ->
                base.copy(maxSlots = (base.maxSlots + sheet.pactSlotMaxBonus).coerceIn(0, 99))
            sheet.pactSlotMaxOverride != null ->
                base.copy(maxSlots = sheet.pactSlotMaxOverride.coerceIn(0, 99))
            else -> base
        }
    }

    fun mysticArcanumLevels(
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog? = null
    ): List<Int> {
        val totalWarlockLevel = classEntries
            .filter { it.isSpellcaster && !it.isCustomClass && canonicalClassId(it.className, catalog) == "warlock" }
            .sumOf { it.count.coerceIn(1, 20) }
        return buildList {
            if (totalWarlockLevel >= 11) add(6)
            if (totalWarlockLevel >= 13) add(7)
            if (totalWarlockLevel >= 15) add(8)
            if (totalWarlockLevel >= 17) add(9)
        }
    }

    /**
     * Computes base standard 5e spell slot maximums (levels 1..9) across all non-Warlock, non-custom
     * spellcasting classes, supporting single-class full/half/third casters and 5e multiclassing rules.
     */
    fun computeBaseSpellSlots(
        classEntries: List<HitDieEntry>,
        catalog: MergedCharacterCatalog? = null
    ): Map<Int, Int> {
        val slotMax = IntArray(9)

        val casters = classEntries.filter { it.isSpellcaster && !it.isCustomClass }
        val standardCasters = mutableListOf<Pair<HitDieEntry, String>>()

        casters.forEach { entry ->
            val clsId = canonicalClassId(entry.className, catalog)
            if (clsId != "warlock") {
                standardCasters.add(entry to clsId)
            }
        }

        if (standardCasters.size == 1) {
            val (entry, clsId) = standardCasters.first()
            val lvl = entry.count.coerceIn(1, 20)
            val thirdKey = thirdCasterKey(entry.subclassName)
            val effectiveLevel = when {
                thirdKey != null -> if (lvl < 3) 0 else (lvl + 2) / 3
                clsId == "artificer" && entry.isHalfCaster -> (lvl + 1) / 2
                (clsId == "paladin" && entry.isHalfCaster) || clsId == "ranger" || entry.isHalfCaster -> if (lvl < 2) 0 else (lvl + 1) / 2
                else -> lvl
            }.coerceIn(0, 20)
            val row = STANDARD_SLOTS[effectiveLevel]
            for (i in 0 until 9) slotMax[i] += row[i]
        } else if (standardCasters.size > 1) {
            var effectiveLevel = 0
            standardCasters.forEach { (entry, clsId) ->
                val lvl = entry.count.coerceIn(1, 20)
                val thirdKey = thirdCasterKey(entry.subclassName)
                effectiveLevel += when {
                    thirdKey != null -> lvl / 3
                    clsId == "artificer" && entry.isHalfCaster -> (lvl + 1) / 2
                    (clsId == "paladin" && entry.isHalfCaster) || clsId == "ranger" || entry.isHalfCaster -> lvl / 2
                    else -> lvl
                }
            }
            val row = STANDARD_SLOTS[effectiveLevel.coerceIn(0, 20)]
            for (i in 0 until 9) slotMax[i] += row[i]
        }

        return (1..9).associateWith { spellLevel -> slotMax[spellLevel - 1] }
    }

    /**
     * Computes combined standard 5e spell slots (levels 1..9) across all non-Warlock spellcasting
     * classes, applying optional signed manual deltas ([slotMaxBonuses]).
     * Warlock Pact Magic slots are tracked separately via [pactMagicInfo].
     * Existing `used` slot counts are preserved and clamped to the new maximums.
     */
    fun computeSpellSlots(
        classEntries: List<HitDieEntry>,
        existingSlots: Map<String, SpellSlot>,
        catalog: MergedCharacterCatalog? = null,
        slotMaxBonuses: Map<String, Int> = emptyMap()
    ): Map<String, SpellSlot> {
        val baseByLevel = computeBaseSpellSlots(classEntries, catalog)
        return (1..9).associate { spellLevel ->
            val key = spellLevel.toString()
            val baseMax = baseByLevel[spellLevel] ?: 0
            val max = (baseMax + (slotMaxBonuses[key] ?: 0)).coerceIn(0, 99)
            val prevUsed = existingSlots[key]?.used ?: 0
            key to SpellSlot(max = max, used = prevUsed.coerceIn(0, max))
        }
    }
}
