package it.dnd.scheda.domain.model

import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.SpellDurationRules
import kotlinx.serialization.Serializable
import java.util.Locale
import java.util.UUID

private fun <T> Map<String, T>.resolveLocaleVariant(language: AppLanguage): T? {
    if (isEmpty()) return null
    val targetCode = language.code.lowercase(Locale.ROOT)
    entries.firstOrNull { it.key.trim().lowercase(Locale.ROOT) == targetCode }?.let { return it.value }
    entries.firstOrNull { it.key.trim().lowercase(Locale.ROOT) == AppLanguage.ENGLISH.code }?.let { return it.value }
    return values.firstOrNull()
}

@Serializable
data class CompendiumSpell(
    val id: String = "",
    val name: String = "",
    val level: Int = 0,
    val school: String = "Abjuration",
    val concentration: Boolean = false,
    val ritual: Boolean = false,
    val classes: List<String> = emptyList(),
    val description: String = ""
) {
    fun toSpellItem(casterClassId: String = ""): SpellItem = SpellItem(
        id = UUID.randomUUID().toString(),
        name = name.trim(),
        level = level.coerceIn(0, 9),
        school = school,
        concentration = concentration,
        ritual = ritual,
        duration = SpellDurationRules.extractDurationLine(description),
        description = description.trim(),
        casterClassId = casterClassId,
        sourceTag = if (id.isNotBlank()) "sp:${id.trim()}" else ""
    )
}

@Serializable
data class SpellCompendiumLocale(
    val name: String = "",
    val source: String = "",
    val spells: List<CompendiumSpell> = emptyList()
)

@Serializable
data class SpellCompendium(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val source: String = "",
    val isBuiltIn: Boolean = false,
    val spells: List<CompendiumSpell> = emptyList(),
    val languages: Map<String, SpellCompendiumLocale> = emptyMap()
) {
    val hasContent: Boolean
        get() = spells.isNotEmpty() || languages.values.any { it.spells.isNotEmpty() }

    fun forLanguage(language: AppLanguage): SpellCompendium {
        val variant = languages.resolveLocaleVariant(language) ?: return this
        return copy(
            name = variant.name.ifBlank { name },
            source = variant.source.ifBlank { source },
            spells = variant.spells
        )
    }

    fun allLanguageVariants(): List<SpellCompendium> {
        if (languages.isEmpty()) return listOf(this)
        return languages.values.map { variant ->
            copy(
                name = variant.name.ifBlank { name },
                source = variant.source.ifBlank { source },
                spells = variant.spells
            )
        }
    }
}

@Serializable
data class CompendiumFeatureTemplate(
    val id: String = "",
    val name: String = "",
    val minLevel: Int = 1,
    val description: String = "",
    val isPassive: Boolean = true,
    val unlimitedUses: Boolean = true,
    val baseUses: Int = 0,
    val useScaling: String = "none",
    val recharge: String = "Never",
    val usesByLevel: Map<Int, Int> = emptyMap(),
    val rechargeByLevel: Map<Int, String> = emptyMap(),
    val valueByLevel: Map<Int, String> = emptyMap()
) {
    fun toFeatureItem(
        category: String,
        classId: String = "",
        sourceTag: String = ""
    ): FeatureItem = FeatureItem(
        id = UUID.randomUUID().toString(),
        name = name.trim(),
        category = category,
        description = description.trim(),
        isPassive = isPassive,
        unlimitedUses = isPassive || unlimitedUses,
        baseUses = maxOf(0, baseUses),
        useScaling = useScaling.ifBlank { if (usesByLevel.isNotEmpty()) "thresholds" else "none" },
        recharge = if (isPassive || unlimitedUses) "Never" else recharge.ifBlank { "Long Rest" },
        usesByLevel = usesByLevel,
        rechargeByLevel = rechargeByLevel,
        valueByLevel = valueByLevel,
        classId = if (category == "Class Feature") classId else "",
        sourceTag = sourceTag
    )
}

@Serializable
data class CompendiumSpeedModifier(
    val minLevel: Int = 1,
    val label: String = "",
    val walkBonusCells: Int = 0,
    val walkBonusByLevel: Map<Int, Int> = emptyMap(),
    val applyWalkBonusToAll: Boolean = false,
    val swimSpeedCells: Int = 0,          // >0 fixed cells, -1 = equal to walking speed
    val climbSpeedCells: Int = 0,         // >0 fixed cells, -1 = equal to walking speed
    val flySpeedCells: Int = 0,           // >0 fixed cells, -1 = equal to walking speed
    val armorRestriction: String = "none" // "none", "unarmored", "no_heavy", "no_medium_heavy"
) {
    fun walkBonusForLevel(classLevel: Int): Int {
        if (classLevel < minLevel) return 0
        if (walkBonusByLevel.isEmpty()) return walkBonusCells
        return walkBonusByLevel.entries
            .filter { it.key <= classLevel }
            .maxByOrNull { it.key }
            ?.value
            ?: 0
    }
}

@Serializable
data class CompendiumInitiativeBonus(
    val minLevel: Int = 1,
    val label: String = "",
    val abilityKey: String = "",
    val proficiencyMode: String = "none", // "none", "full", "half_down", "half_up"
    val flatBonus: Int = 0
)

@Serializable
data class CompendiumSaveModifier(
    val minLevel: Int = 1,
    val label: String = "",
    val grantAllProficiencies: Boolean = false,
    val bonusAbilityKey: String = "",
    val minBonus: Int = 1
)

@Serializable
data class CompendiumSenseGrant(
    val minLevel: Int = 1,
    val sense: String = "",
    val rangeCells: Int = 0,
    val bonusCells: Int = 0,
    val label: String = ""
)

@Serializable
data class CompendiumDefenseGrant(
    val minLevel: Int = 1,
    val kind: String = "resistance", // "resistance", "immunity", "vulnerability", "condition_immunity"
    val value: String = "",
    val label: String = ""
)

@Serializable
data class CompendiumArmorFormula(
    val minLevel: Int = 1,
    val label: String = "",
    val baseAc: Int = 10,
    val abilityKeys: List<String> = emptyList(),
    val allowShield: Boolean = true,
    val flatBonus: Int = 0
)

@Serializable
data class CompendiumRace(
    val id: String = "",
    val name: String = "",
    val size: String = "Medium",
    val speedCells: Int = 6,
    val swimSpeedCells: Int = 0,          // >0 fixed cells, -1 = equal to walking speed
    val climbSpeedCells: Int = 0,         // >0 fixed cells, -1 = equal to walking speed
    val flySpeedCells: Int = 0,           // >0 fixed cells, -1 = equal to walking speed
    val climbArmorRestriction: String = "none",
    val flyArmorRestriction: String = "none",
    val traits: List<CompendiumFeatureTemplate> = emptyList(),
    val initiativeBonuses: List<CompendiumInitiativeBonus> = emptyList(),
    val senses: List<CompendiumSenseGrant> = emptyList(),
    val defenses: List<CompendiumDefenseGrant> = emptyList(),
    val armorFormulas: List<CompendiumArmorFormula> = emptyList(),
    val powerfulBuild: Boolean = false
)

@Serializable
data class CompendiumBackground(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val skillProficiencies: List<String> = emptyList(),
    val toolProficiencies: List<String> = emptyList(),
    val startingEquipment: List<String> = emptyList(),
    val features: List<CompendiumFeatureTemplate> = emptyList()
)

@Serializable
data class CompendiumFeatureOption(
    val id: String = "",
    val name: String = "",
    val minLevel: Int = 1,
    val prerequisite: String = "",
    val description: String = "",
    val isPassive: Boolean = true,
    val unlimitedUses: Boolean = true,
    val baseUses: Int = 0,
    val useScaling: String = "none",
    val recharge: String = "Never",
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val senses: List<CompendiumSenseGrant> = emptyList(),
    val defenses: List<CompendiumDefenseGrant> = emptyList()
) {
    fun toFeatureItem(
        classId: String,
        sourceTag: String
    ): FeatureItem = FeatureItem(
        id = UUID.randomUUID().toString(),
        name = name.trim(),
        category = "Class Feature",
        description = buildString {
            if (prerequisite.isNotBlank()) {
                append(prerequisite.trim())
                if (description.isNotBlank()) append("\n\n")
            }
            append(description.trim())
        },
        isPassive = isPassive,
        unlimitedUses = isPassive || unlimitedUses,
        baseUses = maxOf(0, baseUses),
        useScaling = useScaling.ifBlank { "none" },
        recharge = if (isPassive || unlimitedUses) "Never" else recharge.ifBlank { "Long Rest" },
        classId = classId,
        sourceTag = sourceTag
    )
}

@Serializable
data class CompendiumFeaturePool(
    val id: String = "",
    val name: String = "",
    val minLevel: Int = 1,
    val choicesByLevel: Map<Int, Int> = emptyMap(),
    val options: List<CompendiumFeatureOption> = emptyList()
) {
    fun maxChoicesForLevel(classLevel: Int): Int {
        if (classLevel < minLevel) return 0
        if (choicesByLevel.isEmpty()) return 1
        return choicesByLevel.entries
            .filter { it.key <= classLevel }
            .maxByOrNull { it.key }
            ?.value
            ?: 0
    }
}

@Serializable
data class CompendiumSubclassSpellGrant(
    val minLevel: Int = 1,
    val spellId: String = "",
    val spellName: String = "",
    val spellLevel: Int = -1
)

@Serializable
data class CompendiumSubclassVariant(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val features: List<CompendiumFeatureTemplate> = emptyList(),
    val alwaysPreparedSpells: List<CompendiumSubclassSpellGrant> = emptyList(),
    val expandedSpellList: List<String> = emptyList(),
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val senses: List<CompendiumSenseGrant> = emptyList(),
    val defenses: List<CompendiumDefenseGrant> = emptyList(),
    val armorFormulas: List<CompendiumArmorFormula> = emptyList()
)

@Serializable
data class CompendiumBonusProficiencies(
    val minLevel: Int = 1,
    val armorProficiencies: List<String> = emptyList(),
    val weaponProficiencies: List<String> = emptyList(),
    val specificWeaponProficiencies: List<String> = emptyList(),
    val toolProficiencies: List<String> = emptyList(),
    val skillProficiencies: List<String> = emptyList()
)

@Serializable
data class CompendiumSubclass(
    val id: String = "",
    val name: String = "",
    val bonusProficiencies: List<CompendiumBonusProficiencies> = emptyList(),
    val features: List<CompendiumFeatureTemplate> = emptyList(),
    val featurePools: List<CompendiumFeaturePool> = emptyList(),
    val alwaysPreparedSpells: List<CompendiumSubclassSpellGrant> = emptyList(),
    val expandedSpellList: List<String> = emptyList(),
    val expandedSpellClasses: List<String> = emptyList(),
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val variantLabel: String = "",
    val variantLevel: Int = 1,
    val variants: List<CompendiumSubclassVariant> = emptyList(),
    val initiativeBonuses: List<CompendiumInitiativeBonus> = emptyList(),
    val saveModifiers: List<CompendiumSaveModifier> = emptyList(),
    val senses: List<CompendiumSenseGrant> = emptyList(),
    val defenses: List<CompendiumDefenseGrant> = emptyList(),
    val armorFormulas: List<CompendiumArmorFormula> = emptyList()
)

@Serializable
data class CompendiumClass(
    val id: String = "",
    val name: String = "",
    val hitDie: Int = 8,
    val savingThrows: List<String> = emptyList(),
    val armorProficiencies: List<String> = emptyList(),
    val weaponProficiencies: List<String> = emptyList(),
    val specificWeaponProficiencies: List<String> = emptyList(),
    val toolProficiencies: List<String> = emptyList(),
    val startingEquipment: List<String> = emptyList(),
    val isSpellcaster: Boolean = false,
    val isPreparedCaster: Boolean = true,
    val isHalfCaster: Boolean = false,
    val castingAbility: String = "int",
    val subclassLevel: Int = 3,
    val subclassFeatureLevels: List<Int> = emptyList(),
    val features: List<CompendiumFeatureTemplate> = emptyList(),
    val subclasses: List<CompendiumSubclass> = emptyList(),
    val featurePools: List<CompendiumFeaturePool> = emptyList(),
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val initiativeBonuses: List<CompendiumInitiativeBonus> = emptyList(),
    val saveModifiers: List<CompendiumSaveModifier> = emptyList(),
    val senses: List<CompendiumSenseGrant> = emptyList(),
    val defenses: List<CompendiumDefenseGrant> = emptyList(),
    val armorFormulas: List<CompendiumArmorFormula> = emptyList()
)

@Serializable
data class CharacterCompendiumLocale(
    val name: String = "",
    val source: String = "",
    val races: List<CompendiumRace> = emptyList(),
    val backgrounds: List<CompendiumBackground> = emptyList(),
    val classes: List<CompendiumClass> = emptyList()
) {
    val totalEntries: Int
        get() = races.size + backgrounds.size + classes.size + classes.sumOf { it.subclasses.size }
}

@Serializable
data class CharacterCompendium(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val source: String = "",
    val isBuiltIn: Boolean = false,
    val races: List<CompendiumRace> = emptyList(),
    val backgrounds: List<CompendiumBackground> = emptyList(),
    val classes: List<CompendiumClass> = emptyList(),
    val languages: Map<String, CharacterCompendiumLocale> = emptyMap()
) {
    val totalEntries: Int
        get() {
            val direct = races.size + backgrounds.size + classes.size + classes.sumOf { it.subclasses.size }
            if (direct > 0) return direct
            return languages.values.maxOfOrNull { it.totalEntries } ?: 0
        }

    fun forLanguage(language: AppLanguage): CharacterCompendium {
        val variant = languages.resolveLocaleVariant(language) ?: return this
        return copy(
            name = variant.name.ifBlank { name },
            source = variant.source.ifBlank { source },
            races = variant.races,
            backgrounds = variant.backgrounds,
            classes = variant.classes
        )
    }

    fun allLanguageVariants(): List<CharacterCompendium> {
        if (languages.isEmpty()) return listOf(this)
        return languages.values.map { variant ->
            copy(
                name = variant.name.ifBlank { name },
                source = variant.source.ifBlank { source },
                races = variant.races,
                backgrounds = variant.backgrounds,
                classes = variant.classes
            )
        }
    }
}

@Serializable
data class CompendiumEquipment(
    val id: String = "",
    val name: String = "",
    val type: String = "Other", // "Weapon", "Armor", "Shield", "Consumable", "Other"
    val cost: String = "",
    val category: String = "Simple",
    val attackType: String = "Melee",
    val twoHanded: Boolean = false,
    val properties: String = "",
    val reach: String = "",
    val range: String = "",
    val dice: String = "",
    val attackAbility: String = "Strength",
    val damageAbility: String = "Strength",
    val damageType: String = "None",
    val attackBonus: Int = 0,
    val damageBonus: Int = 0,
    val armorBase: Int = 11,
    val maxDexBonus: Int = -1,
    val armorAbility: String = "Constitution",
    val armorClass: Int = 0,
    val minStrength: Int = 0,
    val stealthDisadvantage: Boolean = false,
    val weight: Int = 0,
    val quantity: Int = 1,
    val usesPerUnit: Int = 1,
    val maxCharges: Int = 0,
    val chargeRecharge: String = "Dawn",
    val chargeRechargeFormula: String = "",
    val requiresAttunement: Boolean = false,
    val acBonus: Int = 0,
    val acBonusRequiresUnarmored: Boolean = false,
    val unarmoredAcBase: Int = 0,
    val allSavesBonus: Int = 0,
    val allChecksBonus: Int = 0,
    val skillBonuses: Map<Int, Int> = emptyMap(),
    val abilityScoreMinimums: Map<String, Int> = emptyMap(),
    val abilityScoreBonuses: Map<String, Int> = emptyMap(),
    val senseGrants: List<CompendiumSenseGrant> = emptyList(),
    val defenseGrants: List<CompendiumDefenseGrant> = emptyList(),
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val description: String = ""
) {
    fun toEquipmentItem(isBuiltIn: Boolean = false): EquipmentItem = EquipmentItem(
        id = UUID.randomUUID().toString(),
        name = name.trim(),
        type = type,
        category = category,
        attackType = attackType,
        twoHanded = twoHanded,
        properties = properties.trim(),
        reach = reach.trim(),
        range = range.trim(),
        dice = dice.trim(),
        damageAbility = damageAbility,
        attackAbility = attackAbility,
        damageType = damageType,
        attackBonus = attackBonus,
        damageBonus = damageBonus,
        maxDexBonus = maxDexBonus,
        armorBase = armorBase,
        armorAbility = armorAbility,
        armorClass = armorClass,
        minStrength = if (minStrength > 0) minStrength else CharacterRules.parseMinStrengthFromText(description),
        stealthDisadvantage = stealthDisadvantage || CharacterRules.hasStealthDisadvantageInText(description),
        equipped = false,
        manualProficient = false,
        weight = maxOf(0, weight),
        quantity = maxOf(1, quantity),
        usesPerUnit = maxOf(1, usesPerUnit),
        currentUnitUsed = 0,
        maxCharges = maxOf(0, maxCharges),
        chargesUsed = 0,
        chargeRecharge = chargeRecharge.ifBlank { "Dawn" },
        chargeRechargeFormula = chargeRechargeFormula.trim(),
        requiresAttunement = requiresAttunement ||
            description.contains("requires attunement", ignoreCase = true) ||
            description.contains("richiede sintonia", ignoreCase = true),
        acBonus = acBonus,
        acBonusRequiresUnarmored = acBonusRequiresUnarmored,
        unarmoredAcBase = unarmoredAcBase,
        allSavesBonus = allSavesBonus,
        allChecksBonus = allChecksBonus,
        skillBonuses = skillBonuses,
        abilityScoreMinimums = abilityScoreMinimums,
        abilityScoreBonuses = abilityScoreBonuses,
        senseGrants = senseGrants,
        defenseGrants = defenseGrants,
        speedModifiers = speedModifiers,
        description = description.trim(),
        sourceTag = if (id.isNotBlank()) "eq:${id.trim()}" else ""
    )
}

@Serializable
data class EquipmentCompendiumLocale(
    val name: String = "",
    val source: String = "",
    val items: List<CompendiumEquipment> = emptyList()
)

@Serializable
data class EquipmentCompendium(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val source: String = "",
    val isBuiltIn: Boolean = false,
    val items: List<CompendiumEquipment> = emptyList(),
    val languages: Map<String, EquipmentCompendiumLocale> = emptyMap()
) {
    val hasContent: Boolean
        get() = items.isNotEmpty() || languages.values.any { it.items.isNotEmpty() }

    fun forLanguage(language: AppLanguage): EquipmentCompendium {
        val variant = languages.resolveLocaleVariant(language) ?: return this
        return copy(
            name = variant.name.ifBlank { name },
            source = variant.source.ifBlank { source },
            items = variant.items
        )
    }

    fun allLanguageVariants(): List<EquipmentCompendium> {
        if (languages.isEmpty()) return listOf(this)
        return languages.values.map { variant ->
            copy(
                name = variant.name.ifBlank { name },
                source = variant.source.ifBlank { source },
                items = variant.items
            )
        }
    }
}
