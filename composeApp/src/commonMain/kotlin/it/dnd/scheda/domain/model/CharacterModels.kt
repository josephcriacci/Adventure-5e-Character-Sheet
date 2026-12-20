package it.dnd.scheda.domain.model

import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ToolProficiency(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val proficiencyLevel: Int = 2, // 0 = none, 1 = half, 2 = proficient, 3 = expertise
    val abilityKey: String = "",   // "" = none/optional, or "str"/"dex"/"con"/"int"/"wis"/"cha"
    val sourceTag: String = ""
)

@Serializable
data class HitDieEntry(
    val id: String = UUID.randomUUID().toString(),
    val className: String = "",
    val subclassName: String = "",
    val subclassVariant: String = "",
    val dieSize: Int = 8,
    val count: Int = 1,
    val isSpellcaster: Boolean = false,
    val isPreparedCaster: Boolean = true,
    val isHalfCaster: Boolean = false,
    val castingAbility: String = "int",
    val preparedSpellLimit: Int = 0,
    val preparedSpellBonus: Int = 0,
    val cantripLimit: Int = 0,
    val isCustomClass: Boolean = false
)

@Serializable
data class CompanionSheet(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Companion",
    val roleOrType: String = "",
    val level: Int = 1,
    val proficiency: Int = 2,
    val speed: Int = 6,
    val swimSpeed: Int = 0,
    val climbSpeed: Int = 0,
    val flySpeed: Int = 0,
    val initiativeBonus: Int = 0,
    val baseAc: Int = 10,
    val hpMax: Int = 10,
    val hpCurrent: Int = 10,
    val tempHp: Int = 0,
    val tempAcBonus: Int = 0,
    val tempAcNote: String = "",
    val tempStatBonuses: Map<String, Int> = emptyMap(),
    val tempStatNotes: Map<String, String> = emptyMap(),
    val conditions: List<String> = emptyList(),
    val exhaustionLevel: Int = 0,
    val deathSaveSuccesses: Int = 0,
    val deathSaveFailures: Int = 0,
    val customSenses: Map<String, Int> = emptyMap(),
    val damageResistances: List<String> = emptyList(),
    val damageImmunities: List<String> = emptyList(),
    val damageVulnerabilities: List<String> = emptyList(),
    val conditionImmunities: List<String> = emptyList(),
    val notes: String = "",
    val stats: Map<String, Int> = DnDConstants.ABILITY_KEYS.associateWith { 10 },
    val saves: Map<String, Boolean> = DnDConstants.ABILITY_KEYS.associateWith { false },
    val skills: Map<String, Int> = (0 until DnDConstants.SKILL_NAMES.size).associate { it.toString() to 0 },
    val weaponProficiencies: Map<String, Boolean> = DnDConstants.WEAPON_CATEGORIES.associateWith { false },
    val armorProficiencies: Map<String, Boolean> = DnDConstants.ARMOR_PROFICIENCY_CATEGORIES.associateWith { false },
    val equipment: List<EquipmentItem> = emptyList(),
    val features: List<FeatureItem> = emptyList()
) {
    fun toCharacterSheet(): CharacterSheet = CharacterSheet(
        id = id,
        name = name,
        className = roleOrType,
        level = level.coerceAtLeast(1),
        proficiency = proficiency,
        speed = speed,
        swimSpeed = swimSpeed,
        climbSpeed = climbSpeed,
        flySpeed = flySpeed,
        initiativeBonus = initiativeBonus,
        hpMax = hpMax,
        hpCurrent = hpCurrent,
        stats = stats,
        saves = saves,
        skills = skills,
        weaponProficiencies = weaponProficiencies,
        armorProficiencies = armorProficiencies,
        equipment = equipment,
        features = features,
        conditions = conditions,
        exhaustionLevel = exhaustionLevel,
        deathSaveSuccesses = deathSaveSuccesses,
        deathSaveFailures = deathSaveFailures,
        customSenses = customSenses,
        damageResistances = damageResistances,
        damageImmunities = damageImmunities,
        damageVulnerabilities = damageVulnerabilities,
        conditionImmunities = conditionImmunities,
        autoSyncCompendium = false,
        tempHp = tempHp,
        tempAcBonus = tempAcBonus,
        tempAcNote = tempAcNote,
        tempStatBonuses = tempStatBonuses,
        tempStatNotes = tempStatNotes
    )
}

@Serializable
data class CharacterSheet(
    val id: String = UUID.randomUUID().toString(),
    val schemaVersion: Int = DnDConstants.CURRENT_SCHEMA_VERSION,
    val name: String = "New Character",
    val race: String = "",
    val background: String = "",
    val size: String = "Medium",
    val className: String = "",
    val level: Int = 1,
    val hitDice: List<HitDieEntry> = emptyList(),
    val hitDiceUsedBySize: Map<Int, Int> = emptyMap(),
    val shortRestsUsed: Int = 0,
    val proficiency: Int = 2,
    // Velocità memorizzate internamente in celle (1 cella = 5 ft = 1,5 m; 6 celle = 30 ft = 9 m)
    val speed: Int = 6,
    val swimSpeed: Int = 0,
    val climbSpeed: Int = 0,
    val flySpeed: Int = 0,
    val speedBonus: Int = 0,
    val swimSpeedBonus: Int = 0,
    val climbSpeedBonus: Int = 0,
    val flySpeedBonus: Int = 0,
    val exhaustionLevel: Int = 0,
    val deathSaveSuccesses: Int = 0,
    val deathSaveFailures: Int = 0,
    val pactSlotUsed: Int = 0,
    val pactSlotMaxBonus: Int = 0,
    val pactSlotMaxOverride: Int? = null,
    val slotMaxBonuses: Map<String, Int> = emptyMap(),
    val mysticArcanumUsed: Map<Int, Boolean> = emptyMap(),
    val initiativeBonus: Int = 0,
    val portraitUri: String = "",
    val portraitBase64: String = "",
    val isSpellcaster: Boolean = false,
    val castingAbility: String = "int",
    val preparedSpellLimit: Int = 0,
    val cantripLimit: Int = 0,
    val hpMax: Int = 10,
    val hpCurrent: Int = 10,
    val hitDie: Int = 8,
    val hitDiceUsed: Int = 0,
    val bronze: Int = 0,
    val silver: Int = 0,
    val electrum: Int = 0,
    val gold: Int = 0,
    val platinum: Int = 0,
    val stats: Map<String, Int> = DnDConstants.ABILITY_KEYS.associateWith { 10 },
    val saves: Map<String, Boolean> = DnDConstants.ABILITY_KEYS.associateWith { false },
    val skills: Map<String, Int> = (0 until DnDConstants.SKILL_NAMES.size).associate { it.toString() to 0 },
    val weaponProficiencies: Map<String, Boolean> = DnDConstants.WEAPON_CATEGORIES.associateWith { false },
    val armorProficiencies: Map<String, Boolean> = DnDConstants.ARMOR_PROFICIENCY_CATEGORIES.associateWith { false },
    val otherWeaponProficiencies: List<String> = emptyList(),
    val otherArmorProficiencies: List<String> = emptyList(),
    val toolProficiencies: List<String> = emptyList(),
    val toolEntries: List<ToolProficiency> = emptyList(),
    val languages: List<String> = emptyList(),
    val slots: Map<String, SpellSlot> = (1..9).associate { it.toString() to SpellSlot() },
    val spells: List<SpellItem> = emptyList(),
    val equipment: List<EquipmentItem> = emptyList(),
    val features: List<FeatureItem> = emptyList(),
    val hasCompanions: Boolean? = null,
    val companions: List<CompanionSheet> = emptyList(),
    val inspiration: Boolean = false,
    val conditions: List<String> = emptyList(),
    val customSenses: Map<String, Int> = emptyMap(),
    val damageResistances: List<String> = emptyList(),
    val damageImmunities: List<String> = emptyList(),
    val damageVulnerabilities: List<String> = emptyList(),
    val conditionImmunities: List<String> = emptyList(),
    val autoSyncCompendium: Boolean = true,
    val tempHp: Int = 0,
    val tempAcBonus: Int = 0,
    val tempAcNote: String = "",
    val tempStatBonuses: Map<String, Int> = emptyMap(),
    val tempStatNotes: Map<String, String> = emptyMap(),
    val activeSpells: List<ActiveSpellEffect> = emptyList(),
    val autoSaveProficiencies: List<String> = emptyList(),
    val autoArmorProficiencies: List<String> = emptyList(),
    val autoWeaponProficiencies: List<String> = emptyList(),
    val autoOtherWeaponProficiencies: List<String> = emptyList(),
    val autoSubclassSkills: List<Int> = emptyList(),
    val autoBackgroundSkills: List<Int> = emptyList(),
    val grantedStartingEquipmentTags: List<String> = emptyList(),
    val notes: List<NoteItem> = emptyList()
) {
    val activeConcentration: ActiveSpellEffect?
        get() = activeSpells.firstOrNull { it.isConcentration }
    val effectiveHitDice: List<HitDieEntry>
        get() {
            if (hitDice.isEmpty()) {
                return listOf(
                    HitDieEntry(
                        id = "legacy",
                        className = className,
                        dieSize = hitDie,
                        count = level.coerceAtLeast(1),
                        isSpellcaster = isSpellcaster,
                        castingAbility = castingAbility,
                        preparedSpellLimit = preparedSpellLimit,
                        cantripLimit = cantripLimit
                    )
                )
            }
            if (isSpellcaster && hitDice.none { it.isSpellcaster }) {
                return hitDice.mapIndexed { idx, entry ->
                    if (idx == 0) {
                        entry.copy(
                            isSpellcaster = true,
                            castingAbility = castingAbility,
                            preparedSpellLimit = preparedSpellLimit,
                            cantripLimit = cantripLimit
                        )
                    } else {
                        entry
                    }
                }
            }
            return hitDice
        }

    val spellcastingClasses: List<HitDieEntry>
        get() = effectiveHitDice.filter { it.isSpellcaster }

    val hasAnySpellcasting: Boolean
        get() = spellcastingClasses.isNotEmpty()

    val effectiveHasCompanions: Boolean
        get() = hasCompanions ?: companions.isNotEmpty()

    val totalLevel: Int
        get() = effectiveHitDice.sumOf { it.count.coerceAtLeast(1) }.coerceAtLeast(1)

    val effectiveToolProficiencies: List<ToolProficiency>
        get() {
            if (toolEntries.isNotEmpty()) {
                return toolEntries.mapNotNull { entry ->
                    val cleanName = entry.name.trim()
                    if (cleanName.isEmpty()) {
                        null
                    } else {
                        entry.copy(
                            name = cleanName,
                            proficiencyLevel = entry.proficiencyLevel.coerceIn(0, 3),
                            abilityKey = entry.abilityKey.trim().lowercase().takeIf { it in DnDConstants.ABILITY_KEYS }.orEmpty()
                        )
                    }
                }
            }
            return toolProficiencies.mapNotNull { raw ->
                val cleanName = raw.trim()
                if (cleanName.isEmpty()) {
                    null
                } else {
                    ToolProficiency(
                        id = "legacy_${cleanName.lowercase()}",
                        name = cleanName,
                        proficiencyLevel = 2,
                        abilityKey = ""
                    )
                }
            }
        }
}
