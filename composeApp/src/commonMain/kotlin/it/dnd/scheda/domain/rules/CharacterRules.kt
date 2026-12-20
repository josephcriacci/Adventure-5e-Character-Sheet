package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.CompendiumDefenseGrant
import it.dnd.scheda.domain.model.CompendiumEquipment
import it.dnd.scheda.domain.model.CompendiumSenseGrant
import it.dnd.scheda.domain.model.CompendiumSpeedModifier
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.domain.model.HitDieEntry
import it.dnd.scheda.domain.model.SpellItem
import it.dnd.scheda.domain.model.ToolProficiency
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import java.text.Collator
import java.util.Locale
import kotlin.math.floor
import kotlin.random.Random

data class FightingStyleStatus(
    val styleId: String,
    val active: Boolean,
    val activeDetail: String = "",
    val inactiveReasonKey: String = ""
)

data class WeaponFightingStyleBonus(
    val attackBonus: Int = 0,
    val damageBonus: Int = 0,
    val thrownRangedDamageBonus: Int = 0
)

data class UnarmedStrikeProfile(
    val dice: String,
    val damageType: String,
    val attackAbility: String,
    val damageAbility: String,
    val usesMartialArts: Boolean,
    val usesUnarmedFighting: Boolean
)

object CharacterRules {
    fun proficiencyBonusForLevel(totalLevel: Int): Int =
        2 + ((totalLevel.coerceIn(1, 20) - 1) / 4)

    fun modifier(score: Int): Int = floor((score - 10) / 2.0).toInt()

    fun formatModifier(value: Int): String = if (value >= 0) "+$value" else value.toString()

    fun baseAbilityScore(sheet: CharacterSheet, key: String): Int =
        (sheet.stats[key] ?: 10).coerceAtLeast(1)

    fun tempAbilityBonus(sheet: CharacterSheet, key: String): Int =
        sheet.tempStatBonuses[key] ?: 0

    fun isItemAttunementSatisfied(item: EquipmentItem): Boolean =
        !item.requiresAttunement || item.attuned

    fun areItemMagicBonusesActive(item: EquipmentItem): Boolean =
        item.equipped && isItemAttunementSatisfied(item)

    fun effectiveArmorExtraAcBonus(item: EquipmentItem): Int =
        if (item.type == "Armor" && isItemAttunementSatisfied(item)) item.armorClass else 0

    fun effectiveShieldAcBonus(item: EquipmentItem): Int = when {
        item.type != "Shield" -> 0
        isItemAttunementSatisfied(item) -> item.armorClass
        else -> minOf(2, item.armorClass)
    }

    fun equipmentAbilityBonus(sheet: CharacterSheet, key: String): Int =
        sheet.equipment.filter { areItemMagicBonusesActive(it) }.sumOf { it.abilityScoreBonuses[key] ?: 0 }

    fun equipmentAbilityMinimum(sheet: CharacterSheet, key: String): Int =
        sheet.equipment.filter { areItemMagicBonusesActive(it) }.maxOfOrNull { it.abilityScoreMinimums[key] ?: 0 } ?: 0

    fun equipmentAllSavesBonus(sheet: CharacterSheet): Int =
        sheet.equipment.filter { areItemMagicBonusesActive(it) }.sumOf { it.allSavesBonus }

    fun equipmentAllChecksBonus(sheet: CharacterSheet): Int =
        sheet.equipment.filter { areItemMagicBonusesActive(it) }.sumOf { it.allChecksBonus }

    fun equipmentSkillBonus(sheet: CharacterSheet, skillIndex: Int): Int =
        sheet.equipment.filter { areItemMagicBonusesActive(it) }.sumOf { it.skillBonuses[skillIndex] ?: 0 }

    fun equipmentPassiveAcBonus(sheet: CharacterSheet): Int {
        val wearingArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }
        return sheet.equipment
            .filter { areItemMagicBonusesActive(it) && it.acBonus != 0 }
            .filterNot { it.acBonusRequiresUnarmored && (wearingArmor || wieldingShield) }
            .sumOf { it.acBonus }
    }

    fun equipmentBestUnarmoredAcBase(sheet: CharacterSheet): Int =
        sheet.equipment
            .filter { areItemMagicBonusesActive(it) && it.unarmoredAcBase > 0 }
            .maxOfOrNull { it.unarmoredAcBase } ?: 0

    fun effectiveAbilityScore(sheet: CharacterSheet, key: String): Int {
        val raw = (baseAbilityScore(sheet, key) + tempAbilityBonus(sheet, key) + equipmentAbilityBonus(sheet, key)).coerceAtLeast(1)
        val minFloor = equipmentAbilityMinimum(sheet, key)
        return maxOf(raw, minFloor)
    }

    fun abilityModifier(sheet: CharacterSheet, key: String): Int =
        modifier(effectiveAbilityScore(sheet, key))

    fun abilityName(key: String, strings: AppStrings = StringsEn): String = strings.abilityName(key)

    fun abilityKeyFromName(name: String): String {
        val idx = DnDConstants.ABILITY_NAMES.indexOfFirst { it.equals(name.trim(), ignoreCase = true) }
        if (idx >= 0) return DnDConstants.ABILITY_KEYS[idx]
        return when (name.trim().lowercase(Locale.ROOT)) {
            "str", "for", "forza" -> "str"
            "dex", "des", "destrezza" -> "dex"
            "con", "cos", "costituzione" -> "con"
            "int", "intelligenza" -> "int"
            "wis", "sag", "saggezza" -> "wis"
            "cha", "car", "carisma" -> "cha"
            else -> "str"
        }
    }

    fun abilityModifierByName(sheet: CharacterSheet, name: String): Int {
        val key = abilityKeyFromName(name)
        return abilityModifier(sheet, key)
    }

    fun skillProficiencyLevel(sheet: CharacterSheet, index: Int): Int {
        return (sheet.skills[index.toString()] ?: 0).coerceIn(0, 3)
    }

    fun skillProficiencyBonus(level: Int, proficiencyBonus: Int): Int = when (level) {
        1 -> proficiencyBonus / 2
        2 -> proficiencyBonus
        3 -> proficiencyBonus * 2
        else -> 0
    }

    fun hasJackOfAllTrades(sheet: CharacterSheet): Boolean {
        return sheet.features.any { feat ->
            val tag = feat.sourceTag.trim().lowercase(Locale.ROOT)
            val name = feat.name.trim().lowercase(Locale.ROOT)
            tag.endsWith(":jack_of_all_trades") || name == "jack of all trades" || name == "factotum"
        }
    }

    fun effectiveSkillProficiencyLevel(sheet: CharacterSheet, index: Int): Int {
        val manual = skillProficiencyLevel(sheet, index)
        return if (manual > 0) manual else if (hasJackOfAllTrades(sheet)) 1 else 0
    }

    fun skillBonus(sheet: CharacterSheet, index: Int): Int {
        val abilityKey = DnDConstants.SKILL_ABILITIES[index]
        val baseMod = abilityModifier(sheet, abilityKey)
        val level = effectiveSkillProficiencyLevel(sheet, index)
        return baseMod + skillProficiencyBonus(level, sheet.proficiency) +
            equipmentAllChecksBonus(sheet) + equipmentSkillBonus(sheet, index)
    }

    fun toolProficiencyBonus(sheet: CharacterSheet, tool: ToolProficiency): Int {
        val rawLevel = tool.proficiencyLevel.coerceIn(0, 3)
        val effectiveLevel = if (rawLevel > 0) rawLevel else if (hasJackOfAllTrades(sheet)) 1 else 0
        val profBonus = skillProficiencyBonus(effectiveLevel, sheet.proficiency)
        val abilMod = if (tool.abilityKey in DnDConstants.ABILITY_KEYS) {
            abilityModifier(sheet, tool.abilityKey)
        } else {
            0
        }
        return abilMod + profBonus + equipmentAllChecksBonus(sheet)
    }

    fun skillsForAbilitySorted(abilityKey: String, strings: AppStrings = StringsEn): List<Int> {
        val collator = Collator.getInstance(strings.locale)
        return DnDConstants.SKILL_ABILITIES.indices
            .filter { DnDConstants.SKILL_ABILITIES[it] == abilityKey }
            .sortedWith { a, b -> collator.compare(strings.skillName(a), strings.skillName(b)) }
    }

    fun savingThrowBonus(sheet: CharacterSheet, abilityKey: String): Int {
        val baseMod = abilityModifier(sheet, abilityKey)
        val prof = if (sheet.saves[abilityKey] == true) sheet.proficiency else 0
        return baseMod + prof + equipmentAllSavesBonus(sheet)
    }

    fun passivePerception(sheet: CharacterSheet): Int {
        val perceptionIndex = 12 // Perception
        return 10 + skillBonus(sheet, perceptionIndex)
    }

    fun passiveInsight(sheet: CharacterSheet): Int = 10 + skillBonus(sheet, 9) // Insight

    fun passiveInvestigation(sheet: CharacterSheet): Int = 10 + skillBonus(sheet, 5) // Investigation

    fun passiveSenseScore(sheet: CharacterSheet, mode: Int): Int = when (mode) {
        0 -> passivePerception(sheet)
        1 -> passiveInsight(sheet)
        else -> passiveInvestigation(sheet)
    }

    fun initiativeTotal(sheet: CharacterSheet): Int {
        return abilityModifier(sheet, "dex") + sheet.initiativeBonus + equipmentAllChecksBonus(sheet)
    }

    fun defaultDexterityCap(category: String): Int = when (category) {
        "Medium" -> 2
        "Heavy" -> 0
        else -> -1
    }

    fun defaultArmorBase(category: String): Int = when (category) {
        "Medium" -> 13
        "Heavy" -> 16
        "Light" -> 11
        "Special" -> 10
        else -> 0
    }

    fun isDefensiveType(type: String): Boolean = type == "Armor" || type == "Shield"

    fun isWearableTabType(type: String): Boolean = isDefensiveType(type) || type == "Wearable"

    fun wearableSlotKey(type: String, category: String): String = when (type) {
        "Armor" -> "Armor"
        "Shield" -> "Shield"
        else -> category.takeIf { it in DnDConstants.WEARABLE_CATEGORIES } ?: "OtherWearable"
    }

    fun wearableSlotKey(item: EquipmentItem): String = wearableSlotKey(item.type, item.category)

    fun wearableSlotKey(item: CompendiumEquipment): String = wearableSlotKey(item.type, item.category)

    fun hasAnyPassiveBonuses(
        acBonus: Int,
        unarmoredAcBase: Int,
        allSavesBonus: Int,
        allChecksBonus: Int,
        skillBonuses: Map<Int, Int>,
        abilityScoreMinimums: Map<String, Int>,
        abilityScoreBonuses: Map<String, Int>,
        senseGrants: List<CompendiumSenseGrant>,
        defenseGrants: List<CompendiumDefenseGrant>,
        speedModifiers: List<CompendiumSpeedModifier>
    ): Boolean = acBonus != 0 ||
        unarmoredAcBase > 0 ||
        allSavesBonus != 0 ||
        allChecksBonus != 0 ||
        skillBonuses.isNotEmpty() ||
        abilityScoreMinimums.isNotEmpty() ||
        abilityScoreBonuses.isNotEmpty() ||
        senseGrants.isNotEmpty() ||
        defenseGrants.isNotEmpty() ||
        speedModifiers.isNotEmpty()

    fun hasAnyPassiveBonuses(item: EquipmentItem): Boolean = hasAnyPassiveBonuses(
        item.acBonus, item.unarmoredAcBase, item.allSavesBonus, item.allChecksBonus,
        item.skillBonuses, item.abilityScoreMinimums, item.abilityScoreBonuses,
        item.senseGrants, item.defenseGrants, item.speedModifiers
    )

    fun passiveBonusTags(
        acBonus: Int,
        acBonusRequiresUnarmored: Boolean,
        unarmoredAcBase: Int,
        allSavesBonus: Int,
        allChecksBonus: Int,
        skillBonuses: Map<Int, Int>,
        abilityScoreMinimums: Map<String, Int>,
        abilityScoreBonuses: Map<String, Int>,
        senseGrants: List<CompendiumSenseGrant>,
        defenseGrants: List<CompendiumDefenseGrant>,
        speedModifiers: List<CompendiumSpeedModifier>,
        distanceUnit: DistanceUnit,
        strings: AppStrings
    ): List<String> = buildList {
        if (unarmoredAcBase > 0) {
            add("${strings.summaryAcShort} $unarmoredAcBase+${strings.abilityShort("dex")}")
        }
        if (acBonus != 0) {
            val base = "${formatModifier(acBonus)} ${strings.summaryAcShort}"
            add(if (acBonusRequiresUnarmored) "$base*" else base)
        }
        if (allSavesBonus != 0) {
            add("${formatModifier(allSavesBonus)} ${strings.passiveAllSavesShort}")
        }
        if (allChecksBonus != 0) {
            add("${formatModifier(allChecksBonus)} ${strings.passiveAllChecksShort}")
        }
        skillBonuses.toSortedMap().forEach { (idx, bonus) ->
            if (idx in DnDConstants.SKILL_NAMES.indices && bonus != 0) {
                add("${strings.skillName(idx)} ${formatModifier(bonus)}")
            }
        }
        abilityScoreMinimums.forEach { (key, minVal) ->
            if (key in DnDConstants.ABILITY_KEYS && minVal > 0) {
                add("${strings.abilityShort(key)} ${strings.passiveMinScoreShort} $minVal")
            }
        }
        abilityScoreBonuses.forEach { (key, delta) ->
            if (key in DnDConstants.ABILITY_KEYS && delta != 0) {
                add("${strings.abilityShort(key)} ${formatModifier(delta)}")
            }
        }
        senseGrants.forEach { sg ->
            val rangeVal = if (sg.bonusCells > 0) "+${distanceUnit.format(sg.bonusCells, includeUnit = true, strings = strings)}"
            else distanceUnit.format(sg.rangeCells, includeUnit = true, strings = strings)
            add("${strings.senseName(sg.sense)} $rangeVal")
        }
        defenseGrants.forEach { dg ->
            val valName = if (dg.kind == "condition_immunity") {
                strings.conditionImmunityName(dg.value)
            } else {
                strings.damageTypeName(dg.value)
            }
            val prefix = when (dg.kind) {
                "resistance" -> strings.pdfResistancesPrefix
                "immunity" -> strings.pdfImmunitiesPrefix
                "vulnerability" -> strings.pdfVulnerabilitiesPrefix
                "condition_immunity" -> strings.pdfConditionImmunitiesPrefix
                else -> dg.kind
            }
            add("$prefix: $valName")
        }
        speedModifiers.forEach { sm ->
            if (sm.walkBonusCells != 0) {
                add("${strings.speedLabel(0)} ${distanceUnit.formatSigned(sm.walkBonusCells, includeUnit = true, strings = strings)}")
            }
            if (sm.swimSpeedCells != 0) {
                val v = if (sm.swimSpeedCells < 0) strings.speedEqualWalkShort else distanceUnit.format(sm.swimSpeedCells, includeUnit = true, strings = strings)
                add("${strings.pdfSwimShort} $v")
            }
            if (sm.climbSpeedCells != 0) {
                val v = if (sm.climbSpeedCells < 0) strings.speedEqualWalkShort else distanceUnit.format(sm.climbSpeedCells, includeUnit = true, strings = strings)
                add("${strings.speedLabel(2).substringAfter("· ").trim()} $v")
            }
            if (sm.flySpeedCells != 0) {
                val v = if (sm.flySpeedCells < 0) strings.speedEqualWalkShort else distanceUnit.format(sm.flySpeedCells, includeUnit = true, strings = strings)
                add("${strings.pdfFlyShort} $v")
            }
        }
    }

    fun passiveBonusTags(item: EquipmentItem, distanceUnit: DistanceUnit, strings: AppStrings): List<String> =
        passiveBonusTags(
            item.acBonus, item.acBonusRequiresUnarmored, item.unarmoredAcBase,
            item.allSavesBonus, item.allChecksBonus, item.skillBonuses,
            item.abilityScoreMinimums, item.abilityScoreBonuses,
            item.senseGrants, item.defenseGrants, item.speedModifiers,
            distanceUnit, strings
        )

    fun passiveBonusTags(item: CompendiumEquipment, distanceUnit: DistanceUnit, strings: AppStrings): List<String> =
        passiveBonusTags(
            item.acBonus, item.acBonusRequiresUnarmored, item.unarmoredAcBase,
            item.allSavesBonus, item.allChecksBonus, item.skillBonuses,
            item.abilityScoreMinimums, item.abilityScoreBonuses,
            item.senseGrants, item.defenseGrants, item.speedModifiers,
            distanceUnit, strings
        )

    private val WEAPON_MAGIC_SUFFIX_REGEX = Regex("""\s*[+-]\d+\s*$""")

    private fun normalizeWeaponProfName(raw: String): String {
        val base = raw.trim()
            .replace(WEAPON_MAGIC_SUFFIX_REGEX, "")
            .trim()
            .lowercase(Locale.ROOT)
        return when (base) {
            "crossbow, light" -> "light crossbow"
            "crossbow, hand" -> "hand crossbow"
            "crossbow, heavy" -> "heavy crossbow"
            else -> base
        }
    }

    private val UNARMED_STRIKE_NAMES = setOf(
        "unarmed strike",
        "colpo senz'armi",
        "colpo senz’armi",
        "colpo disarmato",
        "attacco senz'armi",
        "attacco disarmato"
    )

    fun isUnarmedStrike(item: EquipmentItem): Boolean {
        if (item.type != "Weapon") return false
        if (item.sourceTag.trim().lowercase(Locale.ROOT) == "eq:unarmed_strike") return true
        return normalizeWeaponProfName(item.name) in UNARMED_STRIKE_NAMES
    }

    private val SINGLE_DIE_REGEX = Regex("""^1\s*[dD]\s*(\d+)$""")
    private val MONK_SHORTSWORD_NAMES = setOf("shortsword", "spada corta")

    fun isFinesseWeapon(item: EquipmentItem): Boolean =
        item.type == "Weapon" && hasWeaponProperty(item, "finesse", "accurat")

    fun isMonkWeapon(item: EquipmentItem): Boolean {
        if (item.type != "Weapon" || isUnarmedStrike(item) || item.attackType != "Melee") return false
        if (item.twoHanded) return false
        if (hasWeaponProperty(item, "heavy", "pesant", "two-handed", "two handed", "due mani")) return false
        val isSimple = item.category == "Simple"
        val isShortsword = normalizeWeaponProfName(item.name) in MONK_SHORTSWORD_NAMES
        return isSimple || isShortsword
    }

    fun monkMartialArtsDie(sheet: CharacterSheet): Int {
        val monkLevelFromClasses = sheet.effectiveHitDice
            .filter { entry ->
                val lower = entry.className.trim().lowercase(Locale.ROOT)
                lower == "monk" || lower == "monaco"
            }
            .sumOf { it.count.coerceAtLeast(0) }
        val monkLevel = if (monkLevelFromClasses > 0) {
            monkLevelFromClasses
        } else {
            val hasMartialArtsFeature = sheet.features.any { feat ->
                val tag = feat.sourceTag.trim().lowercase(Locale.ROOT)
                val name = feat.name.trim().lowercase(Locale.ROOT)
                tag.endsWith(":martial_arts") || name == "martial arts" || name == "arti marziali"
            }
            if (hasMartialArtsFeature) sheet.totalLevel else 0
        }
        val wearingArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }
        if (monkLevel <= 0 || wearingArmor || wieldingShield) return 0
        return when {
            monkLevel >= 17 -> 10
            monkLevel >= 11 -> 8
            monkLevel >= 5 -> 6
            else -> 4
        }
    }

    fun effectiveUnarmedStrikeProfile(sheet: CharacterSheet, item: EquipmentItem): UnarmedStrikeProfile {
        val martialArtsDie = monkMartialArtsDie(sheet)
        val martialArtsActive = martialArtsDie > 0
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }

        val unarmedStyleActive = "unarmed_fighting" in activeFightingStyleIds(sheet)
        val heldWeapons = sheet.equipment.filter { it.equipped && it.type == "Weapon" && !isUnarmedStrike(it) }
        val handsFree = heldWeapons.isEmpty() && !wieldingShield
        val unarmedStyleDie = when {
            !unarmedStyleActive -> 0
            handsFree -> 8
            else -> 6
        }

        val bestDie = maxOf(martialArtsDie, unarmedStyleDie)
        val finalDice = when {
            item.manualDiceOverride && item.dice.isNotBlank() -> item.dice.trim()
            bestDie > 0 -> "1d$bestDie"
            item.dice.isNotBlank() -> item.dice.trim()
            else -> "1"
        }
        val finalDamageType = if (item.damageType != DnDConstants.DAMAGE_TYPE_NONE) item.damageType else "Bludgeoning"
        val bestStrDex = if (abilityModifier(sheet, "dex") > abilityModifier(sheet, "str")) "Dexterity" else "Strength"
        val effAtkAbility = if (martialArtsActive && !item.manualAttackAbilityOverride) {
            bestStrDex
        } else {
            item.attackAbility
        }
        val effDmgAbility = if (martialArtsActive && !item.manualDamageAbilityOverride) {
            bestStrDex
        } else {
            item.damageAbility
        }

        return UnarmedStrikeProfile(
            dice = finalDice,
            damageType = finalDamageType,
            attackAbility = effAtkAbility,
            damageAbility = effDmgAbility,
            usesMartialArts = martialArtsActive && martialArtsDie >= unarmedStyleDie,
            usesUnarmedFighting = unarmedStyleActive && unarmedStyleDie > martialArtsDie
        )
    }

    fun effectiveWeaponProfile(sheet: CharacterSheet, item: EquipmentItem): UnarmedStrikeProfile {
        if (isUnarmedStrike(item)) return effectiveUnarmedStrikeProfile(sheet, item)
        val finesse = isFinesseWeapon(item)
        val maDie = monkMartialArtsDie(sheet)
        val monkActive = maDie > 0 && isMonkWeapon(item)
        val autoAbilityAllowed = finesse || monkActive
        val bestStrDex = if (abilityModifier(sheet, "dex") > abilityModifier(sheet, "str")) "Dexterity" else "Strength"
        val effAtkAbility = if (autoAbilityAllowed && !item.manualAttackAbilityOverride) bestStrDex else item.attackAbility
        val effDmgAbility = if (autoAbilityAllowed && !item.manualDamageAbilityOverride) bestStrDex else item.damageAbility
        val rawDice = item.dice.trim()
        val effDice = if (monkActive && !item.manualDiceOverride) {
            val match = SINGLE_DIE_REGEX.matchEntire(rawDice)
            val baseSides = match?.groupValues?.get(1)?.toIntOrNull()
            if (baseSides != null && maDie > baseSides) "1d$maDie" else rawDice
        } else {
            rawDice
        }
        return UnarmedStrikeProfile(
            dice = effDice,
            damageType = item.damageType,
            attackAbility = effAtkAbility,
            damageAbility = effDmgAbility,
            usesMartialArts = monkActive,
            usesUnarmedFighting = false
        )
    }

    fun isWeaponProficient(sheet: CharacterSheet, item: EquipmentItem): Boolean {
        if (isUnarmedStrike(item)) return true
        val itemNorm = normalizeWeaponProfName(item.name)
        val matchesSpecific = sheet.otherWeaponProficiencies.any {
            val profNorm = normalizeWeaponProfName(it)
            profNorm.isNotEmpty() && profNorm == itemNorm
        }
        return (sheet.weaponProficiencies[item.category] == true) || item.manualProficient || matchesSpecific
    }

    fun isArmorProficient(sheet: CharacterSheet, item: EquipmentItem): Boolean {
        if (item.type == "Armor" && item.category == "Special") return true
        val cat = if (item.type == "Shield" || item.category == "Shield") "Shields" else item.category
        val matchesSpecific = sheet.otherArmorProficiencies.any {
            it.trim().equals(item.name.trim(), ignoreCase = true)
        }
        return (sheet.armorProficiencies[cat] == true) || item.manualProficient || matchesSpecific
    }

    fun maxAttunementSlots(sheet: CharacterSheet): Int {
        val artificerLevel = sheet.effectiveHitDice
            .filter { entry ->
                val lower = entry.className.trim().lowercase(Locale.ROOT)
                lower.contains("artificer") || lower.contains("artificiere")
            }
            .sumOf { it.count.coerceAtLeast(1) }
        return when {
            artificerLevel >= 18 -> 6
            artificerLevel >= 14 -> 5
            artificerLevel >= 10 -> 4
            else -> 3
        }
    }

    fun attunedItems(sheet: CharacterSheet): List<EquipmentItem> =
        sheet.equipment.filter { it.attuned }

    fun attunedCount(sheet: CharacterSheet): Int =
        sheet.equipment.count { it.attuned }

    fun nonProficientEquippedArmor(sheet: CharacterSheet): List<EquipmentItem> =
        sheet.equipment.filter { isDefensiveType(it.type) && it.equipped && !isArmorProficient(sheet, it) }

    fun hasArmorProficiencyPenalty(sheet: CharacterSheet): Boolean =
        nonProficientEquippedArmor(sheet).isNotEmpty()

    private val STEALTH_DISADV_TEXT_REGEX = Regex(
        "(?:Stealth|Furtivit[aà])\\s*:\\s*(?:Disadvantage|Svantaggio)",
        RegexOption.IGNORE_CASE
    )
    private val MIN_STRENGTH_TEXT_REGEX = Regex(
        "(?:Strength\\s+required|Forza\\s+richiesta)\\s*:\\s*(\\d+)",
        RegexOption.IGNORE_CASE
    )
    private val DWARF_RACE_REGEX = Regex(
        "\\b(?:dwarf|dwarven|nano|nani|nana)\\b",
        RegexOption.IGNORE_CASE
    )

    fun hasStealthDisadvantageInText(description: String): Boolean =
        STEALTH_DISADV_TEXT_REGEX.containsMatchIn(description)

    fun parseMinStrengthFromText(description: String): Int =
        MIN_STRENGTH_TEXT_REGEX.find(description)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0

    fun effectiveArmorStealthDisadvantage(item: EquipmentItem): Boolean =
        item.type == "Armor" &&
            item.category != "Special" &&
            (item.stealthDisadvantage || (!item.customText && hasStealthDisadvantageInText(item.description)))

    fun effectiveArmorMinStrength(item: EquipmentItem): Int {
        if (item.type != "Armor" || item.category == "Special") return 0
        if (item.minStrength > 0) return item.minStrength
        return if (!item.customText) parseMinStrengthFromText(item.description) else 0
    }

    fun stealthDisadvantageEquippedArmor(sheet: CharacterSheet): List<EquipmentItem> =
        sheet.equipment.filter { it.equipped && effectiveArmorStealthDisadvantage(it) }

    fun hasArmorStealthDisadvantage(sheet: CharacterSheet): Boolean =
        stealthDisadvantageEquippedArmor(sheet).isNotEmpty()

    fun isDwarfHeavyArmorSpeedExempt(sheet: CharacterSheet): Boolean {
        if (DWARF_RACE_REGEX.containsMatchIn(sheet.race)) return true
        return sheet.features.any { feat ->
            feat.category == "Racial Trait" && (
                feat.description.contains("not reduced by wearing heavy armor", ignoreCase = true) ||
                    feat.description.contains("non viene ridotta se indossi un'armatura pesante", ignoreCase = true)
                )
        }
    }

    fun underStrengthEquippedArmor(sheet: CharacterSheet): List<EquipmentItem> {
        val strScore = effectiveAbilityScore(sheet, "str")
        return sheet.equipment.filter { item ->
            if (!item.equipped) return@filter false
            val req = effectiveArmorMinStrength(item)
            req > 0 && strScore < req
        }
    }

    fun armorStrengthSpeedPenaltyCells(sheet: CharacterSheet): Int =
        if (underStrengthEquippedArmor(sheet).isNotEmpty() && !isDwarfHeavyArmorSpeedExempt(sheet)) 2 else 0

    fun isWeaponPenalizedByArmor(sheet: CharacterSheet, item: EquipmentItem): Boolean =
        hasArmorProficiencyPenalty(sheet) &&
            item.type == "Weapon" &&
            abilityKeyFromName(item.attackAbility) in setOf("str", "dex")

    fun armorEffectiveBase(sheet: CharacterSheet, item: EquipmentItem): Int {
        return if (item.category == "Special") {
            10 + abilityModifierByName(sheet, item.armorAbility)
        } else {
            if (item.armorBase > 0) item.armorBase else defaultArmorBase(item.category)
        }
    }

    fun armorClassBaseWithoutPassiveItems(sheet: CharacterSheet): Int {
        var armorBase = 10
        val dexMod = abilityModifier(sheet, "dex")
        var dexCap = -1
        var shieldBonus = 0
        var armorExtraBonus = 0
        var hasArmor = false

        for (item in sheet.equipment) {
            if (!isDefensiveType(item.type) || !item.equipped) continue
            if (item.type == "Armor") {
                val base = armorEffectiveBase(sheet, item)
                val itemDexCap = if (item.category == "Special") -1 else item.maxDexBonus
                val itemAcWithDex = base + (if (itemDexCap < 0) dexMod else minOf(dexMod, itemDexCap))
                val currentAcWithDex = armorBase + (if (dexCap < 0) dexMod else minOf(dexMod, dexCap))
                if (!hasArmor || itemAcWithDex > currentAcWithDex) {
                    armorBase = base
                    dexCap = itemDexCap
                    hasArmor = true
                }
                armorExtraBonus += effectiveArmorExtraAcBonus(item)
            } else if (item.type == "Shield") {
                shieldBonus += effectiveShieldAcBonus(item)
            }
        }
        val effectiveDex = if (dexCap < 0) dexMod else minOf(dexMod, dexCap)
        return armorBase + effectiveDex + shieldBonus + armorExtraBonus
    }

    private val POWERFUL_BUILD_TAGS = setOf(":powerful_build", ":equine_build", ":hippo_build", ":little_giant")
    private val POWERFUL_BUILD_NAMES = setOf(
        "powerful build", "corporatura possente",
        "equine build", "corporatura equina",
        "hippo build", "corporatura da ippopotamo",
        "little giant", "piccolo gigante"
    )
    private val POWERFUL_BUILD_RACE_KEYS = listOf(
        "bugbear", "centaur", "centauro", "firbolg", "giff", "goliath", "loxodon", "orc", "orco"
    )

    fun hasPowerfulBuild(sheet: CharacterSheet): Boolean {
        val byFeature = sheet.features.any { feat ->
            val tag = feat.sourceTag.trim().lowercase(Locale.ROOT)
            val name = feat.name.trim().lowercase(Locale.ROOT)
            POWERFUL_BUILD_TAGS.any { tag.endsWith(it) } || name in POWERFUL_BUILD_NAMES
        }
        if (byFeature) return true
        val raceLower = sheet.race.trim().lowercase(Locale.ROOT)
        if (raceLower.isEmpty() || raceLower.contains("half-orc") || raceLower.contains("mezzorco") || raceLower.contains("mezz'orco")) {
            return false
        }
        return POWERFUL_BUILD_RACE_KEYS.any { key ->
            raceLower == key || raceLower.startsWith("$key ") || raceLower.startsWith("$key(")
        }
    }

    private val FIGHTING_STYLE_ALIASES: Map<String, String> = mapOf(
        "archery" to "archery",
        "tiro con l'arco" to "archery",
        "tiro con l’arco" to "archery",
        "blind fighting" to "blind_fighting",
        "combattere alla cieca" to "blind_fighting",
        "defense" to "defense",
        "difesa" to "defense",
        "dueling" to "dueling",
        "duellare" to "dueling",
        "great weapon fighting" to "great_weapon_fighting",
        "combattere con armi possenti" to "great_weapon_fighting",
        "interception" to "interception",
        "intercettazione" to "interception",
        "protection" to "protection",
        "protezione" to "protection",
        "thrown weapon fighting" to "thrown_weapon_fighting",
        "combattere con armi da lancio" to "thrown_weapon_fighting",
        "two-weapon fighting" to "two_weapon_fighting",
        "two weapon fighting" to "two_weapon_fighting",
        "combattere con due armi" to "two_weapon_fighting",
        "unarmed fighting" to "unarmed_fighting",
        "combattere disarmato" to "unarmed_fighting",
        "mariner" to "mariner",
        "marinaio" to "mariner"
    )

    fun hasWeaponProperty(item: EquipmentItem, vararg keywords: String): Boolean {
        val props = item.properties.lowercase(Locale.ROOT)
        val desc = item.description.lowercase(Locale.ROOT)
        return keywords.any { kw ->
            val k = kw.lowercase(Locale.ROOT)
            props.contains(k) || (props.isEmpty() && desc.contains(k))
        }
    }

    fun activeFightingStyleIds(sheet: CharacterSheet): Set<String> {
        val result = linkedSetOf<String>()
        sheet.features.forEach { feat ->
            val tag = feat.sourceTag.trim().lowercase(Locale.ROOT)
            if (tag.startsWith("opt:")) {
                val parts = tag.split(":")
                if (parts.size >= 4 && (parts[2] == "fighting_style" || parts[2] == "additional_fighting_style")) {
                    val optId = parts[3]
                    if (optId in FIGHTING_STYLE_ALIASES.values) {
                        result.add(optId)
                    }
                }
            }
            val cleanName = feat.name.trim().lowercase(Locale.ROOT)
                .removePrefix("fighting style:")
                .removePrefix("stile di combattimento:")
                .trim()
            FIGHTING_STYLE_ALIASES[cleanName]?.let { result.add(it) }
        }
        return result
    }

    fun evaluateFightingStyles(sheet: CharacterSheet): List<FightingStyleStatus> {
        val styles = activeFightingStyleIds(sheet)
        if (styles.isEmpty()) return emptyList()

        val wearingArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val wearingHeavyArmor = sheet.equipment.any { it.equipped && it.type == "Armor" && it.category == "Heavy" }
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }
        val equippedWeapons = sheet.equipment.filter { it.equipped && it.type == "Weapon" && !isUnarmedStrike(it) }
        val equippedMelee = equippedWeapons.filter { it.attackType == "Melee" }
        val equippedRanged = equippedWeapons.filter { it.attackType == "Ranged" }
        val handsCompletelyFree = equippedWeapons.isEmpty() && !wieldingShield

        return styles.map { id ->
            when (id) {
                "defense" -> if (wearingArmor) {
                    FightingStyleStatus(id, active = true, activeDetail = "+1 CA")
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_armor")
                }
                "archery" -> if (equippedRanged.isNotEmpty()) {
                    FightingStyleStatus(id, active = true, activeDetail = "+2 TxC")
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_ranged")
                }
                "dueling" -> if (equippedWeapons.size == 1 && equippedMelee.size == 1 && !equippedMelee.first().twoHanded) {
                    FightingStyleStatus(id, active = true, activeDetail = "+2 dmg")
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_one_hand_melee")
                }
                "great_weapon_fighting" -> {
                    val hasValidGwfWeapon = equippedMelee.any { w ->
                        w.twoHanded || (hasWeaponProperty(w, "versatile") && !wieldingShield && equippedWeapons.size == 1)
                    }
                    if (hasValidGwfWeapon) {
                        FightingStyleStatus(id, active = true, activeDetail = "reroll 1–2")
                    } else {
                        FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_two_hand_melee")
                    }
                }
                "two_weapon_fighting" -> {
                    if (equippedMelee.count { !it.twoHanded } >= 2 && !wieldingShield) {
                        FightingStyleStatus(id, active = true, activeDetail = "+MOD")
                    } else {
                        FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_two_weapons")
                    }
                }
                "protection" -> if (wieldingShield) {
                    FightingStyleStatus(id, active = true)
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_shield")
                }
                "interception" -> if (wieldingShield || equippedWeapons.isNotEmpty()) {
                    FightingStyleStatus(id, active = true)
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_weapon_or_shield")
                }
                "thrown_weapon_fighting" -> if (equippedWeapons.any { hasWeaponProperty(it, "thrown", "lancio") }) {
                    FightingStyleStatus(id, active = true, activeDetail = "+2 dmg")
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_thrown")
                }
                "unarmed_fighting" -> FightingStyleStatus(
                    id,
                    active = true,
                    activeDetail = if (handsCompletelyFree) "1d8" else "1d6"
                )
                "blind_fighting" -> FightingStyleStatus(id, active = true, activeDetail = "10 ft")
                "mariner" -> if (!wearingHeavyArmor && !wieldingShield) {
                    FightingStyleStatus(id, active = true, activeDetail = "+1 CA")
                } else {
                    FightingStyleStatus(id, active = false, inactiveReasonKey = "needs_no_heavy_or_shield")
                }
                else -> FightingStyleStatus(id, active = true)
            }
        }
    }

    fun weaponFightingStyleBonus(sheet: CharacterSheet, item: EquipmentItem): WeaponFightingStyleBonus {
        if (item.type != "Weapon" || isUnarmedStrike(item)) return WeaponFightingStyleBonus()
        val styles = activeFightingStyleIds(sheet)
        if (styles.isEmpty()) return WeaponFightingStyleBonus()
        val equippedWeapons = sheet.equipment.filter { it.equipped && it.type == "Weapon" && !isUnarmedStrike(it) }
        val archeryAtk = if ("archery" in styles && item.attackType == "Ranged") 2 else 0
        val duelingDmg = if ("dueling" in styles && item.equipped && item.attackType == "Melee" && !item.twoHanded && equippedWeapons.size == 1) 2 else 0
        val isThrown = hasWeaponProperty(item, "thrown", "lancio")
        val thrownRangedDmg = if ("thrown_weapon_fighting" in styles && item.equipped && isThrown && item.attackType == "Ranged") 2 else 0
        val thrownMeleeHint = if ("thrown_weapon_fighting" in styles && item.equipped && isThrown && item.attackType == "Melee") 2 else 0
        return WeaponFightingStyleBonus(
            attackBonus = archeryAtk,
            damageBonus = duelingDmg + thrownRangedDmg,
            thrownRangedDamageBonus = thrownMeleeHint
        )
    }

    fun fightingStyleAcBonus(sheet: CharacterSheet): Int {
        val styles = activeFightingStyleIds(sheet)
        if (styles.isEmpty()) return 0
        val wearingArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val wearingHeavyArmor = sheet.equipment.any { it.equipped && it.type == "Armor" && it.category == "Heavy" }
        val wieldingShield = sheet.equipment.any { it.equipped && it.type == "Shield" }
        var bonus = 0
        if ("defense" in styles && wearingArmor) bonus += 1
        if ("mariner" in styles && !wearingHeavyArmor && !wieldingShield) bonus += 1
        return bonus
    }

    fun armorClassBase(sheet: CharacterSheet): Int {
        val rawBase = armorClassBaseWithoutPassiveItems(sheet)
        val hasArmor = sheet.equipment.any { it.equipped && it.type == "Armor" }
        val itemUnarmored = if (!hasArmor) equipmentBestUnarmoredAcBase(sheet) else 0
        val bestBase = if (!hasArmor && itemUnarmored > 10) {
            rawBase + (itemUnarmored - 10)
        } else {
            rawBase
        }
        return bestBase + equipmentPassiveAcBonus(sheet) + fightingStyleAcBonus(sheet)
    }

    fun armorClassTotal(sheet: CharacterSheet): Int {
        return armorClassBase(sheet) + sheet.tempAcBonus
    }

    fun totalEquipmentWeight(sheet: CharacterSheet): Long {
        var total = 0L
        for (item in sheet.equipment) {
            val qty = if (item.type == "Other" || item.type == "Consumable") {
                maxOf(0, item.quantity).toLong()
            } else {
                1L
            }
            total += maxOf(0, item.weight).toLong() * qty
        }
        return total
    }

    fun sizeCarryMultiplier(size: String): Double = when (size.trim()) {
        "Tiny" -> 0.5
        "Small", "Medium", "" -> 1.0
        "Large" -> 2.0
        "Huge" -> 4.0
        "Gargantuan" -> 8.0
        else -> 1.0
    }

    fun carryingCapacityPounds(sheet: CharacterSheet): Double {
        val strScore = effectiveAbilityScore(sheet, "str")
        val pbMult = if (hasPowerfulBuild(sheet)) 2.0 else 1.0
        return strScore * 15.0 * sizeCarryMultiplier(sheet.size) * pbMult
    }

    fun pushDragLiftPounds(sheet: CharacterSheet): Double {
        return carryingCapacityPounds(sheet) * 2.0
    }

    fun consumableTotalUses(item: EquipmentItem): Int {
        val qty = maxOf(0, item.quantity)
        if (qty <= 0) return 0
        val usesPerUnit = maxOf(1, item.usesPerUnit)
        val currentUsed = item.currentUnitUsed.coerceIn(0, usesPerUnit - 1)
        return (qty * usesPerUnit) - currentUsed
    }

    fun useConsumable(item: EquipmentItem): EquipmentItem {
        val qty = maxOf(0, item.quantity)
        if (qty <= 0) return item
        val usesPerUnit = maxOf(1, item.usesPerUnit)
        var nextUsed = item.currentUnitUsed.coerceIn(0, usesPerUnit - 1) + 1
        var nextQty = qty
        if (nextUsed >= usesPerUnit) {
            nextQty = maxOf(0, qty - 1)
            nextUsed = 0
        }
        return item.copy(quantity = nextQty, currentUnitUsed = nextUsed)
    }

    fun remainingCharges(item: EquipmentItem): Int {
        val max = maxOf(0, item.maxCharges)
        if (max <= 0) return 0
        return (max - maxOf(0, item.chargesUsed)).coerceIn(0, max)
    }

    fun spendCharge(item: EquipmentItem, amount: Int = 1): EquipmentItem {
        val max = maxOf(0, item.maxCharges)
        if (max <= 0) return item
        return item.copy(chargesUsed = (maxOf(0, item.chargesUsed) + maxOf(1, amount)).coerceIn(0, max))
    }

    fun regainCharges(item: EquipmentItem, amount: Int = 1): EquipmentItem {
        val max = maxOf(0, item.maxCharges)
        if (max <= 0) return item
        return item.copy(chargesUsed = (maxOf(0, item.chargesUsed) - maxOf(1, amount)).coerceIn(0, max))
    }

    fun rechargeItemFull(item: EquipmentItem): EquipmentItem {
        return item.copy(chargesUsed = 0)
    }

    private val DICE_FORMULA_REGEX = Regex("""^(\d+)\s*[dD]\s*(\d+)(?:\s*([+-])\s*(\d+))?$""")

    fun rollChargeRechargeAmount(formula: String, maxCharges: Int): Int {
        val max = maxOf(0, maxCharges)
        val clean = formula.trim().lowercase(Locale.ROOT)
        if (clean.isEmpty() || clean == "all" || clean == "tutte") return max
        clean.toIntOrNull()?.let { return it.coerceIn(0, max) }
        val match = DICE_FORMULA_REGEX.matchEntire(clean) ?: return max
        val count = match.groupValues[1].toIntOrNull()?.coerceIn(1, 50) ?: return max
        val sides = match.groupValues[2].toIntOrNull()?.coerceIn(2, 100) ?: return max
        val sign = match.groupValues[3]
        val mod = match.groupValues[4].toIntOrNull() ?: 0
        var total = 0
        repeat(count) {
            total += Random.nextInt(1, sides + 1)
        }
        if (sign == "+") total += mod
        else if (sign == "-") total -= mod
        return total.coerceIn(0, max)
    }

    fun effectiveFeatureClassId(sheet: CharacterSheet, feature: FeatureItem): String {
        if (feature.category != "Class Feature") return ""
        if (feature.classId.isNotBlank()) return feature.classId
        val classes = sheet.effectiveHitDice
        return classes.firstOrNull()?.id.orEmpty()
    }

    fun featureScalingLevel(sheet: CharacterSheet, feature: FeatureItem): Int {
        if (feature.category == "Class Feature") {
            val effectiveId = effectiveFeatureClassId(sheet, feature)
            val matchedClass = sheet.effectiveHitDice.firstOrNull { it.id == effectiveId }
            if (matchedClass != null) {
                return matchedClass.count.coerceIn(1, 20)
            }
        }
        return sheet.totalLevel.coerceIn(1, 20)
    }

    fun effectiveHpMax(sheet: CharacterSheet): Int =
        if (sheet.exhaustionLevel >= 4) maxOf(1, sheet.hpMax / 2) else sheet.hpMax

    fun effectiveFeatureValue(sheet: CharacterSheet, feature: FeatureItem): String {
        if (feature.valueByLevel.isEmpty()) return ""
        val scalingLvl = featureScalingLevel(sheet, feature)
        return feature.valueByLevel.entries
            .filter { it.key <= scalingLvl }
            .maxByOrNull { it.key }
            ?.value
            ?.trim()
            .orEmpty()
    }

    fun isFeatureUnlimited(sheet: CharacterSheet, feature: FeatureItem): Boolean {
        if (feature.isPassive || feature.unlimitedUses) return true
        if (feature.usesByLevel.isNotEmpty()) {
            val scalingLvl = featureScalingLevel(sheet, feature)
            val threshold = feature.usesByLevel.entries
                .filter { it.key <= scalingLvl }
                .maxByOrNull { it.key }
                ?.value
            if (threshold != null && threshold < 0) return true
        }
        return false
    }

    fun effectiveFeatureRecharge(sheet: CharacterSheet, feature: FeatureItem): String {
        if (feature.rechargeByLevel.isNotEmpty()) {
            val scalingLvl = featureScalingLevel(sheet, feature)
            val matched = feature.rechargeByLevel.entries
                .filter { it.key <= scalingLvl }
                .maxByOrNull { it.key }
                ?.value
            if (!matched.isNullOrBlank()) return matched
        }
        return feature.recharge
    }

    fun featureMaxUses(sheet: CharacterSheet, feature: FeatureItem): Int {
        if (isFeatureUnlimited(sheet, feature)) return 0
        val scalingLvl = featureScalingLevel(sheet, feature)
        val thresholdValue = if (feature.usesByLevel.isNotEmpty()) {
            feature.usesByLevel.entries
                .filter { it.key <= scalingLvl }
                .maxByOrNull { it.key }
                ?.value
        } else {
            null
        }
        if (thresholdValue != null) {
            if (thresholdValue < 0) return 0
            val extra = when (feature.useScaling) {
                "none", "thresholds" -> 0
                "proficiency", "pb" -> sheet.proficiency
                "proficiency_x2", "pb_x2" -> sheet.proficiency * 2
                "level" -> scalingLvl
                "half_level" -> scalingLvl / 2
                "half_level_up" -> (scalingLvl + 1) / 2
                "level_x5" -> scalingLvl * 5
                else -> abilityModifier(sheet, feature.useScaling)
            }
            return maxOf(1, thresholdValue + extra)
        }
        val base = maxOf(0, feature.baseUses)
        val bonus = when (feature.useScaling) {
            "none", "thresholds" -> 0
            "proficiency", "pb" -> sheet.proficiency
            "proficiency_x2", "pb_x2" -> sheet.proficiency * 2
            "level" -> scalingLvl
            "half_level" -> scalingLvl / 2
            "half_level_up" -> (scalingLvl + 1) / 2
            "level_x5" -> scalingLvl * 5
            else -> abilityModifier(sheet, feature.useScaling)
        }
        return maxOf(1, base + bonus)
    }

    fun hitDiceTotalsBySize(sheet: CharacterSheet): Map<Int, Int> {
        return sheet.effectiveHitDice
            .groupBy { it.dieSize }
            .mapValues { (_, entries) -> entries.sumOf { it.count.coerceAtLeast(1) } }
            .toSortedMap()
    }

    fun hitDiceUsedMap(sheet: CharacterSheet, totalsBySize: Map<Int, Int> = hitDiceTotalsBySize(sheet)): Map<Int, Int> {
        val rawUsed = if (sheet.hitDiceUsedBySize.isEmpty() && sheet.hitDiceUsed > 0 && totalsBySize.size == 1) {
            mapOf(totalsBySize.keys.first() to sheet.hitDiceUsed)
        } else {
            sheet.hitDiceUsedBySize
        }
        return totalsBySize.mapValues { (dieSize, maxCount) ->
            (rawUsed[dieSize] ?: 0).coerceIn(0, maxCount)
        }
    }

    fun hitDiceAvailable(sheet: CharacterSheet): Int {
        val totalsBySize = hitDiceTotalsBySize(sheet)
        val usedBySize = hitDiceUsedMap(sheet, totalsBySize)
        return totalsBySize.entries.sumOf { (dieSize, total) ->
            (total - (usedBySize[dieSize] ?: 0)).coerceAtLeast(0)
        }
    }

    fun completeShortRest(sheet: CharacterSheet, diceToSpend: Int): CharacterSheet {
        val totalsBySize = hitDiceTotalsBySize(sheet)
        val currentUsedBySize = hitDiceUsedMap(sheet, totalsBySize)

        var remainingToSpend = diceToSpend.coerceIn(0, hitDiceAvailable(sheet))
        val nextUsedBySize = totalsBySize.mapValues { (dieSize, maxForDie) ->
            val alreadyUsed = (currentUsedBySize[dieSize] ?: 0).coerceIn(0, maxForDie)
            val availForDie = (maxForDie - alreadyUsed).coerceAtLeast(0)
            val spendHere = minOf(remainingToSpend, availForDie)
            remainingToSpend -= spendHere
            alreadyUsed + spendHere
        }

        val updatedFeatures = sheet.features.map { f ->
            if (effectiveFeatureRecharge(sheet, f) == "Short Rest" && featureMaxUses(sheet, f) > 0) {
                f.copy(used = 0)
            } else f
        }
        val updatedEquipment = sheet.equipment.map { item ->
            if (item.maxCharges > 0 && item.chargeRecharge == "Short Rest") {
                val amount = rollChargeRechargeAmount(item.chargeRechargeFormula, item.maxCharges)
                regainCharges(item, amount)
            } else item
        }

        val afterRest = sheet.copy(
            hitDiceUsedBySize = nextUsedBySize,
            hitDiceUsed = nextUsedBySize.values.sum(),
            pactSlotUsed = 0,
            features = updatedFeatures,
            equipment = updatedEquipment
        )
        return SpellDurationRules.advanceActiveSpells(afterRest, deltaRounds = 600, dropConcentration = false)
    }

    fun applyShortRest(
        sheet: CharacterSheet,
        spentBySize: Map<Int, Int>
    ): CharacterSheet {
        val totalsBySize = hitDiceTotalsBySize(sheet)
        val currentUsedBySize = hitDiceUsedMap(sheet, totalsBySize)
        val nextUsedBySize = totalsBySize.mapValues { (dieSize, maxForDie) ->
            val alreadyUsed = currentUsedBySize[dieSize] ?: 0
            val newlySpent = (spentBySize[dieSize] ?: 0).coerceAtLeast(0)
            (alreadyUsed + newlySpent).coerceIn(0, maxForDie)
        }
        val maxShortRests = sheet.totalLevel.coerceAtLeast(1)
        val nextShortRestsUsed = (sheet.shortRestsUsed + 1).coerceIn(0, maxShortRests)

        val baseRested = completeShortRest(sheet, 0)
        return baseRested.copy(
            hitDiceUsedBySize = nextUsedBySize,
            hitDiceUsed = nextUsedBySize.values.sum(),
            shortRestsUsed = nextShortRestsUsed
        )
    }

    fun completeLongRest(sheet: CharacterSheet): CharacterSheet {
        val resetSlots = sheet.slots.mapValues { (_, slot) -> slot.copy(used = 0) }
        val resetFeatures = sheet.features.map { f ->
            val rec = effectiveFeatureRecharge(sheet, f)
            if ((rec == "Long Rest" || rec == "Short Rest") && featureMaxUses(sheet, f) > 0) {
                f.copy(used = 0)
            } else f
        }
        val rechargedEquipment = sheet.equipment.map { item ->
            if (item.maxCharges > 0 && item.chargeRecharge in setOf("Dawn", "Long Rest", "Short Rest")) {
                val amount = rollChargeRechargeAmount(item.chargeRechargeFormula, item.maxCharges)
                regainCharges(item, amount)
            } else item
        }
        val resetUsedBySize = hitDiceTotalsBySize(sheet).mapValues { 0 }
        val nextExhaustion = (sheet.exhaustionLevel - 1).coerceIn(0, 6)
        val nextConditions = if (nextExhaustion == 0) {
            sheet.conditions.filterNot { it == "Exhaustion" }
        } else {
            sheet.conditions
        }
        val nextHpMax = if (nextExhaustion >= 4) maxOf(1, sheet.hpMax / 2) else sheet.hpMax
        val afterRest = sheet.copy(
            hpCurrent = nextHpMax,
            tempHp = 0,
            exhaustionLevel = nextExhaustion,
            conditions = nextConditions,
            deathSaveSuccesses = 0,
            deathSaveFailures = 0,
            hitDiceUsedBySize = resetUsedBySize,
            hitDiceUsed = 0,
            shortRestsUsed = 0,
            slots = resetSlots,
            pactSlotUsed = 0,
            mysticArcanumUsed = emptyMap(),
            features = resetFeatures,
            equipment = rechargedEquipment
        )
        return SpellDurationRules.advanceActiveSpells(afterRest, deltaRounds = 4800, dropConcentration = true)
    }

    fun equipmentSummary(
        sheet: CharacterSheet,
        item: EquipmentItem,
        distanceUnit: DistanceUnit = DistanceUnit.FEET,
        strings: AppStrings = StringsEn
    ): String {
        if (item.type == "Weapon") {
            val magicActive = isItemAttunementSatisfied(item)
            val isUnarmed = isUnarmedStrike(item)
            val weaponProfile = effectiveWeaponProfile(sheet, item)
            val effAtkAbility = weaponProfile.attackAbility
            val effDmgAbility = weaponProfile.damageAbility
            val effDice = weaponProfile.dice
            val effDmgType = weaponProfile.damageType
            val styleBonus = weaponFightingStyleBonus(sheet, item)
            val atkBonus = (if (isWeaponProficient(sheet, item)) sheet.proficiency else 0) +
                abilityModifierByName(sheet, effAtkAbility) +
                (if (magicActive) item.attackBonus else 0) +
                styleBonus.attackBonus
            val dmgBonus = abilityModifierByName(sheet, effDmgAbility) +
                (if (magicActive) item.damageBonus else 0) +
                styleBonus.damageBonus
            val damageStr = when {
                effDice.isBlank() -> "—"
                isUnarmed && effDice == "1" -> {
                    if (dmgBonus == 0) "1" else "${maxOf(0, 1 + dmgBonus)} (1${formatModifier(dmgBonus)})"
                }
                else -> effDice + (if (dmgBonus == 0) "" else formatModifier(dmgBonus)) +
                    (if (styleBonus.thrownRangedDamageBonus > 0) " (${strings.fightingStyleThrownHint(styleBonus.thrownRangedDamageBonus)})" else "")
            }

            val props = buildList {
                if (item.properties.isNotBlank()) add(item.properties.trim())
                if (item.twoHanded) add(strings.summaryTwoHanded)
                add(strings.weaponCategoryName(item.category))
                add(strings.weaponTypeName(item.attackType))
            }.joinToString(", ")

            val rawRangeCells = if (item.attackType == "Ranged") item.range else item.reach.ifBlank { if (isUnarmed) "1" else "" }
            val formattedRange = distanceUnit.formatCellRangeString(rawRangeCells, strings = strings)
            val rangeStr = formattedRange.ifEmpty { "—" }
            val rangeLabel = if (item.attackType == "Ranged") strings.summaryRange else strings.summaryReach

            return buildString {
                append(strings.summaryAttack).append(": ").append(formatModifier(atkBonus))
                append('\n').append(strings.summaryDamage).append(": ").append(damageStr)
                append('\n').append(strings.summaryType).append(": ").append(strings.damageTypeName(effDmgType))
                append('\n').append(strings.summaryProperties).append(": ").append(props)
                append('\n').append(rangeLabel).append(": ").append(rangeStr)
                if (magicActive) {
                    for (extra in item.extraDamage) {
                        if (extra.dice.isNotBlank()) {
                            append('\n').append(strings.summaryExtraDamage).append(": ").append(extra.dice.trim())
                            if (extra.damageType != DnDConstants.DAMAGE_TYPE_NONE) {
                                append(" · ").append(strings.damageTypeName(extra.damageType))
                            }
                        }
                    }
                }
            }
        }
        if (isDefensiveType(item.type)) {
            val displayedAcBonus = if (item.type == "Armor") {
                effectiveArmorExtraAcBonus(item)
            } else {
                effectiveShieldAcBonus(item)
            }
            return buildString {
                append(strings.armorCategoryName(item.category))
                if (item.type == "Armor") {
                    if (item.category == "Special") {
                        val abilMod = abilityModifierByName(sheet, item.armorAbility)
                        val dexMod = abilityModifier(sheet, "dex")
                        val totalSpecialAc = 10 + abilMod + dexMod + displayedAcBonus
                        append(" · 10 + ").append(strings.abilityName(item.armorAbility))
                            .append(" + ").append(strings.abilityShort("dex"))
                        append(" (").append(strings.summaryAcShort).append(' ').append(totalSpecialAc).append(")")
                    } else {
                        append(" · ").append(strings.summaryBaseAc).append(' ').append(item.armorBase)
                        append(" · ").append(strings.summaryMaxDex).append(' ').append(
                            if (item.maxDexBonus < 0) strings.summaryUnlimited else formatModifier(item.maxDexBonus)
                        )
                    }
                }
                if (displayedAcBonus != 0) {
                    append(" · ").append(strings.summaryAcBonus).append(' ').append(formatModifier(displayedAcBonus))
                }
            }
        }
        if (item.type == "Wearable") {
            return strings.wearableSlotName(wearableSlotKey(item))
        }
        return strings.equipmentTypeName(item.type)
    }

    fun sortByLocaleName(names: List<String>, locale: Locale = Locale.ENGLISH): List<Int> {
        val collator = Collator.getInstance(locale).apply {
            strength = Collator.PRIMARY
        }
        return names.indices.sortedWith { a, b -> collator.compare(names[a], names[b]) }
    }

    fun sortStringsByLocale(items: List<String>, locale: Locale = Locale.ENGLISH): List<String> {
        if (items.size <= 1) return items
        return sortByLocaleName(items, locale).map { items[it] }
    }

    fun classDisplayName(entry: HitDieEntry, fallbackIndex: Int, strings: AppStrings = StringsEn): String {
        return entry.className.trim().ifBlank { strings.defaultCasterClassName(fallbackIndex) }
    }

    fun casterClassDisplayName(entry: HitDieEntry, fallbackIndex: Int, strings: AppStrings = StringsEn): String {
        return classDisplayName(entry, fallbackIndex, strings)
    }

    fun effectiveSpellCasterClassId(sheet: CharacterSheet, spell: SpellItem): String {
        if (spell.casterClassId.isNotBlank()) return spell.casterClassId
        return sheet.spellcastingClasses.firstOrNull()?.id.orEmpty()
    }

    fun preparedSpellBaseLimit(sheet: CharacterSheet, caster: HitDieEntry): Int {
        val abilityKey = caster.castingAbility.ifBlank { "int" }
        val abilityMod = abilityModifier(sheet, abilityKey)
        val classLevel = caster.count.coerceAtLeast(1)
        val levelContribution = if (caster.isHalfCaster) classLevel / 2 else classLevel
        return maxOf(1, levelContribution + abilityMod)
    }

    fun effectivePreparedSpellLimit(sheet: CharacterSheet, caster: HitDieEntry): Int {
        return if (caster.isPreparedCaster) {
            maxOf(0, preparedSpellBaseLimit(sheet, caster) + caster.preparedSpellBonus)
        } else {
            caster.preparedSpellLimit.coerceIn(0, 99)
        }
    }

    fun updateCasterSpellLimits(
        sheet: CharacterSheet,
        casterClassId: String,
        cantripLimit: Int,
        preparedSpellLimit: Int? = null,
        preparedSpellBonus: Int? = null
    ): CharacterSheet {
        val updatedEntries = sheet.effectiveHitDice.map { entry ->
            if (entry.id == casterClassId) {
                entry.copy(
                    cantripLimit = cantripLimit.coerceIn(0, 99),
                    preparedSpellLimit = preparedSpellLimit?.coerceIn(0, 99) ?: entry.preparedSpellLimit,
                    preparedSpellBonus = preparedSpellBonus?.coerceIn(-99, 99) ?: entry.preparedSpellBonus
                )
            } else {
                entry
            }
        }
        val firstCaster = updatedEntries.firstOrNull { it.isSpellcaster }
        return sheet.copy(
            hitDice = updatedEntries,
            isSpellcaster = firstCaster != null,
            castingAbility = firstCaster?.castingAbility ?: sheet.castingAbility,
            cantripLimit = firstCaster?.cantripLimit ?: sheet.cantripLimit,
            preparedSpellLimit = firstCaster?.preparedSpellLimit ?: sheet.preparedSpellLimit
        )
    }
}

fun <T> List<T>.sortedIndicesWhere(
    nameSelector: (T) -> String,
    locale: Locale = Locale.ENGLISH,
    predicate: (T) -> Boolean
): List<Int> {
    val matching = indices.filter { predicate(this[it]) }
    return CharacterRules.sortByLocaleName(matching.map { nameSelector(this[it]) }, locale)
        .map { matching[it] }
}

fun List<EquipmentItem>.sortedEquipmentIndicesWhere(
    locale: Locale = Locale.ENGLISH,
    predicate: (EquipmentItem) -> Boolean
): List<Int> {
    val baseSorted = sortedIndicesWhere({ it.name }, locale, predicate)
    val (equipped, unequipped) = baseSorted.partition { idx ->
        val item = this[idx]
        (item.type == "Weapon" || CharacterRules.isWearableTabType(item.type)) && item.equipped
    }
    return equipped + unequipped
}
