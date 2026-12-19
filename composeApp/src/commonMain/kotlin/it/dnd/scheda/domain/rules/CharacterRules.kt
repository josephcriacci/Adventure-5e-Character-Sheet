package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.CharacterSheet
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

object CharacterRules {
    fun proficiencyBonusForLevel(totalLevel: Int): Int =
        2 + ((totalLevel.coerceIn(1, 20) - 1) / 4)

    fun modifier(score: Int): Int = floor((score - 10) / 2.0).toInt()

    fun formatModifier(value: Int): String = if (value >= 0) "+$value" else value.toString()

    fun baseAbilityScore(sheet: CharacterSheet, key: String): Int =
        (sheet.stats[key] ?: 10).coerceAtLeast(1)

    fun tempAbilityBonus(sheet: CharacterSheet, key: String): Int =
        sheet.tempStatBonuses[key] ?: 0

    fun effectiveAbilityScore(sheet: CharacterSheet, key: String): Int =
        (baseAbilityScore(sheet, key) + tempAbilityBonus(sheet, key)).coerceAtLeast(1)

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

    fun skillBonus(sheet: CharacterSheet, index: Int): Int {
        val abilityKey = DnDConstants.SKILL_ABILITIES[index]
        val baseMod = abilityModifier(sheet, abilityKey)
        val level = skillProficiencyLevel(sheet, index)
        return baseMod + skillProficiencyBonus(level, sheet.proficiency)
    }

    fun toolProficiencyBonus(sheet: CharacterSheet, tool: ToolProficiency): Int {
        val level = tool.proficiencyLevel.coerceIn(0, 3)
        val profBonus = skillProficiencyBonus(level, sheet.proficiency)
        val abilMod = if (tool.abilityKey in DnDConstants.ABILITY_KEYS) {
            abilityModifier(sheet, tool.abilityKey)
        } else {
            0
        }
        return abilMod + profBonus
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
        return baseMod + prof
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
        return abilityModifier(sheet, "dex") + sheet.initiativeBonus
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

    fun isWeaponProficient(sheet: CharacterSheet, item: EquipmentItem): Boolean {
        val matchesSpecific = sheet.otherWeaponProficiencies.any {
            it.trim().equals(item.name.trim(), ignoreCase = true)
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

    fun armorClassBase(sheet: CharacterSheet): Int {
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
                armorExtraBonus += item.armorClass
            } else if (item.type == "Shield") {
                shieldBonus += item.armorClass
            }
        }
        val effectiveDex = if (dexCap < 0) dexMod else minOf(dexMod, dexCap)
        return armorBase + effectiveDex + shieldBonus + armorExtraBonus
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
        return strScore * 15.0 * sizeCarryMultiplier(sheet.size)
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

        val afterRest = sheet.copy(
            hitDiceUsedBySize = nextUsedBySize,
            hitDiceUsed = nextUsedBySize.values.sum(),
            pactSlotUsed = 0,
            features = updatedFeatures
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
            features = resetFeatures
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
            val atkBonus = (if (isWeaponProficient(sheet, item)) sheet.proficiency else 0) +
                abilityModifierByName(sheet, item.attackAbility) + item.attackBonus
            val dmgBonus = abilityModifierByName(sheet, item.damageAbility) + item.damageBonus
            val damageStr = if (item.dice.isBlank()) "—"
            else item.dice.trim() + (if (dmgBonus == 0) "" else formatModifier(dmgBonus))

            val props = buildList {
                if (item.properties.isNotBlank()) add(item.properties.trim())
                if (item.twoHanded) add(strings.summaryTwoHanded)
                add(strings.weaponCategoryName(item.category))
                add(strings.weaponTypeName(item.attackType))
            }.joinToString(", ")

            val rawRangeCells = if (item.attackType == "Ranged") item.range else item.reach
            val formattedRange = distanceUnit.formatCellRangeString(rawRangeCells, strings = strings)
            val rangeStr = formattedRange.ifEmpty { "—" }
            val rangeLabel = if (item.attackType == "Ranged") strings.summaryRange else strings.summaryReach

            return buildString {
                append(strings.summaryAttack).append(": ").append(formatModifier(atkBonus))
                append('\n').append(strings.summaryDamage).append(": ").append(damageStr)
                append('\n').append(strings.summaryType).append(": ").append(strings.damageTypeName(item.damageType))
                append('\n').append(strings.summaryProperties).append(": ").append(props)
                append('\n').append(rangeLabel).append(": ").append(rangeStr)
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
        if (isDefensiveType(item.type)) {
            return buildString {
                append(strings.armorCategoryName(item.category))
                if (item.type == "Armor") {
                    if (item.category == "Special") {
                        val abilMod = abilityModifierByName(sheet, item.armorAbility)
                        val dexMod = abilityModifier(sheet, "dex")
                        val totalSpecialAc = 10 + abilMod + dexMod + item.armorClass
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
                if (item.armorClass != 0) {
                    append(" · ").append(strings.summaryAcBonus).append(' ').append(formatModifier(item.armorClass))
                }
            }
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
        (item.type == "Weapon" || CharacterRules.isDefensiveType(item.type)) && item.equipped
    }
    return equipped + unequipped
}
